import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.androidx.baselineprofile)
}

// google-services.json нужен для FCM-пушей. Если файла нет — плагин не
// применяется, чтобы debug-сборка не падала до настройки Firebase.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

// GitHub repo для проверки обновлений (owner/name). Замените на реальный.
// Читается на уровне скрипта: значение нужно и в defaultConfig, и в guard release-задач.
// local.properties читается только на этапе конфигурации. Путь нужен и в android{}
// (ключи Supabase), и ниже — чтобы объявить файл входом generate*BuildConfig.
val localPropertiesFile = rootProject.file("local.properties")

val githubRepoProps = Properties().apply {
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}
val githubRepo = githubRepoProps.getProperty("GITHUB_REPO")
    ?: (project.findProperty("GITHUB_REPO") as? String)
    ?: "user/familibalance"

// Значения Supabase продублированы на уровне скрипта (android{} имеет свою область
// видимости): они нужны guard'у release-задач, который не должен захватывать
// Gradle-скрипт — иначе configuration cache не сможет его сериализовать.
val guardSupabaseUrl = githubRepoProps.getProperty("SUPABASE_URL")
    ?: (project.findProperty("SUPABASE_URL") as? String)
    ?: ""
val guardSupabaseAnonKey = githubRepoProps.getProperty("SUPABASE_ANON_KEY")
    ?: (project.findProperty("SUPABASE_ANON_KEY") as? String)
    ?: ""

android {
    namespace = "com.example.familibalance"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    // Ключи Supabase берутся из local.properties / gradle.properties,
    // чтобы не хранить их в исходном коде. Fallback — пустые строки.
    val localProps = Properties().apply {
        if (localPropertiesFile.exists()) {
            localPropertiesFile.inputStream().use { load(it) }
        }
    }
    val supabaseUrl = localProps.getProperty("SUPABASE_URL")
        ?: (project.findProperty("SUPABASE_URL") as? String)
        ?: ""
    val supabaseAnonKey = localProps.getProperty("SUPABASE_ANON_KEY")
        ?: (project.findProperty("SUPABASE_ANON_KEY") as? String)
        ?: ""

    // key.properties в корне проекта — данные release-keystore (не коммитится).
    // Если файла нет — release подписывается debug-ключом, debug-сборки не затрагиваются.
    val keyPropsFile = rootProject.file("key.properties")
    val keyProps = Properties().apply {
        if (keyPropsFile.exists()) {
            keyPropsFile.inputStream().use { load(it) }
        }
    }
    val hasReleaseKey = keyPropsFile.exists() &&
        !keyProps.getProperty("storePassword").isNullOrBlank() &&
        !keyProps.getProperty("keyPassword").isNullOrBlank()

    defaultConfig {
        applicationId = "com.example.familibalance"
        minSdk = 24
        targetSdk = 37
        versionCode = 66
        versionName = "2.6.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
        buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")

        // Только 64-bit ARM + 64-bit x86 (эмуляторы): отсекаем 32-bit x86 (~11 МБ .so).
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }

        // Приложение поддерживает только ru/en — вырезаем переводы
        // из зависимостей (Material, Play Services и т.д.).
        resourceConfigurations += listOf("ru", "en")

        // Имя приложения по умолчанию (release/benchmark). Debug-вариант
        // переопределяет его на «… · dev» — см. buildTypes.debug ниже.
        manifestPlaceholders["appLabel"] = "@string/app_name"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = rootProject.file(keyProps.getProperty("storeFile") ?: "")
                storePassword = keyProps.getProperty("storePassword")
                keyAlias = keyProps.getProperty("keyAlias")
                keyPassword = keyProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Отдельное имя у debug-сборки: две одинаковые иконки на рабочем
            // столе путали, какую сборку запускаешь. applicationId НЕ меняем:
            // в google-services.json зарегистрирован только пакет
            // com.example.familibalance, и суффикс ".debug" сломал бы
            // Firebase/FCM без ручной правки консоли Firebase.
            manifestPlaceholders["appLabel"] = "@string/app_name_debug"
        }
        release {
            signingConfig = if (hasReleaseKey) {
                signingConfigs.getByName("release")
            } else {
                // Не используется: release-задачи падают раньше (см. guard ниже),
                // но signingConfig обязателен для DSL — указываем debug как заглушку.
                signingConfigs.getByName("debug")
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    // Приложение переключает локаль динамически (AppLocaleState) —
    // language-split'ы AAB убрали бы переводы из базового APK.
    bundle {
        language {
            enableSplit = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Robolectric-тесты читают string-ресурсы (проверка локализации).
        unitTests.isIncludeAndroidResources = true
    }
}

// Запрет release-сборки без ключей: проверка на уровне задач,
// чтобы assembleDebug не падал (блок buildTypes выполняется при любой конфигурации).
// Путь вычисляем на этапе конфигурации: doFirst не должен захватывать
// Project (иначе configuration cache не может сериализовать задачу).
val keyPropertiesPath = rootProject.file("key.properties").absolutePath

// local.properties НЕ является входом generate*BuildConfig по умолчанию:
// после правки SUPABASE_URL / SUPABASE_ANON_KEY задача остаётся UP-TO-DATE
// и в APK уезжает старое значение из BuildConfig. Регистрируем файл явно.
tasks.matching { it.name.startsWith("generate") && it.name.endsWith("BuildConfig") }
    .configureEach {
        if (localPropertiesFile.exists()) inputs.file(localPropertiesFile)
    }

// Baseline Profile: единый профиль для всех вариантов, исходник коммитим
// в репозиторий (src/main/generated/baselineProfiles/).
baselineProfile {
    saveInSrc = true
    mergeIntoMain = true
}

// Эталонный отпечаток сертификата релизного ключа (SHA-256, alias `familibalance`).
// МЕНЯТЬ ЗАПРЕЩЕНО: другой сертификат не даст установить APK поверх прошлых версий
// и сломает автообновление у всех пользователей.
val releaseCertSha256 =
    "7E:7B:6C:44:49:24:43:F9:EE:DF:3B:B7:0C:FC:4E:A5:C2:E3:F9:21:1A:29:E9:75:CD:54:C5:CA:31:B2:9E:70"

// Release guard lives in a top-level function: the doFirst lambda must not
// capture the Gradle script object, otherwise the configuration cache cannot
// serialize it (fails on assembleRelease/packageRelease* tasks).
fun Task.guardReleaseBuild(
    kpPath: String,
    repo: String,
    expectedSha256: String,
    supabaseUrl: String,
    supabaseAnonKey: String
) {
    doFirst {
        val kpFile = File(kpPath)
        val kp = Properties().apply {
            if (kpFile.exists()) kpFile.inputStream().use { load(it) }
        }
        val releaseKeyPresent = kpFile.exists() &&
            !kp.getProperty("storePassword").isNullOrBlank() &&
            !kp.getProperty("keyPassword").isNullOrBlank()
        if (!releaseKeyPresent) {
            throw GradleException(
                "key.properties is missing! Release build is forbidden. " +
                    "Create key.properties or use assembleDebug."
            )
        }
        if (repo.isBlank() || repo == "user/familibalance") {
            throw GradleException(
                "Set a real GITHUB_REPO for update checks " +
                    "(local.properties or -PGITHUB_REPO=owner/name)."
            )
        }

        // Регресс v2.5.5: релиз собрался с пустыми SUPABASE_URL / SUPABASE_ANON_KEY,
        // и приложение полностью потеряло вход и синхронизацию (BuildConfig пустой,
        // SupabaseConfig.isConfigured() = false, SupabaseManager.client = null).
        // Такой APK выпускать нельзя — падаем до сборки.
        if (!supabaseUrl.startsWith("http", ignoreCase = true)) {
            throw GradleException(
                "SUPABASE_URL is empty or invalid ('$supabaseUrl')! Release build is forbidden. " +
                    "Set SUPABASE_URL in local.properties (https://<ref>.supabase.co)."
            )
        }
        // Плейсхолдеры из шаблонов содержат нелатинские символы — ловим их, не сравнивая
        // с конкретной кириллической строкой (хрупко при смене кодировки файла).
        if (supabaseAnonKey.isBlank() || supabaseAnonKey.any { it.code > 127 }) {
            throw GradleException(
                "SUPABASE_ANON_KEY is empty or a placeholder! Release build is forbidden. " +
                    "Set SUPABASE_ANON_KEY in local.properties."
            )
        }

        // Жёсткая проверка сертификата подписи: ключ должен существовать, пароль — подходить,
        // а отпечаток сертификата — строго совпадать с эталоном. Иначе релиз собрать нельзя.
        val storeFilePath = kp.getProperty("storeFile")?.trim().orEmpty()
        if (storeFilePath.isEmpty()) {
            throw GradleException(
                "key.properties: storeFile is empty! Release build is forbidden."
            )
        }
        // storeFile в key.properties задаётся относительно корня проекта (там же, где лежит key.properties).
        val storeFile = File(storeFilePath).let {
            if (it.isAbsolute) it else File(kpFile.parentFile, storeFilePath)
        }
        if (!storeFile.exists()) {
            throw GradleException(
                "Keystore not found: ${storeFile.absolutePath}. Release build is forbidden."
            )
        }
        val alias = kp.getProperty("keyAlias")?.trim().orEmpty()
        val certificate = try {
            KeyStore.getInstance(storeFile, kp.getProperty("storePassword").toCharArray())
                .getCertificate(alias)
        } catch (e: Exception) {
            throw GradleException(
                "Cannot open keystore '${storeFile.name}' (alias '$alias'): ${e.message}. " +
                    "Check storePassword / keyAlias in key.properties.",
                e
            )
        } ?: throw GradleException(
            "Alias '$alias' not found in '${storeFile.name}'. Release build is forbidden."
        )
        val actualSha256 = MessageDigest.getInstance("SHA-256")
            .digest(certificate.encoded)
            .joinToString(":") { "%02X".format(it) }
        if (!actualSha256.equals(expectedSha256, ignoreCase = true)) {
            throw GradleException(
                "WRONG SIGNING CERTIFICATE! Keystore: ${storeFile.name}, alias: $alias. " +
                    "Expected SHA-256: $expectedSha256, actual: $actualSha256. " +
                    "Release build is forbidden - use the original release key only."
            )
        }
    }
}

tasks.matching {
    it.name.contains("Release", ignoreCase = true) &&
        (it.name.startsWith("assemble") || it.name.startsWith("bundle") || it.name.startsWith("package"))
}.configureEach {
    guardReleaseBuild(
        keyPropertiesPath,
        githubRepo,
        releaseCertSha256,
        guardSupabaseUrl,
        guardSupabaseAnonKey
    )
}
dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.postgrest.kt)
    implementation(libs.supabase.auth.kt)
    implementation(libs.supabase.realtime.kt)
    implementation(libs.supabase.storage.kt)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.okhttp)
    // SLF4J-провайдер для Android: убирает W «No SLF4J providers were found»
    // и пишет slf4j-логи (Ktor и пр.) в logcat через android.util.Log.
    // Это форк uk.uuid.slf4j:slf4j-android:2.0.20-0, а не официальный
    // org.slf4j:slf4j-android: последний релиз 1.7.36 несовместим с slf4j-api 2.0
    // (нет ServiceLoader-провайдера), а slf4j-simple пишет в System.err → шум в W-фильтрах.
    implementation(libs.slf4j.android)
    implementation(libs.kotlinx.serialization.json)
    // Unbundled ML Kit: модель OCR скачивается через Play Services — APK на ~35 МБ легче.
    // API идентичен bundled-варианту (com.google.mlkit.vision.text.*), импорты не меняются.
    implementation(libs.mlkit.text.recognition)
    implementation(libs.security.crypto)
    // FCM-пуши: BoM подтягивает messaging; без google-services.json
    // google-services плагин не применён, но зависимости безопасны.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.coroutines.play.services)
    // Supabase Edge Functions (send-push)
    implementation(libs.supabase.functions.kt)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    // Установка Baseline Profile на устройстве при первом запуске.
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.core.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
