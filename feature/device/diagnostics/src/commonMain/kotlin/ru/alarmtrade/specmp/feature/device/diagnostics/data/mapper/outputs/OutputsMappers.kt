package ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.outputs

import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.specialist.domain.alarmDevice.diagnostics.DiagnosticOutput
import ru.alarmtrade.specialist.domain.alarmDevice.diagnostics.DiagnosticOutputWire
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputChannel
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputWire

internal fun DiagnosticOutput.toDomain(): OutputChannel = OutputChannel(
    position = position,
    name = name,
    isWireless = isWireless,
    wires = wires.map { it.toDomain() },
    functions = functions,
    timerChannels = timerChannels,
)

internal fun DiagnosticOutputWire.toDomain(): OutputWire = OutputWire(name = name, colors = colors, pin = pinNumber)

internal fun DiagnosticCommandResult.toOutputReply(): OutputCommandReply = when (this) {
    DiagnosticCommandResult.SUPPORTED -> OutputCommandReply.SUPPORTED
    DiagnosticCommandResult.UNSUPPORTED -> OutputCommandReply.UNSUPPORTED
}
