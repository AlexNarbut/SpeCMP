package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_error_failed
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_hint_retry
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_btn_confirm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_btn_write
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_error_rpm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_hint_rpm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_hint_written
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_loading_write
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_msg_confirm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_msg_intro
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_msg_written
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_title
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_title_confirm
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometerDefaults
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNoticeTone
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsResultPanel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.diagnosticsDeviceSubtitle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.subcomponents.IdleSpeedGaugeCard

@Composable
fun IdleSpeedEntry(onBack: () -> Unit) {
    val viewModel = koinViewModel<IdleSpeedViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    IdleSpeedScreen(
        state = state,
        onBack = onBack,
        onSave = viewModel::onSave,
        onConfirm = viewModel::onConfirm,
        onDismissConfirm = viewModel::onDismissConfirm,
    )
}

@Composable
internal fun IdleSpeedScreen(
    state: IdleSpeedState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onConfirm: () -> Unit,
    onDismissConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DiagnosticsScaffold(
        title = stringResource(Strings.string.diagnostics_idlespeed_title),
        onBack = onBack,
        modifier = modifier,
        subtitle = diagnosticsDeviceSubtitle(state.device),
        bottomBar = { IdleSpeedBottomBar(state = state, onSave = onSave) },
    ) { padding ->
        IdleSpeedContent(state = state, padding = padding)
    }
    state.confirmRpm?.let { rpm ->
        IdleSpeedConfirmDialog(rpm = rpm, onConfirm = onConfirm, onDismiss = onDismissConfirm)
    }
}

@Composable
private fun IdleSpeedContent(state: IdleSpeedState, padding: PaddingValues) {
    CmpAdaptiveBox(modifier = Modifier.fillMaxSize().padding(padding)) { window ->
        val compact = window.isCompact
        val sidePadding = when {
            compact -> CmpSpacing.space16
            window.atLeast(CmpWidthClass.Expanded) -> CmpSpacing.space32
            else -> CmpSpacing.space24
        }
        CmpColumn(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CmpColumn(
                modifier = Modifier
                    .padding(
                        start = sidePadding,
                        end = sidePadding,
                        top = if (compact) CmpSpacing.space16 else CmpSpacing.space24,
                        bottom = CmpSpacing.space32,
                    )
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            ) {
                CmpText(
                    text = stringResource(Strings.string.diagnostics_idlespeed_msg_intro),
                    style = CmpTextStyle.Paragraph2,
                    color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                )
                IdleSpeedGaugeCard(
                    rpm = state.rpm,
                    savedRpm = state.savedRpm,
                    maxWidth = if (compact) {
                        CmpTachometerDefaults.PhoneMaxWidth
                    } else {
                        CmpTachometerDefaults.TabletMaxWidth
                    },
                )
            }
        }
    }
}

@Composable
private fun IdleSpeedBottomBar(state: IdleSpeedState, onSave: () -> Unit) {
    val notices = idleSpeedNotices(state)
    CmpAnimatedVisibility(visible = state.canSave || notices.isNotEmpty(), from = Alignment.Bottom) {
        DiagnosticsResultPanel(notices = notices) {
            CmpAnimatedVisibility(visible = state.canSave, modifier = Modifier.weight(1f), from = Alignment.Bottom) {
                CmpButton(
                    text = stringResource(Strings.string.diagnostics_idlespeed_btn_write),
                    onClick = onSave,
                    type = CmpButtonType.Accent,
                    loading = state.saving,
                    loadingText = stringResource(Strings.string.diagnostics_idlespeed_loading_write),
                    icon = CmpIcons.Save,
                    fullWidth = true,
                )
            }
        }
    }
}

@Composable
private fun idleSpeedNotices(state: IdleSpeedState): ImmutableList<DiagnosticsNotice> = buildList {
    if (state.invalidRpm) {
        add(
            DiagnosticsNotice(
                tone = DiagnosticsNoticeTone.WARNING,
                title = stringResource(Strings.string.diagnostics_idlespeed_error_rpm),
                subtitle = stringResource(Strings.string.diagnostics_idlespeed_hint_rpm),
                key = RPM_NOTICE_KEY,
            ),
        )
    }
    when (val result = state.result) {
        null -> Unit

        is IdleSpeedResult.Saved -> add(
            DiagnosticsNotice(
                tone = DiagnosticsNoticeTone.SUCCESS,
                title = stringResource(Strings.string.diagnostics_idlespeed_msg_written, result.rpm),
                subtitle = stringResource(Strings.string.diagnostics_idlespeed_hint_written),
            ),
        )

        IdleSpeedResult.Failed -> add(
            DiagnosticsNotice(
                tone = DiagnosticsNoticeTone.ERROR,
                title = stringResource(Strings.string.diagnostics_common_error_failed),
                subtitle = stringResource(Strings.string.diagnostics_common_hint_retry),
            ),
        )
    }
}.toImmutableList()

@Composable
private fun IdleSpeedConfirmDialog(rpm: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        icon = CmpIcons.Speed.imageVector(),
        title = {
            CmpText(
                text = stringResource(Strings.string.diagnostics_idlespeed_title_confirm, rpm),
                style = CmpTextStyle.Headline2,
            )
        },
        text = {
            CmpText(
                text = stringResource(Strings.string.diagnostics_idlespeed_msg_confirm),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                CmpButton(
                    text = stringResource(Strings.string.diagnostics_idlespeed_btn_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    type = CmpButtonType.Secondary,
                )
                CmpButton(
                    text = stringResource(Strings.string.diagnostics_idlespeed_btn_confirm),
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    type = CmpButtonType.Accent,
                )
            }
        },
    )
}

private const val RPM_NOTICE_KEY = "idlespeed.rpm"
private val ContentMaxWidth = 640.dp
