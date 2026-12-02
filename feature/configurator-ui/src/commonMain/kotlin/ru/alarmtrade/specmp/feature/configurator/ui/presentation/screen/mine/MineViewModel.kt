package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.layout.PaneWidthStore
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.core.common.reusing
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.domain.repository.DeviceModelsRepository
import ru.alarmtrade.specmp.feature.configurator.domain.repository.LocalConfigurationsRepository
import ru.alarmtrade.specmp.feature.configurator.domain.repository.toSource
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.LIST_PANE_KEY
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.platform.SettingsFileSaveResult
import ru.alarmtrade.specmp.feature.device.presentation.core.platform.settingsFileName
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource
import ru.alarmtrade.specmp.feature.device.settings.domain.repository.DeviceSettingsRepository
import ru.alarmtrade.specmp.feature.device.settings.domain.service.DeviceSettingsSessionController

/**
 * `pickDeviceName` — режим выбора для редактора блока: фильтр по модели включён сразу (снять можно — другая модель
 * загрузится с предупреждением).
 */
internal class MineViewModel(
    pickDeviceName: String?,
    private val configurations: LocalConfigurationsRepository,
    private val deviceModels: DeviceModelsRepository,
    private val settings: DeviceSettingsRepository,
    private val sessions: DeviceSettingsSessionController,
    deviceSession: DeviceSession,
    private val paneWidths: PaneWidthStore,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<MineState, MineEffect>(
    deviceSession,
    MineState(
        modelFilter = pickDeviceName,
        pickMode = pickDeviceName != null,
        listWidthDp = paneWidths.widthsDp.value.getValueIfSuccess()?.get(LIST_PANE_KEY),
    ),
) {

    fun onListWidthChange(widthDp: Int) {
        intent {
            reduce { copy(listWidthDp = widthDp) }
            withContext(dispatchers.io) { paneWidths.setWidthDp(LIST_PANE_KEY, widthDp) }
                .onError { logger.w(it) { "List width was not saved" } }
        }
    }

    override suspend fun IntentScope.onStart() {
        connectedDeviceName.collectIntoState { connected -> copy(connectedDeviceName = connected) }
        observeList()
        launch { loadCatalog() }
    }

    private suspend fun loadCatalog() = subIntent {
        when (val response = withContext(dispatchers.io) { deviceModels.models() }) {
            is Response.Success -> reduceLists { copy(catalog = response.value) }

            is Response.Error -> logger.w(response.exception) {
                "Device models not loaded, model names shown as stored"
            }
        }
    }

    // Список — одним потоком загрузок на всю жизнь VM: первая сразу, затем на каждое изменение хранилища.
    // collectLatest отменяет устаревшую загрузку — старый ответ не затрёт новый; «Повторить» перезапускает поток.
    private fun observeList() {
        launchReplacing(LIST_KEY) {
            configurations.changes.onStart { emit(Response.Success(Unit)) }.collectLatest { load() }
        }
    }

    private suspend fun load() = subIntent {
        if (currentState.list !is LCEState.Content) reduceLists { copy(list = LCEState.Loading) }
        when (val response = withContext(dispatchers.io) { configurations.all() }) {
            is Response.Error -> reduceLists {
                copy(list = LCEState.Error(ConfiguratorError.from(response.exception)))
            }

            is Response.Success -> reduceLists {
                // Список перечитывается на каждое изменение хранилища: неизменённые карточки — прежние экземпляры.
                val items = response.value.reusing(list.content) { it.id }
                copy(
                    list = LCEState.Content(items),
                    selectedId = selectedId?.takeIf { id -> items.any { it.id == id } },
                )
            }
        }
    }

    /** Правка входов производных списков: список и производные меняются одним `reduce`. */
    private suspend fun reduceLists(transform: MineState.() -> MineState) = subIntent {
        reduce { transform().withLists() }
    }

    fun onRetry() {
        observeList()
    }

    fun onQueryChange(query: String) {
        intent { reduceLists { copy(query = query, shown = MineState.PAGE_SIZE) } }
    }

    fun onModelFilter(deviceName: String?) {
        intent { reduceLists { copy(modelFilter = deviceName, shown = MineState.PAGE_SIZE) } }
    }

    fun onResetFilter() {
        intent { reduceLists { copy(query = "", modelFilter = null, shown = MineState.PAGE_SIZE) } }
    }

    fun onLoadMore() {
        intent { reduce { copy(shown = shown + MineState.PAGE_SIZE) } }
    }

    fun onSelect(id: Long) {
        intent { reduce { copy(selectedId = id) } }
    }

    fun onMenu(item: LocalConfiguration) {
        intent { reduce { copy(dialog = MineDialog.Menu(item)) } }
    }

    fun onCreateRequest() {
        intent { reduce { copy(dialog = MineDialog.Create) } }
    }

    fun onDialogDismiss() {
        intent { reduce { copy(dialog = null) } }
    }

    fun onRenameRequest(item: LocalConfiguration) {
        intent { reduce { copy(dialog = MineDialog.Rename(item, item.name, item.description)) } }
    }

    fun onRenameChange(name: String, description: String) {
        intent {
            reduce {
                val rename = dialog as? MineDialog.Rename ?: return@reduce this
                copy(dialog = rename.copy(name = name, description = description))
            }
        }
    }

    fun onRenameSubmit() {
        val dialog = currentState.dialog as? MineDialog.Rename ?: return
        if (dialog.name.isBlank()) return
        runAction(MineMessage.RENAMED) {
            configurations.updateInfo(dialog.item, dialog.name.trim(), dialog.description.trim()).also { response ->
                if (response is Response.Success) reduce { copy(selectedId = response.value.id) }
            }
        }
    }

    fun onCopy(item: LocalConfiguration, name: String) {
        runAction(MineMessage.COPIED) {
            val source = item.toSource()
            try {
                configurations.create(
                    name.take(LocalConfiguration.NAME_MAX_LENGTH),
                    item.description,
                    item.deviceName,
                    from = source,
                )
            } finally {
                settings.close(source).onError { logger.w(it) { "Failed to close the settings session" } }
            }
        }
    }

    fun onDeleteRequest(item: LocalConfiguration) {
        intent { reduce { copy(dialog = MineDialog.Delete(item)) } }
    }

    fun onDeleteConfirm() {
        val item = (currentState.dialog as? MineDialog.Delete)?.item ?: return
        runAction(MineMessage.DELETED) { configurations.delete(item.id) }
    }

    fun onExport(item: LocalConfiguration) {
        intent {
            if (!startBusy()) return@intent
            try {
                export(item)
            } finally {
                // Снимок отдан системному сохранению — флаг снимет onFileExported; иначе (ошибка, отмена) — здесь.
                if (currentState.exportSnapshot == null) reduce { copy(busy = false) }
            }
        }
    }

    private suspend fun export(item: LocalConfiguration) = subIntent {
        val source = item.toSource()
        val response = withContext(dispatchers.io) {
            try {
                settings.snapshot(source, item.deviceName)
            } finally {
                settings.close(source).onError { logger.w(it) { "Failed to close the settings session" } }
            }
        }
        when (response) {
            is Response.Error -> {
                logger.w(response.exception) { "Configuration export failed: ${response.message}" }
                postSideEffect(MineEffect.Message(MineMessage.FAILED))
            }

            is Response.Success -> {
                reduce { copy(exportSnapshot = response.value) }
                postSideEffect(MineEffect.ExportFile(response.value.path, settingsFileName(item.deviceName, item.name)))
            }
        }
    }

    /**
     * Одно действие с записью за раз: «занято» ставится сразу, повторный тап его застанет. `false` — уже занято.
     * Интенты приходят с Main — проверка и установка не разделяются.
     */
    private suspend fun startBusy(): Boolean = subIntent {
        if (currentState.busy) return@subIntent false
        reduce { copy(dialog = null, busy = true) }
        return@subIntent true
    }

    fun onFileExported(result: SettingsFileSaveResult) {
        intent {
            val snapshot = currentState.exportSnapshot ?: return@intent
            reduce { copy(exportSnapshot = null, busy = false) }
            sessions.discardSnapshot(snapshot)
            when (result) {
                is SettingsFileSaveResult.Saved -> postSideEffect(MineEffect.FileSaved(result.name))
                SettingsFileSaveResult.Failed -> postSideEffect(MineEffect.Message(MineMessage.FAILED))
                SettingsFileSaveResult.Cancelled -> Unit
            }
        }
    }

    private fun runAction(success: MineMessage, block: suspend IntentScope.() -> Response<*>) {
        intent {
            if (!startBusy()) return@intent
            val response = try {
                withContext(dispatchers.io) { block() }
            } finally {
                reduce { copy(busy = false) }
            }
            when (response) {
                is Response.Error -> {
                    logger.w(response.exception) { "Configuration action failed: ${response.message}" }
                    postSideEffect(MineEffect.Message(MineMessage.FAILED))
                }

                is Response.Success -> {
                    val created = response.value as? SettingsSource.LocalConfiguration
                    postSideEffect(
                        if (success == MineMessage.COPIED && created != null) {
                            MineEffect.Copied(created)
                        } else {
                            MineEffect.Message(success)
                        },
                    )
                }
            }
        }
    }

    override fun onCleared() {
        currentState.exportSnapshot?.let(sessions::discardSnapshot)
        super.onCleared()
    }

    private companion object {
        const val LIST_KEY = "list"
    }
}
