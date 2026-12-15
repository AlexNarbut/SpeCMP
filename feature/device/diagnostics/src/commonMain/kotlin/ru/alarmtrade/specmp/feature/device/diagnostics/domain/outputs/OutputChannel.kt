package ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs

/**
 * Выход блока: [position] — номер выхода в команде импульса; [functions] — назначенные функции из настроек блока
 * (пусто — не назначено, null — у канала нет пункта в настройках или настройки не прочитаны);
 * [timerChannels] — блоки таймерных каналов (1..10), где выход выбран
 * (пусто — ни в одном, null — настройки не прочитаны).
 */
data class OutputChannel(
    val position: Int,
    val name: String,
    val isWireless: Boolean,
    val wires: List<OutputWire>,
    val functions: List<String>? = null,
    val timerChannels: List<Int>? = null,
)

/** Провод выхода: [colors] — ARGB (пусто — без цвета; два — основной и полоса), [pin] — если известен. */
data class OutputWire(val name: String, val colors: List<Int>, val pin: Int?)

enum class OutputCommandReply { SUPPORTED, UNSUPPORTED }

/** Время импульса в 0,1 с; [UNLIMITED] — выход не выключается сам, та же команда повторно выключает его. */
object OutputPulse {
    const val UNLIMITED = 0
    const val MIN = 1
    const val MAX = 200
    const val DEFAULT = 8
}
