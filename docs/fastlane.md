# Fastlane — проверки, сборки и выкладка в сторы

Fastlane запускает проверки качества, release-сборки и выкладку приложения во все каналы одной командой, без
ручных шагов в консолях сторов. Старый путь `./gradlew releaseAll` (только сборка и TestFlight) остаётся —
`docs/build.md` → «Релиз». Для сборки без выкладки используйте `./deploy` или `.\deploy.bat` на Windows без Ruby
(см. `docs/build.md` → «Сборка одной командой (`./deploy`)»). Артефакты попадают в ту же папку версии, откуда их
берут lane'ы выгрузки (`desktop_upload`, `testflight_upload`).

| Канал | Что уходит | Как |
|---|---|---|
| Google Play | AAB флейвора `google` | трек `production` с поэтапной раскаткой (по умолчанию 20%) |
| AppGallery | APK флейвора `huawei` | загрузка и отправка на модерацию |
| App Store | IPA | TestFlight → версия App Store на ревью, поэтапный выпуск после одобрения |
| Бэкенд спеца | DMG (macOS), EXE (Windows) | beta-каналы «Управления версиями» |

## Из чего состоит

| Файл | Назначение |
|---|---|
| `Gemfile`, `Gemfile.lock` | версия fastlane; гемы ставятся в `vendor/bundle` (в `.gitignore`) |
| `fastlane/Pluginfile` | плагин `fastlane-plugin-huawei_appgallery_connect` (AppGallery Connect API) |
| `fastlane/Appfile` | package name Android-приложения для supply |
| `fastlane/Fastfile` | lane'ы проверок, версии, сборки и выкладки; хелперы чтения `local.properties` и `libs.versions.toml` |
| `fastlane/ScreenshotsFastfile` | lane `store_screenshots` (подключён `import` в `Fastfile`) |
| `fastlane/spec_backend.rb` | клиент «Управления версиями» админки спеца |
| `release-notes/ru.txt`, `release-notes/en.txt` | описание текущей версии для всех каналов |
| `design/store/export/` | картинки для сторов от дизайнера |

Версия берётся из `gradle/libs.versions.toml` (`app-versionName`, `app-versionCode`) — одна на все платформы.
Артефакты складываются в `build/release/<versionName>-<versionCode>/`, папка не очищается.

## Настройка

1. Ruby 3.x и bundler (macOS — `brew install ruby`), затем из корня репозитория:

   ```bash
   bundle config set --local path vendor/bundle
   bundle install
   bundle exec fastlane lanes
   ```

2. Сборка — как в `docs/build.md`: Android SDK, `release.*` и ключ подписи `androidApp/keys/release_key.jks`;
   для DMG — `mac.signIdentity` и ключи нотаризации; для iOS — Xcode с вошедшей учётной записью команды (Xcode →
   Settings → Accounts): ей подписывается архив и IPA; ключ App Store Connect нужен только для выгрузки.
3. Ключи выкладки — в `local.properties` (в git не попадает). Файлы ключей держат вне репозитория (например,
   `~/keys/`, права `600`); в `local.properties` — абсолютные пути или пути от корня репозитория. Lane проверяет
   нужные ключи до сборки.

| Ключ | Что это | Где получить |
|---|---|---|
| `play.jsonKeyPath` | JSON сервисного аккаунта Google | Google Cloud Console, проект `pandora-specialist-6663f` → IAM и администрирование → Сервисные аккаунты → аккаунт без ролей → Ключи → JSON. В проекте включён Google Play Android Developer API. Play Console → Пользователи и разрешения → пригласить почту аккаунта, для приложения: выпуск в рабочую версию и тестовые треки, управление тестовыми треками, «Управление присутствием в магазине» (нужно для скриншотов) |
| `huawei.clientId`, `huawei.clientSecret` | API-клиент AppGallery Connect | AppGallery Connect → Пользователи и права → Ключ API → Connect API → вкладка «API-клиент» (не «Сервисный аккаунт») → Создать: проект N/A, роль «Администратор приложения»; «Загрузить» — JSON с обоими значениями |
| `huawei.appId` | APP ID в AppGallery (`103462811`) | AppGallery Connect → Мои приложения → Информация о приложении |
| `asc.keyId`, `asc.issuerId`, `asc.keyPath` | API-ключ App Store Connect (`.p8`) | App Store Connect → Пользователи и доступ → Интеграции → App Store Connect API → Ключи команды → «+», доступ App Manager; `.p8` скачивается один раз. Тот же ключ использует `xcodebuild` при сборке iOS |
| `spec.login`, `spec.password` | учётка админки спеца с правом управления версиями | specialist.alarmtrade.ru |

Проверка доступа без выкладки:

```bash
bundle exec fastlane run validate_play_store_json_key json_key:<путь к JSON>
bundle exec fastlane run google_play_track_version_codes track:production json_key:<путь к JSON>
bundle exec fastlane desktop_upload dry_run:true     # вход в админку спеца и чтение канала (нужен собранный DMG/EXE)
bundle exec fastlane store_screenshots dry_run:true  # подготовка картинок и чтение локализаций Google Play
```

## Lane'ы

Запуск — `bundle exec fastlane <lane> [опции]` из корня репозитория. Опции вида `ключ:значение`, булевы —
`true`/`false`.

| Lane | Что делает |
|---|---|
| `quality [fix:true]` | проверки одной командой: сборка четырёх composition root, `jvmTest`, `spotlessCheck`, `detektCheck`, `cpdCheck`, `uiAudit`, `assertModuleGraph`, `scriptTest`, Konsist, тесты правил detekt (`--continue`); `fix:true` — сначала `spotlessApply` |
| `bump [type:minor\|major] [version:X.Y.Z]` | поднимает `app-versionName` (по умолчанию patch) и `app-versionCode` +1 в `libs.versions.toml` |
| `build [platforms:…]` | release-сборки без выкладки |
| `release [platforms:…] [stores:google,huawei] [rollout:0.2] [track:production] [appstore_submit:false] [skip_quality:true]` | проверка описания и ключей → `quality` → сборка → выкладка во все каналы |
| `play_promote [version_code:<код>] [from:internal] [to:production] [rollout:0.2]` | переводит уже загруженную в Google Play сборку между треками без повторной загрузки AAB, changelog — из описания версии; `rollout` действует только для `production` |
| `play_rollout rollout:<доля или %> [version_code:<код>]` | меняет долю раскатки текущего production-релиза Google Play; `1` или `100` — на всех |
| `huawei_publish` | собранный huawei APK из папки версии → AppGallery: проверка `versionName`/`versionCode`, загрузка, «что нового», отправка на модерацию |
| `testflight_upload [groups:external]` | собранный IPA из папки версии → TestFlight с «что нового»; `groups` — сразу внешним тестировщикам этих групп (через запятую), без него — только внутренним |
| `appstore_submit [version:X.Y.Z] [build_number:<код>] [submit:false]` | версия App Store из билда TestFlight без загрузки бинарника: создаёт или берёт версию, прикрепляет билд, «Что нового», поэтапный выпуск и выпуск сразу после одобрения, отправка на ревью; `submit:false` — всё, кроме отправки |
| `desktop_upload [dry_run:true]` | собранные DMG/EXE из папки версии → beta-каналы бэкенда спеца |
| `store_screenshots [stores:google,appstore] [path:…] [app_version:X.Y.Z] [dry_run:true]` | картинки дизайнера → Google Play и App Store |

### Платформы

`platforms` — `android`, `desktop`, `ios` через запятую или `all` (по умолчанию). При `all` lane собирает то, что
может эта машина (Android — SDK и ключ подписи, desktop на macOS — `mac.signIdentity`, iOS — macOS и
`xcodebuild`), и пишет, что пропустил; платформа, названная явно и недоступная, — ошибка. Desktop собирается в
формат текущей ОС: macOS — DMG с нотаризацией, Windows — MSI и EXE, Linux — DEB (канала на бэкенде нет). iOS
всегда последним: lane останавливает Gradle- и Kotlin-демоны, собирает фреймворк `linkReleaseFrameworkIosArm64`
отдельно с памятью Gradle 14 ГБ (внутри Xcode с 8 ГБ он падает по памяти), снова останавливает демоны — Xcode берёт
готовый фреймворк.

### Выкладка в `release`

- Google Play — AAB в `track` (по умолчанию `production`), `rollout` — доля или проценты, по умолчанию 20%; на
  остальных треках — сразу целиком. `stores` — в какие сторы выкладывать Android (по умолчанию оба).
- AppGallery — APK, то же, что `huawei_publish`. Раскатка в AppGallery задаётся окном дат и не используется:
  после модерации версия выходит на всех.
- iOS — IPA в TestFlight (внутренние тестировщики), lane ждёт обработки билда и делает с ним `appstore_submit`;
  `appstore_submit:false` — версия готовится, но на ревью не уходит.
- Desktop — на бэкенд спеца: DMG в канал «MacOS arm64 Beta», EXE в «Windows Beta». Windows-сборку выкладывают с
  Windows-машины тем же `release platforms:desktop` или переносят EXE в папку версии и запускают `desktop_upload`.

Сторы получают только описание версии: скриншоты, описания, ключевые слова и иконки lane'ы выкладки не меняют.
App Store: экспортный контроль — только стандартное шифрование (`ITSAppUsesNonExemptEncryption = false` в
`Info.plist`), IDFA не используется, precheck выключен. Если в App Store Connect уже готовится другая версия,
`appstore_submit` останавливается.

## Описание версии

`release-notes/ru.txt` и `release-notes/en.txt` — текст текущей версии, перед релизом переписывается. Lane
раскладывает его в changelog Google Play (`ru-RU`, `en-US`), «что нового» AppGallery, TestFlight и App Store,
описание версии на бэкенде спеца. «Что нового» уходит только в языки, которые уже заведены у приложения
(AppGallery — по `app-info`, App Store — по локализациям версии), остальные lane пропускает с сообщением. Пустой
файл или текст длиннее 500 символов (лимит Google Play и AppGallery) останавливает релиз до сборки.

## Порядок релиза

1. `bundle exec fastlane bump` (или `type:minor`, `version:X.Y.Z`) и правка `release-notes/ru.txt`, `en.txt`.
2. `bundle exec fastlane release` на macOS — Google Play (20%), AppGallery, TestFlight и App Store на ревью, DMG в
   beta-канал.
3. Windows — на Windows-машине `bundle exec fastlane release platforms:desktop`.
4. Через несколько дней без проблем — `bundle exec fastlane play_rollout rollout:50`, затем `rollout:100`.

Если сборка уже в Google Play (например, в `internal`), её переводят в production `play_promote`; уже собранный
huawei APK выкладывают `huawei_publish`; версию App Store из готового билда TestFlight — `appstore_submit`.

Первый прогон новой схемы — в `track:internal`: Google Play не даёт опустить `versionCode` обратно.

## Скриншоты и картинки для сторов

`store_screenshots` заменяет картинки в сторах готовыми PNG из `design/store/export/<площадка>/<ru|en>/`:

| Папка | Куда |
|---|---|
| `google-play` | Google Play, телефон; `00-feature-graphic.png` (1024×500) — картинка для описания |
| `google-play-tablet-7in`, `google-play-tablet-10in` | Google Play, планшеты 7" и 10" (нет папки — берётся `google-play-tablet`) |
| `app-store` | App Store, iPhone 6.9" (1320×2868) |
| `app-store-ipad` | App Store, iPad 13" (2752×2064) |

`mac-app-store` не используется: macOS-приложение распространяется через бэкенд спеца. Lane снимает альфа-канал
копий (`sips`, без потерь) в `build/fastlane/screenshots/` — сторы не принимают PNG с альфой — и грузит только в
уже существующие локализации листинга (ru → `ru-RU`/`ru`, en → `en-US`). Описания, changelog, иконку, сборки и
треки не трогает, на ревью не отправляет; `dry_run:true` — только подготовка файлов.

App Store: скриншоты привязаны к версии и переходят в новую из предыдущей; загрузка идёт в редактируемую версию
(Prepare for Submission), прежние наборы этих локалей, включая 6.5" и 5.5", удаляются. Отправленная на ревью
версия блокируется, поэтому при новых картинках порядок такой: `release appstore_submit:false` →
`store_screenshots` → `appstore_submit`. Google Play: изменения листинга проходят проверку Google.

## Бэкенд спеца

`fastlane/spec_backend.rb` повторяет запросы раздела «Управление версиями» веб-админки (`/frontend/…`, сессия — в
cookie):

1. `Users/Login` — заголовок `Authorization: base64(логин) base64(пароль)`;
2. `UpdateChannel/CreateFile` — JSON `{version, versionInt, updateChannelId}`, ответ — только `true`, поэтому id
   записи берётся из `UpdateChannel/ListFiles` по `versionInt`;
3. `Files/UploadUpdateChannelFile` — multipart `FileId`, `Content` (до 512 МБ);
4. `UpdateChannel/EditFileDescription` — `fileId`, `description`, `lang` (1 — ru, 2 — en);
5. `UpdateChannel/SetIsPublished` — `Id`, `Value=true`.

Каналы: «Windows» (2), «Windows Beta» (3), «MacOS arm64» (4), «MacOS arm64 Beta» (5); lane выкладывает только в
beta. Приложение сравнивает `versionInt` канала со своим `versionCode` (`feature/app-update`), поэтому опубликованная
версия сразу становится обновлением для всех пользователей канала. Перед записью lane проверяет, что такого
`versionInt` в канале ещё нет. Описание API для мобильных клиентов — свагер бэкенда (`/swagger/v1/swagger.json`).

## CI

Lane'ы рассчитаны на запуск с машины разработчика. Для CI те же файлы ключей передаются защищёнными
File-переменными (Protected, Masked), не через репозиторий; чтение путей из переменных окружения вместо
`local.properties` добавляется вместе с пайплайном.

## Типичные ошибки

| Ошибка | Причина и решение |
|---|---|
| `The caller does not have permission` при `store_screenshots` | у сервисного аккаунта нет «Управления присутствием в магазине» для приложения; право применяется не сразу |
| `appStoreVersions … is not in valid state` | не заполнены вопросы возрастного рейтинга (App Store Connect → Информация о приложении → Возрастной рейтинг) или другие обязательные поля версии |
| `OutOfMemoryError` в `linkReleaseFrameworkIosArm64` | 8 ГБ Gradle не хватает; lane собирает фреймворк заранее с `-Dorg.gradle.jvmargs=-Xmx14G`, вручную — так же, затем `./gradlew --stop` и `pkill -f KotlinCompileDaemon` |
| `Cloud signing permission error` / `No signing certificate "iOS Distribution"` при экспорте IPA | экспорт с ключом App Store Connect: облачная подпись ключу не разрешена. Lane подписывает учётной записью Xcode — войти в Xcode → Settings → Accounts |
| `option '-authenticationKeyID' may only be provided once` | ключ передан и в `xcargs`, и в `export_xcargs`: gym добавляет `xcargs` к экспорту сам |
| Отказ модерации AppGallery по политике конфиденциальности | ссылка на политику в карточке приложения должна открываться (не 404) |
| `В канале … уже есть versionInt …` | версия уже выложена на бэкенд спеца; нужен `bump` |
| Нотаризация DMG падает с configuration cache | lane запускает `notarizeDmg` с `--no-configuration-cache`; вручную — так же |
