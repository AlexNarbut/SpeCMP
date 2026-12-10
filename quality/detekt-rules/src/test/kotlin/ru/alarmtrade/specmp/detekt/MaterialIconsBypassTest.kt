package ru.alarmtrade.specmp.detekt

import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MaterialIconsBypassTest {
    private val rule = MaterialIcons(Config.empty)

    @Test
    fun `bypass via wildcard import`() {
        val code = """
            import androidx.compose.material.icons.*
            import androidx.compose.material.icons.filled.*

            val icon = Icons.Filled.Lock
        """.trimIndent()

        assertEquals(2, rule.lint(code).size)
    }

    @Test
    fun `bypass via import alias`() {
        val code = """
            import androidx.compose.material.icons.Icons as Glyphs
            import androidx.compose.material.icons.automirrored.filled.ArrowBack as Back

            val icon = Glyphs.AutoMirrored.Filled.Back
        """.trimIndent()

        assertEquals(2, rule.lint(code).size)
    }

    @Test
    fun `bypass via fully qualified name without import`() {
        val code = """
            fun icons() = listOf(
                androidx.compose.material.icons.Icons.Filled.Lock,
                androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                androidx.compose.material.icons
                    .Icons.Default.Add,
            )
        """.trimIndent()

        assertEquals(3, rule.lint(code).size)
    }

    @Test
    fun `bypass via typealias and qualified type`() {
        val code = """
            typealias Glyphs = androidx.compose.material.icons.Icons

            fun f(filled: androidx.compose.material.icons.Icons.Filled) = filled
        """.trimIndent()

        assertEquals(2, rule.lint(code).size)
    }

    @Test
    fun `bypass via callable reference and lambda`() {
        val code = """
            val pick = { androidx.compose.material.icons.Icons.Filled }
            val ref = androidx.compose.material.icons.Icons.Filled::class
        """.trimIndent()

        assertEquals(2, rule.lint(code).size)
    }

    @Test
    fun `bypass via own file in material icons package`() {
        val code = """
            package androidx.compose.material.icons.extra

            val icon = Icons.Filled.Lock
        """.trimIndent()

        assertEquals(1, rule.lint(code).size)
    }
}
