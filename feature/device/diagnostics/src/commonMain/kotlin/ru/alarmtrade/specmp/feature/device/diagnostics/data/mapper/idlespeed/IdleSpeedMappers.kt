package ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.idlespeed

import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState

/** Пустой стартовый снимок (`deviceId == -1`) — `null`; нет оборотов (SDK шлёт `-1`) — 0. */
internal fun DeviceState.toRpm(): Int? =
    if (deviceId < 0 || !isValid) null else carState.engineState.rpm.coerceAtLeast(0)
