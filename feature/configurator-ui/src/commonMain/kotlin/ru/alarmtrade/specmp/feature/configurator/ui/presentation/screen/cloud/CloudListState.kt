package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.cloud

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.common.device.displayNameOf
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfigurationOrder
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfigurationSummary
import ru.alarmtrade.specmp.feature.configurator.domain.model.sortedBy
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ModelOption
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.matchesModel
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.modelOptions

@Immutable
internal data class CloudListState(
    val list: LCEState<List<CloudConfigurationSummary>, ConfiguratorError> = LCEState.Loading,
    val order: CloudConfigurationOrder = CloudConfigurationOrder.BEST,
    val modelFilter: String? = null,
    /** Выбранная (широкое окно — карточка справа). */
    val selectedId: Int? = null,
    val listWidthDp: Int? = null,
    val catalog: List<DeviceModel> = emptyList(),
    val models: List<ModelOption> = emptyList(),
    val modelFilterName: String? = null,
    val shown: List<CloudConfigurationSummary> = emptyList(),
) {
    fun modelName(deviceName: String): String = catalog.displayNameOf(deviceName)
}

internal fun CloudListState.withLists(): CloudListState {
    val all = list.content.orEmpty()
    return copy(
        models = all.modelOptions(catalog, modelFilter) { it.deviceName },
        modelFilterName = modelFilter?.let(catalog::displayNameOf),
        shown = all.filter { matchesModel(it.deviceName, modelFilter) }.sortedBy(order),
    )
}
