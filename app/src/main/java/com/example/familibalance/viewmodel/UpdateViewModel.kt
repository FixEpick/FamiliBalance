package com.example.familibalance.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.familibalance.BuildConfig
import com.example.familibalance.data.update.DefaultUpdateGateway
import com.example.familibalance.data.update.DownloadResult
import com.example.familibalance.data.update.InstallResult
import com.example.familibalance.data.update.ReleaseInfo
import com.example.familibalance.data.update.UpdateError
import com.example.familibalance.data.update.UpdateGateway
import com.example.familibalance.data.update.UpdateResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data class Available(val release: ReleaseInfo) : UpdateUiState
    data class Downloading(val progress: Int) : UpdateUiState

    /**
     * Системный установщик запущен, приложение ждёт возврата пользователя.
     * Статус НЕ вечный: стоило уйти в фон — при возврате в приложение
     * (ON_RESUME) ViewModel сбрасывает его в [Available], чтобы установку
     * можно было повторить без перезапуска приложения.
     */
    data object Installing : UpdateUiState

    data class NeedPermission(val intent: Intent) : UpdateUiState

    /** Разрешение на установку нужно запросить ДО скачивания APK. */
    data object NeedInstallPermission : UpdateUiState

    data class Error(val error: UpdateError) : UpdateUiState
    data object Dismissed : UpdateUiState
}

/**
 * Состояния автообновления и их переходы.
 *
 * Зависимости вынесены в [UpdateGateway]: secondary-конструктор оставлен для
 * `ViewModelProvider`, тесты подставляют fake-шлюз (без сети и установщика).
 */
class UpdateViewModel(
    application: Application,
    private val gateway: UpdateGateway
) : AndroidViewModel(application) {

    constructor(application: Application) : this(application, DefaultUpdateGateway(application))

    private val _uiState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val uiState: StateFlow<UpdateUiState> = _uiState.asStateFlow()

    private var checked = false

    /** Релиз, для которого ждём разрешения на установку (скачивание ещё не начато). */
    private var pendingRelease: ReleaseInfo? = null

    /** Последний известный релиз — к нему возвращаемся при сбросе зависших статусов. */
    private var retryRelease: ReleaseInfo? = null

    private var downloadJob: Job? = null

    /** Приложение уходило в фон после запуска установщика. */
    private var wentToBackground = false

    /** Проверка при запуске: ошибки не показываем пользователю — только лог в UpdateChecker. */
    fun checkOnLaunch() {
        if (checked) return
        checked = true
        viewModelScope.launch {
            _uiState.value = UpdateUiState.Checking
            when (val result = gateway.check(BuildConfig.VERSION_NAME)) {
                is UpdateResult.Available -> {
                    retryRelease = result.release
                    _uiState.value = UpdateUiState.Available(result.release)
                }
                UpdateResult.NoUpdate -> _uiState.value = UpdateUiState.Idle
                is UpdateResult.Error -> _uiState.value = UpdateUiState.Idle // тихо, уже залогировано
            }
        }
    }

    fun startDownload() {
        val state = _uiState.value
        if (state !is UpdateUiState.Available) return
        val release = state.release
        retryRelease = release
        if (release.apkUrl.isNullOrBlank()) {
            _uiState.value = UpdateUiState.Error(UpdateError.NoApkInRelease)
            return
        }
        // Строгий порядок: разрешение на установку запрашиваем ДО скачивания.
        if (!gateway.canInstallPackages()) {
            pendingRelease = release
            _uiState.value = UpdateUiState.NeedInstallPermission
            return
        }
        pendingRelease = null
        downloadAndInstall(release)
    }

    /**
     * ON_PAUSE / ON_STOP: экран ушёл в фон (в т.ч. открылся системный установщик).
     * Запоминаем это, чтобы на возврате не оставить диалог в статусе [UpdateUiState.Installing].
     */
    fun onBackground() {
        if (_uiState.value is UpdateUiState.Installing) wentToBackground = true
    }

    /** Вызывать из onResume: возврат в приложение из настроек или из установщика. */
    fun onResume() {
        when (_uiState.value) {
            is UpdateUiState.NeedInstallPermission -> resumeAfterPermission()
            is UpdateUiState.Installing -> if (wentToBackground) resetStalledState()
            // Загрузка жива — просто ждём. Если корутина уже умерла (отмена/сбой),
            // спиннер завис бы навсегда — возвращаем кнопку «Обновить».
            is UpdateUiState.Downloading -> if (downloadJob?.isActive != true) resetStalledState()
            else -> Unit
        }
    }

    fun dismiss() {
        pendingRelease = null
        downloadJob?.cancel()
        downloadJob = null
        wentToBackground = false
        _uiState.value = UpdateUiState.Dismissed
    }

    /** Разрешение выдано — продолжаем отложенное скачивание. */
    private fun resumeAfterPermission() {
        val pending = pendingRelease ?: return
        if (!gateway.canInstallPackages()) return
        pendingRelease = null
        downloadAndInstall(pending)
    }

    /**
     * Сбрасывает зависший статус (Installing/Downloading) в [UpdateUiState.Available],
     * чтобы пользователь мог нажать «Обновить» повторно без перезапуска.
     */
    private fun resetStalledState() {
        downloadJob = null
        wentToBackground = false
        val release = retryRelease
        _uiState.value = if (release != null) UpdateUiState.Available(release) else UpdateUiState.Idle
    }

    private fun downloadAndInstall(release: ReleaseInfo) {
        downloadJob?.cancel()
        // Ставим «Загрузка» синхронно: повторный тап не запустит второй запрос.
        _uiState.value = UpdateUiState.Downloading(0)
        downloadJob = viewModelScope.launch {
            val result = gateway.download(release) { progress ->
                _uiState.value = UpdateUiState.Downloading(progress)
            }
            when (result) {
                is DownloadResult.Success -> install(result.file)
                is DownloadResult.Error -> _uiState.value = UpdateUiState.Error(result.error)
            }
        }
    }

    /** Готовит APK и запускает системный установщик. */
    private fun install(apk: File) {
        when (val prepared = gateway.prepareInstall(apk)) {
            is InstallResult.ReadyToInstall -> {
                if (gateway.launchInstaller(prepared.intent)) {
                    wentToBackground = false
                    _uiState.value = UpdateUiState.Installing
                } else {
                    // Установщик не открылся — сразу даём повторить попытку.
                    _uiState.value = UpdateUiState.Error(UpdateError.Unknown())
                }
            }
            is InstallResult.NeedPermission ->
                _uiState.value = UpdateUiState.NeedPermission(prepared.intent)
            is InstallResult.Error ->
                _uiState.value = UpdateUiState.Error(prepared.error)
        }
    }
}
