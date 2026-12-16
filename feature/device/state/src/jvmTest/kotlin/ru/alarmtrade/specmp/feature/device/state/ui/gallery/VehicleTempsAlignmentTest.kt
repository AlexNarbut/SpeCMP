package ru.alarmtrade.specmp.feature.device.state.ui.gallery

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.VehicleLayers
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.VehicleSchematic
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.VehicleTemps
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

/** Числа температур не задевают линии и значки силуэта; PNG — `build/state-gallery/device-state/temps_*.png`. */
class VehicleTempsAlignmentTest {

    private fun draw(width: Int, fontScale: Float, content: @Composable () -> Unit): Image {
        val scene = ImageComposeScene(width * DENSITY, height(width) * DENSITY, Density(DENSITY.toFloat(), fontScale)) {
            AppTheme(onThemeChange = {}) { content() }
        }
        return try {
            for (frame in 0..SETTLE_FRAMES) scene.render(frame * FRAME_NANOS)
            scene.render(SETTLE_FRAMES * FRAME_NANOS)
        } finally {
            scene.close()
        }
    }

    private fun height(width: Int) = (width / RATIO).roundToInt()

    private fun state(engine: Int, cabin: Int, zones: Map<Zone, ZoneValue> = emptyMap()): VehicleState {
        val base = vehicle(
            engine = EngineInfo(EngineStatus.RUNNING, temperature = engine, rpm = 820, autostart = Autostart.Enabled),
        )
        return base.copy(power = base.power.copy(cabinTemp = cabin), zones = base.zones + zones)
    }

    /** Что нарисовано поверх фона темы [blank]. */
    private fun drawn(image: Image, blank: Image): Array<BooleanArray> {
        val (front, back) = Bitmap.makeFromImage(image) to Bitmap.makeFromImage(blank)
        return Array(front.height) { y ->
            BooleanArray(front.width) { x ->
                val (a, b) = front.getColor(x, y) to back.getColor(x, y)
                listOf(0, 8, 16).any { abs((a ushr it and BYTE) - (b ushr it and BYTE)) > CONTRAST_MIN }
            }
        }
    }

    /** Доля пикселей чисел, лежащих на линиях и значках силуэта; [rows] — часть высоты. */
    private fun covered(
        width: Int,
        rotation: Float,
        state: VehicleState,
        fontScale: Float = 1f,
        rows: ClosedFloatingPointRange<Float> = 0f..1f,
    ): Float {
        val car = draw(width, fontScale) { VehicleLayers(state, Modifier.fillMaxSize(), rotation) }
        // Контур — с закрытым капотом: на открытом число белое и сливается с фоном пустого кадра.
        val closed = state.copy(zones = state.zones - Zone.HOOD)
        val temps = draw(width, fontScale) { VehicleTemps(closed, rotation, Modifier.fillMaxSize()) }
        save(
            "temps_${if (Zone.HOOD in state.zones) "hood_" else ""}${width}_${rotation.toInt()}_${state.engine.temperature}_$fontScale",
            width,
            state,
            rotation,
            fontScale,
        )
        val blank = draw(width, fontScale) { Spacer(Modifier.fillMaxSize()) }
        val (lines, text) = drawn(car, blank) to drawn(temps, blank)
        var total = 0
        var hit = 0
        for (y in text.indices) {
            if (y.toFloat() / text.size !in rows) continue
            for (x in text[y].indices) {
                if (!text[y][x]) continue
                total++
                if (lines[y][x]) hit++
            }
        }
        assertTrue(total > 0, "Чисел нет: ширина $width, поворот $rotation")
        return hit.toFloat() / total
    }

    private fun save(name: String, width: Int, state: VehicleState, rotation: Float, fontScale: Float) {
        val image = draw(width, fontScale) { VehicleSchematic(state, Modifier.fillMaxSize(), rotation) }
        val out = File("build/state-gallery/device-state").apply { mkdirs() }
        File(out, "$name.png").writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private fun failures(widths: List<Int>, rotation: Float, fontScale: Float = 1f): List<String> =
        widths.flatMap { width ->
            listOf(64 to 21, 104 to 38, -28 to -24).mapNotNull { (engine, cabin) ->
                val share = covered(width, rotation, state(engine, cabin), fontScale)
                if (share > TOUCH_MAX) "ширина $width, $engine/$cabin °C: $share" else null
            }
        }

    @Test
    fun `upright car keeps numbers clear at every width`() =
        assertEquals(emptyList(), failures(UprightWidths, rotation = 0f))

    @Test
    fun `turned car keeps numbers clear at every height`() =
        assertEquals(emptyList(), failures(TurnedHeights, rotation = -90f))

    @Test
    fun `large system font keeps numbers clear`() {
        assertEquals(emptyList(), failures(UprightWidths, rotation = 0f, fontScale = 2f))
        assertEquals(emptyList(), failures(TurnedHeights, rotation = -90f, fontScale = 2f))
    }

    @Test
    fun `open hood holds the whole engine number`() {
        val open = state(104, 38, mapOf(Zone.HOOD to ZoneValue.ON))
        val shares = UprightWidths.associateWith { covered(it, rotation = 0f, state = open, rows = 0f..0.4f) } +
            TurnedHeights.associateWith { covered(it, rotation = -90f, state = open, rows = 0f..0.4f) }
        assertEquals(emptyMap(), shares.filterValues { it < 1f - TOUCH_MAX })
    }

    private companion object {
        // Ширины машины: колонка раскладок «две панели» (133–200), desktop (170), «Пульт» телефона (184–240).
        val UprightWidths = listOf(133, 147, 170, 184, 200, 240)

        // Высоты низкого окна: LowCarMin…LowCarMax.
        val TurnedHeights = listOf(110, 130, 150)
        const val RATIO = 0.522f
        const val DENSITY = 2
        const val SETTLE_FRAMES = 8
        const val FRAME_NANOS = 100_000_000L
        const val BYTE = 0xFF
        const val CONTRAST_MIN = 60
        const val TOUCH_MAX = 0.02f
    }
}
