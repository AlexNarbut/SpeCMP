package ru.alarmtrade.specmp.core.ui.view.html

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import co.touchlab.kermit.Logger
import java.io.File
import java.io.IOException

internal actual val htmlOpensInBrowser: Boolean = true

internal actual fun writeHtmlForBrowser(document: String): String? = try {
    File.createTempFile("specmp-html-", ".html").apply {
        deleteOnExit()
        writeText(document)
    }.toURI().toString()
} catch (e: IOException) {
    Logger.w(e) { "Html file for browser failed" }
    null
}

@Composable
internal actual fun HtmlWebView(document: String, baseUrl: String, onOpenLink: (String) -> Unit, modifier: Modifier) =
    Unit
