package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine

import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource

internal sealed interface MineEffect {
    data class Message(val message: MineMessage) : MineEffect

    data class Copied(val configuration: SettingsSource.LocalConfiguration) : MineEffect

    data class ExportFile(val path: String, val fileName: String) : MineEffect

    data class FileSaved(val name: String) : MineEffect

    /** Конфигурация создана из настроек блока: открыть её в редакторе (с тостом «Сохранено»). */
    data class CreatedFromUnit(val configuration: SettingsSource.LocalConfiguration) : MineEffect

    /** Снимок настроек блока прочитан: открыть его в редакторе для просмотра; снимок теперь принадлежит редактору. */
    data class OpenUnit(val snapshot: SettingsSource.File) : MineEffect

    data class Replaced(val configuration: SettingsSource.LocalConfiguration) : MineEffect
}
