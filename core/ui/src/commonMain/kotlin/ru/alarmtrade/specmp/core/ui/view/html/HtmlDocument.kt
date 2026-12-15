@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.core.ui.view.html

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpColors

internal data class HtmlPalette(
    val background: String,
    val text: String,
    val link: String,
    val border: String,
    val dark: Boolean,
) {
    companion object {
        fun of(colors: CmpColors, dark: Boolean) = HtmlPalette(
            background = colors.backgroundPagePrimary.cssHex(),
            text = colors.foregroundOnDarkPrimaryDefault.cssHex(),
            link = colors.brandPrimaryDefault.cssHex(),
            border = colors.borderPrimary.cssHex(),
            dark = dark,
        )
    }
}

internal fun Color.cssHex(): String = "#" + (toArgb() and RGB_MASK).toString(HEX).padStart(RGB_DIGITS, '0')

internal fun cmpHtmlDocument(html: String, baseUrl: String, palette: HtmlPalette): String = buildString {
    append("<!DOCTYPE html><html><head><meta charset=\"utf-8\">")
    append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
    append("<base href=\"").append(baseUrl.trimEnd('/').escapeAttribute()).append("/\">")
    append("<style>")
    append(":root{color-scheme:").append(if (palette.dark) "dark" else "light").append("}")
    append("html,body{margin:0;padding:0;background:").append(palette.background)
    append(";color:").append(palette.text).append("}")
    append("body{padding:16px;font-family:-apple-system,'Segoe UI',Roboto,'Helvetica Neue',Arial,sans-serif;")
    append("font-size:16px;line-height:1.35;overflow-wrap:anywhere}")
    append("a{color:").append(palette.link).append("}")
    append("img,video{max-width:100%;height:auto}")
    append("iframe{max-width:100%;border:0}")
    append("table{border-collapse:collapse;display:block;max-width:100%;overflow-x:auto}")
    append("td,th{border:1px solid ").append(palette.border).append(";padding:4px 8px}")
    append("</style></head><body>")
    append(html)
    append("</body></html>")
}

private fun String.escapeAttribute(): String =
    replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;").replace(">", "&gt;")

private const val RGB_MASK = 0xFFFFFF
private const val HEX = 16
private const val RGB_DIGITS = 6
