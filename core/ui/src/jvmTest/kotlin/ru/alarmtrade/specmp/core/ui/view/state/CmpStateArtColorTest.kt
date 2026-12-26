package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.core.ui.theme.tokens.DarkCmpColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.LightCmpColors

/** Роли сцен в Compose (lerp в Oklab над `CmpTheme.colors`) совпадают с hex, посчитанными генератором для SVG. */
class CmpStateArtColorTest {

    @Test
    fun `mix interpolates in oklab like css color-mix`() {
        val gray = LightCmpColors.artMix(Color.White, Color.Black, percent = 50)
        assertChannels(0x63, 0x63, 0x63, gray, "white 50% / black")
    }

    @Test
    fun `translucent token is composited over page`() {
        val ink = Color.Black.copy(alpha = 0.5f)
        val mixed = LightCmpColors.artToken(ink)
        assertEquals(1f, mixed.alpha)
        assertEquals(ink.compositeOver(LightCmpColors.backgroundPagePrimary), mixed)
    }

    @Test
    fun `scene colors match generated svg in both themes`() {
        CmpStateScene.entries.forEach { scene ->
            listOf(false to LightCmpColors, true to DarkCmpColors).forEach { (dark, colors) ->
                val fills = svgColors(scene, dark)
                val elements = scene.artElements()
                assertEquals(elements.size, fills.size, "$scene: число элементов")
                elements.zip(fills).forEach { (element, hex) ->
                    val expected = hex.removePrefix("#").toInt(HEX)
                    assertChannels(
                        expected shr RED_SHIFT and BYTE,
                        expected shr GREEN_SHIFT and BYTE,
                        expected and BYTE,
                        colors.stateArtColor(element.role, dark),
                        "$scene ${element.role} dark=$dark",
                    )
                }
            }
        }
    }

    private fun svgColors(scene: CmpStateScene, dark: Boolean): List<String> {
        val kebab = scene.name.replace(Regex("(?<!^)([A-Z])"), "-$1").lowercase()
        val file = File(SVG_DIR, if (dark) "$kebab-dark.svg" else "$kebab.svg")
        return Regex("""(?:fill|stroke)="(#[0-9a-f]{6})"""").findAll(file.readText()).map { it.groupValues[1] }.toList()
    }

    private fun assertChannels(red: Int, green: Int, blue: Int, actual: Color, label: String) {
        val got = listOf(actual.red, actual.green, actual.blue).map { (it * BYTE).roundToInt() }
        listOf(red, green, blue).zip(got).forEach { (want, have) ->
            assertTrue(abs(want - have) <= TOLERANCE, "$label: ожидали ${listOf(red, green, blue)}, получили $got")
        }
    }

    private companion object {
        const val SVG_DIR = "../../design/res/illustrations/state/svg"
        const val HEX = 16
        const val BYTE = 255
        const val RED_SHIFT = 16
        const val GREEN_SHIFT = 8
        const val TOLERANCE = 1
    }
}
