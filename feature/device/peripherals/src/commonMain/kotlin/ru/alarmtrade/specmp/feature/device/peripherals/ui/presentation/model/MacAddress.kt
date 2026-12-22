package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.model

private const val MAC_HEX_LENGTH = 12
private val MacHex = Regex("[0-9A-Fa-f]{$MAC_HEX_LENGTH}")

fun formatMacAddress(address: String): String =
    if (MacHex.matches(address)) address.uppercase().chunked(2).joinToString(":") else address

// Узкая ячейка или крупный шрифт: переносим только по двоеточиям, а не посреди байта.
fun macAddressText(address: String): String = formatMacAddress(address).replace(":", ":\u200B")
