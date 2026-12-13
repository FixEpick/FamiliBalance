package com.example.familibalance.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.familibalance.data.model.ChildProfileDto
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.data.repository.SyncStatus
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.data.storage.AppStateStorage
import com.example.familibalance.data.supabase.FamilyProfileRow
import com.example.familibalance.MainViewModel
import com.example.familibalance.R
import com.example.familibalance.data.supabase.SupabaseManager
import com.example.familibalance.util.UiText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.rpc
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** UI-модель pending-запроса: JSON из state_json распарсен один раз при загрузке. */
data class PendingRequestUi(
    val id: String,
    val name: String,
    val avatar: String,
    val email: String
)

/** Одноразовые события для UI (Toast и т.п.). */
sealed interface AdminEvent {
    data class ShowMessage(val text: UiText) : AdminEvent
}

/**
 * ViewModel экрана настроек родителя: загрузка и одобрение запросов
 * на добавление детей (family_profiles, status = "pending").
 *
 * Compose-слой: собирает [pendingRequests]/[isLoading] через StateFlow,
 * реагирует на [events] (Toast), вызывает [onResume]/[onPause]/[approveRequest].
 */
class AdminViewModel(
    private val mainViewModel: MainViewModel
) : ViewModel() {

    private val _pendingRequests = MutableStateFlow<List<PendingRequestUi>>(emptyList())
    val pendingRequests: StateFlow<List<PendingRequestUi>> = _pendingRequests.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _events = MutableSharedFlow<AdminEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<AdminEvent> = _events.asSharedFlow()

    private var pollJob: Job? = null

    init {
        viewModelScope.launch {
            AppSharedState.remoteStateChanged.collect {
                loadPendingRequests()
            }
        }
    }

    /** Запустить/возобновить polling (каждые 10с). Идемпотентно. */
    fun onResume() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            while (isActive) {
                loadPendingRequests()
                delay(10_000)
            }
        }
    }

    /** Остановить polling (уход в фон / dispose). */
    fun onPause() {
        pollJob?.cancel()
        pollJob = null
    }

    /** Одобрить запрос: привязать профиль к текущему родителю. */
    fun approveRequest(id: String) {
        val supabase = SupabaseManager.client ?: return
        viewModelScope.launch {
            val me = runCatching { supabase.auth.currentUserOrNull() }.getOrNull()
            if (me == null) {
                _events.emit(AdminEvent.ShowMessage(UiText.Res(R.string.admin_err_no_session)))
                return@launch
            }
            val success = runCatching {
                val result = supabase.postgrest.rpc(
                    "approve_child_profile",
                    buildJsonObject {
                        put("p_target_user_id", JsonPrimitive(id))
                    }
                )
                val raw = result.data.trim().removeSurrounding("\"").lowercase()
                if (raw == "true" || raw == "1") return@runCatching true
                if (raw == "false" || raw == "0" || raw.isBlank() || raw == "null") return@runCatching false

                val element = runCatching { Json.parseToJsonElement(result.data) }.getOrNull()
                when (element) {
                    is JsonPrimitive -> element.booleanOrNull == true || element.contentOrNull?.lowercase() == "true"
                    is JsonObject -> element["success"]?.jsonPrimitive?.booleanOrNull == true
                        || element["success"]?.jsonPrimitive?.contentOrNull?.lowercase() == "true"
                    else -> false
                }
            }.getOrElse { e ->
                Log.e("AdminViewModel", "approveRequest failed", e)
                false
            }

            if (!success) {
                Log.e("AdminViewModel", "approve_child_profile returned false or failed for $id")
                _events.emit(AdminEvent.ShowMessage(UiText.Res(R.string.admin_err_approve)))
                return@launch
            }

            // Загружаем актуальный row из family_profiles или берем из памяти,
            // сразу помечаем активным и clean ДО вызова refreshFromCloud,
            // чтобы фоновый push ни в коем случае не отправил обратно pending.
            val row = runCatching {
                supabase.from("family_profiles")
                    .select { filter { eq("user_id", id) } }
                    .decodeList<FamilyProfileRow>()
                    .firstOrNull()
            }.getOrNull()

            val targetRequest = _pendingRequests.value.firstOrNull { it.id == id }
            AppSharedState.write {
                val fresh = AppSharedState.children[id]
                val parsed = if (row?.state_json != null) {
                    runCatching {
                        val dto = AppStateStorage.jsonFormat.decodeFromString<ChildProfileDto>(row.state_json)
                        ChildProfileState.fromDto(dto).copy(
                            status = "active",
                            parentUserId = me.id,
                            stateVersion = maxOf(row.stateVersion, dto.stateVersion) + 1
                        )
                    }.getOrElse {
                        (fresh ?: ChildProfileState(id = id, name = targetRequest?.name ?: "Игрок", avatar = targetRequest?.avatar ?: "🧒")).copy(
                            status = "active",
                            parentUserId = me.id
                        )
                    }
                } else {
                    (fresh ?: ChildProfileState(id = id, name = targetRequest?.name ?: "Игрок", avatar = targetRequest?.avatar ?: "🧒")).copy(
                        status = "active",
                        parentUserId = me.id
                    )
                }
                AppSharedState.putChild(parsed)
            }
            SyncStatus.markClean(id)
            AppStateStorage.saveLocalOnly(mainViewModel.getApplication())

            // Удаляем из списка заявок все дубли с тем же user_id
            _pendingRequests.update { list -> list.filterNot { it.id == id } }
            // Обновляем список детей из облака
            SupabaseManager.refreshFromCloud(mainViewModel.getApplication())
            _events.emit(AdminEvent.ShowMessage(UiText.Res(R.string.admin_req_approved)))
        }
    }

    private suspend fun loadPendingRequests() {
        val supabase = SupabaseManager.client ?: return
        val me = runCatching { supabase.auth.currentUserOrNull() }.getOrNull() ?: return
        val myEmail = me.email ?: return
        _isLoading.value = true
        try {
            val rows = try {
                supabase.from("family_profiles")
                    .select(columns = Columns.list("user_id", "state_json", "parent_user_id", "parent_email", "status"))
                    .decodeList<FamilyProfileRow>()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("AdminViewModel", "loadPendingRequests failed", e)
                return
            }

            val activeChildIds = AppSharedState.children.values
                .filter { it.status == "active" && !it.isSandbox }
                .map { it.id }
                .toSet()

            _pendingRequests.value = rows
                .filter { row ->
                    val isPending = row.status.orEmpty().equals("pending", ignoreCase = true)
                    val notYetActive = !activeChildIds.contains(row.user_id)
                    isPending && notYetActive && row.parentEmail.equals(myEmail, ignoreCase = true)
                }
                .map { row ->
                    PendingRequestUi(
                        id = row.user_id,
                        name = parseChildField(row.state_json, "name") ?: "Игрок",
                        avatar = parseChildField(row.state_json, "avatar") ?: "🧒",
                        email = row.parentEmail.orEmpty()
                    )
                }
        } finally {
            _isLoading.value = false
        }
    }

    /** Достаёт строковое поле из state_json профиля (name/avatar/...). */
    private fun parseChildField(stateJson: String, key: String): String? {
        return runCatching {
            Json.parseToJsonElement(stateJson)
                .jsonObject[key]?.jsonPrimitive?.contentOrNull
        }.getOrNull()
    }

    override fun onCleared() {
        pollJob?.cancel()
    }
}
