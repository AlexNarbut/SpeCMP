package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_main_btn_delete
import ru.alarmtrade.specmp.core.localization.resources.account_main_label_registered
import ru.alarmtrade.specmp.core.localization.resources.common_date_label_months
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.account.ui.presentation.AccountTags

@Composable
internal fun AccountFooter(registrationDate: LocalDate?, onDelete: () -> Unit, wide: Boolean) {
    val colors = CmpTheme.colors
    CmpColumn(modifier = Modifier.fillMaxWidth()) {
        CmpDivider()
        CmpColumn(
            modifier = Modifier.fillMaxWidth().padding(top = CmpSpacing.space20),
            horizontalAlignment = if (wide) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            if (registrationDate != null) {
                val months = stringArrayResource(Strings.array.common_date_label_months)
                val date =
                    "${registrationDate.dayOfMonth} ${months.getOrElse(registrationDate.monthNumber - 1) { "" }} " +
                        "${registrationDate.year}"
                CmpText(
                    text = stringResource(Strings.string.account_main_label_registered, date),
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                    modifier = Modifier.padding(horizontal = CmpSpacing.space4),
                )
            }
            CmpButton(
                text = stringResource(Strings.string.account_main_btn_delete),
                onClick = onDelete,
                type = CmpButtonType.TertiaryDanger,
                size = CmpButtonSize.S,
                icon = CmpIcons.Delete,
                modifier = Modifier.testTag(AccountTags.DELETE),
            )
        }
    }
}
