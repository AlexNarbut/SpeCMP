package ru.alarmtrade.specmp.feature.communitymaps.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.image.CmpAsyncImageWithPlaceholder
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox

/**
 * Картинка по url или из локального JPEG [preview] (фото ещё не загружено); без них, на время загрузки и при ошибке —
 * заглушка с иконкой. Размер и форму задаёт [modifier].
 */
@Composable
internal fun MapImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    preview: ByteArray? = null,
) {
    val model: Any? = preview ?: url
    if (model == null) {
        ImagePlaceholder(modifier)
    } else {
        CmpAsyncImageWithPlaceholder(
            model = model,
            contentDescription = contentDescription,
            placeholder = { ImagePlaceholder(Modifier.fillMaxSize()) },
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}

@Composable
private fun ImagePlaceholder(modifier: Modifier) {
    val colors = CmpTheme.colors
    CmpBox(modifier = modifier.background(colors.backgroundSurfaceHighlight), contentAlignment = Alignment.Center) {
        CmpIcon(
            icon = CmpIcons.Image,
            contentDescription = null,
            tint = colors.foregroundOnDarkTertiary,
            modifier = Modifier.size(CmpSize.iconL),
        )
    }
}
