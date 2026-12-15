# core/lifecycle

- Область: жизненный цикл **приложения** для слоя ViewModel — `AppLifecycle` (`events: Flow<AppLifecycleEvent>`), события `FOREGROUND` / `BACKGROUND`, Koin-модуль `di/appLifecycleModule` (подключён в `composeApp/App.kt` и `flasherApp/FlasherApp.kt`).
- Платформы: Android — `ProcessLifecycleOwner` (`ON_START`/`ON_STOP`, стартовое состояние не эмитится; зависимость `androidx.lifecycle:lifecycle-process` только в `androidMain`); iOS — `UIApplicationWillEnterForeground`/`DidEnterBackground`; desktop — пока пустой поток.
- Только смена состояния всего приложения (настройки, другое приложение, блокировка). Перекрытие экрана другим экраном приложения — жизненный цикл навигации (UI), сюда не кладём.
- `AppForegroundProvider` (`foregroundReturns: Flow<Unit>` — только переходы фон → передний план; `backgroundEntries: Flow<Unit>` — уходы в фон, desktop их не шлёт) — порт для ViewModel и репозиториев: передаётся в конструктор, реализация `AppLifecycleForegroundProvider` поверх `AppLifecycle`, Koin `single` в `appLifecycleModule`.
- Потребитель `AppLifecycle` — только `AppLifecycleForegroundProvider`. Фичи на `AppLifecycle` напрямую не подписываются (порт — `AppForegroundProvider`) и Compose-эффекты (`LifecycleResumeEffect` и т.п.) для решений VM не используют.
- Потребители `AppForegroundProvider` — `ScanDeviceViewModel` и `VoiceAssistantViewModel` (`feature/mount-assistant-v2`: уход в фон останавливает запись голоса) (подписка из `onStart()` на всю жизнь VM); в unit-тестах — фейк порта с `MutableSharedFlow<Unit>` (пример — `ScanDeviceViewModelTest`), Koin не нужен.
