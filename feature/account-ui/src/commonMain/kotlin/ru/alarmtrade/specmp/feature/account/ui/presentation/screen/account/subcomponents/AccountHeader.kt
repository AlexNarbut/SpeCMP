package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_main_btn_change_photo
import ru.alarmtrade.specmp.core.localization.resources.account_main_value_no_name
import ru.alarmtrade.specmp.core.localization.resources.account_photo_a11y_change
import ru.alarmtrade.specmp.core.localization.resources.account_photo_a11y_uploading
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.cmpBorder
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.image.CmpAsyncImageWithPlaceholder
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.ui.presentation.AccountTags
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarChangeControl

private val AvatarCompact = 112.dp
private val AvatarWide = 128.dp
private val Badge = 48.dp
private val BadgeIcon = 22.dp
private val BadgeBorder = 3.dp
private val BadgeShift = 4.dp
private val PersonIcon = 64.dp

@Composable
internal fun AccountHeader(profile: AccountProfile, photo: AvatarChangeControl?, wide: Boolean) {
    val colors = CmpTheme.colors
    val name = profile.name.trim()
    val avatar = if (wide) AvatarWide else AvatarCompact
    val texts: @Composable () -> Unit = {
        CmpText(
            text = name.ifEmpty { profile.email },
            style = CmpTextStyle.Title2,
            textAlign = if (wide) TextAlign.Start else TextAlign.Center,
        )
        CmpText(
            text = if (name.isEmpty()) stringResource(Strings.string.account_main_value_no_name) else profile.email,
            style = CmpTextStyle.Paragraph1,
            color = colors.foregroundOnDarkSecondaryDefault,
            textAlign = if (wide) TextAlign.Start else TextAlign.Center,
        )
        if (photo != null) {
            CmpButton(
                text = stringResource(Strings.string.account_main_btn_change_photo),
                onClick = photo.onClick,
                type = CmpButtonType.Secondary,
                size = CmpButtonSize.S,
                icon = CmpIcons.PhotoCamera,
                enabled = !photo.isUploading,
                modifier = Modifier.padding(top = CmpSpacing.space8).testTag(AccountTags.CHANGE_PHOTO),
            )
        }
    }
    if (wide) {
        CmpRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space20),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Avatar(profile, photo, avatar)
            CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { texts() }
        }
    } else {
        CmpColumn(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Avatar(profile, photo, avatar, Modifier.padding(bottom = CmpSpacing.space12))
            texts()
        }
    }
}

@Composable
private fun Avatar(profile: AccountProfile, photo: AvatarChangeControl?, size: Dp, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val changeLabel = stringResource(Strings.string.account_photo_a11y_change)
    val uploadingLabel = stringResource(Strings.string.account_photo_a11y_uploading)
    val uploading = photo?.isUploading == true
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (photo == null) {
                    Modifier
                } else {
                    // Одна кнопка на аватар со значком; выступ значка за круг (BadgeShift) не нажимается.
                    Modifier
                        .cmpPressable(onClick = photo.onClick, enabled = !uploading, shape = CircleShape)
                        .semantics { contentDescription = if (uploading) uploadingLabel else changeLabel }
                        .testTag(AccountTags.AVATAR)
                },
            ),
    ) {
        val initials = accountInitials(profile.name)
        val placeholder: @Composable () -> Unit = { AvatarPlaceholder(initials) }
        val avatarUrl = profile.avatarUrl
        val clipped = Modifier.fillMaxSize().clip(CircleShape)
        if (avatarUrl == null) {
            Box(clipped) { placeholder() }
        } else {
            CmpAsyncImageWithPlaceholder(
                model = avatarUrl,
                contentDescription = null,
                placeholder = placeholder,
                modifier = clipped,
                contentScale = ContentScale.Crop,
            )
        }
        if (uploading) {
            Box(
                modifier = Modifier.matchParentSize().clip(CircleShape).background(colors.backgroundOverlay),
                contentAlignment = Alignment.Center,
            ) {
                CmpCircularProgressIndicator(
                    modifier = Modifier.size(CmpSize.iconL),
                    color = colors.foregroundOnDarkPrimaryDefault,
                )
            }
        } else if (photo != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = BadgeShift, y = BadgeShift)
                    .size(Badge)
                    .background(colors.brandPrimaryDefault, CircleShape)
                    .cmpBorder(width = BadgeBorder, color = colors.backgroundPagePrimary, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CmpIcon(
                    icon = CmpIcons.PhotoCamera,
                    contentDescription = null,
                    tint = colors.foregroundOnDarkPrimaryDefault,
                    modifier = Modifier.size(BadgeIcon),
                )
            }
        }
    }
}

@Composable
private fun AvatarPlaceholder(initials: String) {
    val colors = CmpTheme.colors
    Box(
        modifier = Modifier.fillMaxSize().background(colors.brandPrimaryHighlight, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (initials.isEmpty()) {
            CmpIcon(
                icon = CmpIcons.Person,
                contentDescription = null,
                tint = colors.foregroundOnDarkPrimaryDefault,
                modifier = Modifier.size(PersonIcon),
            )
        } else {
            CmpText(text = initials, style = CmpTextStyle.Accent3, color = colors.foregroundOnDarkPrimaryDefault)
        }
    }
}

private fun accountInitials(name: String): String = name
    .trim()
    .split(Regex("\\s+"))
    .filter { it.isNotEmpty() }
    .take(2)
    .joinToString("") { it.first().uppercase() }
