package ru.alarmtrade.specmp.detekt

import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MaterialIconsTest {
    private val rule = MaterialIcons(Config.empty)

    @Test
    fun `reports imports of material icons`() {
        val code = """
            import androidx.compose.material.icons.Icons
            import androidx.compose.material.icons.filled.Lock

            val icon = Icons.Filled.Lock
        """.trimIndent()

        assertEquals(2, rule.lint(code).size)
    }

    @Test
    fun `does not report CmpIcons, material3 Icon and own Icons`() {
        val code = """
            import androidx.compose.material3.Icon
            import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons

            object Icons {
                val Filled = CmpIcons.Lock
            }

            val a = CmpIcons.Lock
            val b = Icons.Filled
            val c = "androidx.compose.material.icons"
        """.trimIndent()

        assertEquals(0, rule.lint(code).size)
    }
}
