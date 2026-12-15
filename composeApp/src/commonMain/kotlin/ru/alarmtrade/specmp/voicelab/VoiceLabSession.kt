package ru.alarmtrade.specmp.voicelab

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.alarmtrade.specmp.core.ai.AiFailure
import ru.alarmtrade.specmp.core.ai.AiResult
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.RecognitionFailure
import ru.alarmtrade.specmp.core.voice.SpeechResult
import ru.alarmtrade.specmp.core.voice.SpeechState
import ru.alarmtrade.specmp.core.voice.SpeechVoice

internal enum class LabPhase { IDLE, SYNTHESIS, PLAYBACK, RECORDING, RECOGNITION, WAITING, LISTENING, PAUSE, THINKING }
internal enum class LabError { SETUP, AUDIO, MIC, EMPTY, ASR, TIMEOUT, ACCESS, NETWORK, AI, TLS, CERTIFICATE, DNS }

private const val MAX_SPOKEN_ANSWER = 1000
private const val ECHO_PAUSE_MS = 1000L
private const val SPEAKER_TAIL_MS = 400L
private const val OPERATION_LIMIT_MS = 120_000L

// UI-состояние принадлежит окну. И интенты, и возврат из платформенных suspend-вызовов выполняются на Main.
@Suppress("SharedMutableStateInSingleton")
internal class VoiceLabSession(private val scope: CoroutineScope, private val services: VoiceLabServices) :
    AutoCloseable {
    private val clock = TimeSource.Monotonic.markNow()
    private var task: Job? = null
    var useAi by mutableStateOf(true)
        private set
    var answer by mutableStateOf("")
        private set
    var replyMs by mutableStateOf<Long?>(null)
        private set
    var female by mutableStateOf(true)
    var echoEnabled by mutableStateOf(false)
        private set
    var phase by mutableStateOf(LabPhase.IDLE)
        private set
    var error by mutableStateOf<LabError?>(null)
        private set
    var transcript by mutableStateOf("")
        private set
    var recordedMs by mutableLongStateOf(0L)
        private set
    var firstAudioMs by mutableStateOf<Long?>(null)
        private set
    var recognitionMs by mutableStateOf<Long?>(null)
        private set
    var trace by mutableStateOf(Trace())
        private set
    var metricsFailed by mutableStateOf(false)
        private set
    val busy get() = phase != LabPhase.IDLE

    suspend fun monitor() {
        val result = safeRun {
            while (currentCoroutineContext().isActive) {
                val point = services.diagnostics.measure()
                trace = trace.append(point.copy(time = clock.elapsedNow().inWholeMilliseconds))
                delay(SAMPLE_MS)
            }
        }
        if (result is Response.Error) metricsFailed = true
    }

    fun speak(text: String) {
        if (text.isNotBlank()) runTask(LabPhase.SYNTHESIS) { play(text) }
    }

    private suspend fun play(text: String) {
        phase = LabPhase.SYNTHESIS
        firstAudioMs = null
        val start = TimeSource.Monotonic.markNow()
        val voice = if (female) SpeechVoice.FEMALE else SpeechVoice.MALE
        val result = services.output.speak(text, voice) {
            firstAudioMs = start.elapsedNow().inWholeMilliseconds
            phase = LabPhase.PLAYBACK
        }
        check(result == SpeechResult.COMPLETED)
    }

    fun selectAi(enabled: Boolean) {
        if (busy) return
        useAi = enabled
        resetReply()
    }

    private fun resetReply() {
        answer = ""
        replyMs = null
        error = null
    }

    fun ask() {
        if (!useAi || transcript.isBlank()) return
        runTask(LabPhase.THINKING) { askAndSpeak(transcript) }
    }

    private suspend fun askAndSpeak(question: String) {
        resetReply()
        phase = LabPhase.THINKING
        val start = TimeSource.Monotonic.markNow()
        val result = services.ai.complete(voiceQuestion(question))
        currentCoroutineContext().ensureActive()
        replyMs = start.elapsedNow().inWholeMilliseconds
        when (result) {
            is AiResult.Error -> error = result.reason.toLabError()

            is AiResult.Answer -> {
                answer = result.text
                if (answer.length <= MAX_SPOKEN_ANSWER && services.output.state.value != SpeechState.UNAVAILABLE) {
                    play(answer)
                }
            }
        }
    }

    fun toggleEcho() {
        if (echoEnabled) {
            unload()
            return
        }
        runTask(LabPhase.WAITING) {
            echoEnabled = true
            resetReply()
            transcript = ""
            recognitionMs = null
            while (currentCoroutineContext().isActive) {
                val phrase = VoiceEcho(services.input) { phase = it }.listen()
                currentCoroutineContext().ensureActive()
                transcript = phrase.text
                recognitionMs = phrase.recognitionMs
                if (useAi) {
                    askAndSpeak(phrase.text)
                } else {
                    phase = LabPhase.PAUSE
                    delay(ECHO_PAUSE_MS)
                    play(phrase.text)
                }
                delay(SPEAKER_TAIL_MS)
            }
        }
    }

    fun record() {
        if (phase == LabPhase.RECORDING) {
            services.input.stop()
            return
        }
        listen(sample = false)
    }

    fun sample() = listen(sample = true)

    private fun listen(sample: Boolean) {
        runTask(if (sample) LabPhase.RECOGNITION else LabPhase.RECORDING) {
            resetReply()
            recordedMs = 0
            transcript = ""
            recognitionMs = null
            services.recognize(sample).collect { event ->
                when (event) {
                    is RecognitionEvent.Listening -> recordedMs = event.elapsedMs

                    RecognitionEvent.Processing -> phase = LabPhase.RECOGNITION

                    is RecognitionEvent.Final -> {
                        transcript = event.text
                        recognitionMs = event.recognitionMs
                        if (transcript.isBlank()) error = LabError.EMPTY
                    }

                    is RecognitionEvent.Error -> error = when (event.reason) {
                        RecognitionFailure.INVALID_AUDIO -> LabError.EMPTY
                        RecognitionFailure.UNAVAILABLE -> LabError.SETUP
                        RecognitionFailure.DECODING -> LabError.ASR
                        else -> LabError.MIC
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun runTask(initial: LabPhase, block: suspend () -> Unit) {
        if (busy) return
        if (!services.ready(initial)) {
            error = LabError.SETUP
            return
        }
        phase = initial
        error = null
        task = scope.launch {
            val watchdog = launch {
                snapshotFlow { phase }.collectLatest { current ->
                    if (current != LabPhase.WAITING && current != LabPhase.IDLE) {
                        delay(OPERATION_LIMIT_MS)
                        unload()
                        error = LabError.TIMEOUT
                    }
                }
            }
            try {
                if (safeRun { block() } is Response.Error) {
                    currentCoroutineContext().ensureActive()
                    error = when (phase) {
                        LabPhase.RECORDING, LabPhase.WAITING, LabPhase.LISTENING -> LabError.MIC
                        LabPhase.THINKING -> LabError.NETWORK
                        LabPhase.RECOGNITION -> LabError.ASR
                        else -> LabError.AUDIO
                    }
                    services.unload()
                }
                echoEnabled = false
                phase = LabPhase.IDLE
            } finally {
                watchdog.cancel()
            }
        }
    }

    fun unload() {
        close()
        phase = LabPhase.IDLE
        error = null
    }

    override fun close() {
        echoEnabled = false
        task?.cancel()
        services.unload()
    }
}

private fun AiFailure.toLabError(): LabError = when (this) {
    AiFailure.ACCESS -> LabError.ACCESS
    AiFailure.CERTIFICATE -> LabError.CERTIFICATE
    AiFailure.DNS -> LabError.DNS
    AiFailure.TLS -> LabError.TLS
    AiFailure.NETWORK -> LabError.NETWORK
    AiFailure.UNAVAILABLE -> LabError.SETUP
    AiFailure.INVALID_INPUT, AiFailure.INVALID_RESPONSE -> LabError.AI
}
