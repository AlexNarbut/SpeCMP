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
`App(storeModules = …)` из `src/<флейвор>/kotlin/.../StoreConfig.kt`. Оба флейвора подписываются одним
`signingConfigs.release`. Плагин `agcp` (AppGallery Connect) не подключён: `agconnect-services.json` лежит в assets, его
читают HMS SDK и `core/push-hms`. Release-APK: `./gradlew :androidApp:assembleGoogleRelease :androidApp:assembleHuaweiRelease`.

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
| Specialist SDK (`ru.alarmtrade.common:specialist`) | 1.2.2 | SDK специалиста; common-либы `ru.alarmtrade.common:*` — 2.0.114 (одна линия с SDK) |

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

### Релиз через fastlane

`Gemfile` и `fastlane/` в корне. Один раз: `bundle config set --local path vendor/bundle && bundle install`. Запуск —
`bundle exec fastlane <lane> [опции]` из корня репозитория.

| Lane | Что делает |
|---|---|
| `quality [fix:true]` | проверки одной командой: сборка четырёх composition root, `jvmTest`, `spotlessCheck`, `detektCheck`, `cpdCheck`, `uiAudit`, `assertModuleGraph`, `scriptTest`, Konsist, тесты правил detekt (`--continue`); `fix:true` — сначала `spotlessApply` |
| `bump [type:minor\|major] [version:X.Y.Z]` | поднимает `app-versionName` (по умолчанию patch) и `app-versionCode` +1 в `libs.versions.toml` |
| `build [platforms:…]` | release-сборки без выкладки в `build/release/<versionName>-<versionCode>/` (папка не очищается) |
| `release [platforms:…] [stores:google,huawei] [rollout:0.2] [track:production] [appstore_submit:false] [skip_quality:true]` | `quality` → сборка → выкладка во все сторы |
| `play_promote [version_code:<код>] [from:internal] [to:production] [rollout:0.2]` | переводит уже загруженную в Google Play сборку (по умолчанию текущий `versionCode`) между треками без повторной загрузки AAB, changelog — из описания версии; `rollout` действует только для `production` |
| `play_rollout rollout:<доля или %> [version_code:<код>]` | меняет долю раскатки текущего production-релиза Google Play; `1` или `100` — раскатить на всех |
| `huawei_publish` | собранный huawei APK из папки версии → AppGallery: проверка `versionName`/`versionCode` APK, загрузка, «что нового», отправка на модерацию |
| `appstore_submit [version:X.Y.Z] [build_number:<код>] [submit:false]` | версия App Store (по умолчанию текущие версия и билд) из билда TestFlight без загрузки бинарника: создаёт или берёт версию, прикрепляет билд, «Что нового», поэтапный выпуск и выпуск сразу после одобрения, отправка на ревью; `submit:false` — всё, кроме отправки |
| `desktop_upload [dry_run:true]` | выкладывает собранные DMG/EXE из папки версии в beta-каналы бэкенда спеца |

`platforms` — `android`, `desktop`, `ios` через запятую или `all` (по умолчанию). При `all` lane собирает то, что может
эта машина (Android — SDK и ключ подписи, desktop на macOS — `mac.signIdentity`, iOS — macOS и `xcodebuild`), и
пишет, что пропустил; платформа, названная явно и недоступная, — ошибка. Desktop собирается в формат текущей ОС
(macOS — DMG с нотаризацией, Windows — MSI и EXE, Linux — DEB). iOS всегда последним: перед ним lane останавливает
Gradle- и Kotlin-демоны, иначе `linkReleaseFrameworkIosArm64` внутри Xcode падает по памяти.

Выкладка в `release`:

- Android — AAB флейвора google в Google Play (`track`, по умолчанию `production`; `rollout` — доля или проценты,
  по умолчанию 20%, на остальных треках — сразу целиком); APK флейвора huawei в AppGallery — то же, что
  `huawei_publish`; `stores` — в какие сторы выкладывать Android (по умолчанию оба);
- iOS — IPA в TestFlight (внутренние тестировщики, «что тестировать» — из описания версии), lane ждёт обработки
  билда и делает с ним `appstore_submit`: версия App Store с этим билдом уходит на ревью, после одобрения выходит
  поэтапно (7 дней). `appstore_submit:false` — версия готовится, но на ревью не отправляется;
- desktop — на бэкенд спеца (`fastlane/spec_backend.rb`, те же запросы, что у раздела «Управление версиями» админки):
  DMG в канал `MacOS arm64 Beta` (id 5), EXE в `Windows Beta` (id 3); запись версии, файл, описание ru/en,
  публикация. Linux-канала нет. Windows-сборку выкладывают с Windows-машины тем же `release platforms:desktop`
  или переносят EXE в папку версии и запускают `desktop_upload`.

Сторы получают только описание версии: скриншоты, описания, ключевые слова и иконки lane'ы выкладки не меняют.
«Что нового» уходит только в языки, которые уже заведены у приложения (AppGallery — по `app-info`, App Store — по
локализациям версии или живой версии); остальные lane пропускает с сообщением. App Store: экспортный контроль —
только стандартное шифрование (`ITSAppUsesNonExemptEncryption = false` в `Info.plist`), IDFA не используется,
precheck выключен. Если в App Store Connect уже готовится другая версия, `appstore_submit` останавливается.

Скриншоты App Store переходят в новую версию из предыдущей. Отправленная на ревью версия блокируется, поэтому новые
скриншоты заливают до отправки: `release appstore_submit:false` → lane скриншотов (`store_screenshots`) → `appstore_submit`.

`bundle exec fastlane store_screenshots [stores:google,appstore] [path:…] [app_version:X.Y.Z] [dry_run:true]` заменяет
картинки в сторах готовыми PNG дизайнера из `design/store/export/<площадка>/<ru|en>/`:

| Папка | Куда |
|---|---|
| `google-play` | Google Play, телефон; `00-feature-graphic.png` (1024×500) — картинка для описания |
| `google-play-tablet-7in`, `google-play-tablet-10in` | Google Play, планшеты 7" и 10" (нет папки — берётся `google-play-tablet`) |
| `app-store` | App Store, iPhone 6.9" |
| `app-store-ipad` | App Store, iPad 13" |

`mac-app-store` не используется. Lane снимает альфа-канал копий (`sips`, без потерь) в `build/fastlane/screenshots/`
и грузит только в уже существующие локализации листинга (ru → `ru-RU`/`ru`, en → `en-US`); описания, changelog,
иконку, сборки и треки не трогает, на ревью не отправляет; `dry_run:true` — только подготовка файлов. App Store:
версия должна быть редактируемой (Prepare for Submission), прежние наборы скриншотов этих локалей, включая 6.5" и
5.5", удаляются. Google Play: сервисному аккаунту нужно право «Управление присутствием в магазине», иначе загрузка
падает с `The caller does not have permission`.

Перед первой отправкой на ревью App Store требует ответов на все вопросы возрастного рейтинга (App Information →
Age Rating); без них `appstore_submit` падает с `appStoreVersions … is not in valid state`.

Порядок релиза:

1. `bundle exec fastlane bump` (или `type:minor`, `version:X.Y.Z`) и правка `release-notes/ru.txt`, `en.txt`.
2. `bundle exec fastlane release` на macOS — Google Play (20%), AppGallery, TestFlight и App Store на ревью, DMG
   в beta-канал.
3. Windows — на Windows-машине `bundle exec fastlane release platforms:desktop`.
4. Через несколько дней без проблем — `bundle exec fastlane play_rollout rollout:50`, затем `rollout:100`.

Если сборка уже в Google Play (например, в `internal`), её переводят в production `play_promote`, а уже собранный
huawei APK выкладывают `huawei_publish`.

Описание версии — `release-notes/ru.txt` и `release-notes/en.txt`: текст текущей версии, перед релизом
переписывается. Lane раскладывает его в changelog Google Play (`ru-RU`, `en-US`), «что нового» AppGallery,
TestFlight и описание версии на бэкенде спеца; пустой файл или текст длиннее 500 символов останавливает релиз до
сборки.

Ключи выкладки — в `local.properties`, проверяются до сборки: `play.jsonKeyPath` (JSON сервисного аккаунта Google
Play), `huawei.clientId`, `huawei.clientSecret`, `huawei.appId` (API-клиент AppGallery Connect), `asc.keyId`,
`asc.issuerId`, `asc.keyPath` (API-ключ App Store Connect), `spec.login`, `spec.password` (учётка админки спеца с
правом управления версиями). Пути — абсолютные или от корня репозитория.

---

## Настройка платформ

### Общие требования (все платформы)

- **JDK 17** — Eclipse Temurin 17 LTS или Azul Zulu 17 (JDK 21+ работает, 23+ не тестировался)
- Всегда использовать **Gradle wrapper**: `./gradlew` (Unix/macOS) или `gradlew.bat` (Windows)
- Первая сборка скачивает Kotlin/Native toolchain (~300–500 MB в `~/.konan/`), занимает 10–20 мин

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

**Известные проблемы macOS**

| Проблема | Решение |
|---|---|
| iOS Release build OOM | Уже `-Xmx6G`; если мало — поднять до `-Xmx8G` |
| Xcode не находит gradlew | Build Phase должна выполняться из `$SRCROOT/..` |
| Konan-кеш несовместим с новым Xcode/SDK (undefined symbols из `*-cache.a`) | `rm -rf ~/.konan/cache`, затем пересобрать framework |

---

### Windows

Цель: Android APK. iOS — недоступен.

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

Цель: Android APK. iOS — недоступен.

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
