package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_main_label_email
import ru.alarmtrade.specmp.core.localization.resources.account_main_label_name
import ru.alarmtrade.specmp.core.localization.resources.account_main_label_password
import ru.alarmtrade.specmp.core.localization.resources.account_main_label_phone
import ru.alarmtrade.specmp.core.localization.resources.account_main_msg_email_login
import ru.alarmtrade.specmp.core.localization.resources.account_main_title_personal
import ru.alarmtrade.specmp.core.localization.resources.account_main_title_security
import ru.alarmtrade.specmp.core.localization.resources.account_main_value_change_password
import ru.alarmtrade.specmp.core.localization.resources.account_main_value_no_name
import ru.alarmtrade.specmp.core.localization.resources.account_main_value_no_phone
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpBorder
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.ui.presentation.AccountTags
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountActions

private val RowMinHeight = 76.dp
private val NoteIcon = 16.dp

@Composable
internal fun AccountSections(profile: AccountProfile, actions: AccountActions) {
    val name = profile.name.trim()
    val phone = profile.phone?.let { PhoneNumbers.format(PhoneNumbers.fromRaw(it)) }
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24)) {
        Section(stringResource(Strings.string.account_main_title_personal)) {
            AccountRow(
                icon = CmpIcons.Person,
                label = stringResource(Strings.string.account_main_label_name),
                value = name.ifEmpty { stringResource(Strings.string.account_main_value_no_name) },
                empty = name.isEmpty(),
                trailing = CmpIcons.Edit,
                onClick = actions.onEditName,
                modifier = Modifier.testTag(AccountTags.NAME_ROW),
            )
            CmpDivider()
            AccountRow(
                icon = CmpIcons.Phone,
                label = stringResource(Strings.string.account_main_label_phone),
                value = phone ?: stringResource(Strings.string.account_main_value_no_phone),
                empty = phone == null,
                trailing = CmpIcons.Edit,
                onClick = actions.onEditPhone,
                modifier = Modifier.testTag(AccountTags.PHONE_ROW),
            )
            CmpDivider()
            AccountRow(
                icon = CmpIcons.Email,
                label = stringResource(Strings.string.account_main_label_email),
                value = profile.email,
                note = stringResource(Strings.string.account_main_msg_email_login),
            )
        }
        Section(stringResource(Strings.string.account_main_title_security)) {
            AccountRow(
                icon = CmpIcons.Lock,
                label = stringResource(Strings.string.account_main_label_password),
                value = stringResource(Strings.string.account_main_value_change_password),
                trailing = CmpIcons.ChevronRight,
                onClick = actions.onChangePassword,
                modifier = Modifier.testTag(AccountTags.PASSWORD_ROW),
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CmpText(
            text = title,
            style = CmpTextStyle.Headline3,
            color = colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.padding(horizontal = CmpSpacing.space4),
        )
        CmpCard(
            modifier = Modifier.fillMaxWidth().cmpBorder(width = 1.dp, color = colors.borderHighlight, shape = shape),
            shape = shape,
            containerColor = colors.backgroundSurfaceCard,
        ) { content() }
    }
}

@Composable
private fun AccountRow(
    icon: CmpIcons,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    empty: Boolean = false,
    note: String? = null,
    trailing: CmpIcons? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = CmpTheme.colors
    CmpRow(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .then(if (onClick != null) Modifier.cmpPressable(onClick = onClick) else Modifier)
            .padding(
                start = CmpSpacing.space16,
                end = CmpSpacing.space12,
                top = CmpSpacing.space12,
                bottom = CmpSpacing.space12,
            ),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(icon = icon, contentDescription = null, tint = colors.foregroundOnDarkSecondaryDefault)
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            CmpText(text = label, style = CmpTextStyle.Additional0, color = colors.foregroundOnDarkSecondaryDefault)
            CmpText(
                text = value,
                style = if (empty) CmpTextStyle.Paragraph1 else CmpTextStyle.Headline2,
                color = if (empty) colors.foregroundOnDarkSecondaryDefault else colors.foregroundOnDarkPrimaryDefault,
            )
            if (note != null) {
                CmpRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CmpIcon(
                        icon = CmpIcons.Lock,
                        contentDescription = null,
                        tint = colors.foregroundOnDarkSecondaryDefault,
                        modifier = Modifier.size(NoteIcon),
                    )
                    CmpText(
                        text = note,
                        style = CmpTextStyle.Paragraph3,
                        color = colors.foregroundOnDarkSecondaryDefault,
                    )
                }
            }
        }
        if (trailing != null) {
            Box(modifier = Modifier.width(CmpSize.touchMin), contentAlignment = Alignment.Center) {
                CmpIcon(icon = trailing, contentDescription = null, tint = colors.foregroundOnDarkSecondaryDefault)
            }
        }
    }
}
