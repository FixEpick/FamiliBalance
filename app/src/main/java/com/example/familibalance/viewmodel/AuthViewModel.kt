package com.example.familibalance.viewmodel

import android.app.Application
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familibalance.BuildConfig
import com.example.familibalance.R
import com.example.familibalance.data.SecurePrefs
import com.example.familibalance.data.auth.AuthRepository
import com.example.familibalance.ui.auth.emailFieldError
import com.example.familibalance.util.UiText
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.exceptions.RestException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch

data class AuthUiState(
    val isRegisterMode: Boolean = true,
    val email: String = "",
    val password: String = "",
    val childName: String = "",
    // Регистрация нового игрока
    val nickname: String = "",
    val pin: String = "",
    val avatar: String = "CAT",
    val parentEmail: String = "",
    /** Вкладка «Родитель»: false — вход, true — регистрация. */
    val isParentRegisterMode: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null,
    /** true — ошибка invalid_credentials: подсветить поля email/пароль красным. */
    val highlightCredentials: Boolean = false,
    /** Нейтральное уведомление (например, «письмо отправлено») — не ошибка. */
    val noticeMessage: UiText? = null,
    /** Момент (epoch ms), до которого заблокирован повторный запрос сброса пароля. */
    val resetCooldownUntilMs: Long = 0
)

sealed interface AuthEvent {
    /** Успешный вход/регистрация родителя -> AdminRoute. */
    data object AuthSuccess : AuthEvent
    /** Успешная регистрация/вход игрока -> ChildRoute. */
    data object PlayerSuccess : AuthEvent
}

/**
 * MVI-ViewModel для экранов авторизации.
 * Вся работа с Supabase Auth/RPC инкапсулирована в [AuthRepository].
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val authRepository: AuthRepository? = runCatching { AuthRepository() }.getOrNull()

    /** Минимальный интервал между запросами сброса пароля (30 минут). */
    private val resetCooldownMs = 30 * 60 * 1000L
    private val appPrefs by lazy {
        SecurePrefs.get(getApplication(), "app_prefs")
    }

    init {
        // Восстанавливаем cooldown после перезапуска приложения.
        val lastResetAt = appPrefs.getLong("last_password_reset_at", 0L)
        val until = lastResetAt + resetCooldownMs
        if (until > System.currentTimeMillis()) {
            update { copy(resetCooldownUntilMs = until) }
        }
    }

    /** Статус сессии Supabase (NotAuthenticated / Authenticated / RefreshFailure). */
    val sessionStatus: StateFlow<SessionStatus> =
        authRepository?.sessionStatus?.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            // Initializing — пока Supabase восстанавливает сохранённую сессию;
            // UI по этому значению показывает splash вместо экрана входа.
            SessionStatus.Initializing
        ) ?: MutableStateFlow(SessionStatus.NotAuthenticated(isSignOut = false))

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    // --- Общие ---
    fun onEmailChange(value: String) = update { copy(email = value, errorMessage = null, highlightCredentials = false) }
    fun onPasswordChange(value: String) = update { copy(password = value, errorMessage = null, highlightCredentials = false) }
    fun toggleAuthMode() = update {
        copy(isRegisterMode = !isRegisterMode, errorMessage = null, highlightCredentials = false)
    }

    /** Переключает режим на вкладке «Родитель»: вход ↔ регистрация. */
    fun toggleParentMode() = update {
        copy(isParentRegisterMode = !isParentRegisterMode, errorMessage = null, highlightCredentials = false)
    }

    // --- Регистрация игрока ---
    fun onNicknameChange(value: String) = update { copy(nickname = value, errorMessage = null) }
    fun onPinChange(value: String) = update {
        copy(pin = value.filter { it.isDigit() }.take(4), errorMessage = null)
    }
    fun onAvatarSelected(avatar: String) = update { copy(avatar = avatar) }
    fun onParentEmailChange(value: String) = update { copy(parentEmail = value) }

    /** Сохраняет данные нового игрока локально (Supabase Auth для игрока — позже). */
    fun registerPlayer() {
        val state = _uiState.value
        if (state.nickname.isBlank()) {
            update { copy(errorMessage = UiText.Res(R.string.auth_err_nickname)) }
            return
        }
        if (state.pin.length != 4) {
            update { copy(errorMessage = UiText.Res(R.string.auth_err_pin)) }
            return
        }
        update { copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            _events.emit(AuthEvent.PlayerSuccess)
            update { copy(isLoading = false) }
        }
    }

    // --- Родитель ---
    fun signIn() {
        val state = _uiState.value
        if (state.email.isBlank() || state.password.isBlank()) {
            update { copy(errorMessage = UiText.Res(R.string.auth_err_credentials)) }
            return
        }
        val repo = authRepository ?: run {
            update { copy(errorMessage = UiText.Res(R.string.auth_err_supabase)) }
            return
        }
        viewModelScope.launch {
            update { copy(isLoading = true, errorMessage = null, highlightCredentials = false) }
            try {
                // Нормализацию email (trim + lowercase) делает AuthRepository.
                repo.signIn(state.email, state.password)
                _events.emit(AuthEvent.AuthSuccess)
            } catch (e: Exception) {
                update {
                    copy(
                        errorMessage = authError(e, R.string.auth_err_login_failed),
                        highlightCredentials = isInvalidCredentials(e)
                    )
                }
            } finally {
                update { copy(isLoading = false) }
            }
        }
    }

    fun signUpParent() {
        val state = _uiState.value
        if (state.email.isBlank() || state.password.isBlank()) {
            update { copy(errorMessage = UiText.Res(R.string.auth_err_credentials)) }
            return
        }
        val repo = authRepository ?: run {
            update { copy(errorMessage = UiText.Res(R.string.auth_err_supabase)) }
            return
        }
        viewModelScope.launch {
            update { copy(isLoading = true, errorMessage = null, highlightCredentials = false) }
            try {
                repo.signUpParent(state.email, state.password)
                _events.emit(AuthEvent.AuthSuccess)
            } catch (e: Exception) {
                update {
                    copy(
                        errorMessage = authError(e, R.string.auth_error_register_generic),
                        highlightCredentials = false
                    )
                }
            } finally {
                update { copy(isLoading = false) }
            }
        }
    }

    /** Сброс пароля родителя: Supabase шлёт письмо со ссылкой. */
    fun resetPassword() {
        val state = _uiState.value
        // Письмо уходит только на корректный адрес: пустой или битый email
        // раньше отправлялся в Supabase как есть, и пользователь получал
        // непонятную серверную ошибку вместо подсказки в поле.
        val emailError = emailFieldError(state.email)
        if (emailError != null) {
            update { copy(errorMessage = UiText.Res(emailError)) }
            return
        }
        // Клиентский cooldown: не чаще одного письма в 30 минут.
        if (System.currentTimeMillis() < _uiState.value.resetCooldownUntilMs) return
        val repo = authRepository ?: run {
            update { copy(errorMessage = UiText.Res(R.string.auth_err_supabase)) }
            return
        }
        viewModelScope.launch {
            update { copy(isLoading = true, errorMessage = null, noticeMessage = null, highlightCredentials = false) }
            try {
                repo.resetPassword(state.email)
                val now = System.currentTimeMillis()
                appPrefs.edit { putLong("last_password_reset_at", now) }
                update {
                    copy(
                        noticeMessage = UiText.Res(R.string.auth_reset_sent),
                        resetCooldownUntilMs = now + resetCooldownMs
                    )
                }
            } catch (e: Exception) {
                update {
                    copy(
                        errorMessage = authError(e, R.string.auth_error_login_generic),
                        highlightCredentials = false
                    )
                }
            } finally {
                update { copy(isLoading = false) }
            }
        }
    }

    /**
     * Устанавливает новый пароль в recovery-сессии (после перехода
     * по ссылке из письма). onResult(true) — пароль сохранён.
     */
    fun updatePassword(newPassword: String, onResult: (Boolean, String?) -> Unit) {
        val repo = authRepository ?: run {
            onResult(false, null)
            return
        }
        viewModelScope.launch {
            try {
                repo.updatePassword(newPassword)
                onResult(true, null)
            } catch (e: Exception) {
                android.util.Log.e("AuthViewModel", "updatePassword failed", e)
                onResult(false, if (BuildConfig.DEBUG) e.message else null)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            runCatching { authRepository?.signOut() }
        }
    }

    /**
     * Маппит ошибку Supabase Auth/сети на локализованное сообщение.
     * Сырой текст исключения (URL, заголовки, параметры SDK) пользователю
     * не показывается — в лог уходит только в debug.
     */
    private fun authError(e: Exception, @androidx.annotation.StringRes genericResId: Int): UiText {
        if (BuildConfig.DEBUG) {
            android.util.Log.w("AuthViewModel", "auth request failed", e)
        }
        val rest = findCause<RestException>(e)
        if (rest != null) {
            val code = (rest as? AuthRestException)?.errorCode?.value ?: rest.error
            when (code) {
                // Supabase отдаёт либо invalid_credentials (error_code),
                // либо invalid_grant (error) для неверного пароля.
                "invalid_credentials", "invalid_grant" ->
                    return UiText.Res(R.string.auth_err_invalid_credentials)
                "email_not_confirmed" -> return UiText.Res(R.string.auth_err_email_not_confirmed)
                "user_not_found" -> return UiText.Res(R.string.auth_err_user_not_found)
                "over_request_rate_limit", "over_email_send_rate_limit", "too_many_requests" ->
                    return UiText.Res(R.string.auth_err_rate_limited)
                "weak_password" -> return UiText.Res(R.string.auth_err_weak_password)
                "email_exists" -> return UiText.Res(R.string.auth_err_email_exists)
                "email_address_invalid" -> return UiText.Res(R.string.auth_err_email_invalid)
            }
            if (rest.statusCode == 429) return UiText.Res(R.string.auth_err_rate_limited)
            // RestException в supabase-kt возникает только при полученном
            // HTTP-ответе (у него обязателен HttpResponse) — значит сеть
            // работала. Не подменяем реальную ошибку Supabase текстом
            // про интернет.
            return UiText.Res(genericResId)
        }
        // «Нет интернета» — только когда причина действительно сетевая
        // (DNS, SSL, таймаут, обрыв соединения).
        if (findCause<java.io.IOException>(e) != null) {
            return networkError(e)
        }
        return UiText.Res(genericResId)
    }

    /**
     * Сетевая ошибка. В DEBUG к тексту добавляется реальная причина —
     * класс и сообщение корневого исключения плюс SUPABASE_URL. Без этого
     * невозможно отличить сбой DNS от SSL/SNI-блокировки или пустого
     * SUPABASE_URL в local.properties.
     */
    private fun networkError(e: Exception): UiText {
        if (!BuildConfig.DEBUG) return UiText.Res(R.string.auth_err_network)
        val root = generateSequence<Throwable>(e) { it.cause }.last()
        val url = BuildConfig.SUPABASE_URL.ifBlank { "<ПУСТОЙ SUPABASE_URL>" }
        val base = getApplication<Application>().getString(R.string.auth_err_network)
        val cause = "${root::class.java.simpleName}: ${root.message ?: "без сообщения"}"
        return UiText.RawString("$base\n\n[DEBUG] $cause\n$url")
    }

    /** true, если ошибка — неверный email/пароль (для подсветки полей). */
    private fun isInvalidCredentials(e: Exception): Boolean {
        val rest = findCause<RestException>(e) ?: return false
        val code = (rest as? AuthRestException)?.errorCode?.value ?: rest.error
        return code == "invalid_credentials" || code == "invalid_grant"
    }

    private inline fun <reified T : Throwable> findCause(e: Throwable): T? =
        generateSequence<Throwable>(e) { it.cause }
            .filterIsInstance<T>()
            .firstOrNull()

    private inline fun update(transform: AuthUiState.() -> AuthUiState) {
        _uiState.value = _uiState.value.transform()
    }
}
