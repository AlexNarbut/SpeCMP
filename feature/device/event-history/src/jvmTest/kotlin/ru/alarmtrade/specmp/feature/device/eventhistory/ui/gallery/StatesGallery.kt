package ru.alarmtrade.specmp.feature.device.eventhistory.ui.gallery

import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import java.util.Locale
import kotlin.test.Test
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.time.LocalClock
import ru.alarmtrade.specmp.feature.device.eventhistory.data.mapper.toHistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.realJournal
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.toDeviceState
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.EventHistoryError
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryActions
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryContent
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryState
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryConnection
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryTail
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.appendEvents

/**
 * Состояния «Истории событий» на плашках кита — телефон 412×915, альбом 800×360, desktop 1280×800, светлая
 * и тёмная тема; PNG — в `build/state-gallery/event-history/states`. Кадр — цепочка состояний: повтор из
 * ошибки виден только после перехода `Error` → `Loading`. Запуск:
 * `./gradlew :feature:device:event-history:jvmTest --tests '*StatesGallery*'`.
 */
class StatesGallery {

    init {
        Locale.setDefault(Locale.forLanguageTag("ru-RU"))
    }

    private val outDir = File("build/state-gallery/event-history/states")
    private val base = EventHistoryState(deviceName = "Pandora DX-4GS", systemId = 107131)
    private val firstLoad = base.copy(initial = LCEState.Loading, tail = HistoryTail.Loading(0, PORTION))
    private val items = appendEvents(emptyList(), realJournal.take(PORTION).map { it.toDeviceState().toHistoryEvent() })
    private val page = base.copy(initial = LCEState.Content(Unit), items = items, tail = HistoryTail.Idle)
    private val loadError = base.copy(initial = LCEState.Error(EventHistoryError.LOAD_FAILED))
    private val empty = base.copy(initial = LCEState.Content(Unit), tail = HistoryTail.End)

    @Test
    fun gallery() {
        shot("01-loading", firstLoad)
        shot("02-waiting-connection", firstLoad.copy(connection = HistoryConnection.DISCONNECTED))
        shot("03-load-error", loadError)
        shot("04-load-error-retrying", loadError, firstLoad)
        shot("05-empty", empty)
        shot("06-list-more-error", page.copy(tail = HistoryTail.Error), scrollToTail = true)
        shot("07-list-refreshing", page.copy(initial = LCEState.Content(Unit, isUpdating = true)))
        shot(
            "08-list-update-error",
            page.copy(initial = LCEState.Content(Unit, updateError = EventHistoryError.LOAD_FAILED)),
        )
        shot("09-land-loading", firstLoad, width = LAND_W, height = LAND_H)
        shot("10-land-error", loadError, width = LAND_W, height = LAND_H)
        shot("11-land-empty", empty, width = LAND_W, height = LAND_H)
        shot("12-desk-loading", firstLoad, width = DESK_W, height = DESK_H)
        shot("13-desk-error", loadError, width = DESK_W, height = DESK_H)
        shot("14-desk-empty", empty, width = DESK_W, height = DESK_H)
    }

    private fun shot(
        name: String,
        vararg steps: EventHistoryState,
        scrollToTail: Boolean = false,
        width: Int = WIDTH,
        height: Int = HEIGHT,
    ) {
        listOf(false, true).forEach { dark ->
            val current = mutableStateOf(steps.first())
            // Задержки CmpStateContent (показ загрузки через 450 мс) идут по виртуальным часам вместе с кадрами.
            val clock = TestCoroutineScheduler()
            val scene = ImageComposeScene(width, height, Density(1f), StandardTestDispatcher(clock)) {
                CompositionLocalProvider(LocalClock provides FixedNow) {
                    AppTheme(onThemeChange = {}) {
                        val isDark = LocalThemeIsDark.current
                        SideEffect { isDark.value = dark }
                        val listState = rememberLazyListState(if (scrollToTail) items.size else 0)
                        EventHistoryContent(current.value, EventHistoryActions(), listState = listState)
                    }
                }
            }
            try {
                var time = 0L
                clock.runCurrent()
                var image = scene.render(time)
                steps.forEach { step ->
                    current.value = step
                    repeat(FRAMES) {
                        time += FRAME_NANOS
                        clock.advanceTimeBy(FRAME_MS)
                        clock.runCurrent()
                        image = scene.render(time)
                    }
                }
                val file = File(outDir, "$name-${if (dark) "dark" else "light"}.png")
                file.parentFile.mkdirs()
                file.writeBytes(image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed"))
            } finally {
                scene.close()
            }
        }
    }

    private companion object {
        const val WIDTH = 412
        const val HEIGHT = 915
        const val LAND_W = 800
        const val LAND_H = 360
        const val DESK_W = 1280
        const val DESK_H = 800
        const val PORTION = 10
        const val FRAMES = 20
        const val FRAME_NANOS = 100_000_000L
        const val FRAME_MS = 100L

        val FixedNow = object : Clock {
            override fun now(): Instant = Instant.parse("2026-12-17T09:30:00Z")
        }
    }
}
