# Сборка — Команды / Зависимости / Ресурсы / Настройка платформ

## Возможности по платформам

| Возможность | macOS | Windows | Ubuntu |
|---|---|---|---|
| Сборка Android APK | ✅ | ✅ | ✅ |
| Сборка iOS framework | ✅ | ❌ | ❌ |
| Запуск Desktop приложения | ✅ | ✅ | ✅ |
| Нативный Desktop пакет | DMG | MSI, EXE | DEB |
| Android Emulator (аппаратная) | ✅ Hypervisor | ✅ WHPX/HAXM | ✅ KVM |

---

## Команды сборки

| Задача | Команда |
|---|---|
| Сборка для проверки изменений (оба composition root, Android + desktop) | `./gradlew :androidApp:assembleDebug :flasherAndroidApp:assembleDebug :desktopApp:compileKotlin :flasherDesktopApp:compileKotlin` |
| Собрать всё (вкл. iOS, долго) | `./gradlew build` |
| Android debug APK | `./gradlew :androidApp:assembleDebug` (flasher — `:flasherAndroidApp:assembleDebug`) |
| Компиляция iOS (правки `iosMain`, `expect`/`actual`, перед PR) | `./gradlew :composeApp:compileKotlinIosArm64` |
| iOS framework | `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` |
| Запустить Desktop | `./gradlew :desktopApp:run` |
| Собрать Desktop пакет | `./gradlew :desktopApp:packageDistributionForCurrentOS` |

Модули JDK пакета перечислены в `desktopApp/build.gradle.kts` (`nativeDistributions.modules`): jlink кладёт только их. Новая зависимость падает в упакованном приложении с `NoClassDefFoundError: java/...` — сверить `./gradlew :desktopApp:suggestRuntimeModules` и дописать модуль; проверка — запуск `desktopApp/build/compose/binaries/main/app/SpeCMP.app/Contents/MacOS/SpeCMP` из терминала.
| Тесты (commonTest + jvmTest на JVM) | `./gradlew jvmTest` / модуля — `./gradlew :feature:login:jvmTest`; `allTests`/`test` не использовать — гоняют iOS, Android host-тестов нет |
| Стиль и импорты (ktlint + compose-rules) | `./gradlew spotlessCheck` / автофикс — `./gradlew spotlessApply` ([`code-quality.md`](code-quality.md)) |
| Смысловой анализ (detekt) | `./gradlew detektCheck --continue` / модуля — `./gradlew :feature:login:detektCheck` |
| Архитектура (Konsist) / свои правила detekt | `./gradlew :quality:konsist:test` / `./gradlew :quality:detekt-rules:test` |
| Скопированный код (CPD) / граф модулей | `./gradlew cpdCheck` / `./gradlew assertModuleGraph` |
| Очистить | `./gradlew clean` |
| Очистить Konan-кеш | `rm -rf ~/.konan/cache` |

APK: `androidApp/build/outputs/apk/<флейвор>/debug/spec_android_<флейвор>_<версия>(<код>)_debug.apk`

### Флейворы магазина (`androidApp`)

| Флейвор | Push | Ссылка обновления | Сборка / установка |
|---|---|---|---|
| `google` | FCM (`core/push-fcm`, `androidApp/src/google/google-services.json`) | Google Play | `./gradlew :androidApp:assembleGoogleDebug` / `installGoogleDebug` |
| `huawei` | HMS Push Kit (`core/push-hms`, `androidApp/src/huawei/assets/agconnect-services.json`), `DeviceType.HUAWEI` | AppGallery | `./gradlew :androidApp:assembleHuaweiDebug` / `installHuaweiDebug` |

`assembleDebug`/`assembleRelease` собирают все флейворы. Флейворы — только в `androidApp`: KMP-модули их не
поддерживают, поэтому вендорный SDK живёт в Android-only модуле (`specmp.kmp.android`) и подключается
`"<флейвор>Implementation"`; модули магазина (`AppStore`, `PushTokenSource`) флейвор передаёт в
`App(additionalModules = …)` из `src/<флейвор>/kotlin/.../StoreConfig.kt`. Оба флейвора подписываются одним
`signingConfigs.release`. Плагин `agcp` (AppGallery Connect) не подключён: `agconnect-services.json` лежит в assets, его
читают HMS SDK и `core/push-hms`. Release-APK: `./gradlew :androidApp:assembleGoogleRelease :androidApp:assembleHuaweiRelease`.

В магазины (Google Play, AppGallery) — AAB: `./gradlew :androidApp:bundleGoogleRelease :androidApp:bundleHuaweiRelease`
→ `androidApp/build/outputs/bundle/<флейвор>Release/androidApp-<флейвор>-release.aab` (подпись — тот же
`signingConfigs.release`). Сплиты по ABI, плотности и языку — по умолчанию AGP (блок `bundle {}` не задан, не
отключать): устройство получает нативные библиотеки (sherpa-onnx — `core/speech`) только своего ABI, а
универсальный APK несёт все 4 ABI (arm64-v8a, armeabi-v7a, x86, x86_64). Размер под устройство — `bundletool`
(вне репозитория): `build-apks --bundle=<aab> --output=<apks> --device-spec=<spec.json>` и
`get-size total --apks=<apks>`.

Release (`androidApp`, `flasherAndroidApp`) собирается с R8: `isMinifyEnabled` (сжатие + обфускация) и
`isShrinkResources`; debug — без R8. Правила — `<приложение>/proguard-rules.pro` поверх
`proguard-android-optimize.txt` и consumer-правил библиотек (свои правила Android-модуля — `consumerKeepRules`, как в
`core/push-hms`). Номера строк в стектрейсах сохраняются; расшифровка —
`<приложение>/build/outputs/mapping/<вариант>/mapping.txt` (хранить вместе с выпущенным APK/AAB, для Google Play —
загружать в консоль). Новая зависимость с рефлексией или JNI — проверить release на устройстве (`installGoogleRelease`);
ошибка `Missing class` при сборке — правило `-dontwarn`/`-keep` в `proguard-rules.pro`.

`./gradlew :androidApp:checkStoreDependencies` — release-classpath `google` без `com.huawei.*`, `huawei` без
`com.google.firebase` (кроме каркаса ML Kit `firebase-components`/`-encoders*`/`-annotations`); падает при нарушении,
входит в `check`, `assemble*Release`/`bundle*Release` и pre-push. Вручную:
`./gradlew :androidApp:dependencies --configuration googleReleaseRuntimeClasspath`.

Desktop-пакет: `desktopApp/build/compose/binaries/main/`

macOS-пакет собирается только на Mac с Xcode Command Line Tools (`xcode-select --install`): перед упаковкой задача
`:desktopApp:buildMacNotifications` собирает `swiftc` нативный баннер уведомлений (`desktopApp/native/macos`,
universal `libspecmp_notifications.dylib` → `Pandora Spec.app/Contents/app/resources/`). Подпись и нотаризация —
ключи `mac.signIdentity`, `appleID`, `appleIDPassword`, `appleTeamId` в `local.properties`
(`./gradlew :desktopApp:packageDmg :desktopApp:notarizeDmg --no-configuration-cache` — задача нотаризации Compose
несовместима с configuration cache); той же `mac.signIdentity` задача
`buildMacNotifications` сама подписывает `libspecmp_notifications.dylib` (hardened runtime + timestamp — иначе
подписанное приложение её не загрузит, а нотаризация отклонит пакет). Без ключей пакет подписан ad-hoc (только для
локальной проверки). Нативный баннер работает только в собранном `.app`, при `:desktopApp:run` —
запасной путь (`osascript`).

### Рендер на Windows (`graphics.settings`)

На DirectX-рендере Skiko окно на Windows виснет при прокрутке, поэтому оба desktop-приложения (`desktopApp`,
`flasherDesktopApp`) первой строкой `main()` вызывают `DesktopGraphicsConfig.apply(…)` (`core/ui`, jvmMain): он
читает `graphics.settings` из ресурсов пакета (`compose.application.resources.dir` = `$APPDIR/resources`, на Windows —
`<папка установки>\app\resources\graphics.settings`; у «Pandora Spec» установка per-user —
`%LOCALAPPDATA%\Pandora Spec\app\resources\`). Вне Windows ничего не делает.

- Формат: строки `ключ=значение`, пробелы игнорируются, `#` — комментарий, битые строки пропускаются.
- `renderApi`: `OPENGL` (по умолчанию — и при отсутствии файла или неизвестном значении), `DIRECT3D`,
  `SOFTWARE_COMPAT`, `SOFTWARE_FAST` (синонимы `SOFTWARE`, `DIRECT_SOFTWARE`) → `skiko.renderApi`.
- `gpuPriority`: `AUTO` (по умолчанию, свойство не ставится), `INTEGRATED`, `DISCRETE` → `skiko.directx.gpu.priority`.
- Явно заданные `-Dskiko.renderApi` / `SKIKO_RENDER_API` (и `-Dskiko.gpu.priority` / `-Dskiko.directx.gpu.priority`)
  файл не перебивает.
- Файл по умолчанию (`renderApi=OPENGL`, `gpuPriority=AUTO`) — `<модуль>/appResources/windows/graphics.settings`:
  Compose берёт из `appResourcesRootDir` только `common/`, `<os>/` и `<os>-<arch>/` текущей ОС, поэтому файл попадает
  лишь в Windows-пакет. У `desktopApp` корень ресурсов — `build/nativeAppResources` (там же собранный `macos/`),
  `windows/` туда копирует задача `copyAppResources`; у `flasherDesktopApp` корень — сам `appResources/`.
- Обновление (`desktopApp`): перед запуском установщика Windows `DesktopAppUpdateInstaller` копирует файл в
  `~/PandoraSpec/tmp/graphics.settings`; при следующем запуске значения пользователя накладываются на новый файл пакета
  (ключи пользователя главнее), результат пишется в ресурсы, сохранённый файл удаляется (папка `tmp` — если пуста).
  Путь тот же, что у апдейтера старого desktop «Pandora Spec», поэтому настройки переносятся и при переходе с него.
  `flasherDesktopApp` этот файл не забирает (`restoreSavedSettings = false`).

Перед первой сборкой приложения подготовьте локальный голос для нужной платформы по разделу
[Локальная речь GigaEdge](#локальная-речь-gigaedge). Для обычных сборок достаточно TTS.

## Протокол верификации

Изменение кода считается готовым, когда:

1. **Сборка проходит** — оба composition root (`composeApp` и `flasherApp` на тех же `feature/device/*`), Android и
   desktop:

   ```bash
   ./gradlew :androidApp:assembleDebug :flasherAndroidApp:assembleDebug :desktopApp:compileKotlin :flasherDesktopApp:compileKotlin
   ```

   Правки `iosMain` или `expect`/`actual` — ещё `./gradlew :composeApp:compileKotlinIosArm64`; перед PR — всегда.
2. **Качество кода ⚠️ ОБЯЗАТЕЛЬНАЯ СТАДИЯ:**

   ```bash
   ./gradlew spotlessApply   # автофикс стиля и импортов (всё дерево)
   ./gradlew spotlessCheck detektCheck cpdCheck assertModuleGraph :quality:konsist:test :quality:detekt-rules:test --continue
   ```

   Все прогоны должны проходить без замечаний: стиль, небезопасный код, ошибки Compose, архитектура слоёв и модулей,
   копии кода. Что именно проверяется, как это устроено и как подавлять — [`code-quality.md`](code-quality.md).
   `spotlessCheck` запускается git-хуком pre-commit, `detektCheck` — pre-push (активация: `pre-commit install`).
3. **Тесты затронутых модулей зелёные:** `./gradlew :<module>:jvmTest` (все — `./gradlew jvmTest`).

**Desktop + USB на macOS (Apple Silicon).** USB-слой SDK на JVM — нативный HID через JNA (с common 2.0.125; раньше
`usb4java` с библиотекой только для `darwin-x86-64`). Подходит JDK любой архитектуры: запуск и пакет на Apple Silicon —
нативные arm64, Intel-JDK и Rosetta не нужны. Пакету (`packageDistributionForCurrentOS`) нужен полный JDK
с `jpackage` — JBR Android Studio, на котором часто запущен Gradle, его не содержит. Поэтому на macOS без
`compose.jvmHome` (`local.properties` или `-Pcompose.jvmHome=…`) сборка берёт установленный JDK 17
(`/usr/libexec/java_home -v 17`), иначе — JDK Gradle. Если у установленного `SpeCMP.app` в Finder → «Свойства» включено «Открыть с помощью Rosetta»,
macOS пишет «не поддерживается этим компьютером Mac» — галочку снять.
В репозитории есть общая Run-конфигурация `desktopApp` (`.run/`, Gradle `:desktopApp:run`): IDE подхватывает её при
открытии проекта — запускать её, а не `main()` из гуттера (гуттер берёт JDK проекта и обходит этот выбор). Если USB не находится — проверить, на каком JDK запущено приложение (запуск
из IDE берёт JDK из настроек Run/Gradle, а не из `desktopApp`).

---

## Добавление зависимостей

Все зависимости добавляются в `gradle/libs.versions.toml`:

```toml
[versions]
my-lib = "1.0.0"

[libraries]
my-lib = { module = "com.example:my-lib", version.ref = "my-lib" }
```

Использование в `build.gradle.kts`:

```kotlin
commonMain.dependencies {
    implementation(libs.my.lib)   // все платформы
}
androidMain.dependencies {
    implementation(libs.my.lib)   // только Android
}
jvmMain.dependencies {
    implementation(libs.my.lib)   // Desktop/JVM
}
iosMain.dependencies {
    implementation(libs.my.lib)   // только iOS
}
```

---

## Convention-плагины (`build-logic`)

`build-logic` — included build (`settings.gradle.kts` → `pluginManagement { includeBuild("build-logic") }`) с
плагинами в `build-logic/src/main/kotlin`; версии — из общего `gradle/libs.versions.toml`.

| Плагин | Что делает |
|---|---|
| `specmp.kmp.android` | KMP + `com.android.kotlin.multiplatform.library`, только android-таргет; JVM 17; `compileSdk`/`minSdk` из каталога; `namespace` по умолчанию из пути модуля без дефисов (`:feature:auth-state` → `ru.alarmtrade.specmp.feature.authstate`). Напрямую — только Android-only модулям вендорных SDK (`core/push-fcm`, `core/push-hms`), код в `src/androidMain` |
| `specmp.kmp.android-jvm` | `specmp.kmp.android` + `jvm()`, без iOS. Напрямую — только модулям без iOS (`flasherApp`) |
| `specmp.kmp.library` | `specmp.kmp.android-jvm` + `iosArm64()` |
| `specmp.kmp.compose` | `org.jetbrains.compose` + Compose-компилятор поверх `specmp.kmp.library` (или поверх `specmp.kmp.android-jvm`, если он объявлен раньше); `androidResources.enable = true`, если у модуля есть `src/commonMain/composeResources` |
| `specmp.detekt` | detekt и задача `detektCheck` модуля ([`code-quality.md`](code-quality.md)); применяется из корня, в модулях не указывается |

Модуль на конвенции объявляет только своё: `plugins { id("specmp.kmp.compose") }`, при необходимости другой
`namespace` (`kotlin { android { namespace = … } }`), iOS-framework (`kotlin { iosArm64 { binaries.framework { … } } }`),
`compose.resources` и зависимости. Плагины AGP/KGP в `build-logic` — `compileOnly`: их классы приходят из корневого
`build.gradle.kts` (`alias(...).apply(false)`), поэтому новые плагины, которые применяет конвенция, тоже объявляются
там. На конвенциях — все KMP-модули: `core/*`, `feature/*`, `composeApp`, `flasherApp` (`plugins { id("specmp.kmp.android-jvm");
id("specmp.kmp.compose") }`). Явный `namespace` — у `composeApp`, `flasherApp` и `-ui`-модулей (`…feature.vehicle.ui`).

Модули тестовых дублёров (`core/testing`, `feature/<x>/testing`) — тоже `specmp.kmp.library`, код в `commonMain`
(KMP не даёт `testFixtures`); подключаются только в тестовых source set'ах —
`commonTest.dependencies { implementation(project(":core:testing")) }` (Konsist `testing-modules-test-only`,
`docs/patterns.md` → «Тестовые дублёры»). Новый модуль — `include` в `settings.gradle.kts` и `.ai/agents/<путь>/AGENTS.md`.

## Compose-компилятор: конфиг стабильности

Корневой `build.gradle.kts` подключает `config/compose/stability.conf` ко всем модулям с плагином Compose-компилятора
(`plugins.withId("org.jetbrains.kotlin.plugin.compose")`) — в модулях ничего настраивать не нужно. Что и почему там
объявлено стабильным — `docs/compose-best-prac.md`, §3.5 «Конфиг стабильности».

## Ресурсы

- **Строки** — только в `core/localization` (`composeResources/values*/<префикс фичи>.xml`, публичный класс `Strings`).
  Правила — `docs/localization.md`. Модулю для строк нужна лишь зависимость `implementation(project(":core:localization"))`.
- **Картинки и шрифты** — в `composeResources/` своего модуля (`drawable/`, `font/`), класс `Res` модуля.

```kotlin
stringResource(Strings.string.login_login_title_screen)   // core/localization
painterResource(Res.drawable.ic_logo)                      // ресурс модуля
```

- **Резервная модель голоса Piper** (`core/speech`) — в git, обычным файлом: сжатая int8-модель (~18,6 МБ) с `.onnx.json`,
  `MODEL_CARD` и `NOTICE.txt` в `core/speech/src/jvmAndAndroidMain/resources/piper/` (java-ресурсы: Android и desktop,
  не iOS). Сеть при сборке не нужна. Пересоздаётся вручную скриптом `scripts/speech/piper_voice.py` — подробно в
  `core/speech/AGENTS.md`.

### Модуль со своими ресурсами (картинки)

- `androidResources.enable = true` включает `specmp.kmp.compose` по наличию `src/commonMain/composeResources/`, руками
  не задаётся; без него ресурсы не попадут в Android APK.
- Блок `compose.resources`:

  ```kotlin
  // Ресурсы фичи — только картинки (drawable); строки — в core/localization (docs/localization.md)
  compose.resources {
      publicResClass = false
      generateResClass = always
  }
  ```

- Пакет `Res`-класса формируется из `rootProject.name` + путь модуля: `feature/login` →
  `specmp.feature.login.generated.resources`. У `core/localization` пакет и имя заданы явно:
  `ru.alarmtrade.specmp.core.localization.resources.Strings` (`packageOfResClass`, `nameOfResClass`).
- Модулю без своих ресурсов блок `compose.resources` не нужен.

---

## Платформо-специфичный код (expect/actual)

Предпочитать `commonMain`. Использовать `expect`/`actual` только для по-настоящему платформо-специфичного API.

```kotlin
// commonMain
expect fun platformName(): String

// androidMain
actual fun platformName(): String = "Android ${Build.VERSION.SDK_INT}"

// iosMain
actual fun platformName(): String = UIDevice.currentDevice.systemName()
```

Наборы источников: `commonMain`, `androidMain`, `jvmMain`, `iosMain`

---

## Версии ключевых библиотек

| Библиотека | Версия | Назначение |
|---|---|---|
| Compose Multiplatform | 1.10.0-rc02 | UI-фреймворк |
| Material3 | 1.10.0-alpha05 | Дизайн-компоненты |
| Ktor | 3.3.3 | HTTP-клиент |
| AndroidX Lifecycle | 2.10.0-alpha07 | ViewModel + Compose |
| AndroidX Navigation3 | 1.1.0-alpha01 | Навигация |
| Koin | 4.0.0 | Внедрение зависимостей |
| Kermit | 2.0.8 | Мультиплатформенное логирование |
| Kotlinx Serialization | 1.9.0 | JSON |
| Kotlinx Coroutines | 1.10.2 | Async |
| Coil | 3.3.0 | Загрузка изображений |
| Specialist SDK (`specialist`, `specialist-voice` — отдельный пакет той же версии) | 1.2.47 | Использует библиотеки `ru.alarmtrade.common` версии 2.0.150 |

Актуальные версии — только в `gradle/libs.versions.toml`; таблица — ориентир. `usb-serial-for-android` (транзитивно из
`serialport-android` SDK) приходит с JitPack — репозиторий подключён в корневом `build.gradle.kts` только для группы
`com.github.mik3y`.

## Версия приложения

Единый источник — `app-versionName` / `app-versionCode` в `gradle/libs.versions.toml`: из него Android
(`versionName`/`versionCode`), desktop (`packageVersion` и генерируемый задачей `generateVersionProperties`
`version.properties`) и iOS: шаг сборки Xcode «Set App Version» (`iosApp/scripts/set-app-version.sh`) пишет её в
собранный `Info.plist` (`CFBundleShortVersionString`/`CFBundleVersion`) до подписи; в исходном `Info.plist` и
`Config.xcconfig` версии нет. Версия поднимается только в `libs.versions.toml` — для всех платформ сразу.
Платформа передаёт версию в `App(appVersionName, appVersionCode)`; в коде (`core/specialist`, обёртки) номеров версии нет.

## Релиз

`./gradlew releaseAll` (`gradlew.bat releaseAll` на Windows) собирает версию из `libs.versions.toml` и складывает
артефакты в `build/release/<versionName>-<versionCode>/`. Что собирается, зависит от ОС: macOS — Android, DMG и iOS
(`scripts/release/release-all.sh`); Windows — Android, MSI и EXE (`scripts/release/release-all.ps1`, PowerShell);
Linux — Android и DEB (`release-all.sh`). Шаги:

- Android — `assembleGoogleRelease`, `assembleHuaweiRelease` (APK) и `bundleGoogleRelease` (AAB для Google Play),
  подпись ключами `release.*` из `local.properties`;
- Windows — `packageMsi`, `packageExe` (без подписи); Linux — `packageDeb`;
- macOS — `packageDmg` + `notarizeDmg` (`--no-configuration-cache`), ключи подписи и нотаризации — раздел выше;
  без `mac.signIdentity` скрипт останавливается;
- iOS — `xcodebuild archive` (Release) и `-exportArchive` с `destination=upload`: сборка уходит в App Store Connect
  и после обработки появляется в TestFlight. Авторизация — аккаунт команды в Xcode (Settings → Accounts) или
  API-ключ App Store Connect: `asc.keyId`, `asc.issuerId`, `asc.keyPath` (путь к `AuthKey_<id>.p8`) в
  `local.properties`.

Перед релизом поднимите `app-versionName`/`app-versionCode`: App Store Connect не принимает уже выгруженный номер
сборки. Пропустить платформу — `RELEASE_SKIP="desktop ios" ./gradlew releaseAll` (значения `android`, `desktop`,
`ios`; на Windows — `$env:RELEASE_SKIP="desktop"`).

### Сборка одной командой (`./deploy`)

`./deploy` в корне собирает выбранные платформы с нуля в `build/release/<versionName>-<versionCode>/`. Выкладка
выполняется отдельно через fastlane. Инструменты для сборки перечислены в разделах «Настройка платформ» и
«Локальная речь GigaEdge».

На Windows запускайте `.\deploy.bat` из PowerShell или cmd в корне проекта. Можно также вызвать `.\deploy.cmd`
с теми же флагами. Батник использует Windows PowerShell и `gradlew.bat`. Git Bash и WSL не нужны.
Для первой сборки с `--aizip` нужны `git.exe` в PATH, Python и инструменты C++ из раздела «Локальная речь GigaEdge».

```powershell
.\deploy.bat --help
.\deploy.bat --desktop --aizip
.\deploy.bat --desktop
```

Первая сборка Windows и Android вместе — `.\deploy.bat --all --aizip`. Повторная сборка отдельной платформы
сохраняет файлы остальных платформ в папке версии.

| Флаг | Что собирает |
|---|---|
| `--android` | APK google и huawei, AAB (ключи `release.*`) |
| `--ios` | IPA, только macOS (lane `fastlane build platforms:ios`) |
| `--desktop` | установщик этой ОС: Windows — EXE и MSI, macOS — DMG (с `mac.signIdentity` — подпись и нотаризация), Linux — DEB |
| `--all` | всё, что собирается на этой ОС |
| `--aizip` | сначала сжатая модель голоса и нативная часть GigaEdge (`voice.sh`/`voice.cmd`) для выбранных платформ |

Скрипт проверяет JDK 17+, `local.properties` (`sdk.dir`, ключи Gitea) и инструменты, ставит sherpa-onnx в mavenLocal.
Без `--aizip` берёт уже готовую сжатую модель, а если её нет, останавливается. Первая сборка десктопа на чистой
машине — `./deploy --desktop --aizip`.

### Релиз через fastlane

Проверки, сборки и выкладка в Google Play, AppGallery, App Store и на бэкенд спеца одной командой —
`bundle exec fastlane release`; устройство, настройка ключей, lane'ы и порядок релиза — `docs/fastlane.md`.

---

## Настройка платформ

### Общие требования (все платформы)

- **JDK 17** — Eclipse Temurin 17 LTS или Azul Zulu 17 (JDK 21+ работает, 23+ не тестировался)
- Всегда использовать **Gradle wrapper**: `./gradlew` (Unix/macOS) или `gradlew.bat` (Windows)
- Первая сборка скачивает Kotlin/Native toolchain (~300–500 MB в `~/.konan/`), занимает 10–20 мин
- **sherpa-onnx в mavenLocal** (рантайм нейросетевого голоса `core/speech`; в Maven Central его нет, в git бинарники не
  кладём). `deploy` и `deploy.bat` подготавливают его автоматически. Для ручной установки запустите
  `scripts/speech/publish_sherpa.sh` или на Windows `powershell -NoProfile -File .\scripts\speech\publish_sherpa.ps1`.
  Оба скрипта используют `curl` для получения официального релиза с GitHub (Android AAR со статическим onnxruntime,
  JVM jar и нативные jar macOS arm64/x64 и Windows x64), сверяют SHA-256 и кладут файлы в `~/.m2` как
  `com.k2fsa.sherpa.onnx:<артефакт>:<версия>`. Обновляйте `sherpa-onnx` в `gradle/libs.versions.toml` вместе с
  контрольными суммами в `scripts/speech/sherpa-artifacts.txt`.

### Android SDK levels

| Параметр | Значение |
|---|---|
| compileSdk | 36 |
| minSdk | 24 |
| targetSdk | 36 |

`minSdk = 24` требуется Android-артефактом `ru.alarmtrade.common:specialist-android`.
Android wrapper также объявляет `ACCESS_COARSE_LOCATION`, потому что транзитивный
`bluetooth-common` manifest добавляет `ACCESS_FINE_LOCATION`, а Android 12+ lint
требует запрашивать оба location-разрешения парой.

---

### Экран и фоновая работа

Прошивка блока по BLE идёт 15–20 минут; если приложение приостановлено дольше ~5 с, загрузчик блока сбрасывает приём
(`ERROR_TIMEOUT`) и прошивка начинается заново.

| Платформа | Экран | Фон |
|---|---|---|
| Android (`androidApp`, `flasherAndroidApp`) | `FLAG_KEEP_SCREEN_ON` в Activity, пока приложение на переднем плане | нет (foreground service не сделан) |
| iOS (`iosApp`) | `isIdleTimerDisabled = true` в `iosApp.swift` | `UIBackgroundModes = bluetooth-central` в `Info.plist` |
| Desktop | не держим | не нужен |

### macOS

Единственная платформа для обоих целей: Android + iOS.

**1. Xcode**
```bash
xcode-select --install
sudo xcodebuild -license accept
# Минимум Xcode 15.x для iosArm64 / iosX64 / iosSimulatorArm64
```

**2. JDK 17**
```bash
brew install --cask temurin@17
# или: curl -s "https://get.sdkman.io" | bash && sdk install java 17.0.12-tem
```

**3. Android SDK** — через Android Studio (SDK Manager → Platform 36, Build-Tools 36) или:
```bash
brew install --cask android-commandlinetools
sdkmanager "platform-tools" "platforms;android-36" "build-tools;36.0.0"
```

**4. `~/.zshrc`**
```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 17)
export ANDROID_HOME="$HOME/Library/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
```

**5. `local.properties`** (не коммитить)
```properties
sdk.dir=/Users/<username>/Library/Android/sdk
# Подпись release-сборки Android (ключ старого «Pandora Specialist», файл androidApp/keys/release_key.jks в git
# не попадает — *.jks в .gitignore). Без паролей release собирается неподписанным.
release.storePassword=…
release.keyPassword=…
# release.keyAlias=key           # по умолчанию
# release.storeFile=keys/release_key.jks
```

**6. iOS в Xcode**
```bash
open iosApp/iosApp.xcodeproj
# Build Phase автоматически вызывает:
# ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode
```

Основные настройки iOS находятся в `iosApp/Configuration/Config.xcconfig`:

```xcconfig
PRODUCT_NAME = SpeCMP
PRODUCT_BUNDLE_IDENTIFIER = ru.alarmtrade.specialist
IPHONEOS_DEPLOYMENT_TARGET = 17.2
TEAM_ID =
```

Для симулятора `TEAM_ID` можно оставить пустым. Для запуска на физическом
устройстве укажите Apple Developer Team ID или выберите Team в Signing &
Capabilities внутри Xcode.

#### Локальная речь GigaEdge

Обычное приложение использует синтез GigaEdge для «Руки заняты» на Android, iPhone, macOS,
Windows и Linux. Для проверки состояния, Clone и обучения обхода не нужны сервер, ключ ИИ или микрофон.
При первом включении синтез загружает модель с устройства. Модель и нативные библиотеки
готовятся локально перед сборкой. Во flasher этот голос не подключён.

**Одна команда** из корня проекта скачивает модель, сжимает её, собирает нативную библиотеку и на desktop проверяет
оба голоса:

| Для чего | macOS, Linux | Windows (cmd, PowerShell) |
|---|---|---|
| Desktop текущей ОС | `tools/gigaedge/voice.sh` | `tools\gigaedge\voice.cmd` |
| Android ARM64 | `tools/gigaedge/voice.sh android` | `tools\gigaedge\voice.cmd android` |
| iPhone | `tools/gigaedge/voice.sh ios` (только macOS) | — |
| Всё, что соберёт эта машина | `tools/gigaedge/voice.sh all` | `tools\gigaedge\voice.cmd all` |
| Только скачать и сжать модель | `tools/gigaedge/voice.sh models` | `tools\gigaedge\voice.cmd models` |
| Только проверить голос | `tools/gigaedge/voice.sh check` | `tools\gigaedge\voice.cmd check` |

Повторный запуск ничего не качает, пока ревизия модели и скрипт сжатия прежние. `--force` сжимает заново, `--lab` готовит
ещё и распознавание для тестового окна. Сборка сама ничего не скачивает: без сжатой модели она остановится и назовёт
нужную команду.

| ОС | Что установить один раз |
|---|---|
| macOS | Xcode, `brew install cmake ninja python@3.12` |
| Windows x64 | `git.exe` и `curl.exe` в PATH, Python 3.12+, Visual Studio или Build Tools с «Desktop development with C++» (в нём же CMake и Ninja) |
| Linux | `build-essential cmake ninja-build git curl unzip python3-venv`, Python 3.12+, CMake 3.26+ |
| Android на любой ОС | Android SDK и NDK 27+ |

`voice.cmd` находит Visual Studio, Python и Android SDK и запускает `windows.py` без Bash. Выберите короткий путь
к проекту. `PYTHON` задаёт другой интерпретатор, `ANDROID_HOME` и `ANDROID_NDK_HOME` — другие SDK и NDK.

Для тестирования распознавания добавьте `--lab`.
На Android добавьте `-PgigaEdgeLab=true` в команду сборки Debug. На iPhone пересоберите Debug.
Модель синтеза после сжатия занимает около 143 МиБ без библиотек (исходная — 267 МиБ). Полный набор с
GigaAM и детектором конца фразы EOU занимает около 382 МиБ. На мобильных устройствах выбор `asr` включает также базовый TTS.

**Откуда берутся файлы.** [`models.py`](../tools/gigaedge/models.py) скачивает
[модели ai-sage/GigaEdge-Models](https://huggingface.co/ai-sage/GigaEdge-Models/tree/d73a095e41605a0c943b3058d37b63e62c77fb5f)
а `setup.sh` и `windows.py` — [исходники GigaEdge SDK](https://github.com/salute-developers/giga-edge-sdk/tree/2b6ffad3c4f07be7a1447f267c1e12009698c6eb).
Ревизии закреплены в `models.py` и `versions.properties`. Для каждого комплекта нужны все файлы из
`tools/gigaedge/.cache/models/<tts|asr|eou>/model/`, включая словари, внешние веса и лицензии.
Скрипт создаёт рядом с `config.yaml` файл `standalone.yaml`. Каталог `.cache/` игнорируется Git.

**Сжатие голоса.** `models.py` скачивает исходную модель TTS в `.cache/original/` и запускает
[`compact-tts.py`](../tools/gigaedge/compact-tts.py), который кладёт в `.cache/models/tts/` копию примерно вдвое меньше:
таблица слов `bert` — int8, остальные веса — fp16. Сборки берут только её, признак — файл `compact.version`. Движок и
`config.yaml` не меняются. Python-пакеты ставятся в `.cache/env`. Если структура модели в новой ревизии другая, скрипт
остановится с ошибкой. После правки скрипта или ревизии запустите `voice.sh` и послушайте оба голоса.

При смене ревизии обновите ссылки и контрольные суммы в скриптах, подготовьте новый кэш и повторите проверку.

**ONNX Runtime для GigaEdge.** Все платформы читают одну версию из
[`ort.version`](../tools/gigaedge/ort.version). Для 1.28.2 [`ort.sh`](../tools/gigaedge/ort.sh) и `windows.py`
берут библиотеки Windows x64 и Linux x64/ARM64 из [релиза Microsoft](https://github.com/microsoft/onnxruntime/releases/tag/v1.28.2).
Для iPhone ARM64, Android и macOS Universal 2 используются [сборки onnxruntime-libs](https://github.com/csukuangfj/onnxruntime-libs/releases/tag/v1.28.2).
В Android-архиве заголовки C API 26, поэтому скрипт берёт общие заголовки API 28 из архива Microsoft для Linux ARM64.
Это версия API ONNX Runtime. Минимальный Android SDK приложения остаётся прежним.

Архивы сохраняются в `.cache/ort-downloads`. На iPhone скрипт также проверяет кэш SwiftPM.
Перед распаковкой проверяется SHA-256, перед сборкой — версия заголовков. После обновления
`ort.version` замените контрольные суммы в `versions.properties`, повторите подготовку для каждой целевой
платформы и каждого Android ABI, затем пересоберите приложение. Если модели и SDK уже на месте,
на macOS и Linux достаточно `tools/gigaedge/build-desktop.sh` и `tools/gigaedge/check.sh`, на Windows — `tools\gigaedge\voice.cmd desktop`.

**Как подключаются модели.** На desktop в запуске Gradle процесс `voice-worker` читает
модели из `tools/gigaedge/.cache`. В дистрибутив `copyVoiceResources` кладёт только TTS,
его лицензии, процесс и ONNX Runtime. Внутри пакета они находятся в `GigaEdge/` каталога
`compose.application.resources.dir`. На macOS и Linux в собранном приложении проверьте право
на запуск у `GigaEdge/native/voice-worker`. В Windows рядом с `voice-worker.exe` нужна DLL.

На iPhone [скрипт сборки](../tools/gigaedge/setup-ios.sh) готовит `libVoiceTts.a`, а для полного
Debug-комплекта также `libVoiceLab.a` и `VoiceLab.xcconfig`. Шаг Xcode `Copy speech models` копирует
папку `GigaEdge/tts` в приложение. Клиент внешнего ИИ, libcurl, OpenSSL, сертификат, образец WAV и
ресурсы ASR/EOU подключаются только в Debug с `GIGA_EDGE_LAB`. Для Release достаточно
`GIGA_EDGE_MODELS=tts`. Если Xcode не нашёл архив, повторите подготовку до запуска сборки.

**Android.** Подготовьте Android SDK и NDK 27, CMake 3.26+, Ninja, Python с venv, Git и curl. На macOS и Linux нужен также unzip.
`ANDROID_HOME` задаёт путь SDK, `ANDROID_NDK_HOME` — путь NDK (по умолчанию `ndk/27.0.12077973`, иначе самый новый 27+).
Для ответа ИИ до подготовки укажите публичный сертификат рабочего шлюза в `VOICE_LLM_CA_FILE`.
Подготовка и сборка для ARM64 из корня проекта

```bash
tools/gigaedge/voice.sh android --lab
./gradlew -PgigaEdgeLab=true :androidApp:assembleGoogleDebug
```

Для Huawei замените последнюю задачу на `:androidApp:assembleHuaweiDebug`. Для x86_64 запустите
`GIGA_EDGE_ABI=x86_64 tools/gigaedge/voice.sh android`. Подготовленные ABI можно совмещать.
`voiceAssets` копирует только `models/tts/model` и лицензию, библиотеки берутся из
`tools/gigaedge/.cache/android/<версия ONNX Runtime>/jniLibs`. При первом использовании модель распаковывается в приватное
хранилище приложения. Подготовьте запас места для модели. Ресурсы тестового окна из
`.cache/android/assets` попадают только в Debug с флагом лаборатории. Ключ в APK не включается.

**Windows x64 и Linux x64/ARM64.** Подготовьте голос и запустите приложение (в Windows — `voice.cmd` и `gradlew.bat`):

```bash
tools/gigaedge/voice.sh
./gradlew :desktopApp:run
```

`voice.sh` вызывает `setup.sh` (SDK), `build-desktop.sh` (нативная сборка) и `check.sh`, их можно запускать и отдельно.
На Windows процесс работает с двоичными каналами, DLL должна оставаться рядом с EXE.
Настройте разрешение на микрофон для desktop-приложений и доступ Java Sound к устройству вывода.

**Проверка.** `check.sh` и `voice.cmd check` вызывают [check.py](../tools/gigaedge/check.py). Он запускает локальный процесс на desktop
и сравнивает версию загруженной библиотеки (`voice-worker --ort-version`) с `ort.version`.
Для озвучки он проверяет ненулевой PCM обоих голосов, для распознавания — расшифровку
`tools/voice-test-backend/samples/ru_warmup.wav` и сигнал конца фразы. Успешный запуск завершается
кодом 0 и печатает `OK` для выбранных моделей. Микрофон, динамики, сеть и Gradle для проверки не нужны.
Если отсутствует файл или процесс, повторите подготовку нужного комплекта. Эта проверка не заменяет
прослушивание на телефоне.

**Подключение в фиче.** В `commonMain.dependencies` добавьте `implementation(project(":core:voice"))`.
В конструктор ViewModel передайте `SpeechSynthesizer` или `SpeechRecognizer`. Корень приложения уже
подключает `localVoiceModule` из `:core:voice-local`. Для чтения фразы из корутины вызовите
`synthesizer.speak(text)`, для получения одной реплики собирайте `recognizer.recognize()` до
`RecognitionEvent.Final` или `RecognitionEvent.Error`. Обработайте `UNAVAILABLE` и `BUSY`.
Подробнее см. [контракт и жизненный цикл](architecture.md#corevoice-и-corevoice-local).

#### Тест голоса GigaEdge

**Доступ к ИИ на Windows и Linux.** Передайте в окружении запуска `VOICE_LLM_API_KEY` из локального
хранилища секретов и `VOICE_LLM_CA_FILE` с путём к публичному сертификату. Не включайте значение
ключа в команду запуска, файлы проекта и APK. Эти переменные не нужны для локального режима повтора.

**Доступ к ИИ на Android.** При запуске Debug с моделями и сертификатом рабочего шлюза на устройстве создаётся пара ключей
Android Keystore без отправки запроса в сеть. Если токена ещё нет, приложение покажет ошибку доступа. Для настройки подключите
нужное устройство по USB, проверьте серийный номер через `adb devices -l` и выполните
`python3 tools/gigaedge/pair-android.py --device <серийный-номер>`. Скрипту нужны adb, OpenSSL и
интерактивный терминал. Введите личный ключ в скрытом приглашении. Скрипт передаст только шифротекст
в закрытый каталог Debug-приложения. Повторите запрос. Для смены ключа повторите настройку. На Mac флаг `--from-mac-keychain` разрешает скрипту получить ключ из той же записи Keychain, которую использует desktop. Указывайте его только для собственного устройства с разрешения владельца ключа.

Окно использует `core:voice` и `core:voice-local` для локального аудио, а `core:ai` для отдельных
текстовых запросов. В других фичах можно подключить только `implementation(project(":core:ai"))`
и получить `AiClient` из Koin. Вызов `client.complete(AiRequest(text = question, instruction = prompt))`
возвращает `AiResult.Answer` или `AiResult.Error`. Инструкцию для голосового режима задаёт окно.

На Mac с полным комплектом локальные модели и окно проверяются на готовой записи без микрофона

```bash
SPECMP_GIGAEDGE_TEST=1 ./gradlew :core:voice-local:jvmTest :composeApp:jvmTest --tests '*VoiceLabTest*' --tests '*VoiceEchoTest*'
```

Окно доступно в «Настройки → Ассистент → Проверить голос GigaEdge». Синтез и распознавание
работают локально. Тестовый сервер и ключ LLM не требуются. Кнопка «Пример WAV» использует
`tools/voice-test-backend/samples/ru_warmup.wav`. «Выгрузить модели» прерывает работу, освобождает
движки и сохраняет историю графиков. Следующий запрос загружает нужную модель заново.

На вкладке «Распознавание» выберите «Ответ ИИ» или «Повтор». Включите «Активация голосом»,
скажите «Слушай, Петрович» и продолжайте сразу либо после надписи «Слушаю». Если за 8 секунд
речь не началась, повторите обращение. В «Повторе» помощник через секунду читает распознанный текст
без обращения. В режиме «Ответ ИИ» он отправляет текст вопроса на рабочий шлюз Pandora и читает
полученный ответ. После ручной записи запрос отправляет кнопка «Спросить ИИ». При озвучке микрофон
отключён, затем помощник снова ждёт обращения. Выключение режима, выгрузка моделей, закрытие окна
или сворачивание на iPhone останавливают прослушивание. Команды устройству не отправляются.

Для «Ответа ИИ» нужен доступ к `ai.pandora.pri` на самом устройстве. Идёт один запрос без истории,
аудио остаётся на устройстве. На Mac используется личная запись Keychain `ai.pandora.pri.litellm`
с учётной записью `codex`. Для проверки TLS нужен публичный сертификат из `VOICE_LLM_CA_FILE`
или `~/.codex/pandora-ca.pem`. Подготовьте его до сборки iPhone, чтобы шаг Xcode включил сертификат.

Для обращения к Pandora на iPhone `setup-ios.sh` также собирает libcurl и OpenSSL из исходников
через `tools/gigaedge/setup-ios-tls.sh`. Версии и контрольные суммы находятся в этом скрипте.
После изменений в нативном клиенте или обновления зависимостей повторите `tools/gigaedge/voice.sh ios --lab`
до сборки в Xcode. Клиент проверяет имя и цепочку сервера по `GigaEdge/pandora.pem`, требует
TLS 1.2 или новее и не следует перенаправлениям. Эти библиотеки не подключаются в Release.
При смене корпоративного корня пересоберите приложение с актуальным публичным сертификатом.

После установки Debug с GigaEdge можно с разрешения владельца перенести ключ по USB на его
разблокированный iPhone. Найдите идентификатор через `xcrun devicectl list devices`, затем выполните
`tools/gigaedge/pair-ios.py --device <UDID>`. Скрипт перезапускает SpeCMP, получает одноразовый
публичный ключ телефона, передаёт зашифрованные данные и дожидается подтверждения из Keychain.
Для смены ключа повторите команду. В релизе импорта нет.

- **Desktop** — `tools/gigaedge/voice.sh --lab`, затем `./gradlew :desktopApp:run`. В собранном пакете окна нет.
  RSS и CPU снимаются по двум дочерним процессам. 100% CPU соответствует одному ядру. Перед повторной сборкой закройте запущенную через Gradle версию, чтобы JVM не читала изменённые JAR.
- **Android** — в Debug с моделями окно открывается через настройки. RSS и CPU относятся ко всему процессу приложения.
- **iPhone** — `tools/gigaedge/voice.sh ios --lab`, затем Debug под физическое устройство в Xcode. Скрипт
  готовит и общие ресурсы, и локальный файл `tools/gigaedge/.cache/VoiceLab.xcconfig`.
  Ресурсы попадают в приложение, RSS и CPU относятся ко всему процессу SpeCMP. Чтобы отключить
  тестовую сборку, уберите локальный `VoiceLab.xcconfig` и выполните Clean Build Folder.
  Конфигурации Release и симулятора не подключают библиотеку и модели.

**Известные проблемы macOS**

| Проблема | Решение |
|---|---|
| iOS Release, `linkReleaseFrameworkIosArm64` падает с `Java heap space` | В проекте `-Xmx8G`. Для разовой сборки на машине с достаточной памятью можно передать в `xcodebuild` аргумент `'GRADLE_OPTS=-Dorg.gradle.jvmargs=-Xmx13g -Dorg.gradle.workers.max=2 -Dorg.gradle.daemon=false'` |
| Xcode не находит gradlew | Build Phase должна выполняться из `$SRCROOT/..` |
| Konan-кеш несовместим с новым Xcode/SDK (undefined symbols из `*-cache.a`) | `rm -rf ~/.konan/cache`, затем пересобрать framework |

---

### Windows

На Windows доступны Android и установщики Windows (EXE, MSI). Для iOS требуется macOS.

**1. JDK 17** — скачать `.msi` с https://adoptium.net/temurin/releases/?version=17

System Properties → Advanced → Environment Variables:
```
JAVA_HOME = C:\Program Files\Eclipse Adoptium\jdk-17.x.x.x-hotspot
PATH     += %JAVA_HOME%\bin
```

**2. Android SDK** — через Android Studio (`%LOCALAPPDATA%\Android\Sdk`) или вручную:
```cmd
sdkmanager.bat "platform-tools" "platforms;android-36" "build-tools;36.0.0"
```

**3. Environment Variables** (PowerShell, Admin)
```powershell
[System.Environment]::SetEnvironmentVariable("ANDROID_HOME", "$env:LOCALAPPDATA\Android\Sdk", "User")
[System.Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-17.x.x.x-hotspot", "User")
$p = [System.Environment]::GetEnvironmentVariable("PATH", "User")
[System.Environment]::SetEnvironmentVariable("PATH", "$p;$env:ANDROID_HOME\platform-tools;$env:ANDROID_HOME\cmdline-tools\latest\bin", "User")
```

**4. `local.properties`**
```properties
sdk.dir=C\:\\Users\\<username>\\AppData\\Local\\Android\\Sdk
```
Обратные слеши экранируются как `\\`.

**Известные проблемы Windows**

| Проблема | Решение |
|---|---|
| ⚠️ MAX_PATH = 260 символов (критично) | `Set-ItemProperty -Path "HKLM:\SYSTEM\CurrentControlSet\Control\FileSystem" -Name "LongPathsEnabled" -Value 1`; держать проект в `C:\dev\` |
| | `git config --system core.longpaths true` |
| Зависший Gradle daemon | `.\gradlew --stop` |
| Медленная сборка | Добавить `%USERPROFILE%\.gradle\` и `%USERPROFILE%\.konan\` в исключения Windows Defender |
| `'\r': command not found` в Git Bash | `git config core.autocrlf false && git checkout -- gradlew && chmod +x gradlew` |
| Android Emulator (Intel) | HAXM: https://github.com/intel/haxm/releases |
| Android Emulator (AMD) | Включить Windows Hypervisor Platform в "Windows Features" |

---

### Ubuntu Linux

На Windows доступны Android и установщики Windows (EXE, MSI). Для iOS требуется macOS.

**1. JDK 17**
```bash
sudo apt update && sudo apt install -y openjdk-17-jdk
# или SDKMAN: curl -s "https://get.sdkman.io" | bash && sdk install java 17.0.12-tem
```

**2. Android SDK**
```bash
mkdir -p "$HOME/Android/sdk"
cd /tmp
wget https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip commandlinetools-linux-*.zip -d "$HOME/Android/sdk/cmdline-tools"
mv "$HOME/Android/sdk/cmdline-tools/cmdline-tools" "$HOME/Android/sdk/cmdline-tools/latest"

"$HOME/Android/sdk/cmdline-tools/latest/bin/sdkmanager" \
    "platform-tools" "platforms;android-36" "build-tools;36.0.0"
yes | "$HOME/Android/sdk/cmdline-tools/latest/bin/sdkmanager" --licenses
```

**3. `~/.bashrc`**
```bash
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export ANDROID_HOME="$HOME/Android/sdk"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$PATH"
```

**4. `local.properties`**
```properties
sdk.dir=/home/<username>/Android/sdk
```

**5. Android Emulator — KVM**
```bash
egrep -c '(vmx|svm)' /proc/cpuinfo   # > 0 — виртуализация есть
sudo apt install -y qemu-kvm libvirt-daemon-system cpu-checker
sudo kvm-ok
sudo usermod -aG kvm $USER && newgrp kvm
```

KVM в GitHub Actions:
```yaml
- name: Enable KVM
  run: |
    echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | \
      sudo tee /etc/udev/rules.d/99-kvm4all.rules
    sudo udevadm control --reload-rules && sudo udevadm trigger --name-match=kvm
```

**Известные проблемы Ubuntu**

| Проблема | Решение |
|---|---|
| `gradlew: Permission denied` | `chmod +x gradlew` |
| Gradle daemon OOM (8 GB RAM) | В `gradle.properties`: `-Xmx4G` вместо `-Xmx6G` |
| KVM недоступен в Docker | `docker run --device=/dev/kvm ...` |

---

## Heap-настройки

`gradle.properties` уже содержит оптимальные значения для 16 GB. При необходимости:

| RAM | `org.gradle.jvmargs` | `kotlin.daemon.jvmargs` |
|---|---|---|
| 8 GB | `-Xmx4G` | `-Xmx2G` |
| 16 GB | `-Xmx6G` ← текущее | `-Xmx4G` ← текущее |
| 32 GB+ | `-Xmx8G` | `-Xmx6G` |
