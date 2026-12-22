package ru.alarmtrade.specmp.feature.device.state.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_msg_description
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_msg_description
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_title
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.SectionCard
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.CheckStateDiagnostics

internal const val STUB_CLIMATE_TAG = "stub_climate"
internal const val STUB_CAN_TAG = "stub_can"
internal const val STUB_OUTPUTS_TAG = "stub_outputs"

/**
 * Заглушки панелей климата / CAN / выходов: поля и прокрутка — как у настоящих панелей (`ClimatePanel`, `CanPanel`,
 * `OutputsPanel`); у климата шапки нет.
 */
internal fun stubDiagnostics(
    climate: @Composable () -> Unit = {},
    can: @Composable () -> Unit = {},
    outputs: @Composable () -> Unit = {},
) = CheckStateDiagnostics(
    climate = { modifier, _ ->
        climate()
        StubPanel(Strings.string.diagnostics_climate_title, description = null, compact = true) {
            modifier.testTag(STUB_CLIMATE_TAG)
        }
    },
    can = { modifier, compact ->
        can()
        StubPanel(Strings.string.diagnostics_can_title, Strings.string.diagnostics_can_msg_description, compact) {
            modifier.testTag(STUB_CAN_TAG)
        }
    },
    outputs = { modifier, compact ->
        outputs()
        StubPanel(
            Strings.string.diagnostics_outputs_title,
            Strings.string.diagnostics_outputs_msg_description,
            compact,
        ) { modifier.testTag(STUB_OUTPUTS_TAG) }
    },
)

@Composable
private fun StubPanel(
    title: StringResource,
    description: StringResource?,
    compact: Boolean,
    modifier: () -> Modifier,
) {
    CmpColumn(
        modifier = modifier().fillMaxSize().verticalScroll(rememberScrollState()).padding(CmpSpacing.space16),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        if (!compact && description != null) {
            CmpText(text = stringResource(title), style = CmpTextStyle.Headline1)
            CmpText(text = stringResource(description), style = CmpTextStyle.Paragraph2)
        }
        repeat(STUB_CARDS) { index ->
            SectionCard(title = "${index + 1}") {
                CmpText(text = stringResource(title), style = CmpTextStyle.Paragraph2)
            }
        }
    }
}

private const val STUB_CARDS = 6
