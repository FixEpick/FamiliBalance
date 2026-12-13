package com.example.familibalance

import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.familibalance.data.update.DownloadResult
import com.example.familibalance.data.update.InstallResult
import com.example.familibalance.data.update.ReleaseInfo
import com.example.familibalance.data.update.UpdateError
import com.example.familibalance.data.update.UpdateGateway
import com.example.familibalance.data.update.UpdateResult
import com.example.familibalance.viewmodel.UpdateUiState
import com.example.familibalance.viewmodel.UpdateViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Переходы состояний [UpdateViewModel] вокруг установки APK.
 *
 * Ключевой регресс: раньше после запуска установщика состояние могло
 * навсегда остаться в промежуточном статусе, из которого `startDownload()`
 * не запускался — пользователь видел вечную установку и мог обновить
 * приложение только после перезапуска.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class UpdateViewModelTest {

    /** Подменяет Main-диспетчер, чтобы viewModelScope исполнялся синхронно. */
    class MainDispatcherRule(
        private val dispatcher: TestDispatcher = UnconfinedTestDispatcher()
    ) : TestWatcher() {
        override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
        override fun finished(description: Description) = Dispatchers.resetMain()
    }

    /** Fake-шлюз: без сети, без файловой системы и без системного установщика. */
    private class FakeGateway : UpdateGateway {
        val apk = File("fake-update.apk")

        var checkResult: UpdateResult = UpdateResult.NoUpdate
        var downloadResult: DownloadResult = DownloadResult.Success(apk)
        var prepareResult: InstallResult = InstallResult.ReadyToInstall(Intent())
        var canInstall = true
        var launchSucceeds = true

        var downloadCalls = 0
        var launchCalls = 0
        var downloadOverride: (suspend ((Int) -> Unit) -> DownloadResult)? = null

        override suspend fun check(currentVersion: String): UpdateResult = checkResult

        override suspend fun download(
            release: ReleaseInfo,
            onProgress: (Int) -> Unit
        ): DownloadResult {
            downloadCalls++
            downloadOverride?.let { return it(onProgress) }
            onProgress(100)
            return downloadResult
        }

        override fun prepareInstall(apk: File): InstallResult = prepareResult

        override fun launchInstaller(intent: Intent): Boolean {
            launchCalls++
            return launchSucceeds
        }

        override fun canInstallPackages(): Boolean = canInstall
    }

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val release = ReleaseInfo(
        tagName = "v2.5.4",
        body = "release notes",
        apkUrl = "https://example.com/FamiliBalance_2.5.4.apk",
        sha256 = null
    )

    private lateinit var gateway: FakeGateway
    private lateinit var viewModel: UpdateViewModel

    private fun createViewModel(): UpdateViewModel {
        val app = ApplicationProvider.getApplicationContext<Application>()
        gateway = FakeGateway()
        return UpdateViewModel(app, gateway)
    }

    private fun prepareAvailable(): UpdateViewModel {
        val vm = createViewModel()
        gateway.checkResult = UpdateResult.Available(release)
        vm.checkOnLaunch()
        assertTrue(vm.uiState.value is UpdateUiState.Available)
        return vm
    }

    @Test
    fun `checkOnLaunch publishes Available when newer release exists`() {
        viewModel = prepareAvailable()

        val state = viewModel.uiState.value as UpdateUiState.Available
        assertEquals("v2.5.4", state.release.tagName)
    }

    @Test
    fun `startDownload with launched installer ends in Installing`() {
        viewModel = prepareAvailable()

        viewModel.startDownload()

        assertEquals(1, gateway.downloadCalls)
        assertEquals(1, gateway.launchCalls)
        assertEquals(UpdateUiState.Installing, viewModel.uiState.value)
    }

    @Test
    fun `installer that cannot be opened produces error instead of stuck spinner`() {
        viewModel = prepareAvailable()
        gateway.launchSucceeds = false

        viewModel.startDownload()

        assertTrue(viewModel.uiState.value is UpdateUiState.Error)
    }

    @Test
    fun `signature mismatch from installer produces error state`() {
        viewModel = prepareAvailable()
        gateway.prepareResult = InstallResult.Error(UpdateError.SignatureMismatch)

        viewModel.startDownload()

        val state = viewModel.uiState.value as UpdateUiState.Error
        assertEquals(UpdateError.SignatureMismatch, state.error)
        assertEquals(0, gateway.launchCalls)
    }

    @Test
    fun `install permission requested before download and download resumes on return`() {
        viewModel = prepareAvailable()
        gateway.canInstall = false

        viewModel.startDownload()

        assertEquals(0, gateway.downloadCalls)
        assertEquals(UpdateUiState.NeedInstallPermission, viewModel.uiState.value)

        gateway.canInstall = true
        viewModel.onResume()

        assertEquals(1, gateway.downloadCalls)
        assertEquals(UpdateUiState.Installing, viewModel.uiState.value)
    }

    @Test
    fun `resume after background while installing resets to Available and allows retry`() {
        viewModel = prepareAvailable()
        viewModel.startDownload()
        assertEquals(UpdateUiState.Installing, viewModel.uiState.value)

        // Пользователь ушёл в системный установщик и вернулся, ничего не установив.
        viewModel.onBackground()
        viewModel.onResume()

        assertTrue(viewModel.uiState.value is UpdateUiState.Available)

        // Повторная попытка работает без перезапуска приложения.
        viewModel.startDownload()
        assertEquals(2, gateway.downloadCalls)
        assertEquals(UpdateUiState.Installing, viewModel.uiState.value)
    }

    @Test
    fun `resume without background keeps Installing status`() {
        viewModel = prepareAvailable()
        viewModel.startDownload()

        // Установщик ещё открывается — фон не наступил, статус не сбрасываем.
        viewModel.onResume()

        assertEquals(UpdateUiState.Installing, viewModel.uiState.value)
    }

    @Test
    fun `dead download coroutine is reset to Available on resume`() {
        viewModel = prepareAvailable()
        gateway.downloadOverride = { throw CancellationException("download aborted") }

        viewModel.startDownload()
        assertTrue(viewModel.uiState.value is UpdateUiState.Downloading)

        viewModel.onResume()

        assertTrue(viewModel.uiState.value is UpdateUiState.Available)
    }

    @Test
    fun `startDownload is ignored when no update is available`() {
        viewModel = createViewModel()

        viewModel.startDownload()

        assertEquals(UpdateUiState.Idle, viewModel.uiState.value)
        assertEquals(0, gateway.downloadCalls)
    }

    @Test
    fun `dismiss from Installing clears the update flow`() {
        viewModel = prepareAvailable()
        viewModel.startDownload()

        viewModel.dismiss()

        assertEquals(UpdateUiState.Dismissed, viewModel.uiState.value)

        // После закрытия повторный тап не перезапускает загрузку.
        viewModel.startDownload()
        assertEquals(1, gateway.downloadCalls)
    }
}
