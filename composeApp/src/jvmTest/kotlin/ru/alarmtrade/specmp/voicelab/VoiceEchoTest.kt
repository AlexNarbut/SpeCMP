package ru.alarmtrade.specmp.voicelab

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.ai.AiFailure
import ru.alarmtrade.specmp.core.ai.AiResult
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.SpeechVoice

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceEchoTest {
    @Test
    fun newSessionSpeaksWithMaleVoiceByDefault() = runTest {
        val audio = FakeLabServices()
        val lab = VoiceLabSession(this, audio.services)
        lab.speak("Проверка")
        runCurrent()
        assertEquals(listOf("Проверка" to SpeechVoice.MALE), audio.spoken)
        lab.close()
    }

    @Test
    fun onlyACompleteLeadingAddressActivates() {
        assertEquals("", afterActivation("Слушай, Петрович!"))
        assertEquals("Проверь CAN 2.", afterActivation("слушай ПЕТРОВИЧ — Проверь CAN 2."))
        assertNull(afterActivation("Расскажи, как слушай Петрович работает"))
        assertNull(afterActivation("Слушай Петровича"))
        assertNull(afterActivation("Петрович"))
    }

    @Test
    fun separateAddressAndJoinedRequestRepeatOnlyDictation() = runTest {
        val audio = FakeLabServices()
        val lab = VoiceLabSession(this, audio.services)
        lab.selectAi(false)
        lab.voice = SpeechVoice.FEMALE
        lab.toggleEcho()
        audio.say("Посторонняя речь")
        audio.say("Слушай Петрович.")
        runCurrent()
        assertEquals(LabPhase.LISTENING, lab.phase)
        audio.say("Время прогрева 20 минут.")
        runCurrent()
        assertEquals(LabPhase.PAUSE, lab.phase)
        assertFalse(audio.listening)
        assertEquals("Время прогрева 20 минут.", lab.transcript)
        advanceTimeBy(999)
        assertTrue(audio.spoken.isEmpty())
        advanceTimeBy(2)
        assertEquals(listOf(lab.transcript to SpeechVoice.FEMALE), audio.spoken)
        advanceTimeBy(500)
        assertTrue(audio.listening)
        audio.say("Слушай, Петрович, новый текст!")
        advanceTimeBy(1100)
        assertEquals("новый текст!" to SpeechVoice.FEMALE, audio.spoken.last())
        assertTrue(audio.requests.isEmpty())
        lab.close()
    }

    @Test
    fun silenceAndCancellationNeverSpeakOldText() = runTest {
        val audio = FakeLabServices()
        val lab = VoiceLabSession(this, audio.services)
        lab.selectAi(false)
        lab.toggleEcho()
        audio.say("Слушай, Петрович")
        repeat(80) { audio.input.trySend(RecognitionEvent.Speech(false, 100)) }
        audio.say("Случайная фраза")
        runCurrent()
        assertEquals(LabPhase.WAITING, lab.phase)
        audio.say("Слушай, Петрович. Привет")
        runCurrent()
        assertEquals(LabPhase.PAUSE, lab.phase)
        lab.toggleEcho()
        advanceTimeBy(2000)
        assertTrue(audio.spoken.isEmpty())
        assertFalse(lab.echoEnabled)
        assertFalse(audio.listening)
        assertEquals(LabPhase.IDLE, lab.phase)
        lab.close()
    }

    @Test
    fun onlyAcceptedQuestionIsSentAndOnlyAnswerIsSpoken() = runTest {
        val audio = FakeLabServices()
        val lab = VoiceLabSession(this, audio.services)
        lab.toggleEcho()
        audio.say("Посторонняя речь")
        audio.say("Слушай, Петрович, сколько минут в часе?")
        runCurrent()
        assertFalse(audio.listening)
        assertEquals(LabPhase.THINKING, lab.phase)
        assertEquals(listOf(voiceQuestion("сколько минут в часе?")), audio.requests)
        advanceTimeBy(600)
        assertEquals("В часе шестьдесят минут.", lab.answer)
        assertEquals(listOf(lab.answer to SpeechVoice.MALE), audio.spoken)
        assertEquals(LabPhase.WAITING, lab.phase)
        assertTrue(audio.listening)
        lab.close()
    }

    @Test
    fun failedRequestDoesNotSpeakTheQuestion() = runTest {
        val audio = FakeLabServices()
        val lab = VoiceLabSession(this, audio.services)
        audio.response = AiResult.Error(AiFailure.ACCESS)
        lab.toggleEcho()
        audio.say("Слушай Петрович. Привет")
        advanceTimeBy(600)
        assertEquals(LabError.ACCESS, lab.error)
        assertEquals(LabPhase.WAITING, lab.phase)
        assertTrue(audio.spoken.isEmpty())
        assertTrue(lab.answer.isEmpty())
        lab.close()
    }

    @Test
    fun unloadingCancelsPendingAnswer() = runTest {
        val audio = FakeLabServices()
        val lab = VoiceLabSession(this, audio.services)
        lab.toggleEcho()
        audio.say("Слушай, Петрович, привет!")
        runCurrent()
        lab.unload()
        advanceTimeBy(2000)
        assertTrue(audio.spoken.isEmpty())
        assertFalse(audio.listening)
        assertEquals(LabPhase.IDLE, lab.phase)
        lab.close()
    }
}
