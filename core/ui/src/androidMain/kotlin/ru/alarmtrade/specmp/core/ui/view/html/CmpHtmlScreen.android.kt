package ru.alarmtrade.specmp.core.ui.view.html

import android.graphics.Color
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

internal actual val htmlOpensInBrowser: Boolean = false

internal actual fun writeHtmlForBrowser(document: String): String? = null

@Composable
internal actual fun HtmlWebView(document: String, baseUrl: String, onOpenLink: (String) -> Unit, modifier: Modifier) {
    val currentOnOpenLink by rememberUpdatedState(onOpenLink)
    AndroidView(
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                webViewClient = LinkClient { url -> currentOnOpenLink(url) }
            }
        },
        modifier = modifier,
        update = { view ->
            if (view.tag != document) {
                view.tag = document
                view.loadDataWithBaseURL(baseUrl, document, "text/html", "UTF-8", null)
            }
        },
        onRelease = { it.destroy() },
    )
}

private class LinkClient(private val onOpenLink: (String) -> Unit) : WebViewClient() {
    // Навигации внутри iframe (плееры) остаются в WebView; ссылки страницы — во внешний браузер.
    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        if (!request.isForMainFrame) return false
        onOpenLink(request.url.toString())
        return true
    }
}
