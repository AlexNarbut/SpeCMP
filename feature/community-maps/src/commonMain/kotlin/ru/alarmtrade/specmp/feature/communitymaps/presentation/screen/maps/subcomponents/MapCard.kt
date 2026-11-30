package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.cmpDomainColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpClickableCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.MapImage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.mapDate

/** Превью первого фото с числом фото, название, 2 строки описания, дата. */
@Composable
internal fun MapCard(map: CommunityMap, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false) {
    val colors = CmpTheme.colors
    CmpClickableCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().testTag(CommunityMapsTags.item(map.id)),
        border = if (selected) BorderStroke(SelectedBorderWidth, colors.brandPrimaryDefault) else null,
    ) {
        CmpRow(
            modifier = Modifier.padding(CmpSpacing.space12),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpBox(
                modifier = Modifier.size(PreviewWidth, PreviewHeight).clip(RoundedCornerShape(CmpRadius.cardSmall)),
            ) {
                MapImage(
                    url = map.photos.firstOrNull()?.url,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
                if (map.photos.isNotEmpty()) {
                    PhotoCountBadge(
                        count = map.photos.size,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(CmpSpacing.space4),
                    )
                }
            }
            CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
                CmpText(
                    text = map.title,
                    style = CmpTextStyle.Headline3,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                map.description?.let {
                    CmpText(
                        text = it,
                        style = CmpTextStyle.Paragraph3,
                        color = colors.foregroundOnDarkSecondaryDefault,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CmpText(
                    text = mapDate(map.createdAt),
                    style = CmpTextStyle.Additional0,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

@Composable
private fun PhotoCountBadge(count: Int, modifier: Modifier = Modifier) {
    val camera = cmpDomainColors()
    CmpRow(
        modifier = modifier
            .background(camera.cameraScrim, RoundedCornerShape(CmpRadius.tags))
            .padding(horizontal = CmpSpacing.space4, vertical = BadgePaddingV),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BadgeGap),
    ) {
        CmpIcon(
            icon = CmpIcons.PhotoLibrary,
            contentDescription = null,
            tint = camera.onCamera,
            modifier = Modifier.size(CmpSize.iconS),
        )
        CmpText(text = count.toString(), style = CmpTextStyle.Additional0, color = camera.onCamera)
    }
}

@Composable
internal fun MapCardSkeleton(modifier: Modifier = Modifier) {
    CmpCard(modifier = modifier.fillMaxWidth()) {
        CmpRow(
            modifier = Modifier.padding(CmpSpacing.space12),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpSkeleton(
                modifier = Modifier.size(PreviewWidth, PreviewHeight),
                shape = RoundedCornerShape(CmpRadius.cardSmall),
            )
            CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                CmpSkeleton(Modifier.fillMaxWidth(SKELETON_TITLE).height(CmpSpacing.space16))
                CmpSkeleton(Modifier.fillMaxWidth(SKELETON_LINE).height(CmpSpacing.space12))
                CmpSkeleton(Modifier.fillMaxWidth(SKELETON_DATE).height(CmpSpacing.space12))
            }
        }
    }
}

private val PreviewWidth = 112.dp
private val PreviewHeight = 84.dp
private val BadgePaddingV = 2.dp
private val BadgeGap = 3.dp
private const val SKELETON_TITLE = 0.9f
private const val SKELETON_LINE = 0.7f
private const val SKELETON_DATE = 0.4f

private val SelectedBorderWidth = 2.dp
