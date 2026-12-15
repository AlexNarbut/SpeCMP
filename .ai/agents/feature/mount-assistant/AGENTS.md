# feature/mount-assistant

- «Ассистент» (ИИ-монтаж v1, без LLM): раздел расширенного монтажа — журнал (лента) и пульт действий. Один обособленный
  модуль (domain + data + presentation, DI — `mountAssistantModule`): логика другим фичам не нужна. План и ход
  реализации — `.claude/tasks/ai-mount/ai-mount-plan.md` (раздел 11), макет — `design/features/assistant`,
  `design/changelog/ai-mount/assistant.md`. Слово «ИИ» в интерфейсе не используется.
- **Ядро — чистый Kotlin** (`domain/model`, `domain/engine`): каталог `AssistantAction` (тема, вид IN_FEED/HANDOFF,
  нужные возможности, сеть, «закрыто заводским CAN», только BLE, «не у Микробота» — `notForMicrobot`), `availability`
  (порядок: модели нет в базе → нет возможности/не BLE/Микробот (`DeviceFacts.microbot`) → «Обновить прошивку» без
  найденного обновления → «Обновить CAN» без CAN → заводской CAN → нет сети), `topics`, `nextStep` (CAN → прошивка →
  статус обхода → обход → Clone → состояние (только BLE, не у Микробота: у него проверки состояния в ассистенте нет
  вовсе — ни в ленте, ни в быстрых действиях, ни в маршруте) → настройки / поддержка), `topicStatus`, `snapshotOf`/`diffTo`, `stemsOf`/`matchCatalog` (названия и ключевые слова — строки
  `mountassistant_search_value_keywords_<тема>`, ядро языка не знает). Работает от возможностей устройства
  (`DeviceFacts.capabilities`, `can`, транспорт, сеть), без допущения «это сигнализация»; «CAN не заводской» — только
  если CAN есть. Микробот поддерживается без проверок состояния (нет «Состояния», «Проверки состояния» и «Устройств системы»);
  навигационный модуль — вне v1 (для него — свои адаптеры портов, ядро не меняется).
- **Порты** (`domain/repository`): `AssistantDeviceRepository` (реализация в модуле — сессия + `NetworkMonitor`,
  монитора нет → сеть доступна), `AssistantSettingsRepository` (в модуле, над `DeviceSettingsRepository`),
  `AssistantFirmwareRepository` / `AssistantAutostartRepository` / `AssistantStateRepository` /
  `AssistantProductRepository` — **адаптеры в `composeApp/assistant`** (`assistantPortsModule`): фича не зависит от
  обособленных `firmware`/`autostart`/`state`/`product-info`. Товар идёт через `AssistantDeviceRepository` (`product()`,
  флаг `DeviceFacts.productSearch` — функция аккаунта `PRODUCT_SEARCH`): конструктор VM уже на пределе Konsist (12).
  Модели портов — свои, типы других фич в домен ассистента не протекают.
- **Темы**: прошивка · обход и Clone · настройки · состояние · **устройства** (устройства системы — только BLE и не у Микробота; приживление — `DYNAMIC_DEVICES`, закрыто заводским CAN; **информация о товаре** — `PRODUCT_INFO`, IN_FEED, нужна сеть и `productSearch`, от модели и CAN не зависит: карточка товара блока, «Подробнее» / «Искать по другому номеру» → `AssistantNavigationTarget.ProductInfo` → `ProductInfoRoute` поверх монтажа; номер из 6–19 цифр в поиске — первая строка «№…» (`DockTile.ProductNumber`, группа `PRODUCT`), Enter с номером — сразу на экран) · автомобиль · **поддержка** (заявка на техпомощь — первой, мои заявки, чат). Заявка — `AssistantNavigationTarget.TechRequestNew` → форма «Новая заявка» поверх монтажа (`composeApp`, `TechRequestsRoute(prefill)`), «Мои заявки» — раздел `TECH_REQUESTS`. Возврат без изменений после прошивки, CAN, обхода и Clone (`AssistantAction.NeedsHelpOnFailure`) показывает чипы «Заявка на техпомощь» и «Чат поддержки» (`FeedCallbacks.onAction`); «Ничего не найдено» предлагает их же. Устройства системы, приживление и заявки — «тихие» возвраты (снимок их не видит).
- **Паспорт монтажа** — `AssistantAction.MOUNT_PASSPORT` (HANDOFF, тема «Состояние», `standalone`: своя плитка
  пульта `DockTile.Passport` сразу после «Состояния», в списке темы и в совпадениях по теме его нет; без требований к
  возможностям, CAN, сети и транспорту; модели нет в базе — скрыт). Поиск — свои ключевые слова действия
  (`matchCatalog(…, actionKeywords)`, строка `mountassistant_search_value_keywords_passport`). `nextStep` — последнее
  звено перед «Найти настройку» / «Поддержка», пока сегодня нет оформленного паспорта (`MountProgress.passport` —
  `TodayPassport`, `ISSUED`); пока шаг — «Следующий шаг», плитка паспорта не показывается. Статус плитки —
  `passportStatus`. Данные — порт `AssistantPassportRepository` (адаптер `composeApp/assistant/AppAssistantPassportRepository`
  над `MountPassportRepository.lastOfUnitToday`, заготовка `BLANK` — не паспорт) через `AssistantDeviceRepository.passportToday`
  (конструктор VM — на пределе Konsist). Читается при каждом подключении блока и после возврата с паспорта.
  Карточка журнала `JournalEntry.Passport` (одна): маршрут дошёл до паспорта — «Монтаж закончен? Оформите паспорт»;
  оформлен — «Паспорт оформлен · №» + «Открыть» (и при возврате, если карточки не было). Переход —
  `AssistantNavigationTarget.MountPassport(passportId)`: `null` — `MountPassportReadRoute(AdvancedMount)`, иначе
  `MountPassportEditorRoute(id)`; возврат «тихий».
- **Журнал** (`AssistantJournal`, `data/service/AssistantJournalImpl`, Koin `single`) хранит записи, прогресс и
  ожидаемый возврат (`PendingHandoff` = действие + снимок «до») на время сессии блока: прошивка уводит граф
  расширенного монтажа из композиции. `bind(systemId)` — другой блок сбрасывает журнал, тот же — нет. Что писать,
  решает VM; экран всегда строится из журнала (VM после загрузчика бывает и новой, и прежней).
- **Возврат с другого экрана**: HANDOFF → шаг + `beginHandoff` + эффект `Navigate(AssistantNavigationTarget)` →
  `composeApp/navigation/AssistantWiring.kt` переводит цель в разделы `AdvancedMountNavGraph` (архив — `FirmwareArchiveEntry`
  модуля блока поверх ассистента; один модуль — сразу, несколько — выбор в карточке прошивки; «Установить» в архиве и
  кнопки карточки «Обновить до X» / «Перепрошить» (`FirmwareFlash`) открывают экран прошивок с `FirmwareAutoBoot` —
  сразу подтверждение загрузчика, версия уже выбрана; чат —
  `onOpenSupportChat`). Возврат ловит `LifecycleResumeEffect` → `onScreenResumed()`
  (событие, не стартовая загрузка), новая VM после загрузчика — `onEachDeviceReady`; граф после загрузчика
  стартует со стеком `[Root, ASSISTANT]` (`resumeAssistantTitle`). Итог — только «изменилось (до → после)» / «не
  изменилось»: экраны обхода, Clone и прошивки итог наружу не сообщают.
- **Настройки** — общая сессия `SettingsSource.Device`: `open(reload = false)`, ассистент её не закрывает во время
  работы, `discardSession(Device)` — в `onCleared` VM. Запись — `setValue` → `save`; неверный PIN приходит как
  `SettingsWrongPinException` (`device:settings`) → `AssistantWriteException(WRONG_PIN)` → `ServicePinDialog` →
  `setServicePin` → `save`; блок не готов к режиму программирования — `ProgramModeBlockedException` как есть → общий
  диалог причин (`BlockPrompt`), карточка остаётся в «Повторить», после снятия с охраны
  (`AssistantSettingsRepository.disarm`) запись повторяется сама; отмена после попытки — `revert` старого значения. SDK пишет сессию целиком: чужие
  несохранённые правки — предупреждением. «Открыть в настройках» — редактор на разделе настройки
  (`focusSettingId`, без прокрутки и подсветки строки), загрузка — редактор с меню «Загрузить из…» (`openLoadMenu`).
- UI (`presentation`): `MountAssistantEntry(onBack, onNavigate)` — каркас внутри записи графа; раскладки Compact
  (< 600) / Medium (600–839) — шапка блока, лента, пульт внизу каруселью; Expanded (≥ 840) — колонка 400 dp (шапка,
  плитки 2 колонки; при вводе не меняется) и лента до 760 dp со строкой поиска под ней; найденное — панель
  `SearchResultsPanel` над строкой поиска (строки по группам `resultGroups`, `testTag` `mountassistant_result_<ключ>`).
  Низкое окно (`CmpWindowSize.isLowHeight` из `core/ui`: высота < 480 при ширине ≥ 600, телефон-ландшафт) — раскладка
  `Low` поверх любой ширины: слева колонка пульта `min(340 dp, 44 %)` (шапка блока свёрнута в строку, раскрытие —
  UI-состояние `rememberSaveable`; «Следующий шаг» и темы — строки `TileForm.ROW` от 64 dp со скроллом), справа лента
  на всю высоту до 720 dp, строка поиска закреплена под лентой, найденное — `SearchResultsPanel` на всю ленту. Прокрутка ленты вверх > 60 dp сворачивает пульт до быстрых действий.
  Пульт — `dockOf` (`presentation/model/DockUi.kt`, чистая функция: дом / тема / поиск). Строки —
  `core/localization` `mountassistant.xml`. `testTag`: плитки `mountassistant_tile_<ключ>`, поле поиска
  `mountassistant_search`, стрелка `mountassistant_search_submit`, пульт `mountassistant_dock`, шапка
  `mountassistant_header`, карточки `mountassistant_card_<id>`, «Записать» `mountassistant_confirm_write`, «Далее»
  `mountassistant_editor_next`, источники `mountassistant_source_<file|mine|cloud|defaults>`.
- **«Ассистент 2.0»** — в том же модуле, рядом со старым, **в навигацию не подключён** (приложение показывает только
  «Ассистента»: `composeApp/navigation/AssistantWiring.kt` → `MountAssistantEntry`). Код 2.0 — подпакеты `v2` внутри слоёв
  (Konsist `repository-in-domain` требует интерфейс репозитория в `<модуль>.domain.…`, поэтому не `mountassistant.v2.domain`):
  `domain/v2` (модели распознавания `VoiceRecognition.kt`, порт `AssistantVoiceRepository`), `presentation/v2`
  (`navigation`, `screen/assistant`, `screen/voice`, `components`), `di/v2` (`mountAssistantV2Module` —
  `VoiceAssistantViewModel`; `composeApp` регистрирует его рядом с `mountAssistantModule`), тесты — те же подпакеты и
  `testing/v2`. Журнал, ядро, порты, `MountAssistantViewModel`/`MountAssistantState`, пульт `dockOf`, карточки ленты —
  общие со старым ассистентом. Адаптеры порта распознавания — в `composeApp` (`AppAssistantVoiceRepository`,
  `assistant/devvoice`).
- **Подключить 2.0 вместо старого**: в `AdvancedMountAssistant` (`AssistantWiring.kt`) вызвать
  `MountAssistantV2Entry(onBack, onNavigate, resumed = rememberAssistantResume(device) != null)`
  (`presentation/v2/navigation/MountAssistantNavGraph.kt`) вместо `MountAssistantEntry(onBack, onNavigate)` — аргументы
  `onNavigate` те же. Граф 2.0 — свой `NavDisplay`: `MountAssistantVoiceRoute` (первый экран, голосовой HUD) и поверх
  него `MountAssistantFeedRoute` (лента и пульт, `AssistantFeedEntry`; кнопка «Лента ответов» в шапке голосового экрана).
  `MountAssistantViewModel` — одна на граф, её эффекты собирает запись ленты; `resumed` (ждём возврата после загрузчика) —
  стек сразу `[Voice, Feed]`. Найденное по запросу голосового экрана — `SearchResultsList` (`presentation/v2/components`).
- **Лента 2.0 = раскладки старого ассистента с другим «скином»**: `AssistantBody` (`presentation/screen/assistant`) —
  общий для обоих; чем 2.0 отличается — интерфейс `AssistantSkin` (пульт `Tiles`, строка поиска `Search`, найденное
  `Results`, признак клавиатуры `keyboardOpen`): реализация по умолчанию (`ClassicSkin`) — «Ассистент», `AssistantV2Skin`
  (`presentation/v2/screen/assistant`) — 2.0. Общее вынесено в старые компоненты (`SearchQueryField`, `rememberTilePulse`,
  `AssistantPrompts`, `MountAssistantViewModel.screenActions()`), копировать их в 2.0 нельзя (CPD). Отличия 2.0: уровни
  пульта — сдвиг на 28 dp с проявлением 260 мс (назад к темам — слева), колонка низкого окна и найденное — строки
  `AssistantRow` одной группой `AssistantRowGroup` (рамка 1 dp, `CmpRadius.cardMedium`, между строками `CmpDivider`, в
  две колонки — ещё `CmpVerticalDivider`; строка от 52 dp, значок 24 dp без подложки, у настройки значка нет — `Tune` в
  заголовке группы «Настройки», подпись найденной настройки — последний раздел пути; главное действие — заливка
  `brandPrimaryDefault`), панель найденного появляется подъёмом на 8 dp за 260 мс (в низком окне — плотнее, без
  заголовков групп), кнопка «Показать в ленте» — заливка бренда с запросом.
- **Клавиатура 2.0 (оба экрана)** — системная клавиатура поднимает низ экрана отступом IME
  (`consumeWindowInsets(padding).imePadding()` в `VoiceAssistantScreen` и `AssistantFeedEntry`); признак «открыта» —
  `rememberKeyboardOpen()` (`presentation/v2/components/KeyboardState.kt`; `AssistantV2Skin(keyboard)` /
  параметр `keyboard` у `VoiceAssistantScreen` задают его в рендер-тестах). Голос ⇄ текст — морфинг дока и поля по высоте
  450 мс (поле проявляется с задержкой 150 мс), уход из текста сразу убирает клавиатуру; поле текста на телефоне с
  открытой клавиатурой — мин. 104 dp, иначе 122 dp. Лента: с клавиатурой шапка блока свёрнута, на телефоне в портрете в
  top bar «Скрыть клавиатуру» (`mountassistant_search_a11y_hide_keyboard`); фокус в поиске разворачивает свёрнутый
  пульт; запрос и действия пульта (кроме входа в тему и «Найти настройку») убирают клавиатуру. Всё анимированное при
  `cmpReduceMotion()` — без анимации. Листы — `VoiceLayoutRenderTest` (`build/voice-shots`) и
  `AssistantV2LayoutRenderTest` (`build/assistant-v2-shots`, `kbd-*`).
- **Голосовой ввод, очередь 1 (только распознавание)** — `presentation/v2/screen/voice` (`VoiceAssistantViewModel`, `VoiceAssistantState` — фаза `VoicePhase`, `VoiceAssistantScene` — чистая функция state → тон, подпись, ядро, док; переходы — `VoiceAssistantTransitions.kt`). Макет — `design/features/voice-assistant/VoiceAssistant2.jsx`, вариант 1a «Ядро»; контракт — `tools/voice-test-backend/docs/api-contract.html` (методы 1 и 3). Порт `AssistantVoiceRepository` (`domain/v2/repository`; `availability()`, `refreshAvailability()`, `recognize(request)` — холодный поток одной фразы: подписка начинает запись, отмена подписки — отмена, конец — `VoiceEvent.Final` или `AssistantVoiceException(VoiceFailure, retryAfter)`; перед `Final` может прийти `VoiceEvent.Processing` — запись закончена (кнопкой или паузой на сервере), текст ещё дорабатывается; `stop()`); адаптер над голосовым модулем SDK — в `composeApp` (`AppAssistantVoiceRepository`, см. `composeApp/AGENTS.md`). `VoiceRequest.conversationId` — UUID, один на `VoiceAssistantViewModel` (то есть на открытый экран ассистента), уходит с каждой фразой. Решения — во VM: «Подключаюсь» показывается после 0,3 с и держится не меньше 0,4 с (`starting`), перегрузка — отсчёт `retryAfter` (нет — 3 с), недоступность — перепроверка через 5 / 15 / 60 с (или срок сервера), уход приложения в фон (`AppForegroundProvider.backgroundEntries`) — отмена записи, текст в строку. Микрофон — `PermissionsProvider.isMicrophonePermissionGranted` / `requestMicrophonePermission`: сначала экран-пояснение, отказ — «Открыть настройки», возврат в приложение перепроверяет. `VoiceEvent.Final` несёт дословный `text` и очищенный `cleaned` (адаптер SDK — тот же текст; временный клиент тестового бэкенда в `composeApp` — ответ `Interpret`): в поиск идёт `cleaned`. Фаза «Обрабатываю» (`VoicePhase.Processing`: микрофон со спиннером, ядро BUSY, сказанный текст и шаги) — от «Готово» человека и от `VoiceEvent.Processing` (сервер закончил фразу сам, идёт очистка); сигнала конца записи на `Processing` нет — он по-прежнему только после `voice.stop()`. Если `cleaned` отличается от дословного, «Готово» (`VoicePhase.Done.verbatim`) показывает очистку (`subcomponents/VoiceCleanupText.kt`, макет v1 `Transcript`/`Cleaned`): `voiceCleanupOf` (`VoiceCleanup.kt`, чистая функция) сверяет слова дословного и очищенного текста наибольшей общей подпоследовательностью (регистр, «ё», знаки не различаются; из повторов остаётся последний; словаря паразитов в клиенте нет — что выбросить, решил сервер); выброшенные слова за 350 мс бледнеют до вторичного цвета 55 % (вес 500) и зачёркиваются линией `errorDefault` 2 dp (рисуется по `TextLayoutResult`, `CmpText(onTextLayout)`), держатся 700 мс, затем за 450 мс (`CmpMotion.standardEasing`) на их месте — «очищенный» запрос и под ним мелко зачёркнутый дословный (Paragraph3, 70 %, `testTag` `_voice_verbatim`); метка — «Распознано · очищено −N слов». Совпадают с точностью до регистра и знаков — без очистки; выброшенного нет (только добавлено) — сразу итог; `cmpReduceMotion()` — сразу итог (`firstStage`). Исправление (`TextEntry.verbatim`) показывает «Дословно: …» (`VoiceVerbatim`, макет v2 `editRecognized`). Готовый текст (сказанный, набранный, пример) — эффект `Search(query)` → `onQueryChange` `MountAssistantViewModel` (запись голосового экрана в графе 2.0); найденное сцена «Готово» показывает слотом `results`. Пределы в текстах (тишина, длина фразы) — из `VoiceLimits` сервера. Рисование (`subcomponents/VoiceHud.kt`) — `Canvas` с общими часами `rememberHudTime` (читаются в фазе рисования); `cmpReduceMotion()` — статично. Клавиша Пробел — «говорю» удержанием (`onHoldStart` / `onHoldEnd`): нажатие начинает запись, отпускание — «Готово»; автоповтор нажатия игнорирует VM; работает, только пока фокус на самом экране, а не в поле ввода или на кнопке (`HotkeyFocus` в `VoiceAssistantScreen`); сервер закончил фразу сам — отпускание ничего не делает; кнопка микрофона остаётся нажатием. Защита от случайного нажатия — в `finishSpeaking()` (только «Готово» от человека), константы в `VoiceAssistantViewModel`: раньше `MIN_PHRASE_TIME` = 400 мс от события `Listening` — отмена и подсказка `IdleNotice.TOO_SHORT` / `TOO_SHORT_HOLD`; дольше, но пик уровня за фразу ниже `SILENT_PEAK_LEVEL` = 0,3 — сразу «Ничего не услышал», без сервера; если сервер сообщил речь или прислал текст — фраза не выбрасывается никогда. Уровень в порту — шкала 0..1, её делает адаптер (`composeApp/AGENTS.md`). `testTag`: `mountassistant_voice`, `_voice_verbatim`, `_voice_mic`, `_voice_dock`, `_voice_text`, `_voice_cancel`, `_voice_field`, `_voice_send`, `_voice_field_mic`, `_voice_feed`. Тесты — `VoiceAssistantViewModelTest`, `VoiceCleanupTest`, `VoiceLayoutRenderTest` (кадры очистки — `cleanup-*`; слот `results` — `SearchResultsList`) (jvmTest, листы в `build/voice-shots`), дублёры — `FakeAssistantVoiceRepository`, `FakeVoicePermissions`, `FakeAppLocaleStore` (`testing/v2`), `testFacts`. Сигналы (`VoiceFeedback` / `VoiceFeedbackSettings`, `core/speech`; переключатели читает VM перед каждым сигналом, оба выключены — платформа не вызывается): начало записи — в `record()` **до** `recognize`, с ожиданием конца тона (не дольше `START_CUE_LIMIT` = 400 мс), чтобы тон не попал в запись, проверку пика уровня и на сервер; конец записи — после успешного `voice.stop()` в `stopAndWait()` («Готово» человеком или отпускание клавиши; сервер закончил фразу сам — без него, `VoiceEvent.Processing` сигнала не даёт); «Понял» — `Done` из `VoiceEvent.Final` (набранный текст, пример и «Отправить» распознанного — без сигнала); ошибка — каждый `fail()` (`VoicePhase.Failed`) и `UNAVAILABLE` во время фразы. Без сигнала: отмена, слишком коротко, «Ничего не услышал», предел длины, уход в фон / текст / ленту. Сигналы после начала — `launchReplacing(CUE)` (новый обрывает прежний). Вне очереди 1: команды, подтверждение, код, варианты, слово «Пандора», сигнал «Ждёт ответа».
- **Не проверено на железе**: возвращает ли `getCloneBypassState` итог обхода после переподключения; время первого
  `open(Device)`; автоматический возврат и «до → после» после прошивки; запись настройки при неверном сохранённом PIN.
