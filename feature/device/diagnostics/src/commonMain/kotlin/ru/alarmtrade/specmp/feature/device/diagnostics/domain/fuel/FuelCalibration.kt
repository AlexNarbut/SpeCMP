package ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel

/** Уровень топлива для калибровки: в блок уходит [index] (номер уровня по порядку), на экране — [percent]. */
data class FuelLevel(val index: Int, val percent: Int)

enum class FuelCalibrationAction { ADD, DELETE }

/** Итог проверки перед калибровкой; [PROGRAM_MODE_EXITED] — блок выведен из режима программирования, нажать ещё раз. */
enum class FuelCalibrationReadiness { READY, PROGRAM_MODE_EXITED, ENGINE_NOT_STARTED }

enum class FuelCalibrationReply { ACCEPTED, UNSUPPORTED }
