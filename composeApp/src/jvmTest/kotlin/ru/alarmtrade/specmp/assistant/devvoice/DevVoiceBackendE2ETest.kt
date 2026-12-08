package ru.alarmtrade.specmp.assistant.devvoice

import io.ktor.client.engine.okhttp.OkHttp
import java.io.File
import javax.sound.sampled.AudioSystem
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.VoiceRequest

/**
 * Прогон записей через [TestBackendAssistantVoiceRepository] против запущенного локального бэкенда. По умолчанию пропускается:
 * `SPECMP_VOICE_E2E_URL=http://localhost:8085 ./gradlew :composeApp:jvmTest --tests '*DevVoiceBackendE2ETest*' -i`
 * (записи — `SPECMP_VOICE_E2E_SAMPLES`, по умолчанию `~/StudioProjects/specmp-voice-local/samples`).
 */
class DevVoiceBackendE2ETest {

    @Test
    fun samplesAreRecognizedAndCleanedByTheRunningBackend() = runBlocking {
        val baseUrl = System.getenv(URL_ENV) ?: return@runBlocking
        val samples = File(
            System.getenv(
                SAMPLES_ENV,
            ) ?: "${System.getProperty("user.home")}/StudioProjects/specmp-voice-local/samples",
        ).listFiles { file -> file.extension == "wav" }.orEmpty().sortedBy { it.name }
        assertTrue(samples.isNotEmpty(), "no samples")
        val client = devVoiceHttpClient(OkHttp)
        samples.forEach { sample ->
            val microphone = WavMicrophone(sample)
            val repository = TestBackendAssistantVoiceRepository(
                http = DevVoiceHttp(client),
                phrase = DevVoicePhrase(KtorDevVoiceSocketFactory(client), microphone),
                baseUrl = { baseUrl },
            )
            repository.refreshAvailability()
            val availability = repository.availability().first()
            report("== ${sample.name}: $availability")
            assertIs<VoiceAvailability.Available>(assertIs<Response.Success<VoiceAvailability>>(availability).value)
            val language = if (sample.name.startsWith("en")) "en" else "ru"
            val phrase = async { repository.recognize(VoiceRequest(language, "e2e-conversation")).toList() }
            microphone.finished.await()
            repository.stop()
            val events = phrase.await()
            report(
                "events: " + events.mapNotNull { (it as? Response.Success)?.value?.let { e -> e::class.simpleName } }
                    .filter { it != "Level" }.distinctAdjacent().joinToString(" → "),
            )
            events.forEach { response ->
                when (val event = (response as? Response.Success)?.value) {
                    is VoiceEvent.Partial -> report("partial: ${event.text} (stable ${event.stableChars})")

                    is VoiceEvent.Final -> report(
                        "final: «${event.text}» (${event.endReason}); cleaned: «${event.cleaned}»",
                    )

                    is VoiceEvent.Level, null -> if (response is Response.Error) report("error: ${response.exception}")

                    else -> report("event: $event")
                }
            }
            assertIs<VoiceEvent.Final>(assertIs<Response.Success<VoiceEvent>>(events.last()).value)
        }
        client.close()
    }

    private fun List<String?>.distinctAdjacent(): List<String?> = filterIndexed { i, name ->
        i == 0 ||
            this[i - 1] != name
    }

    @Suppress("ForbiddenPrintln")
    private fun report(line: String) = println(line)

    /** Запись в реальном времени кадрами по 20 мс, как микрофон; [finished] — запись кончилась. */
    private class WavMicrophone(private val file: File) : DevVoiceMicrophone {
        val finished = CompletableDeferred<Unit>()

        override fun frames(): Flow<ByteArray> = flow {
            try {
                val pcm = AudioSystem.getAudioInputStream(file).use { it.readAllBytes() }
                pcm.toList().chunked(DEV_VOICE_FRAME_BYTES).forEach { chunk ->
                    emit(chunk.toByteArray().copyOf(DEV_VOICE_FRAME_BYTES))
                    delay(DEV_VOICE_FRAME_MS.milliseconds)
                }
            } finally {
                finished.complete(Unit)
            }
        }
    }

    private companion object {
        const val URL_ENV = "SPECMP_VOICE_E2E_URL"
        const val SAMPLES_ENV = "SPECMP_VOICE_E2E_SAMPLES"
    }
}
