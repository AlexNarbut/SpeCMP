package ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor

import kotlin.time.Duration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.programModeBlockers
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.layout.PaneWidthStore
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.domain.repository.LocalConfigurationsRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ServicePin
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.DisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.platform.SettingsFilePickResult
import ru.alarmtrade.specmp.feature.device.presentation.core.platform.SettingsFileSaveResult
import ru.alarmtrade.specmp.feature.device.presentation.core.platform.settingsFileName
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.ProgramModeBlockState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.disarmFrom
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel
import ru.alarmtrade.specmp.feature.device.settings.domain.model.CanCodeSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.Setting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingValue
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsMismatchException
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSearchHit
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSection
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsWrongPinException
import ru.alarmtrade.specmp.feature.device.settings.domain.model.capabilities
import ru.alarmtrade.specmp.feature.device.settings.domain.model.deviceNameOrNull
import ru.alarmtrade.specmp.feature.device.settings.domain.model.diffTo
import ru.alarmtrade.specmp.feature.device.settings.domain.model.findNode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.pathTo
import ru.alarmtrade.specmp.feature.device.settings.domain.model.replace
import ru.alarmtrade.specmp.feature.device.settings.domain.model.reusing
import ru.alarmtrade.specmp.feature.device.settings.domain.model.search
import ru.alarmtrade.specmp.feature.device.settings.domain.model.settings
import ru.alarmtrade.specmp.feature.device.settings.domain.repository.DeviceSettingsRepository
import ru.alarmtrade.specmp.feature.device.settings.domain.service.DeviceSettingsSessionController
import ru.alarmtrade.specmp.feature.device.settings.domain.service.DeviceSettingsWrites
import ru.alarmtrade.specmp.feature.device.settings.domain.service.SettingsWrite
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.model.SettingsError
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.model.opensEditor
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleDeviceFilter
import ru.alarmtrade.specmp.feature.vehicle.domain.repository.VehicleCatalogRepository

/**
 * Изменённые — пересечение `unsavedIds` SDK с отличающимися от снимка «как было» ([SettingsChangeTracker]). Одна VM:
 * правки, запись, сброс, загрузка и сохранение идут через одну сессию SDK под общим `executeWithProceedLock`.
 */
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
internal class DeviceSettingsViewModel(
    private val source: SettingsSource,
    private val options: SettingsEditorOptions,
    private val repository: DeviceSettingsRepository,
    private val sessions: DeviceSettingsSessionController,
    private val writes: DeviceSettingsWrites,
    private val localConfigurations: LocalConfigurationsRepository,
    private val paneWidths: PaneWidthStore,
    private val carsRepository: VehicleCatalogRepository,
    deviceSession: DeviceSession,
    private val disarm: DisarmRepository,
    private val pinCooldown: ServicePinCooldown,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<DeviceSettingsState, DeviceSettingsEffect>(
    deviceSession,
    initialSettingsState(source, options, paneWidths.widthsDp.value.getValueIfSuccess()?.get(TREE_PANE)),
) {

    private val followsDevice = source.capabilities.followsDeviceConnection

    // Перечитывание в SDK отменой не прерывается: следующее ждёт, пока доработает прежнее, а не идёт с ним наперегонки.
    private val sessionRead = Mutex()

    // Блок перечитывается на каждое (пере)подключение (живёт всю жизнь VM); конфигурация/файл — одно чтение.
    override suspend fun IntentScope.onStart() {
        if (options.savedNotice) postSideEffect(DeviceSettingsEffect.SavedNotice)
        connectedDeviceName.collectIntoState { copy(connectedDeviceName = it) }
        connectedUnit.collectIntoState { copy(unit = it) }
        searchResults().collectIntoState { (query, hits) -> copy(searchQuery = query, searchHits = hits) }
        pinCooldown.lockedFor(select { (dialog as? SettingsDialog.Pin)?.systemId })
            .collectIntoState { lock -> withPinLock(lock) }
        if (followsDevice) onEachDeviceReady(::onDeviceReady) else load()
    }

    private fun searchResults(): Flow<Pair<String, List<SettingsSearchHit>>> =
        combine(select { searchInput }, select { menu.content }) { query, root -> query to root }
            .debounce(SEARCH_DEBOUNCE_MILLIS)
            .mapLatest { (query, root) -> query to root?.let { search(it, query) }.orEmpty() }
            .flowOn(dispatchers.default)

    private suspend fun search(root: SettingsSection, query: String): List<SettingsSearchHit> {
        if (query.isBlank()) return emptyList()
        val nameMatches = when (
            val response = withContext(dispatchers.io) {
                repository.search(source, query.trim())
            }
        ) {
            is Response.Success -> response.value

            is Response.Error -> {
                logger.w(response.exception) { "Settings search failed, local search only: ${response.message}" }
                emptyList()
            }
        }
        return root.search(query, nameMatches)
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce { copy(header = SettingsHeader(device.systemName, device.systemId, device.can?.code)) }
        load()
    }

    private suspend fun load() = subIntent {
        readMenu()
        if (currentState.menu !is LCEState.Content) return@subIntent
        openPendingFocus()
        val pending = currentState.pendingLoad ?: return@subIntent
        reduce { copy(pendingLoad = null) }
        requestLoad(pending, closeAfter = false)
    }

    /** [discardUnsaved] — сессия закрывается без сохранения: несохранённые правки пропадают, в источник не пишется. */
    private suspend fun readMenu(discardUnsaved: Boolean = false) = subIntent {
        executeWithProceedLock(needSkipAnother = false) {
            cancelLaunched(REREAD)
            discardPreview()
            if (discardUnsaved) {
                withContext(dispatchers.io) { repository.close(source) }
                    .onError { logger.w(it) { "Failed to discard the settings session" } }
            }
            reduce { withMenuLoading() }
            when (val response = withContext(dispatchers.io) { repository.open(source, reload = true) }) {
                is Response.Error -> {
                    logger.w(response.exception) { "Settings menu read failed: ${response.message}" }
                    reduce { copy(menu = LCEState.Error(SettingsError.from(response.exception))) }
                }

                is Response.Success -> {
                    val root = response.value
                    updateChanges { withBaseline(root) }
                    showMenu(root)
                }
            }
        }
    }

    fun onRetry() {
        work { load() }
    }

    fun onValueChange(settingId: Int, value: SettingValue) {
        work { applyValue(settingId, value) }
    }

    /**
     * Правка видна сразу: в меню подставляется настройка из ответа SDK. Соседние настройки, которые SDK поменял
     * вместе с ней, приходят отложенным перечитыванием — одним после серии правок.
     */
    private suspend fun applyValue(settingId: Int, value: SettingValue) = subIntent {
        executeWithProceedLock(needSkipAnother = false) {
            // Идущее перечитывание с новой правкой не согласовано — его результат не нужен.
            cancelLaunched(REREAD)
            when (val response = withContext(dispatchers.io) { repository.setValue(source, settingId, value) }) {
                is Response.Error -> {
                    logger.w(response.exception) { "Setting $settingId change failed: ${response.message}" }
                    postSideEffect(DeviceSettingsEffect.SetValueFailed)
                }

                is Response.Success -> currentRoot()?.let { current ->
                    showMenu(withContext(dispatchers.default) { current.replace(response.value) }, outdated = true)
                }
            }
            if (currentState.menuOutdated) scheduleReread()
        }
    }

    private fun scheduleReread() {
        work(REREAD) {
            delay(REREAD_DELAY_MILLIS)
            val session = readSession()
            executeWithProceedLock(needSkipAnother = false) { showSession(session) }
        }
    }

    /** Операция с источником видит меню целиком: отложенное перечитывание она не ждёт, а выполняет сама. */
    private suspend fun withFreshMenu(block: suspend () -> Unit) {
        executeWithProceedLock(needSkipAnother = false) {
            if (currentState.menuOutdated) {
                cancelLaunched(REREAD)
                showSession(readSession())
            }
            block()
        }
    }

    /** Меню из кэша сессии SDK, без опроса блока. */
    private suspend fun readSession(): SettingsSection? = when (
        val response = sessionRead.withLock {
            withContext(dispatchers.io) { repository.open(source, reload = false) }
        }
    ) {
        is Response.Success -> response.value

        is Response.Error -> {
            logger.w(response.exception) { "Settings menu reread failed: ${response.message}" }
            null
        }
    }

    /** Не перечиталось — остаётся меню с правкой. Неизменённые узлы — из текущего меню: их строки не перерисуются. */
    private suspend fun showSession(session: SettingsSection?) = subIntent {
        val current = currentRoot()
        if (session == null || current == null) {
            reduce { copy(menuOutdated = false) }
        } else {
            showMenu(withContext(dispatchers.default) { session.reusing(current) })
        }
    }

    fun onSettingClick(settingId: Int) {
        intent {
            val setting = currentRoot()?.findNode(settingId) as? Setting ?: return@intent
            if (!setting.opensEditor) return@intent
            if (setting is CanCodeSetting && currentState.header?.singleCanCode != null) {
                reduce { copy(dialog = SettingsDialog.SingleCanFirmware) }
                return@intent
            }
            val original = currentState.changes.original(settingId) ?: setting.value
            reduce { copy(editing = EditingSetting(setting, original = original, draft = setting.value)) }
        }
    }

    fun onDraftChange(draft: SettingValue) {
        intent {
            reduce { withDraft(draft) }
        }
    }

    fun onCarSearch() {
        intent {
            val editing = currentState.editing ?: return@intent
            val code = (editing.draft as? SettingValue.Can)?.value?.code ?: return@intent
            if (!editing.canApply) return@intent
            reduce { copy(editing = editing.copy(carSearch = LCEState.Loading)) }
            val response = withContext(dispatchers.io) { carsRepository.findByCanCode(code, vehicleDevice()) }
            reduce { withCarSearch(code, response) }
        }
    }

    fun onCarPick(carId: Int) {
        intent {
            reduce { withCarPicked(carId) }
        }
    }

    fun onVehiclePickerOpen() {
        intent {
            if (currentState.editing?.draft is SettingValue.Can) reduce { copy(vehiclePicker = true) }
        }
    }

    fun onVehiclePickerClose() {
        intent {
            reduce { copy(vehiclePicker = false) }
        }
    }

    fun onCarPicked(car: CarSummary) {
        intent {
            reduce { withCatalogCar(car) }
        }
    }

    fun onEditReset() {
        intent {
            reduce { copy(editing = editing?.let { it.copy(draft = it.original) }) }
        }
    }

    fun onEditApply() {
        intent {
            val editing = currentState.editing ?: return@intent
            if (!editing.canApply) return@intent
            reduce { copy(editing = null) }
            if (editing.draft != editing.setting.value) onValueChange(editing.setting.id, editing.draft)
        }
    }

    fun onEditDismiss() {
        intent {
            reduce { copy(editing = null) }
        }
    }

    fun onDescriptionClick(nodeId: Int) {
        intent {
            val node = currentRoot()?.findNode(nodeId) ?: return@intent
            reduce { copy(dialog = SettingsDialog.Description(node)) }
        }
    }

    fun onDialogDismiss() {
        intent {
            reduce { if (dialog.keepsOnDismiss()) this else copy(dialog = null) }
        }
    }

    /** Снято с охраны — запись или сброс повторяются сами: остались другие причины — диалог вернётся с ними. */
    fun onBlockDisarm() {
        work {
            val blocked = currentState.dialog as? SettingsDialog.Blocked ?: return@work
            val disarmed = disarm.disarmFrom(blocked.block, dispatchers) { next ->
                reduce { copy(dialog = next?.let { blocked.copy(block = it) }) }
            }
            if (!disarmed) return@work
            when (val action = blocked.action) {
                is BlockedSettingsAction.Write -> write(action.exitTo)
                BlockedSettingsAction.Reset -> reset()
            }
        }
    }

    private fun SettingsDialog?.keepsOnDismiss(): Boolean = when (this) {
        is SettingsDialog.Blocked -> block.disarming
        is SettingsDialog.Pin -> pin.sending
        else -> false
    }

    /** PIN сохраняется в сессии блока, затем запись или сброс повторяются сами. */
    fun onPinSubmit(pin: String) {
        intent {
            val prompt = currentState.dialog as? SettingsDialog.Pin ?: return@intent
            if (prompt.pin.sending) return@intent
            val servicePin = ServicePin.parseOrNull(pin) ?: return@intent
            if (pinCooldown.remainingNow(prompt.systemId) > Duration.ZERO) return@intent
            reduce { withPinSending(true) }
            val job = work {
                try {
                    when (val saved = withContext(dispatchers.io) { deviceSession.setServicePin(servicePin) }) {
                        is Response.Error -> showFailure(saved, prompt.action)
                        is Response.Success -> repeat(prompt.action)
                    }
                } finally {
                    reduce { withPinSending(false) }
                }
            }
            if (job == null) reduce { copy(dialog = null) }
        }
    }

    private suspend fun repeat(action: BlockedSettingsAction) = when (action) {
        is BlockedSettingsAction.Write -> write(action.exitTo)
        BlockedSettingsAction.Reset -> reset()
    }

    /** Отказ блока войти в режим программирования — диалог причин или PIN вместо ошибки записи или сброса. */
    private suspend fun showFailure(error: Response.Error, action: BlockedSettingsAction) = subIntent {
        val blockers = error.exception.programModeBlockers
        val systemId = currentState.header?.deviceId
        when {
            blockers != null -> reduce {
                copy(dialog = SettingsDialog.Blocked(ProgramModeBlockState(blockers), action))
            }

            error.exception is SettingsWrongPinException && systemId != null -> showPin(action, systemId)

            else -> {
                logger.w(error.exception) { "Settings $action failed: ${error.message}" }
                val failed = when (action) {
                    is BlockedSettingsAction.Write -> SettingsDialog.WriteError
                    BlockedSettingsAction.Reset -> SettingsDialog.ResetError
                }
                reduce { copy(dialog = failed) }
            }
        }
    }

    /** Повторный неверный PIN (диалог уже открыт) — блокировка ввода, как у входа в режим программирования. */
    private suspend fun showPin(action: BlockedSettingsAction, systemId: Long) = subIntent {
        val previous = currentState.dialog as? SettingsDialog.Pin
        if (previous != null) pinCooldown.start(systemId)
        val wrongCount = (previous?.pin?.wrongCount ?: 0) + if (previous != null) 1 else 0
        reduce {
            val pin = ServicePinDialogState(
                wrong = wrongCount > 0,
                wrongCount = wrongCount,
                lockedFor = (dialog as? SettingsDialog.Pin)?.pin?.lockedFor,
            )
            copy(dialog = SettingsDialog.Pin(action, systemId, pin))
        }
    }

    fun onTreeWidthChange(widthDp: Int) {
        intent {
            reduce { copy(treeWidthDp = widthDp) }
            withContext(dispatchers.io) { paneWidths.setWidthDp(TREE_PANE, widthDp) }
                .onError { logger.w(it) { "Tree width was not saved" } }
        }
    }

    fun onSearchQueryChange(query: String) {
        intent {
            reduce { copy(searchInput = query) }
        }
    }

    fun onExitRequest(target: ExitTarget = ExitTarget.BACK) {
        intent {
            val dialog = currentState.exitDialog(target)
            reduce { copy(dialog = dialog) }
            if (dialog == null) postSideEffect(DeviceSettingsEffect.Exit(target))
        }
    }

    fun onSingleCanUpdate() {
        onExitRequest(ExitTarget.FIRMWARE_UPDATE)
    }

    fun onExitDiscard() {
        intent {
            val target = takeExitTarget() ?: return@intent
            postSideEffect(DeviceSettingsEffect.Exit(target))
        }
    }

    /** Диалог выхода забирается сразу: повторный тап его уже не застанет и не запишет/не выйдет второй раз. */
    private suspend fun takeExitTarget(): ExitTarget? = subIntent {
        val target = currentState.dialog.exitTarget() ?: return@subIntent null
        reduce { copy(dialog = null) }
        return@subIntent target
    }

    fun onWrite() {
        work { write(exitTo = null) }
    }

    fun onExitWrite() {
        intent {
            val target = takeExitTarget() ?: return@intent
            work { write(exitTo = target) }
        }
    }

    // Следом за правками в очереди (не пропуск): запись не должна теряться, пока применяется значение.
    private suspend fun write(exitTo: ExitTarget?) = subIntent {
        withFreshMenu {
            val count = currentState.changedCount
            if (count == 0 && exitTo == null) return@withFreshMenu
            // До записи: после неё отметки «изменено» сбрасываются.
            val changedNames = currentRoot()?.let { root ->
                currentState.changedIds.mapNotNull { root.findNode(it)?.name }
            }
            val error = saveToSource { state, inProgress -> state.copy(isWriting = inProgress) }
            if (error != null) {
                showFailure(error, BlockedSettingsAction.Write(exitTo))
                return@withFreshMenu
            }
            reduce { copy(dialog = null) }
            if (!changedNames.isNullOrEmpty()) writes.record(SettingsWrite(source, changedNames))
            postSideEffect(DeviceSettingsEffect.Written(count))
            exitTo?.let { postSideEffect(DeviceSettingsEffect.Exit(it)) }
        }
    }

    private suspend fun saveToSource(
        progress: (DeviceSettingsState, Boolean) -> DeviceSettingsState,
    ): Response.Error? = subIntent {
        // Окно PIN остаётся открытым на время повтора: следующий неверный PIN — повторная попытка, а не первая.
        reduce { progress(this, true).copy(dialog = dialog as? SettingsDialog.Pin) }
        val response = try {
            withContext(dispatchers.io) { repository.save(source) }
        } finally {
            reduce { progress(this, false) }
        }
        if (response is Response.Success) commit()
        return@subIntent response as? Response.Error
    }

    private suspend fun commit() = subIntent {
        val root = currentRoot()
        updateChanges { (if (root != null) withBaseline(root) else this).withoutLoaded() }
        refreshChanged()
    }

    private suspend fun openPendingFocus() = subIntent {
        val root = currentRoot() ?: return@subIntent
        val focus = currentState.pendingFocus
        val loadMenu = currentState.pendingLoadMenu
        reduce { copy(pendingFocus = null, pendingLoadMenu = false) }
        val path = focus?.let { root.pathTo(it) }
        if (path != null) postSideEffect(DeviceSettingsEffect.OpenSection(path.map { it.id }))
        if (loadMenu && source == SettingsSource.Device) reduce { copy(dialog = SettingsDialog.LoadSources) }
    }

    fun onLoadRequest() {
        intent {
            if (source != SettingsSource.Device || currentRoot() == null) return@intent
            reduce { copy(dialog = SettingsDialog.LoadSources) }
        }
    }

    fun onLoadSourcePick(kind: LoadSourceKind) {
        intent {
            val deviceName = deviceModel() ?: return@intent
            reduce { copy(dialog = null) }
            when (kind) {
                LoadSourceKind.MINE, LoadSourceKind.CLOUD -> reduce { withConfigurationPicker(kind, deviceName) }
                LoadSourceKind.FILE -> postSideEffect(DeviceSettingsEffect.PickFile)
                LoadSourceKind.DEFAULTS -> requestLoad(SettingsSource.Defaults(deviceName), closeAfter = true)
            }
        }
    }

    fun onConfigurationPicked(picked: SettingsSource) {
        intent {
            reduce { copy(configurationPicker = null) }
            requestLoad(picked, closeAfter = true)
        }
    }

    fun onConfigurationPickerClose() {
        intent {
            reduce { copy(configurationPicker = null) }
        }
    }

    fun onFilePicked(result: SettingsFilePickResult) {
        intent {
            when (result) {
                is SettingsFilePickResult.Picked -> {
                    val deviceName = deviceModel() ?: return@intent
                    requestLoad(
                        SettingsSource.File(result.path, deviceName, name = result.name, inPlace = result.inPlace),
                        closeAfter = true,
                    )
                }

                SettingsFilePickResult.Failed -> reduce { copy(dialog = SettingsDialog.LoadError(LoadErrorKind.FILE)) }

                SettingsFilePickResult.Cancelled -> Unit
            }
        }
    }

    private suspend fun requestLoad(from: SettingsSource, closeAfter: Boolean) = subIntent {
        val deviceName = deviceModel() ?: return@subIntent
        val sourceDeviceName = from.deviceNameOrNull
        if (sourceDeviceName != null && !sourceDeviceName.equals(deviceName, ignoreCase = true)) {
            reduce {
                copy(
                    dialog = SettingsDialog.ModelMismatch(
                        from,
                        sourceDeviceName,
                        deviceName,
                        forWrite = false,
                        closeAfter = closeAfter,
                    ),
                )
            }
            return@subIntent
        }
        startPreview(from, closeAfter, notStarted = null)
    }

    /**
     * «Сравниваем…» — сразу, работа — в очереди за правками (не пропуск: иначе выбор, пока применяется значение, молча
     * терялся). Без связи работа не стартует — показываем [notStarted].
     */
    private suspend fun startPreview(from: SettingsSource, closeAfter: Boolean, notStarted: DiffState?) = subIntent {
        if (currentState.diff is DiffState.Busy) return@subIntent
        reduce { copy(diff = DiffState.Busy(from.displayTitle), dialog = null) }
        work { preview(from, closeAfter) } ?: reduce { copy(diff = notStarted) }
    }

    fun onMismatchContinue() {
        intent {
            val dialog = currentState.dialog as? SettingsDialog.ModelMismatch ?: return@intent
            reduce { copy(dialog = null) }
            if (dialog.forWrite) {
                postSideEffect(DeviceSettingsEffect.WriteToDevice(source))
            } else {
                startPreview(dialog.source, dialog.closeAfter, notStarted = null)
            }
        }
    }

    fun onDiffRetry() {
        intent {
            val error = currentState.diff as? DiffState.Error ?: return@intent
            startPreview(error.from, error.closeAfter, notStarted = error)
        }
    }

    /** «Сравниваем…» снимается и при отмене (обрыв связи, в т.ч. пока работа ждёт lock) и раннем выходе. */
    private suspend fun preview(from: SettingsSource, closeAfter: Boolean) = subIntent {
        try {
            withFreshMenu { previewLocked(from, closeAfter) }
        } finally {
            reduce { if (diff is DiffState.Busy) copy(diff = null) else this }
        }
    }

    private suspend fun previewLocked(from: SettingsSource, closeAfter: Boolean) = subIntent {
        val deviceName = deviceModel() ?: return@subIntent
        val current = currentRoot() ?: return@subIntent
        val title = from.displayTitle
        discardPreview()
        val snapshot = withContext(dispatchers.io) { repository.snapshot(from, deviceName, sizeReference = source) }
        if (closeAfter && from != source) {
            withContext(dispatchers.io) {
                repository.close(from).onError { logger.w(it) { "Failed to close the source session" } }
            }
        }
        val next = (snapshot as? Response.Success)?.let {
            withContext(dispatchers.io) { repository.open(it.value, reload = true) }
        }
        if (snapshot !is Response.Success || next !is Response.Success) {
            (snapshot as? Response.Error)?.let {
                logger.w(it.exception) { "Configuration snapshot failed: ${it.message}" }
            }
            (next as? Response.Error)?.let { logger.w(it.exception) { "Configuration read failed: ${it.message}" } }
            (snapshot as? Response.Success)?.let { sessions.discardSnapshot(it.value) }
            val mismatch = (snapshot as? Response.Error)?.exception is SettingsMismatchException
            reduce {
                if (mismatch) {
                    copy(diff = null, dialog = SettingsDialog.LoadError(LoadErrorKind.MISMATCH))
                } else {
                    withPreviewFailed(from, closeAfter)
                }
            }
            return@subIntent
        }
        val diff = withContext(dispatchers.default) { current.diffTo(next.value) }
        reduce {
            copy(previewSnapshot = snapshot.value, diff = DiffState.Ready(title, diff, pendingChanges = changedCount))
        }
    }

    fun onDiffConfirm() {
        val ready = currentState.diff as? DiffState.Ready ?: return
        // Снимок забирается и флаг ставится уже в запущенной работе: без связи work не стартует — сравнение остаётся.
        work {
            val snapshot = currentState.previewSnapshot ?: return@work
            reduce { copy(previewSnapshot = null) }
            apply(snapshot, ready.diff.total)
        }
    }

    /** Флаг и снимок снимаются в finally: работу с блоком отменяет обрыв связи (в т.ч. пока ждёт lock). */
    private suspend fun apply(snapshot: SettingsSource.File, total: Int) = subIntent {
        reduce { copy(diff = null, isApplying = true) }
        try {
            withFreshMenu { copyIntoSource(snapshot, total) }
        } finally {
            sessions.discardSnapshot(snapshot)
            reduce { copy(isApplying = false) }
        }
    }

    private suspend fun copyIntoSource(snapshot: SettingsSource.File, total: Int) = subIntent {
        val response = withContext(dispatchers.io) {
            repository.copy(from = snapshot, to = source, saveChanges = false)
        }
        when (response) {
            is Response.Error -> {
                logger.w(response.exception) { "Configuration load failed: ${response.message}" }
                val kind = if (response.exception is SettingsMismatchException) {
                    LoadErrorKind.MISMATCH
                } else {
                    LoadErrorKind.OTHER
                }
                reduce { copy(dialog = SettingsDialog.LoadError(kind)) }
            }

            is Response.Success -> {
                val current = currentRoot()
                val reread = withContext(dispatchers.io) { repository.open(source, reload = false) }.getValueIfSuccess()
                val root = reread ?: response.value
                updateChanges { withLoaded(root) }
                showMenu(current?.let { root.reusing(it) } ?: root)
                postSideEffect(DeviceSettingsEffect.Loaded(total))
            }
        }
    }

    fun onDiffDismiss() {
        intent {
            reduce { copy(diff = null) }
            discardPreview()
        }
    }

    /** Снимок удаляет репозиторий в фоне приложения: удаление переживает уход с экрана. */
    private suspend fun discardPreview() = subIntent {
        val snapshot = currentState.previewSnapshot ?: return@subIntent
        reduce { copy(previewSnapshot = null) }
        sessions.discardSnapshot(snapshot)
    }

    fun onBarAction() {
        val bar = currentState.bar?.takeIf { it.enabled } ?: return
        when (bar.main) {
            BarMain.WRITE -> onWrite()
            BarMain.SAVE -> onSaveBarAction()
            BarMain.SAVE_TO_MINE -> onSaveToMineRequest()
        }
    }

    private fun onSaveBarAction() {
        intent {
            when {
                !currentState.showWriteToDevice -> onSaveRequest(exitAfter = false)
                currentState.changedCount > 0 -> reduce { copy(dialog = SettingsDialog.SaveAndWrite(form = null)) }
                else -> reduce { copy(dialog = SettingsDialog.WriteUnchanged) }
            }
        }
    }

    fun onSaveChoice(thenWrite: Boolean) {
        intent {
            val dialog = currentState.dialog as? SettingsDialog.SaveAndWrite ?: return@intent
            reduce { copy(dialog = null) }
            val form = dialog.form
            if (form == null) onSaveRequest(exitAfter = false, thenWrite) else saving { saveToMine(form, thenWrite) }
        }
    }

    fun onWriteUnchangedConfirm() {
        intent {
            if (currentState.dialog != SettingsDialog.WriteUnchanged) return@intent
            reduce { copy(dialog = null) }
            requestWrite()
        }
    }

    fun onDiscardRequest() {
        intent {
            if (currentState.changedCount == 0 || currentRoot() == null) return@intent
            reduce { copy(dialog = SettingsDialog.DiscardChanges) }
        }
    }

    fun onDiscardConfirm() {
        intent {
            if (currentState.dialog != SettingsDialog.DiscardChanges) return@intent
            reduce { copy(dialog = null) }
            work { readMenu(discardUnsaved = true) }
        }
    }

    fun onSaveToRequest(exitAfter: Boolean = false) {
        intent {
            if (currentRoot() == null) return@intent
            reduce { copy(dialog = SettingsDialog.SaveTargets(exitAfter)) }
        }
    }

    fun onSaveTargetPick(target: SaveTarget) {
        intent {
            val exitAfter = (currentState.dialog as? SettingsDialog.SaveTargets)?.exitAfter ?: false
            val deviceName = deviceModel() ?: return@intent
            reduce { copy(dialog = null) }
            when (target) {
                SaveTarget.MINE -> {
                    val form = SaveForm(source.defaultConfigurationName(), "", deviceName, exitAfter)
                    reduce { copy(saveForm = form) }
                }

                SaveTarget.FILE -> saving { exportFile(exitAfter) }
            }
        }
    }

    fun onSaveToMineRequest(exitAfter: Boolean = false) {
        intent {
            val deviceName = deviceModel() ?: return@intent
            val form = SaveForm(source.defaultConfigurationName(), "", deviceName, exitAfter)
            reduce { copy(saveForm = form) }
        }
    }

    fun onExportRequest() {
        intent {
            saving { exportFile(exitAfter = false) }
        }
    }

    fun onSaveFormChange(name: String, description: String) {
        intent {
            reduce { withSaveForm(name, description) }
        }
    }

    fun onSaveFormDismiss() {
        intent {
            reduce { copy(saveForm = null) }
        }
    }

    fun onSaveFormSubmit() {
        intent {
            val form = currentState.saveForm ?: return@intent
            if (form.name.isBlank()) return@intent
            reduce { copy(saveForm = null) }
            if (offersWrite(form)) {
                reduce { copy(dialog = SettingsDialog.SaveAndWrite(form)) }
            } else {
                saving { saveToMine(form) }
            }
        }
    }

    private suspend fun saveToMine(form: SaveForm, thenWrite: Boolean = false) = subIntent {
        withFreshMenu {
            reduce { copy(isSaving = true, dialog = null) }
            val response = try {
                withContext(dispatchers.io) {
                    localConfigurations.create(
                        form.name.trim(),
                        form.description.trim(),
                        form.deviceName,
                        from = source,
                    )
                }
            } finally {
                reduce { copy(isSaving = false) }
            }
            when (response) {
                is Response.Error -> {
                    logger.w(response.exception) { "Save to configurations failed: ${response.message}" }
                    reduce { copy(dialog = SettingsDialog.SaveError(SaveRetry.Mine(form, thenWrite))) }
                }

                is Response.Success -> {
                    val switchTo = savesAsNew() && !form.exitAfter && !form.asCopy
                    if (savesAsNew()) commit()
                    postSideEffect(DeviceSettingsEffect.SavedToMine(response.value, switchTo, thenWrite))
                    if (form.exitAfter) postSideEffect(DeviceSettingsEffect.Exit(ExitTarget.BACK))
                }
            }
        }
    }

    private suspend fun exportFile(exitAfter: Boolean) = subIntent {
        withFreshMenu {
            val deviceName = deviceModel() ?: return@withFreshMenu
            reduce { copy(isSaving = true, dialog = null) }
            try {
                when (val response = withContext(dispatchers.io) { repository.snapshot(source, deviceName) }) {
                    is Response.Error -> {
                        logger.w(response.exception) { "Settings export failed: ${response.message}" }
                        reduce { copy(dialog = SettingsDialog.SaveError(SaveRetry.File)) }
                    }

                    is Response.Success -> {
                        reduce { copy(pendingExport = PendingExport(response.value, exitAfter)) }
                        val fileName = settingsFileName(deviceName, source.exportTitle(currentState.header))
                        postSideEffect(DeviceSettingsEffect.ExportFile(response.value.path, fileName))
                    }
                }
            } finally {
                // Снимок отдан системному сохранению — флаг снимет onFileExported; иначе (ошибка, отмена) — здесь.
                if (currentState.pendingExport == null) reduce { copy(isSaving = false) }
            }
        }
    }

    fun onFileExported(result: SettingsFileSaveResult) {
        intent {
            val done = currentState.pendingExport ?: return@intent
            reduce { copy(pendingExport = null, isSaving = false) }
            sessions.discardSnapshot(done.snapshot)
            when (result) {
                is SettingsFileSaveResult.Saved -> {
                    if (savesAsNew()) commit()
                    postSideEffect(DeviceSettingsEffect.FileSaved(result.name))
                    if (done.exitAfter) postSideEffect(DeviceSettingsEffect.Exit(ExitTarget.BACK))
                }

                SettingsFileSaveResult.Failed -> reduce { copy(dialog = SettingsDialog.SaveError(SaveRetry.File)) }

                SettingsFileSaveResult.Cancelled -> Unit
            }
        }
    }

    fun onSaveRequest(exitAfter: Boolean, thenWrite: Boolean = false) {
        intent {
            if (!currentState.source.canSave || source == SettingsSource.Device) return@intent
            if (source is SettingsSource.File) {
                reduce { copy(dialog = SettingsDialog.OverwriteConfirm(exitAfter, thenWrite)) }
            } else {
                saving { saveSource(exitAfter, thenWrite) }
            }
        }
    }

    fun onOverwriteConfirm() {
        intent {
            val dialog = currentState.dialog as? SettingsDialog.OverwriteConfirm ?: return@intent
            reduce { copy(dialog = null) }
            saving { saveSource(dialog.exitAfter, dialog.thenWrite) }
        }
    }

    private suspend fun saveSource(exitAfter: Boolean, thenWrite: Boolean) = subIntent {
        withFreshMenu {
            val error = saveToSource { state, inProgress -> state.copy(isSaving = inProgress) }
            if (error != null) {
                logger.w(error.exception) { "Settings save failed: ${error.message}" }
                reduce { copy(dialog = SettingsDialog.SaveError(SaveRetry.Source(exitAfter, thenWrite))) }
                return@withFreshMenu
            }
            postSideEffect(DeviceSettingsEffect.Saved)
            if (exitAfter) postSideEffect(DeviceSettingsEffect.Exit(ExitTarget.BACK))
            if (thenWrite) requestWrite()
        }
    }

    fun onSaveRetry() {
        intent {
            val retry = (currentState.dialog as? SettingsDialog.SaveError)?.retry ?: return@intent
            reduce { copy(dialog = null) }
            when (retry) {
                is SaveRetry.Mine -> saving { saveToMine(retry.form, retry.thenWrite) }
                SaveRetry.File -> saving { exportFile(exitAfter = false) }
                is SaveRetry.Source -> saving { saveSource(retry.exitAfter, retry.thenWrite) }
                SaveRetry.Replace -> work { replaceFromUnit() }
            }
        }
    }

    fun onExitSave() {
        intent {
            reduce { copy(dialog = null) }
            when (currentState.barAction) {
                BarAction.SAVE -> onSaveRequest(exitAfter = true)
                BarAction.SAVE_AS -> onSaveToMineRequest(exitAfter = true)
                BarAction.WRITE -> onSaveToRequest(exitAfter = true)
            }
        }
    }

    fun onCopyRequest(name: String) {
        intent {
            val deviceName = deviceModel() ?: return@intent
            saving {
                saveToMine(SaveForm(name.take(LocalConfiguration.NAME_MAX_LENGTH), "", deviceName, asCopy = true))
            }
        }
    }

    private suspend fun requestWrite() = subIntent {
        val connected = currentDevice?.systemName ?: return@subIntent
        val model = source.deviceNameOrNull
        if (model != null && !model.equals(connected, ignoreCase = true)) {
            val dialog = SettingsDialog.ModelMismatch(source, model, connected, forWrite = true)
            reduce { copy(dialog = dialog) }
        } else {
            postSideEffect(DeviceSettingsEffect.WriteToDevice(source))
        }
    }

    fun onReplaceFromUnitRequest() {
        intent {
            if (currentState.unitReplace != UnitReplace.AVAILABLE || currentRoot() == null) return@intent
            val dialog = if (currentState.changedCount > 0) {
                SettingsDialog.DiscardBeforeReplace
            } else {
                SettingsDialog.ReplaceConfirm
            }
            reduce { copy(dialog = dialog) }
        }
    }

    fun onReplaceDiscardConfirm() {
        intent {
            if (currentState.dialog != SettingsDialog.DiscardBeforeReplace) return@intent
            reduce { copy(dialog = null) }
            work {
                readMenu(discardUnsaved = true)
                if (currentRoot() != null) reduce { copy(dialog = SettingsDialog.ReplaceConfirm) }
            }
        }
    }

    fun onReplaceConfirm() {
        intent {
            val dialog = currentState.dialog
            if (dialog != SettingsDialog.ReplaceConfirm && dialog != SettingsDialog.ReplaceReadError) return@intent
            reduce { copy(dialog = null) }
            work { replaceFromUnit() }
        }
    }

    /**
     * Настройки блока читаются из устройства заново (не из сессии редактора блока), записываются в эту конфигурацию,
     * затем меню перечитывается из хранилища; несохранённые правки к этому моменту уже отменены.
     */
    private suspend fun replaceFromUnit() = subIntent {
        val target = source as? SettingsSource.LocalConfiguration ?: return@subIntent
        if (currentState.unitReplace != UnitReplace.AVAILABLE || currentState.isReplacing) return@subIntent
        val unit = currentState.unit ?: return@subIntent
        reduce { copy(isReplacing = true) }
        val failure = try {
            replaceWithUnitSettings(target, unit.deviceName)
        } finally {
            reduce { copy(isReplacing = false) }
        }
        if (failure != null) {
            reduce { copy(dialog = failure) }
            return@subIntent
        }
        readMenu(discardUnsaved = true)
        postSideEffect(DeviceSettingsEffect.ReplacedFromUnit)
    }

    /** `null` — заменено; иначе — диалог ошибки (чтение блока или запись в конфигурацию). */
    private suspend fun replaceWithUnitSettings(
        target: SettingsSource.LocalConfiguration,
        deviceName: String,
    ): SettingsDialog? {
        val snapshot = when (val read = withContext(dispatchers.io) { repository.readDevice(deviceName) }) {
            is Response.Success -> read.value

            is Response.Error -> {
                logger.w(read.exception) { "Unit settings read failed: ${read.message}" }
                return SettingsDialog.ReplaceReadError
            }
        }
        val replaced = try {
            withContext(dispatchers.io) { localConfigurations.replaceSettings(target, from = snapshot) }
        } finally {
            sessions.discardSnapshot(snapshot)
        }
        if (replaced is Response.Error) {
            logger.w(replaced.exception) { "Configuration replace failed: ${replaced.message}" }
            return SettingsDialog.SaveError(SaveRetry.Replace)
        }
        return null
    }

    private fun offersWrite(form: SaveForm): Boolean {
        if (form.exitAfter || form.asCopy) return false
        return savesAsNew() && currentState.showWriteToDevice
    }

    /** Источник не умеет сохранять себя: после «как…» правки считаются сохранёнными. */
    private fun savesAsNew(): Boolean = currentState.barAction == BarAction.SAVE_AS

    private fun deviceModel(): String? = source.deviceNameOrNull ?: currentState.header?.deviceName

    fun onResetRequest() {
        intent {
            if (!currentState.canResetToFactory) return@intent
            reduce { copy(dialog = SettingsDialog.ResetConfirm) }
        }
    }

    fun onResetConfirm() {
        intent {
            val dialog = currentState.dialog
            if (dialog != SettingsDialog.ResetConfirm && dialog != SettingsDialog.ResetError) return@intent
            // Диалог закрывается сразу: повторный тап не поставит в очередь второй сброс.
            reduce { copy(dialog = null) }
            work { reset() }
        }
    }

    private suspend fun reset() = subIntent {
        var done = false
        withFreshMenu {
            reduce { copy(isResetting = true, dialog = dialog as? SettingsDialog.Pin) }
            val response = try {
                withContext(dispatchers.io) { repository.resetDeviceToFactory() }
            } finally {
                reduce { copy(isResetting = false) }
            }
            when (response) {
                is Response.Error -> showFailure(response, BlockedSettingsAction.Reset)

                is Response.Success -> {
                    reduce { copy(dialog = null) }
                    done = true
                }
            }
        }
        if (done) {
            load()
            postSideEffect(DeviceSettingsEffect.ResetDone)
        }
    }

    /** Новое меню вместе с изменёнными настройками — одним обновлением state (без кадра со старой подсветкой). */
    private suspend fun showMenu(root: SettingsSection, outdated: Boolean = false) = subIntent {
        val settings = withContext(dispatchers.default) { root.settings() }
        val changed = changesOf(root, settings)
        reduce {
            copy(
                menu = LCEState.Content(root),
                menuOutdated = outdated,
                changedIds = changed.ids,
                sectionChanges = changed.bySection,
            )
        }
        loadCarNames(settings)
    }

    private suspend fun refreshChanged() = subIntent {
        val root = currentRoot() ?: return@subIntent
        val changed = changesOf(root, withContext(dispatchers.default) { root.settings() })
        reduce { copy(changedIds = changed.ids, sectionChanges = changed.bySection) }
    }

    private suspend fun changesOf(root: SettingsSection, settings: List<Setting>): SettingsChangeTracker.Changes {
        val unsaved = withContext(dispatchers.io) { repository.unsavedIds(source) }.getValueIfSuccess()
        val tracker = currentState.changes
        return withContext(dispatchers.default) { tracker.changesOf(root, settings, unsaved) }
    }

    /** Каждый `carId` — раз за чтение меню: без сети запрос не повторяется на каждую правку. */
    private fun loadCarNames(settings: List<Setting>) {
        intent {
            val known = currentState.cars.keys + currentState.requestedCarIds
            val wanted = settings.filterIsInstance<CanCodeSetting>().mapNotNull { it.value.value.carId }.toSet() - known
            if (wanted.isEmpty()) return@intent
            reduce { copy(requestedCarIds = requestedCarIds + wanted) }
            val device = vehicleDevice()
            wanted.forEach { carId ->
                intent {
                    withContext(dispatchers.io) {
                        carsRepository.summary(carId, device)
                    }.getValueIfSuccess()?.let { car ->
                        reduce { copy(cars = cars + (car.id to car)) }
                    }
                }
            }
        }
    }

    private fun vehicleDevice(): VehicleDeviceFilter? =
        currentState.header?.let { VehicleDeviceFilter.Device(it.deviceName) }

    private fun currentRoot(): SettingsSection? = currentState.menu.content

    private suspend fun updateChanges(transform: SettingsChangeTracker.() -> SettingsChangeTracker) = subIntent {
        val tracker = currentState.changes
        val next = withContext(dispatchers.default) { tracker.transform() }
        reduce { copy(changes = next) }
    }

    /**
     * Одно сохранение за раз: флаг ставится сразу — повторный тап его застанет; снимается по окончании, при отмене
     * и если работа не стартовала. Экспорт держит флаг до ответа системного сохранения ([onFileExported]).
     */
    private suspend fun saving(block: suspend () -> Unit) = subIntent {
        if (currentState.isSaving) return@subIntent
        reduce { copy(isSaving = true) }
        val job = work {
            try {
                block()
            } finally {
                if (currentState.pendingExport == null) reduce { copy(isSaving = false) }
            }
        }
        if (job == null) reduce { copy(isSaving = false) }
    }

    /** Работа с источником: для блока — только при связи (отменяется при обрыве), иначе — в скоупе VM. */
    private fun work(block: suspend IntentScope.() -> Unit): Job? =
        if (followsDevice) launchOnDevice(block) else intent(block)

    /** [work] с заменой прежней работы с тем же [key]. */
    private fun work(key: Any, block: suspend IntentScope.() -> Unit): Job? =
        if (followsDevice) launchOnDevice(key, block) else launchReplacing(key, block = block)

    override fun onCleared() {
        // Снимок блока принадлежит этому редактору: вместе с сессией удаляется и временный файл.
        if (source is SettingsSource.File && source.fromDevice) {
            sessions.discardSnapshot(source)
        } else {
            sessions.discardSession(source)
        }
        listOfNotNull(currentState.previewSnapshot, currentState.pendingExport?.snapshot)
            .forEach(sessions::discardSnapshot)
        super.onCleared()
    }

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 150L
        const val REREAD_DELAY_MILLIS = 300L
        const val REREAD = "reread"
        const val TREE_PANE = "settings.tree"
    }
}
