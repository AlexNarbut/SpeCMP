package ru.alarmtrade.specmp.core.ui.view.image

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.common_attachment_a11y_open
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Плитка файла-вложения 120 dp: превью 4:3 (картинка) или значок типа, под ним подпись в две строки. */
@Composable
fun CmpAttachmentTile(
    label: String,
    kind: CmpAttachmentKind,
    previewUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardSmall)
    val description = stringResource(Strings.string.common_attachment_a11y_open, label)
    CmpColumn(
        modifier = modifier.width(TileWidth).cmpPressable(onClick = onClick, shape = shape),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(TILE_ASPECT)
                .clip(shape)
                .background(colors.backgroundSurfaceHighlight)
                .border(CmpBorderWidth.listItem, colors.borderHighlight, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (kind == CmpAttachmentKind.Image && previewUrl != null) {
                CmpAsyncImage(
                    model = previewUrl,
                    contentDescription = description,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                val pdf = kind == CmpAttachmentKind.Pdf
                val iconTint = if (pdf) colors.errorDefault else colors.foregroundOnDarkSecondaryDefault
                CmpIcon(
                    icon = when (kind) {
                        CmpAttachmentKind.Image -> CmpIcons.Image
                        CmpAttachmentKind.Pdf -> CmpIcons.PictureAsPdf
                        CmpAttachmentKind.Other -> CmpIcons.Description
                    },
                    contentDescription = description,
                    tint = iconTint,
                    modifier = Modifier.size(CmpSize.iconL),
                )
            }
        }
        CmpText(text = label, style = CmpTextStyle.Paragraph3, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

private const val TILE_ASPECT = 4f / 3f
private val TileWidth = 120.dp
