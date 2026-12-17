package ru.alarmtrade.specmp.feature.device.firmware.domain.model

/** Имя прошивки и версия из заголовка файла с телефона (версия без `VER`); `null` — поле пустое. */
data class FirmwareFileHeader(val firmwareName: String?, val version: String?) {
    /**
     * Сверка мягкая, чтобы не пугать ложным предупреждением: в имени файла бывает ревизия (`DX-90 r10` для `DX-90`)
     * и семейство (`DXL47xxBTS`) — совпасть должен общий префикс, строчная `x` в файле — любой символ, регистр не
     * важен. Имени нет с одной из сторон — не с чем сверять.
     */
    fun isFor(deviceName: String): Boolean {
        val file = firmwareName?.trim().orEmpty()
        val device = deviceName.trim()
        if (file.isEmpty() || device.isEmpty()) return true
        return (0 until minOf(file.length, device.length)).all { i ->
            file[i] == FAMILY_WILDCARD || file[i].equals(device[i], ignoreCase = true)
        }
    }

    private companion object {
        const val FAMILY_WILDCARD = 'x'
    }
}
