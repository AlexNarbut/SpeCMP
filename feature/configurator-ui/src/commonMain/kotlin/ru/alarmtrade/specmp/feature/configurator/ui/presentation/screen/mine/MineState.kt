package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.common.device.displayNameOf
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ModelOption
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.matchesModel
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.modelOptions
import ru.alarmtrade.specmp.feature.device.presentation.core.model.ConnectedUnit
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource

@Immutable
internal data class MineState(
    val list: LCEState<List<LocalConfiguration>, ConfiguratorError> = LCEState.Loading,
    val query: String = "",
    /** Фильтр по модели блока; `null` — все модели. */
    val modelFilter: String? = null,
    val shown: Int = PAGE_SIZE,
    val selectedId: Long? = null,
    val listWidthDp: Int? = null,
    val dialog: MineDialog? = null,
    val busy: Boolean = false,
    val connectedDeviceName: String? = null,
    /** Задан слот редактора блока: «Записать в блок» возможна (при связи — [connectedDeviceName]). */
    val writeSupported: Boolean = false,
    /** Блок на связи — для «Из блока», «Посмотреть настройки блока», «Заменить настройками блока». */
    val unit: ConnectedUnit? = null,
    val pickMode: Boolean = false,
    /** Модели с заводскими настройками — подписи фильтра; не загрузились — пусто, подписи как есть. */
    val catalog: List<DeviceModel> = emptyList(),
    val models: List<ModelOption> = emptyList(),
    val modelFilterName: String? = null,
    val filtered: List<LocalConfiguration> = emptyList(),
    /** Снимок «Сохранить в файл», отданный системному сохранению; удаляется по его результату или с экраном. */
    val exportSnapshot: SettingsSource.File? = null,
) {
    val all: List<LocalConfiguration> get() = list.content.orEmpty()

    val selected: LocalConfiguration? get() = selectedId?.let { id -> all.firstOrNull { it.id == id } }

    fun modelName(deviceName: String): String = catalog.displayNameOf(deviceName)

    val canWrite: Boolean get() = writeSupported && connectedDeviceName != null

    /** Пункт «Заменить настройками блока» для [item]; `null` — пункта нет (блока нет или режим выбора). */
    fun unitReplace(item: LocalConfiguration): UnitAction? {
        val unit = unit?.takeUnless { pickMode } ?: return null
        return when {
            !unit.isModel(item.deviceName) -> UnitAction.OTHER_MODEL
            unit.busy -> UnitAction.BUSY
            else -> UnitAction.AVAILABLE
        }
    }

    /** Пункты «Создать» из блока; `null` — не показываются (режим выбора). */
    val unitCreate: UnitAction?
        get() = when {
            pickMode -> null
            unit == null -> UnitAction.NO_UNIT
            unit.busy -> UnitAction.BUSY
            else -> UnitAction.AVAILABLE
        }

    companion object {
        const val PAGE_SIZE = 20
    }
}

internal sealed interface MineDialog {
    data object Create : MineDialog

    data class Menu(val item: LocalConfiguration) : MineDialog

    data class Rename(val item: LocalConfiguration, val name: String, val description: String) : MineDialog

    data class Delete(val item: LocalConfiguration) : MineDialog

    data class UnitReading(val task: UnitTask, val deviceName: String) : MineDialog

    data class UnitReadError(val task: UnitTask, val deviceName: String) : MineDialog

    /** Форма новой конфигурации из блока; [snapshot] — уже прочитанные настройки (связь для сохранения не нужна). */
    data class UnitForm(val snapshot: SettingsSource.File, val name: String, val description: String) : MineDialog

    data class ReplaceConfirm(val item: LocalConfiguration, val deviceName: String) : MineDialog
}

/** Что делается с прочитанными настройками блока. */
internal sealed interface UnitTask {
    data object Create : UnitTask

    data object View : UnitTask

    data class Replace(val item: LocalConfiguration) : UnitTask
}

internal enum class UnitAction { AVAILABLE, NO_UNIT, OTHER_MODEL, BUSY }

internal enum class MineMessage { COPIED, DELETED, RENAMED, FAILED }

/** Считаются во VM одним `reduce` с изменением входов — список и производные не расходятся ни на кадр. */
internal fun MineState.withLists(): MineState {
    val q = query.trim()
    return copy(
        models = all.modelOptions(catalog, modelFilter) { it.deviceName },
        modelFilterName = modelFilter?.let(catalog::displayNameOf),
        filtered = all.filter { item ->
            matchesModel(item.deviceName, modelFilter) &&
                (
                    q.isEmpty() || item.name.contains(q, ignoreCase = true) ||
                        item.description.contains(q, ignoreCase = true)
                    )
        },
    )
}
