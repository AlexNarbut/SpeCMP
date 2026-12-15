package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class VoiceCleanupTest {

    private fun removed(verbatim: String, cleaned: String): List<String> =
        assertNotNull(voiceCleanupOf(verbatim, cleaned)).words.filter { it.removed }.map { it.text }

    @Test
    fun `self correction drops the first number and the no`() {
        assertEquals(listOf("10.", "Нет,"), removed("10. Нет, 20 минут", "20 минут"))
    }

    @Test
    fun `english fillers are struck`() {
        assertEquals(
            listOf("Um,", "like,"),
            removed("Um, like, show me the autostart duration", "Show me the autostart duration"),
        )
    }

    @Test
    fun `russian fillers are struck and case does not matter`() {
        val cleanup =
            assertNotNull(voiceCleanupOf("Ну это покажи короче время автозапуска", "Покажи время автозапуска"))

        assertEquals(listOf("Ну", "это", "короче"), cleanup.words.filter { it.removed }.map { it.text })
        assertEquals(3, cleanup.removedCount)
        assertEquals(VoiceCleanupStage.STRUCK, cleanup.firstStage(still = false))
    }

    @Test
    fun `the same text gives nothing to strike`() {
        assertNull(voiceCleanupOf("Покажи время автозапуска", "Покажи время автозапуска"))
    }

    @Test
    fun `punctuation case and yo differences are not a cleanup`() {
        assertNull(voiceCleanupOf("покажи, ещё время автозапуска", "Покажи еще время автозапуска."))
        assertNull(voiceCleanupOf("где турботаймер — ", "Где турботаймер?"))
    }

    @Test
    fun `number with a dot matches the bare number`() {
        assertEquals(listOf("ну"), removed("ну поставь 20. минут", "Поставь 20 минут"))
    }

    @Test
    fun `of repeated words the last one is kept`() {
        val words = assertNotNull(voiceCleanupOf("20, нет, 20 минут", "20 минут")).words

        assertEquals(listOf(true, true, false, false), words.map { it.removed })
    }

    @Test
    fun `replaced word is struck and only appears in the cleaned text`() {
        assertEquals(listOf("двадцать"), removed("поставь двадцать минут", "Поставь 20 минут"))
    }

    @Test
    fun `only added words leave nothing to strike`() {
        val cleanup = assertNotNull(voiceCleanupOf("покажи время", "Покажи время автозапуска"))

        assertEquals(0, cleanup.removedCount)
        assertEquals(VoiceCleanupStage.CLEANED, cleanup.firstStage(still = false))
    }

    @Test
    fun `reduce motion shows the cleaned text at once`() {
        val cleanup = voiceCleanupOf("ну покажи время", "Покажи время")

        assertEquals(VoiceCleanupStage.CLEANED, cleanup.firstStage(still = true))
        assertEquals(VoiceCleanupStage.CLEANED, null.firstStage(still = false))
    }

    @Test
    fun `standalone punctuation is never struck`() {
        val words = assertNotNull(voiceCleanupOf("ну — покажи время", "Покажи время")).words

        assertEquals(listOf(true, false, false, false), words.map { it.removed })
    }

    @Test
    fun `phrases of the test backend samples`() {
        assertEquals(
            listOf("Короче,", "10.", "Нет,"),
            removed("Короче, поставь время прогрева: 10. Нет, 20 минут.", "Поставь время прогрева 20 минут."),
        )
        assertEquals(listOf("Ну", "это"), removed("Ну это покажи время автозапуска.", "Покажи время автозапуска."))
        assertNull(voiceCleanupOf("Какая прошивка стоит?", "Какая прошивка стоит?"))
        assertNull(
            voiceCleanupOf("Like, show me the turbo timer settings.", "Like, show me the turbo timer settings."),
        )
    }
}
