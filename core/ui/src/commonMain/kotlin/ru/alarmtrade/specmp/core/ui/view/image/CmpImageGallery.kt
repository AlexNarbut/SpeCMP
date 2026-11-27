@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.core.ui.view.image

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.common_gallery_a11y_close
import ru.alarmtrade.specmp.core.localization.resources.common_gallery_a11y_next
import ru.alarmtrade.specmp.core.localization.resources.common_gallery_a11y_prev
import ru.alarmtrade.specmp.core.localization.resources.common_gallery_a11y_zoom
import ru.alarmtrade.specmp.core.localization.resources.common_gallery_format_counter
import ru.alarmtrade.specmp.core.ui.theme.cmpDomainColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpFullScreenDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpSpacer
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Фото галереи: [caption] — подпись внизу экрана, [contentDescription] — для экранного диктора. */
@Immutable
data class CmpGalleryImage(val url: String, val caption: String? = null, val contentDescription: String? = caption)

/**
 * Полноэкранная галерея: свайп, зум (щипок, двойной тап), счётчик «2 / 7», подпись фото внизу; [title] — строка под
 * счётчиком. На широком окне стрелки по бокам, на узком — внизу; клавиатура: ←/→ — листать, Esc — закрыть. На desktop
 * в шапке ещё кнопка «Масштаб» (на сенсорных экранах — только жесты).
 */
@Composable
fun CmpImageGallery(
    images: List<CmpGalleryImage>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onIndexChange: (Int) -> Unit = {},
) {
    if (images.isEmpty()) return
    CmpFullScreenDialog(onDismissRequest = onDismiss) {
        CmpImageGalleryContent(images, initialIndex, onDismiss, modifier, title, onIndexChange)
    }
}

@Composable
internal fun CmpImageGalleryContent(
    images: List<CmpGalleryImage>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onIndexChange: (Int) -> Unit = {},
    showZoomButton: Boolean = showsGalleryZoomButton(),
) {
    val count = images.size
    val pager = rememberPagerState(initialPage = initialIndex.coerceIn(0, count - 1)) { count }
    val scope = rememberCoroutineScope()
    val currentOnIndexChange by rememberUpdatedState(onIndexChange)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { currentOnIndexChange(it) } }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focus) { focus.requestFocus() }
    val zoom = remember(images) { List(count) { CmpZoomState() } }
    val camera = cmpDomainColors()
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(camera.camera)
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> scope.scrollTo(pager, pager.currentPage - 1)
                    Key.DirectionRight -> scope.scrollTo(pager, pager.currentPage + 1)
                    Key.Escape -> currentOnDismiss()
                    else -> return@onPreviewKeyEvent false
                }
                true
            },
    ) {
        val wide = cmpWindowSize.atLeast(CmpWidthClass.Medium)
        CmpColumn(modifier = Modifier.fillMaxSize()) {
            GalleryTopBar(
                counter = stringResource(Strings.string.common_gallery_format_counter, pager.currentPage + 1, count),
                title = title,
                onDismiss = onDismiss,
                zoom = zoom[pager.currentPage].takeIf { showZoomButton },
            )
            CmpBox(modifier = Modifier.fillMaxWidth().weight(1f)) {
                HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
                    CmpZoomableImage(
                        model = images[page].url,
                        contentDescription = images[page].contentDescription,
                        modifier = Modifier.fillMaxSize(),
                        state = zoom[page],
                    )
                }
                if (wide && count > 1) {
                    PrevButton(pager, scope, Modifier.align(Alignment.CenterStart).padding(CmpSpacing.space16))
                    NextButton(pager, scope, Modifier.align(Alignment.CenterEnd).padding(CmpSpacing.space16))
                }
            }
            val caption = images[pager.currentPage].caption
            val arrows = !wide && count > 1
            if (caption != null || arrows) {
                CmpRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space16),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                ) {
                    if (arrows) PrevButton(pager, scope)
                    CmpBox(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        caption?.let {
                            CmpText(
                                text = it,
                                style = CmpTextStyle.Paragraph1,
                                color = camera.onCamera,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = CaptionMaxWidth),
                            )
                        }
                    }
                    if (arrows) NextButton(pager, scope)
                }
            }
        }
    }
}

@Composable
private fun GalleryTopBar(counter: String, title: String?, onDismiss: () -> Unit, zoom: CmpZoomState?) {
    val camera = cmpDomainColors()
    CmpRow(
        modifier = Modifier.fillMaxWidth().height(CmpSize.topbar).padding(horizontal = CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIconButton(
            onClick = onDismiss,
            icon = CmpIcons.Close,
            contentDescription = stringResource(Strings.string.common_gallery_a11y_close),
            tint = camera.onCamera,
        )
        CmpColumn(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            CmpText(text = counter, style = CmpTextStyle.Headline2, color = camera.onCamera)
            title?.let {
                CmpText(
                    text = it,
                    style = CmpTextStyle.Paragraph3,
                    color = camera.onCameraVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (zoom == null) {
            CmpSpacer(modifier = Modifier.size(CmpSize.touchMin))
        } else {
            CmpIconButton(
                onClick = zoom::toggle,
                icon = if (zoom.isZoomed) CmpIcons.ZoomOut else CmpIcons.ZoomIn,
                contentDescription = stringResource(Strings.string.common_gallery_a11y_zoom),
                tint = camera.onCamera,
            )
        }
    }
}

@Composable
private fun PrevButton(pager: PagerState, scope: CoroutineScope, modifier: Modifier = Modifier) {
    CmpIconButton(
        onClick = { scope.scrollTo(pager, pager.currentPage - 1) },
        icon = CmpIcons.ChevronLeft,
        contentDescription = stringResource(Strings.string.common_gallery_a11y_prev),
        enabled = pager.currentPage > 0,
        tint = cmpDomainColors().onCamera,
        modifier = modifier,
    )
}

@Composable
private fun NextButton(pager: PagerState, scope: CoroutineScope, modifier: Modifier = Modifier) {
    CmpIconButton(
        onClick = { scope.scrollTo(pager, pager.currentPage + 1) },
        icon = CmpIcons.ChevronRight,
        contentDescription = stringResource(Strings.string.common_gallery_a11y_next),
        enabled = pager.currentPage < pager.pageCount - 1,
        tint = cmpDomainColors().onCamera,
        modifier = modifier,
    )
}

private fun CoroutineScope.scrollTo(pager: PagerState, page: Int) {
    if (page in 0 until pager.pageCount) launch { pager.animateScrollToPage(page) }
}

private val CaptionMaxWidth = 760.dp
