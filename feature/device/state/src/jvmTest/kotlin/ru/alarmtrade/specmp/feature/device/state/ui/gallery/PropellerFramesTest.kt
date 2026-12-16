package ru.alarmtrade.specmp.feature.device.state.ui.gallery

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.VehicleSchematic
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

/** Вращение пропеллера по кадрам; PNG — `build/state-gallery/device-state/propeller_frames.png`. */
class PropellerFramesTest {

    private fun frames(
        status: EngineStatus,
        times: List<Long>,
        zones: Map<Zone, ZoneValue> = emptyMap(),
    ): List<Image> {
        val state = vehicle(engine = EngineInfo(status, temperature = 80, rpm = 820, autostart = Autostart.Enabled))
            .let { it.copy(zones = it.zones + zones) }
        val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
            AppTheme(onThemeChange = {}) { VehicleSchematic(state, Modifier.fillMaxSize()) }
        }
        return try {
            for (frame in 0..SETTLE_FRAMES) scene.render(frame * TURN_MS * NANOS)
            times.map { scene.render((SETTLE_FRAMES * TURN_MS + it) * NANOS) }
        } finally {
            scene.close()
        }
    }

    private fun difference(a: Image, b: Image): Int {
        val (first, second) = listOf(a, b).map { Bitmap.makeFromImage(it) }
        var changed = 0
        for (y in 0 until HEIGHT) {
            for (x in 0 until WIDTH) {
                val delta = { shift: Int ->
                    abs((first.getColor(x, y) ushr shift and BYTE) - (second.getColor(x, y) ushr shift and BYTE))
                }
                if (listOf(0, 8, 16, 24).any { delta(it) > TOLERANCE }) changed++
            }
        }
        return changed
    }

    @Test
    fun `propeller moves on every frame and closes the turn`() {
        val images = frames(EngineStatus.RUNNING, (0..STEPS).map { it * TURN_MS / STEPS })
        val sheet = Surface.makeRasterN32Premul(WIDTH * images.size, HEIGHT)
        images.forEachIndexed { i, image -> sheet.canvas.drawImage(image, (i * WIDTH).toFloat(), 0f) }
        val out = File("build/state-gallery/device-state").apply { mkdirs() }
        File(out, "propeller_frames.png")
            .writeBytes(sheet.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes)

        images.zipWithNext().forEach { (a, b) -> assertTrue(difference(a, b) > 0) }
        assertEquals(0, difference(images.first(), images.last()))
    }

    @Test
    fun `propeller stays visible on the filled hood`() {
        listOf(ZoneValue.ON, ZoneValue.ALARM).forEach { hood ->
            val (a, b) = frames(EngineStatus.RUNNING, listOf(0L, TURN_MS / STEPS), mapOf(Zone.HOOD to hood))
            assertTrue(difference(a, b) > 0, "Пропеллер не виден: $hood")
        }
    }

    @Test
    fun `stopped engine draws no motion`() {
        val (a, b) = frames(EngineStatus.STOPPED, listOf(0L, TURN_MS / STEPS))
        assertEquals(0, difference(a, b))
    }

    private companion object {
        const val WIDTH = 261
        const val HEIGHT = 500
        const val TURN_MS = 1200L
        const val STEPS = 12
        const val SETTLE_FRAMES = 10
        const val NANOS = 1_000_000L
        const val BYTE = 0xFF
        const val TOLERANCE = 8
    }
}
