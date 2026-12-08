# Сборка и релиз FamiliBalance

Технические детали сборки, подписи и CI/CD. Для пользователей — см. [README.md](../README.md).

## Требования

- **JDK 17**
- Android SDK (compileSdk 37)

## Debug-сборка

```bash
./gradlew assembleDebug
```

## Release-сборка и подпись (SEC-03)

Для `assembleRelease` в корне проекта должен лежать `key.properties` (см. `key.properties.example`). Без него сборка намеренно падает — защита от публикации неподписанного APK.

```properties
# key.properties
storeFile=...
storePassword=...
keyAlias=...
keyPassword=...
```

## Baseline Profile

AOT-профиль для ускорения запуска и снижения jank в child/admin секциях. Исходник профиля коммитится в репозиторий: `app/src/main/generated/baselineProfiles/baseline-prof.txt`.

**Генерация (основной способ):**

```bash
./gradlew :app:generateBaselineProfile
```

Задача собирает `nonMinifiedRelease`-варианты app и тестового модуля `baselineprofile`, прогоняет `BaselineProfileGenerator` на подключённом устройстве/эмуляторе и кладёт профиль в `app/src/main/generated/baselineProfiles/`.

**Ручной прогон (fallback):** на некоторых устройствах (напр. TECNO KJ5n, API 33) gradle-задача периодически зависает в D-state. Тогда:

```bash
# 1. Собрать APK'и
./gradlew :app:assembleNonMinifiedRelease :baselineprofile:assembleNonMinifiedRelease

# 2. Установить на устройство (или эмулятор — профиль от устройства не зависит)
adb install -r app/build/outputs/apk/nonMinifiedRelease/app-nonMinifiedRelease.apk
adb install -r baselineprofile/build/outputs/apk/nonMinifiedRelease/baselineprofile-nonMinifiedRelease.apk

# 3. Прогнать тест
adb shell am instrument -w -r \
  -e class com.example.familibalance.baselineprofile.BaselineProfileGenerator#startup \
  com.example.familibalance.baselineprofile/androidx.test.runner.AndroidJUnitRunner

# 4. Забрать профиль
adb pull /storage/emulated/0/Android/media/com.example.familibalance.baselineprofile/BaselineProfileGenerator_startup-baseline-prof.txt \
  app/src/main/generated/baselineProfiles/baseline-prof.txt
```

> **Совет:** если физическое устройство зависает в D-state — запустите те же команды на эмуляторе (`adb -s emulator-5554 ...`). Профиль (HRF-правила по именам классов) от устройства не зависит.

**Как это работает:** генератор запускает приложение с Intent extra `SKIP_ONBOARDING_FOR_TEST=admin` — `MainActivity`/`MainViewModel` в этом режиме пропускают онбординг и открывают `AdminRoute` с тестовыми детьми (`util/BenchmarkSession.kt`). Сценарий проходит 4 вкладки админки (Проверка/Прогресс/История/Настройки), затем «Войти как ребёнок» и 4 вкладки детского раздела. В обычной жизни флаг не выставляется, логика не меняется.

**Когда перегенерировать:** после значимых изменений UI/навигации в child/admin секциях.

## CI/CD

В проекте настроен **GitHub Actions** (`.github/workflows/android_ci.yml`): при каждом пуше и pull request в `master`/`main` автоматически прогоняются unit-тесты (`testDebugUnitTest`) и собирается debug-версия (`assembleDebug`). Release-сборка в CI не выполняется из-за защиты SEC-03.

## Релизный процесс

1. Bump `versionCode`/`versionName` в `app/build.gradle.kts`.
2. `./gradlew assembleRelease` → APK в `app/build/outputs/apk/release/app-release.apk`.
3. Переименовать в `FamiliBalance_X.Y.Z.apk`, посчитать SHA256 (`certutil -hashfile <apk> SHA256` на Windows), создать `FamiliBalance_X.Y.Z.apk.sha256`.
4. Добавить секцию в `RELEASE_NOTES.md` (новые версии сверху) и `CHANGELOG.md`.
5. `git commit` → `git tag vX.Y.Z` → `git push origin master --tags`.
6. Создать GitHub Release через API и прикрепить APK + `.sha256`.
