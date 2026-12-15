package ru.alarmtrade.specmp.core.ui.view.html

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCSignatureOverride
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSURL
import platform.UIKit.UIColor
import platform.WebKit.WKNavigationAction
import platform.WebKit.WKNavigationActionPolicy
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKNavigationTypeLinkActivated
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore
import platform.darwin.NSObject

internal actual val htmlOpensInBrowser: Boolean = false

internal actual fun writeHtmlForBrowser(document: String): String? = null

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun HtmlWebView(document: String, baseUrl: String, onOpenLink: (String) -> Unit, modifier: Modifier) {
    val currentOnOpenLink by rememberUpdatedState(onOpenLink)
    val delegate = remember { LinkDelegate { url -> currentOnOpenLink(url) } }
    val loaded = remember { LoadedDocument() }
    UIKitView(
        factory = {
            val configuration = WKWebViewConfiguration().apply {
                websiteDataStore = WKWebsiteDataStore.nonPersistentDataStore()
            }
            WKWebView(frame = CGRectMake(0.0, 0.0, 0.0, 0.0), configuration = configuration).apply {
                navigationDelegate = delegate
                setOpaque(false)
                backgroundColor = UIColor.clearColor
                scrollView.backgroundColor = UIColor.clearColor
            }
        },
        modifier = modifier,
        update = { view ->
            if (loaded.value != document) {
                loaded.value = document
                view.loadHTMLString(document, baseURL = NSURL.URLWithString(baseUrl))
            }
        },
    )
}

private class LoadedDocument(var value: String? = null)

private class LinkDelegate(private val onOpenLink: (String) -> Unit) :
    NSObject(),
    WKNavigationDelegateProtocol {
    // Навигации внутри iframe (плееры) остаются в WebView; ссылки страницы — во внешний браузер.
    @ObjCSignatureOverride
    override fun webView(
        webView: WKWebView,
        decidePolicyForNavigationAction: WKNavigationAction,
        decisionHandler: (WKNavigationActionPolicy) -> Unit,
    ) {
        val action = decidePolicyForNavigationAction
        val mainFrame = action.targetFrame?.isMainFrame() ?: true
        val url = action.request.URL?.absoluteString
        if (action.navigationType == WKNavigationTypeLinkActivated && mainFrame && url != null) {
            onOpenLink(url)
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyCancel)
        } else {
            decisionHandler(WKNavigationActionPolicy.WKNavigationActionPolicyAllow)
        }
    }
}
