package ru.alarmtrade.specmp.core.specialist.mapper

import ru.alarmtrade.specialist.domain.alarmDevice.information.SubsystemWithDefaultSettings
import ru.alarmtrade.specmp.core.common.device.DeviceModel

fun List<SubsystemWithDefaultSettings>.toDeviceModels(): List<DeviceModel> = filter { it.systemName.isNotBlank() }
    .map { DeviceModel.of(it.systemName, it.title, it.subsystemId) }
    .distinctBy { it.name }
    .sortedBy { it.name.lowercase() }
