package ru.alarmtrade.specmp.assistant.devvoice

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure

private const val BUFFER_FRAMES = 10

/** Только отладочная сборка (`debuggable`): в релизе прямого клиента тестового бэкенда нет. */
internal fun androidDevVoiceEnabled(context: Context): Boolean =
    context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

internal fun androidDevVoiceAccess(context: Context, io: CoroutineDispatcher): DevVoiceAccess =
    DevVoiceAccess(AndroidDevVoiceMicrophone(context, io), OkHttp)

private class AndroidDevVoiceMicrophone(private val context: Context, private val io: CoroutineDispatcher) :
    DevVoiceMicrophone {

    // Разрешение проверено выше: lint не видит проверку через checkPermission.
    @SuppressLint("MissingPermission")
    override fun frames(): Flow<ByteArray> = flow {
        val granted = context.checkPermission(Manifest.permission.RECORD_AUDIO, Process.myPid(), Process.myUid())
        if (granted != PackageManager.PERMISSION_GRANTED) throw AssistantVoiceException(VoiceFailure.OTHER)
        val minBuffer = AudioRecord.getMinBufferSize(
            DEV_VOICE_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                DEV_VOICE_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, DEV_VOICE_FRAME_BYTES * BUFFER_FRAMES),
            )
        } catch (e: SecurityException) {
            throw AssistantVoiceException(VoiceFailure.OTHER, cause = e)
        } catch (e: IllegalArgumentException) {
            throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY, cause = e)
        }
        try {
            if (record.state !=
                AudioRecord.STATE_INITIALIZED
            ) {
                throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY)
            }
            try {
                record.startRecording()
            } catch (e: IllegalStateException) {
                throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY, cause = e)
            }
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY)
            }
            val frame = ByteArray(DEV_VOICE_FRAME_BYTES)
            while (currentCoroutineContext().isActive) {
                var filled = 0
                while (filled < frame.size) {
                    val read = record.read(frame, filled, frame.size - filled)
                    if (read <= 0) throw AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY)
                    filled += read
                }
                emit(frame.copyOf())
            }
        } finally {
            if (record.recordingState == AudioRecord.RECORDSTATE_RECORDING) record.stop()
            record.release()
        }
    }.flowOn(io)
}
