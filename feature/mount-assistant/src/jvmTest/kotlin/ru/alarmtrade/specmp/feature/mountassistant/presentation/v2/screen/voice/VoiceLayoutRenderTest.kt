package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.JournalState
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantState
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components.SearchResultsList
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components.WithKeyboard
import ru.alarmtrade.specmp.feature.mountassistant.testing.switchSetting
import ru.alarmtrade.specmp.feature.mountassistant.testing.testFacts
import ru.alarmtrade.specmp.feature.mountassistant.testing.timeSetting

/**
 * Каждая сцена первой очереди отрисовывается headless в окнах телефона и desktop, в светлой и тёмной теме, с
 * анимацией и без («уменьшить движение»): ошибка раскладки роняет измерение только на устройстве, а не при сборке.
 * Листы — в `build/voice-shots`.
 */
class VoiceLayoutRenderTest {
    private val windows = listOf("phone" to (412 to 915), "desktop" to (1280 to 800), "medium" to (800 to 1280))
    private val outDir = File("build/voice-shots")
    private val available = VoiceAvailability.Available(VoiceLimits(maxUtterance = 30.seconds, noSpeech = 3.seconds))
    private val base = VoiceAssistantState(availability = available)
    private val long = "Значит смотри, на этой машине стоит штатный иммобилайзер и метка, клиент хочет чтобы " +
        "автозапуск работал по температуре и по расписанию утром в будни, а в выходные не заводилась, и ещё надо " +
        "проверить как там турботаймер настроен, потому что"
    private val search = MountAssistantState(
        facts = testFacts,
        journal = JournalState(),
        query = "настройки прошивка",
        liveSettings = listOf(switchSetting, timeSetting),
    )

    private fun failed(error: VoiceError, text: String = "") =
        base.copy(phase = VoicePhase.Failed(error), transcript = VoiceTranscript(stable = text))

    private val scenes = mapOf(
        "idle" to base,
        "unavailable" to base.copy(availability = VoiceAvailability.Unavailable(VoiceUnavailableReason.NO_NETWORK)),
        "errDown" to base.copy(
            availability = VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN),
            nextCheckSeconds = 15,
        ),
        "permission" to base.copy(phase = VoicePhase.Permission),
        "denied" to base.copy(phase = VoicePhase.PermissionDenied),
        "connect" to base.copy(phase = VoicePhase.Connecting()),
        "silence" to base.copy(phase = VoicePhase.Listening()),
        "hear" to base.copy(
            phase = VoicePhase.Listening(hearing = true),
            transcript = VoiceTranscript(stable = "Ну это поставь время автозапуска ", tail = "двадцать минут"),
            elapsedSeconds = 4,
            level = 0.7f,
        ),
        "hearLong" to base.copy(
            phase = VoicePhase.Listening(hearing = true),
            transcript = VoiceTranscript(stable = "$long ", tail = "дизель и зимой"),
            elapsedSeconds = 21,
        ),
        "process" to base.copy(
            phase = VoicePhase.Processing,
            transcript = VoiceTranscript(stable = "ну это поставь время автозапуска двадцать минут"),
            elapsedSeconds = 4,
        ),
        "done" to base.copy(phase = VoicePhase.Done("Поставь время автозапуска двадцать минут", spoken = true)),
        "nothing" to base.copy(phase = VoicePhase.NothingHeard),
        "cancelled" to base.copy(phase = VoicePhase.Idle(IdleNotice.CANCELLED)),
        "tooShort" to base.copy(phase = VoicePhase.Idle(IdleNotice.TOO_SHORT)),
        "tooShortHold" to base.copy(phase = VoicePhase.Idle(IdleNotice.TOO_SHORT_HOLD)),
        "limit" to base.copy(phase = VoicePhase.LimitReached, transcript = VoiceTranscript(stable = long)),
        "kbdOpen" to base.copy(phase = VoicePhase.TextEntry(TextOrigin.MANUAL)),
        "kbdTyping" to base.copy(phase = VoicePhase.TextEntry(TextOrigin.MANUAL), draft = "Где турботаймер"),
        "listenToKbd" to base.copy(
            phase = VoicePhase.TextEntry(TextOrigin.RECORDING),
            draft = "Поставь время автозапуска двадцать",
        ),
        "editRecognized" to base.copy(
            phase = VoicePhase.TextEntry(TextOrigin.EDIT),
            draft = "Поставь время автозапуска двадцать минут",
        ),
        "kbdToVoice" to base.copy(
            phase = VoicePhase.Listening(hearing = true),
            transcript = VoiceTranscript(prefix = "Где турботаймер", tail = "и как его включить"),
        ),
        "errOverload" to failed(VoiceError.Overloaded(12)),
        "errOverloadOver" to failed(VoiceError.Overloaded(0)),
        "errDropped" to failed(VoiceError.ConnectionLost, "Поставь время автозапуска"),
        "errTimeout" to failed(VoiceError.Timeout, "Поставь время"),
        "errUnrecognized" to failed(VoiceError.NotRecognized),
        "errMicBusy" to failed(VoiceError.MicrophoneBusy),
        "errOther" to failed(VoiceError.Other),
        "errMinimized" to base.copy(phase = VoicePhase.Idle(IdleNotice.MINIMIZED), draft = "Поставь время автозапуска"),
    )

    private val actions = VoiceAssistantActions(
        onBack = {},
        onFeed = {},
        onMic = {},
        onHoldStart = {},
        onHoldEnd = {},
        onCancel = {},
        onText = {},
        onRetry = {},
        onAddMore = {},
        onEdit = {},
        onDraftChange = {},
        onSend = {},
        onExample = {},
        onSendRecognized = {},
        onPermissionContinue = {},
        onPermissionDismiss = {},
        onOpenSettings = {},
    )

    @Test
    fun `every queue one scene renders in every window and theme`() {
        outDir.mkdirs()
        var shots = 0
        scenes.forEach { (name, state) ->
            windows.forEach { (window, size) ->
                listOf(false, true).forEach { dark ->
                    val png = render(size.first, size.second, dark) { Screen(state, still = false) }
                    File(outDir, "$name-$window${if (dark) "-dark" else ""}.png").writeBytes(png)
                    shots++
                }
            }
        }
        assertEquals(scenes.size * windows.size * 2, shots)
    }

    @Test
    fun `scenes render without motion`() {
        outDir.mkdirs()
        listOf("idle", "connect", "silence", "hear", "process").forEach { name ->
            val png = render(412, 915, dark = true) { Screen(scenes.getValue(name), still = true) }
            File(outDir, "$name-phone-still.png").writeBytes(png)
        }
    }

    private val cleaned = base.copy(
        phase = VoicePhase.Done(
            text = "Поставь время автозапуска 20 минут",
            spoken = true,
            verbatim = "Ну это поставь время автозапуска 10. Нет, 20 минут",
        ),
    )

    @Test
    fun `filler cleanup strikes the removed words then shows the cleaned text`() {
        outDir.mkdirs()
        listOf("phone" to (412 to 915), "desktop" to (1280 to 800)).forEach { (window, size) ->
            listOf(false, true).forEach { dark ->
                val scene = scene(size.first, size.second, dark) { Screen(cleaned, still = false) }
                try {
                    (0L..CLEANUP_MS.last() step CLEANUP_STEP_MS).forEach { ms ->
                        val image = scene.render(ms * MS_NANOS)
                        if (ms !in CLEANUP_MS) return@forEach
                        val file = File(outDir, "cleanup-$window-${ms}ms${if (dark) "-dark" else ""}.png")
                        file.writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
                    }
                } finally {
                    scene.close()
                }
            }
        }
        val still = render(412, 915, dark = true) { Screen(cleaned, still = true) }
        File(outDir, "cleanup-phone-still-dark.png").writeBytes(still)
    }

    private val keyboardScenes = mapOf(
        "kbdOpen" to scenes.getValue("kbdOpen"),
        "kbdTyping" to base.copy(
            phase = VoicePhase.TextEntry(TextOrigin.MANUAL),
            draft = "Где включается турботаймер на дизел",
        ),
        "kbdTypingLong" to base.copy(phase = VoicePhase.TextEntry(TextOrigin.MANUAL), draft = long),
        "listenToKbd" to scenes.getValue("listenToKbd"),
        "editRecognized" to scenes.getValue("editRecognized"),
    )

    @Test
    fun `text mode renders above the system keyboard on the phone`() {
        outDir.mkdirs()
        keyboardScenes.forEach { (name, state) ->
            listOf(false, true).forEach { dark ->
                val png =
                    render(412, 915, dark) {
                        WithKeyboard(open = true) { Screen(state, still = false, keyboard = true) }
                    }
                File(outDir, "$name-phone-keyboard${if (dark) "-dark" else ""}.png").writeBytes(png)
            }
        }
    }

    @Test
    fun `voice to text and keyboard transitions render mid-flight`() {
        outDir.mkdirs()
        val idle = scenes.getValue("idle")
        val text = scenes.getValue("kbdOpen")
        val typing = keyboardScenes.getValue("kbdTyping")
        transition("morph-voice-to-text", idle to false, text to false, still = false)
        transition("morph-text-to-voice", text to true, scenes.getValue("kbdToVoice") to false, still = false)
        transition("kbd-open", typing to false, typing to true, still = false)
        transition("kbd-open-still", typing to false, typing to true, still = true)
    }

    private fun transition(
        name: String,
        from: Pair<VoiceAssistantState, Boolean>,
        to: Pair<VoiceAssistantState, Boolean>,
        still: Boolean,
    ) {
        listOf(false, true).forEach { dark ->
            var current by mutableStateOf(from)
            val scene = scene(412, 915, dark) {
                WithKeyboard(open = current.second) { Screen(current.first, still = still, keyboard = current.second) }
            }
            try {
                var clock = 0L
                repeat(FRAMES) { scene.render(clock).also { clock += FRAME_NANOS } }
                current = to
                val start = clock
                TRANSITION_MS.forEach { ms ->
                    val image = scene.render(start + ms * MS_NANOS)
                    val file = File(outDir, "$name-${ms}ms${if (dark) "-dark" else ""}.png")
                    file.writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
                }
            } finally {
                scene.close()
            }
        }
    }

    @Composable
    private fun Screen(state: VoiceAssistantState, still: Boolean, keyboard: Boolean? = null) {
        VoiceAssistantScreen(
            state = state,
            facts = testFacts,
            actions = actions,
            still = still,
            results = { SearchResultsList(search, testFacts, onTile = {}) },
            keyboard = keyboard,
        )
    }

    private fun render(width: Int, height: Int, dark: Boolean, content: @Composable () -> Unit): ByteArray {
        val scene = scene(width, height, dark, content)
        return try {
            var image = scene.render(0)
            for (frame in 1..FRAMES) image = scene.render(frame * FRAME_NANOS)
            checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes
        } finally {
            scene.close()
        }
    }

    private fun scene(width: Int, height: Int, dark: Boolean, content: @Composable () -> Unit) =
        ImageComposeScene(width, height, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                val isDark = LocalThemeIsDark.current
                SideEffect { isDark.value = dark }
                content()
            }
        }

    private companion object {
        const val FRAMES = 12
        const val FRAME_NANOS = 100_000_000L
        const val MS_NANOS = 1_000_000L
        val TRANSITION_MS = listOf(0L, 100L, 200L, 300L, 450L, 600L)
        const val CLEANUP_STEP_MS = 50L
        val CLEANUP_MS = listOf(0L, 200L, 450L, 1000L, 1350L, 2000L)
    }
}
