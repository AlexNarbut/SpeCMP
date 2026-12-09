package ru.alarmtrade.specmp.core.ui.view.html

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.common_html_a11y_back
import ru.alarmtrade.specmp.core.ui.navigation.CmpPushOverlay
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold

/**
 * [content] и поверх него, пока [page] не `null`, — экран HTML ([CmpHtmlScreen]) со сдвигом экранов приложения
 * ([CmpPushOverlay]): «назад» и стрелка зовут [onDismiss]. [document] — страница для [page],
 * `null` — показывать нечего.
 * На desktop экрана нет: страница сразу открывается в системном браузере.
 */
@Composable
fun <T : Any> CmpHtmlOverlay(
    page: T?,
    onDismiss: () -> Unit,
    document: @Composable (T) -> CmpHtmlPage?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    if (htmlOpensInBrowser) {
        Box(modifier = modifier) {
            content()
            page?.let { shown ->
                val opened = document(shown)
                if (opened == null) {
                    LaunchedEffect(shown) { currentOnDismiss() }
                } else {
                    CmpHtmlScreen(opened.title, opened.html, opened.baseUrl, onDismiss)
                }
            }
        }
        return
    }
    CmpPushOverlay(overlay = page, onBack = onDismiss, base = content, modifier = modifier) { shown ->
        document(shown)?.let { opened -> CmpHtmlScreen(opened.title, opened.html, opened.baseUrl, onDismiss) }
    }
}

/**
 * HTML с сервера целиком (картинки, таблицы, iframe) на всю доступную область: Android — `WebView`, iOS — `WKWebView`,
 * desktop — системный браузер (временный файл), сразу [onDismiss]. Относительные адреса — от [baseUrl],
 * переход по ссылке — во внешний браузер, цвета — из темы. Открывать со сдвигом — через [CmpHtmlOverlay].
 */
@Composable
fun CmpHtmlScreen(title: String, html: String, baseUrl: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val dark = LocalThemeIsDark.current.value
    val document = remember(html, baseUrl, colors, dark) {
        cmpHtmlDocument(html, baseUrl, HtmlPalette.of(colors, dark))
    }
    val uriHandler = LocalUriHandler.current
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    if (htmlOpensInBrowser) {
        LaunchedEffect(document) {
            writeHtmlForBrowser(document)?.let { uri -> safeRun { uriHandler.openUri(uri) } }
            currentOnDismiss()
        }
        return
    }
    CmpScaffold(
        modifier = modifier,
        topBar = {
            CmpTopAppBar(
                title = title,
                navigationIcon = {
                    CmpIconButton(
                        onClick = onDismiss,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.common_html_a11y_back),
                    )
                },
            )
        },
    ) { padding ->
        HtmlWebView(
            document = document,
            baseUrl = baseUrl,
            onOpenLink = { url -> safeRun { uriHandler.openUri(url) } },
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

internal expect val htmlOpensInBrowser: Boolean

/** Файл документа для браузера (desktop); `null` — не записался или платформа показывает HTML сама. */
internal expect fun writeHtmlForBrowser(document: String): String?

@Composable
internal expect fun HtmlWebView(document: String, baseUrl: String, onOpenLink: (String) -> Unit, modifier: Modifier)
