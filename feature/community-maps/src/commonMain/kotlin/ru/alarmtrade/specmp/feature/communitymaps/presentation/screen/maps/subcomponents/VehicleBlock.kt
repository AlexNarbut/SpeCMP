package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_format_meta
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_btn_change_vehicle
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_label_last_selected
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.MapImage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.yearsText
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsVehicle

/** Авто вкладки «Карты»: последнее выбранное и «Сменить авто». */
@Composable
internal fun VehicleBlock(vehicle: MapsVehicle.Selected, onChange: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val car = vehicle.car
    CmpCard(modifier = modifier.fillMaxWidth()) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space12),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MapImage(
                    url = car?.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(PhotoWidth, PhotoHeight).clip(RoundedCornerShape(CmpRadius.cardSmall)),
                )
                CmpColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
                ) {
                    CmpText(text = vehicle.title, style = CmpTextStyle.Headline2)
                    car?.let {
                        val years = yearsText(it.years)
                        CmpText(
                            text = if (it.name.isBlank()) {
                                years
                            } else {
                                stringResource(Strings.string.communitymaps_common_format_meta, years, it.name)
                            },
                            style = CmpTextStyle.Paragraph3,
                            color = colors.foregroundOnDarkSecondaryDefault,
                        )
                    }
                    CmpRow(
                        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CmpIcon(
                            icon = CmpIcons.History,
                            contentDescription = null,
                            tint = colors.foregroundOnDarkSecondaryDefault,
                            modifier = Modifier.size(CmpSize.iconS),
                        )
                        CmpText(
                            text = stringResource(Strings.string.communitymaps_maps_label_last_selected),
                            style = CmpTextStyle.Additional0,
                            color = colors.foregroundOnDarkSecondaryDefault,
                        )
                    }
                }
            }
            CmpButton(
                text = stringResource(Strings.string.communitymaps_maps_btn_change_vehicle),
                onClick = onChange,
                type = CmpButtonType.Secondary,
                size = CmpButtonSize.S,
                icon = CmpIcons.SwapHoriz,
                fullWidth = true,
                modifier = Modifier.testTag(CommunityMapsTags.CHANGE_VEHICLE),
            )
        }
    }
}

private val PhotoWidth = 96.dp
private val PhotoHeight = 64.dp
