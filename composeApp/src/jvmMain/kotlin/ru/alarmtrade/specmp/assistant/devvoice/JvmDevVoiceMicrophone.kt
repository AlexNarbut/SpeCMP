package ru.alarmtrade.specmp.assistant.devvoice

import io.ktor.client.engine.okhttp.OkHttp
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.LineUnavailableException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure

private const val BUFFER_FRAMES = 10
private const val SAMPLE_BITS = 16

// Собранный пакет запускает лаунчер jpackage и задаёт это свойство; `./gradlew :desktopApp:run` — отладочный запуск.
private const val PACKAGED_APP_PROPERTY = "jpackage.app-path"

/** Только отладочный запуск desktop (не из собранного пакета): в пакете прямого клиента тестового бэкенда нет. */
internal fun jvmDevVoiceEnabled(): Boolean = System.getProperty(PACKAGED_APP_PROPERTY) == null

internal fun jvmDevVoiceAccess(io: CoroutineDispatcher): DevVoiceAccess =
    DevVoiceAccess(JvmDevVoiceMicrophone(io), OkHttp)

private class JvmDevVoiceMicrophone(private val io: CoroutineDispatcher) : DevVoiceMicrophone {

    override fun frames(): Flow<ByteArray> = flow {
        val format = AudioFormat(DEV_VOICE_SAMPLE_RATE.toFloat(), SAMPLE_BITS, 1, true, false)
        val line = try {
            AudioSystem.getTargetDataLine(format).apply { open(format, DEV_VOICE_FRAME_BYTES * BUFFER_FRAMES) }
        } catch (e: SecurityException) {
            throw AssistantVoiceException(VoiceFailure.OTHER, cause = e)
        } catch (e: LineUnavailableException) {
            throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY, cause = e)
        } catch (e: IllegalArgumentException) {
            throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY, cause = e)
        }
        try {
            line.start()
            val frame = ByteArray(DEV_VOICE_FRAME_BYTES)
            while (currentCoroutineContext().isActive) {
                var filled = 0
                while (filled < frame.size) {
                    val read = line.read(frame, filled, frame.size - filled)
                    if (read <= 0) throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY)
                    filled += read
                }
                emit(frame.copyOf())
            }
        } finally {
            line.stop()
            line.close()
        }
    }.flowOn(io)
}
