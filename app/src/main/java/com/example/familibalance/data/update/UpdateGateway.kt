package com.example.familibalance.data.update

import android.content.Context
import android.content.Intent
import java.io.File

/**
 * Точка доступа [com.example.familibalance.viewmodel.UpdateViewModel] к слою обновлений.
 *
 * Нужна ради тестируемости: ViewModel не зависит напрямую от синглтонов
 * [UpdateChecker] / [ApkDownloader] / [UpdateInstaller], а тесты подставляют
 * fake-реализацию без сети и без системного установщика.
 */
interface UpdateGateway {

    /** Проверка последнего релиза на GitHub. */
    suspend fun check(currentVersion: String): UpdateResult

    /** Скачивание APK релиза с отчётом о прогрессе (0..100). */
    suspend fun download(release: ReleaseInfo, onProgress: (Int) -> Unit): DownloadResult

    /** Готовит установку: проверка подписи и FileProvider-URI. */
    fun prepareInstall(apk: File): InstallResult

    /** Открывает системный установщик. false — открыть не удалось. */
    fun launchInstaller(intent: Intent): Boolean

    /** Разрешена ли установка из этого источника (Android 8+). */
    fun canInstallPackages(): Boolean
}

/** Боевая реализация поверх существующих объектов data-слоя. */
class DefaultUpdateGateway(private val context: Context) : UpdateGateway {

    override suspend fun check(currentVersion: String): UpdateResult =
        UpdateChecker.check(currentVersion)

    override suspend fun download(
        release: ReleaseInfo,
        onProgress: (Int) -> Unit
    ): DownloadResult {
        val url = release.apkUrl
            ?: return DownloadResult.Error(UpdateError.NoApkInRelease)
        return ApkDownloader.download(
            context = context,
            url = url,
            fileName = "familibalance-${release.tagName}.apk",
            expectedSha256 = release.sha256,
            onProgress = onProgress
        )
    }

    override fun prepareInstall(apk: File): InstallResult =
        UpdateInstaller.install(context, apk)

    override fun launchInstaller(intent: Intent): Boolean =
        UpdateInstaller.launch(context, intent)

    override fun canInstallPackages(): Boolean =
        UpdateInstaller.canInstallPackages(context)
}
