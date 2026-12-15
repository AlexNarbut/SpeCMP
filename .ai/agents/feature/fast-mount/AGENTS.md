# feature/fast-mount

- Мастер «Быстрый монтаж»: пошаговая установка сигнализации по облачной конфигурации. Один обособленный модуль
  (domain + data + ui, DI — `fastMountModule`): логика мастера другим фичам не нужна. Макет —
  `design/features/fast-mount` (состояния F1–F17, колонка шагов W1), changelog
  `design/changelog/2026-11-02-fast-mount-check-state-home.md`; план и решения владельца — `.claude/tasks/fast-mount.md`.
- **Порядок шагов задаёт SDK** (`FastMountInteractor`, машина состояний `StateTitle`), приложение только вызывает
  «вперёд/назад» (`FastMountRepository.next/previous`) и слушает `steps()`. Маршрут BLE: запись настроек → монтаж →
  [перезагрузка] → обход? → Clone? → Slave? → проверка системы → отзыв → финал; USB — без Slave и проверки системы;
  SERIAL не поддерживается. **Микробот** (основной модуль `MICROBOT_MAIN` без `ALARM_MAIN`; SDK определяет его сам,
  `MicrobotFastMountRouter`): BLE — запись настроек (вход в режим программирования командой сигнализации, заводской
  PIN `2222`) → монтаж → перезагрузка (выход командой сигнализации) → отзыв → финал, USB — то же без перезагрузки; обхода, Clone, Slave и проверки системы нет
  при любых байтах конфигурации, вопросов проверки SDK не отдаёт. План для сводки и колонки шагов —
  `fastMountPlan(configuration, transport, microbot)` по байтам конфигурации (`isKeyBypassEnabled` /
  `isSlaveEnabled`), так же как маршрутизирует SDK; Микробот — `FastMountState.microbot` по классу блока из проверки,
  колонка шагов до выбора конфигурации у него уже короткая (`railPath(…, microbot)`). «Назад» по SDK
  (`previous`) возвращает на настоящий предыдущий шаг: состояния Slave/проверки/отзыва запоминают предыдущее до
  `Waiting*`.
- `FastMountRepository` без состояния: класс блока, доступ к блоку (`verificationInteractor`), последняя прошивка
  основной программы (`firmwareFilesInteractor`; модуль `ALARM_MAIN`, у Микробота — `MICROBOT_MAIN`), конфигурация, скачивание карты монтажа (`filesInteractor`), шаги SDK.
  Предметные ошибки SDK — `FastMountException(failure)` в `Response.Error`, в UI — `FastMountError.from`. Поток
  `questions()` холодный, автоответы SDK считаются в подписчике — **ровно один подписчик** (VM, пока идёт проверка
  системы). `start(configurationId)` перечитывает конфигурацию с сервера (SDK нужен `CarConfiguration`). SDK — через
  `data/datasource/FastMountDataSource` (только делегирование, интеракторы лениво); тест — `SpecialistFastMountRepositoryTest`.
- Вход: плитка «Быстрый монтаж» → `FastMountSelectionRoute` (`DeviceSelectionNavGraph(alarmsOnly = true)`: кроме
  сигнализаций и Микробота, устройства видны пунктиром с плашкой «Только для сигнализаций», выбрать нельзя) → `FastMountRoute`
  (`composeApp/navigation/FastMountWiring.kt`: `DeviceInteractionHost` + `FastMountEntry(onExit, onChooseAnother,
  onOpenAdvancedMount, slots)`).
- **Слоты** (`FastMountSlots`, подставляет `composeApp`; прямых зависимостей на другие фичи нет): обновление прошивки
  (`FirmwareCheckScreen`), автомобиль (`VehicleSelectEntry`, `WITH_CONFIGURATIONS`, модель и CAN-код блока), конфигурация
  (`ConfigurationPickerEntry` с `purpose = FAST_MOUNT` — «Выбрать», старт со списка конфигураций автомобиля, CAN блока
  блокирует выбор), обход и Clone (`BypassLearningStep` / `CloneStep` автозапуска), проверка системы
  (`CheckStateEntry` с чек-листом мастера, строгий порядок), открытие файла (`MountFileOpener` поверх
  `SupportChatFileOpener`). Экраны обхода, Clone и проверки — **контент и VM своих фич в шапке и панели мастера**
  (`MountStep.frame` → `AutostartStepChrome` / `CheckStateChrome`); ключ VM (`MountStep.key`) меняется на
  «Вернуться к монтажу» — шаг проходится заново, «Назад» со Slave возвращает прежний итог обхода.
- **VM** (`FastMountViewModel`, одна на мастер): фиксация блока (другой `systemId` — оверлей «Подключён другой блок»,
  возврат нужного — продолжение), проверка блока (сигнализация или Микробот → доступ → заводской CAN блокирует → новая
  прошивка — только рекомендация), подготовка (автомобиль → конфигурация → сводка), шаги SDK: запись настроек стартует сама,
  `busy` на переходах, ошибки шагов (блок не готов к режиму программирования — общий диалог причин `block` поверх
  ошибки шага, после снятия с охраны — `onRetryStep`), итог обхода (`cloneNeeded`), статусы заданий проверки (курсор SDK сдвинулся —
  пропущенные нами задания засчитал SDK), отзыв. База — `BaseDeviceViewModel`: подписки на шаги и вопросы SDK, карта монтажа — `launchReplacing(key)`,
  проверка блока — `launchOnDevice(key)`; всё это живёт с VM, а не с подпиской экрана на state. Выход с монтажа — диалог, затем выход из режима программирования
  (BLE, по возможности: 5 с, сбой только в лог; `ProgramModeRepository.exit()` и у Микробота — по BLE его команда
  выхода совпадает с командой сигнализации байт в байт) и закрытие сессии.
- **Перезагрузка** после монтажа, обхода и Clone (BLE; у Микробота — после монтажа, дальше отзыв): `DeviceSession.expectReboot(DeviceReboot.Restart)` — обёртка
  не показывает обрыв как потерю связи, мастер держит экран «Перезагрузка блока…» с таймером до возврата блока; связь
  не оборвалась за 10 с после перехода SDK — перезагрузки не было; не вернулся за 60 с — обёртка показывает потерю
  связи, мастер ждёт блок.
- Каркас (`ui/presentation/components`): < 760 dp — topbar «шаг · Модель ID» и закреплённая панель с главной
  кнопкой; ≥ 760 dp — колонка шагов `StepRail` (≥ 1100 — 300 dp, 900–1099 — 264, 760–899 — компактная 88; ниже
  860 dp по высоте — без карточки автомобиля: миниатюра `CmpCarPhoto` 48×36, название, конфигурация), статусы — `railModel` (`RailModel.kt`, юнит-тесты). Две колонки
  контента — от 860 dp ширины контента. Иллюстрации-плейсхолдеры макета — иконками (`RoundArt`, `BusyArt`); анимация
  обучения Slave — спрайт-лист из `slave_learn.gif` старого приложения (`composeResources/drawable/fastmount_slave_learn.webp`, 18 кадров 800×550 сеткой 3×6).
- **Экран монтажа** (`MountScreen.kt`): описание конфигурации — простое (`isCmpSimpleHtml`) через `CmpHtmlText` (телефон —
  раскрывающаяся карточка, широкий — `InfoCard`), сложное — строка «Подробное описание» → `CmpHtmlOverlay` со сдвигом
  (адрес для относительных ссылок — `FastMountState.htmlBaseUrl` из `ServerBaseUrl`). Файлы конфигурации (`MountImage.kind`
  из типа SDK, подпись — `fileLabel`): картинки — сетка «Фото: N» и просмотр, PDF и прочие — «Документы»
  (`CmpAttachmentTile`, `testTag` `fastmount_mount_document_<i>`) во внешнем просмотрщике (`LocalUriHandler`).
- **Паспорт на финале** (фича от `feature/mount-passport` не зависит): на `FINISH` VM собирает итог мастера
  `FastMountResult` (`fastMountResult()` в `FastMountMachine.kt`: блок, автомобиль, конфигурация id/имя/автор, работы —
  настройки записаны, обход `TRAINED`/`CLONE_NEEDED` (тогда и Clone)/`NONE` по плану, Slave — если в плане и пройден,
  длительность; проверка системы — задания с итогом, незакрытые — `SKIPPED`, нет шага в плане (USB, Микробот) — пусто,
  тогда раздела проверки нет ни в предотчёте, ни в PDF; транспорт). Блок «Паспорт монтажа» на
  «Готово» (`DonePassport.kt`, `testTag` `fastmount_passport`): «Оформить паспорт» → слот `MountPassportSlot.reading`
  (считывание с итогом мастера) → `editor` (предотчёт) — в панели мастера рядом с колонкой
  шагов, со своими шапками паспорта; «Назад» — на финал; паспорт уже считан — «Оформить» открывает его предотчёт.
  Состояние — `MasterState.passport` (`PassportFlow`: экран, номер считывания `attempt` — ключ `ViewModelScope`
  экранов паспорта, id, `FastMountPassport` из порта). Оформлен (`ISSUED`) — «Паспорт оформлен · №» + «Экспорт PDF» /
  «Экспорт ZIP» (единая схема паспорта; `common_btn_export_*`, `testTag` `fastmount_passport_export_pdf|zip`): финал
  оборачивает слот `MountPassportSlot.export(passportId) { MountPassportExport -> … }` — PDF как в предотчёте
  (телефон/планшет — «Поделиться», desktop — сохранить файл, `pdfBusy` — прогресс на кнопке), ZIP — лист переноса;
  кнопки в ряд от 180 dp, уже — столбиком. «На главную» без считанного паспорта — `FastMountPassportRepository.createBlank(итог)` (≤ 3 с, ошибка —
  в лог), затем выход: заготовку `BLANK` дооформляют из архива или раздела расширенного монтажа. Порт
  `FastMountPassportRepository` (`observe(id)`, `createBlank`) — адаптер `composeApp/fastmount/AppFastMountPassportRepository`
  над `MountPassportRepository`; маппинг `FastMountResult` → `PassportFastMountResult` — `toPassportResult()` в
  `composeApp/navigation/FastMountWiring.kt` (тест `FastMountPassportMappingTest`).
- Геолокация для отчёта о монтаже — молча (`SilentLocationProvider` в `core/specialist`, Android — последнее известное
  положение при уже выданном разрешении); без неё SDK шлёт `0,0`. Отчёт уходит в фоне при финише (решение владельца:
  статус отправки не показываем).
- SDK (`specialist` 1.2.5): проверки автовопросов 46/47 «поставить/снять любым способом»; неизвестный автовопрос
  засчитывается сразу; `isCompleted` — только после ответа на последний вопрос.
- Строки — `fastmount.xml` (префикс `fastmount`). `testTag`: `fastmount_rail`, `fastmount_check_next`,
  `fastmount_check_unsupported`, `fastmount_summary_start`, `fastmount_write_retry`, `fastmount_reboot`,
  `fastmount_mount_map`, `fastmount_mount_done`, `fastmount_slave_next`, `fastmount_review_send`, `fastmount_done`,
  `fastmount_passport`, `fastmount_passport_export_pdf|zip`,
  `fastmount_wrong_device`, `fastmount_dialog_confirm|dismiss`.
- **Озвучка «Руки заняты»**: кнопка «Озвучка» — в шапке мастера на шагах обхода, Clone и проверки системы
  (`mountStep` → `WizardTopBar(voice)`, VM кнопки — `rememberHandsFreeVoice()` в `FastMountScreen`). Чек-лист
  проверки системы озвучивает `FastMountViewModel` (`checklistPhrase`, `FastMountVoice.kt`; только на шаге
  `SYSTEM_CHECK` — `voiceChecklist()`): открыли шаг / включили озвучку — текущее задание (всё закрыто — итог);
  новое активное задание — FLUSH; итоги — в очередь: автозадание засчитано — «<задание> — есть сигнал», провал —
  «— не пройдено», пропуск — «— пропущено», всё закрыто — «Проверка завершена: пройдено N из M»; «Завершить» с
  несколькими незакрытыми — только итог. Ручное задание «да» отдельно не озвучивается. Выход из мастера —
  `stop()` в `onCleared`. Строки — `fastmount_voice_*`. Обход и Clone в мастере говорят своими VM.
- Галерея состояний: `./gradlew :feature:fast-mount:jvmTest --tests '*Gallery*'` → `build/state-gallery/fast-mount`.
- **Не проверено на железе:** старт сессии SDK, запись настроек (PIN — SDK), маршрут шагов, перезагрузки и их
  тайминги, автоответы проверки системы при одновременном опросе экрана проверки, отчёт о монтаже.
- Автомобиль мастера — `MountCar` (id, марка, модель, годы, CAN, `imageUrl` — фото из каталога, `composeApp` переносит его из `CarSummary` при выборе; без фото — силуэт). Миниатюра — `CmpCarPhoto` (`core/ui`): строка авто в `StepRail` 48×36, карточка «Автомобиль» сводки 80×60.
