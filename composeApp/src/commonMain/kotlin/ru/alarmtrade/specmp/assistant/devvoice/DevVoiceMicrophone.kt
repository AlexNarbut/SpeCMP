package ru.alarmtrade.specmp.assistant.devvoice

import kotlin.math.sqrt
import kotlinx.coroutines.flow.Flow

private const val PCM_FULL_SCALE = 32768.0
private const val BYTE_BITS = 8
private const val BYTE_MASK = 0xFF

/**
 * Микрофон прямого клиента тестового бэкенда: кадры по 20 мс, PCM 16 кГц моно s16le. Сбор кадров — запись, отмена
 * сбора — микрофон закрыт. Ошибки — `AssistantVoiceException` (`MICROPHONE_BUSY`, нет разрешения — `OTHER`).
 * Временная копия записи из модуля голоса SDK: уйдёт вместе с прямым клиентом.
 */
internal fun interface DevVoiceMicrophone {
    fun frames(): Flow<ByteArray>
}

/** RMS кадра PCM s16le, 0..1 (как у SDK): дальше его нормирует `normalizedVoiceLevel`. */
internal fun devVoicePcmLevel(frame: ByteArray): Float {
    val samples = frame.size / 2
    if (samples == 0) return 0f
    var sum = 0.0
    for (i in 0 until samples) {
        val sample = ((frame[i * 2 + 1].toInt() shl BYTE_BITS) or (frame[i * 2].toInt() and BYTE_MASK)).toDouble()
        sum += sample * sample
    }
    return (sqrt(sum / samples) / PCM_FULL_SCALE).toFloat().coerceIn(0f, 1f)
}
