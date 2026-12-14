package ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor

import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource

internal sealed interface DeviceSettingsEffect {
    data class Written(val count: Int) : DeviceSettingsEffect
    data object SetValueFailed : DeviceSettingsEffect
    data object ResetDone : DeviceSettingsEffect
    data class Exit(val target: ExitTarget) : DeviceSettingsEffect

    data class Loaded(val count: Int) : DeviceSettingsEffect

    data object PickFile : DeviceSettingsEffect

    data class ExportFile(val path: String, val fileName: String) : DeviceSettingsEffect

    data class FileSaved(val name: String) : DeviceSettingsEffect

    /**
     * [switchTo] — сохранён источник «только чтение»: редактор переключается на сохранённую конфигурацию. [thenWrite] —
     * затем она записывается в блок: одним эффектом, т.к. после переключения эффекты этого редактора уже не дойдут.
     */
    data class SavedToMine(
        val configuration: SettingsSource.LocalConfiguration,
        val switchTo: Boolean = false,
        val thenWrite: Boolean = false,
    ) : DeviceSettingsEffect

    data object SavedNotice : DeviceSettingsEffect

    data object Saved : DeviceSettingsEffect

    data object ReplacedFromUnit : DeviceSettingsEffect

    data class WriteToDevice(val source: SettingsSource) : DeviceSettingsEffect

    /** Путь id разделов от корня до раздела настройки, на которой открыт редактор. */
    data class OpenSection(val path: List<Int>) : DeviceSettingsEffect
}
