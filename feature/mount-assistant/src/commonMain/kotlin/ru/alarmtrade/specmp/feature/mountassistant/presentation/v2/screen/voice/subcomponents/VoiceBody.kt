package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.common_error_server
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_add_more
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_continue
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_not_now
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_open_settings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_retry_in
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_send
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_send_as_is
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_item_final_text
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_item_recorded
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_can_type
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_cancelled
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_denied
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_dropped
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_limit
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_mic_busy
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_minimized
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_no_network
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_nothing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_overload
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_permission
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_service_down
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_timeout
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_too_short
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_too_short_hold
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_unrecognized
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_denied
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_dropped
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_limit
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_mic_busy
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_minimized
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_no_network
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_nothing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_overload
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_permission
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_service_down
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_timeout
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_unrecognized
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.IdleNotice
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.TextOrigin
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceAssistantActions
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceAssistantState
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceError
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoicePhase

private const val FIRST_CHECK_SECONDS = 5
private val StepsGap = 18.dp
private val ResultsPadding = 4.dp

/** Общее для блоков тела; [results] `null` — запрос в поиске ассистента уже сброшен, показывать нечего. */
@Immutable
internal class VoiceBodyContext(
    val color: Color,
    val time: FloatState,
    val still: Boolean,
    val centered: Boolean,
    val deviceTitle: String,
    val onLongChange: (Boolean) -> Unit,
    val results: (@Composable () -> Unit)?,
)

/** Есть ли у состояния собственное тело: в широком окне пустая колонка занята примерами. */
internal fun VoiceAssistantState.hasBody(): Boolean = when (val current = phase) {
    is VoicePhase.Connecting -> false
    is VoicePhase.TextEntry -> current.verbatim != null || (current.origin == TextOrigin.MANUAL && draft.isEmpty())
    else -> true
}

@Composable
internal fun ColumnScope.VoiceBody(
    state: VoiceAssistantState,
    context: VoiceBodyContext,
    actions: VoiceAssistantActions,
) {
    when (val phase = state.phase) {
        is VoicePhase.Idle -> IdleBody(state, phase.notice, context, actions)

        VoicePhase.Permission -> PermissionBody(context.color, actions)

        VoicePhase.PermissionDenied -> DeniedBody(state, context.color, actions)

        is VoicePhase.Connecting -> Unit

        is VoicePhase.Listening -> ListeningBody(state, phase, context)

        VoicePhase.Processing -> ProcessingBody(state)

        is VoicePhase.Done -> {
            VoiceHeard(
                text = phase.text,
                spoken = phase.spoken,
                verbatim = phase.verbatim,
                still = context.still,
                onEdit = actions.onEdit,
            )
            context.results?.let { results ->
                VoicePanel(color = context.color, padding = ResultsPadding) { results() }
            }
        }

        VoicePhase.NothingHeard -> VoiceNotice(
            color = context.color,
            icon = CmpIcons.HearingDisabled,
            title = stringResource(Strings.string.mountassistant_voice_title_nothing),
            text = stringResource(Strings.string.mountassistant_voice_msg_nothing),
        ) { RetryButton(CmpIcons.Mic, actions) }

        VoicePhase.LimitReached -> LimitBody(state, context.color, actions)

        is VoicePhase.Failed -> FailedBody(state, phase.error, context.color, actions)

        is VoicePhase.TextEntry -> TextEntryBody(state, phase, context, actions)
    }
}

@Composable
private fun TextEntryBody(
    state: VoiceAssistantState,
    phase: VoicePhase.TextEntry,
    context: VoiceBodyContext,
    actions: VoiceAssistantActions,
) {
    when {
        phase.verbatim != null -> VoiceVerbatim(phase.verbatim)
        state.hasBody() -> VoiceExamples(context.deviceTitle, compact = true, onExample = actions.onExample)
    }
}

@Composable
private fun ColumnScope.IdleBody(
    state: VoiceAssistantState,
    notice: IdleNotice?,
    context: VoiceBodyContext,
    actions: VoiceAssistantActions,
) {
    when {
        state.unavailable == VoiceUnavailableReason.NO_NETWORK -> {
            VoiceNotice(
                color = context.color,
                icon = CmpIcons.CloudOff,
                title = stringResource(Strings.string.mountassistant_voice_title_no_network),
                text = stringResource(Strings.string.mountassistant_voice_msg_no_network),
            )
            VoiceInlineField(state.draft, actions)
        }

        state.unavailable == VoiceUnavailableReason.SERVICE_DOWN -> VoiceNotice(
            color = context.color,
            icon = CmpIcons.CloudOff,
            title = stringResource(Strings.string.mountassistant_voice_title_service_down),
            text = stringResource(
                Strings.string.mountassistant_voice_msg_service_down,
                state.nextCheckSeconds ?: FIRST_CHECK_SECONDS,
            ),
        )

        notice == IdleNotice.MINIMIZED -> {
            VoiceNotice(
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                icon = CmpIcons.PauseCircle,
                title = stringResource(Strings.string.mountassistant_voice_title_minimized),
                text = stringResource(Strings.string.mountassistant_voice_msg_minimized),
            )
            VoiceInlineField(state.draft, actions)
        }

        else -> {
            val pill = when (notice) {
                IdleNotice.CANCELLED -> CmpIcons.Close to Strings.string.mountassistant_voice_msg_cancelled
                IdleNotice.TOO_SHORT -> CmpIcons.Mic to Strings.string.mountassistant_voice_msg_too_short
                IdleNotice.TOO_SHORT_HOLD -> CmpIcons.Mic to Strings.string.mountassistant_voice_msg_too_short_hold
                IdleNotice.MINIMIZED, null -> null
            }
            if (pill != null) {
                VoiceIdlePill(
                    icon = pill.first,
                    text = stringResource(pill.second),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            VoiceExamples(context.deviceTitle, compact = notice != null, onExample = actions.onExample)
        }
    }
}

@Composable
private fun PermissionBody(color: Color, actions: VoiceAssistantActions) {
    VoiceNotice(
        color = color,
        icon = CmpIcons.Mic,
        title = stringResource(Strings.string.mountassistant_voice_title_permission),
        text = stringResource(Strings.string.mountassistant_voice_msg_permission),
    ) {
        CmpButton(
            text = stringResource(Strings.string.mountassistant_voice_btn_continue),
            onClick = actions.onPermissionContinue,
            type = CmpButtonType.Accent,
            size = CmpButtonSize.XL,
            fullWidth = true,
        )
        CmpButton(
            text = stringResource(Strings.string.mountassistant_voice_btn_not_now),
            onClick = actions.onPermissionDismiss,
            type = CmpButtonType.Secondary,
            fullWidth = true,
        )
    }
}

@Composable
private fun DeniedBody(state: VoiceAssistantState, color: Color, actions: VoiceAssistantActions) {
    VoiceNotice(
        color = color,
        icon = CmpIcons.MicOff,
        title = stringResource(Strings.string.mountassistant_voice_title_denied),
        text = stringResource(Strings.string.mountassistant_voice_msg_denied),
    ) {
        CmpButton(
            text = stringResource(Strings.string.mountassistant_voice_btn_open_settings),
            onClick = actions.onOpenSettings,
            type = CmpButtonType.Accent,
            size = CmpButtonSize.XL,
            icon = CmpIcons.Settings,
            fullWidth = true,
        )
    }
    VoiceInlineField(state.draft, actions)
}

@Composable
private fun ListeningBody(state: VoiceAssistantState, phase: VoicePhase.Listening, context: VoiceBodyContext) {
    if (phase.hearing || state.transcript.prefix.isNotBlank()) {
        VoiceLiveText(
            transcript = state.transcript,
            elapsedSeconds = state.elapsedSeconds,
            color = context.color,
            time = context.time,
            centered = context.centered,
            onLongChange = context.onLongChange,
        )
    } else {
        VoiceSilence(context.color, context.time, state.limits.noSpeech, context.still)
    }
}

@Composable
private fun ProcessingBody(state: VoiceAssistantState) {
    CmpColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(StepsGap)) {
        val text = state.transcript.full
        if (text.isNotBlank()) VoiceHeard(text = text, spoken = true, centered = true)
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
            VoiceStep(
                text = stringResource(
                    Strings.string.mountassistant_voice_item_recorded,
                    recordTime(state.elapsedSeconds),
                ),
                done = true,
            )
            VoiceStep(text = stringResource(Strings.string.mountassistant_voice_item_final_text), done = false)
        }
    }
}

@Composable
private fun LimitBody(state: VoiceAssistantState, color: Color, actions: VoiceAssistantActions) {
    VoiceNotice(
        color = color,
        icon = CmpIcons.Timer,
        title = stringResource(
            Strings.string.mountassistant_voice_title_limit,
            state.limits.maxUtterance.inWholeSeconds.toInt(),
        ),
        text = stringResource(Strings.string.mountassistant_voice_msg_limit),
    )
    VoiceHeard(text = state.transcript.full, spoken = true, onEdit = actions.onEdit)
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpButton(
            text = stringResource(Strings.string.mountassistant_voice_btn_send),
            onClick = actions.onSendRecognized,
            type = CmpButtonType.Accent,
            modifier = Modifier.weight(1f),
            icon = CmpIcons.Send,
            fullWidth = true,
        )
        CmpButton(
            text = stringResource(Strings.string.mountassistant_voice_btn_add_more),
            onClick = actions.onAddMore,
            modifier = Modifier.weight(1f),
            enabled = state.unavailable == null,
            type = CmpButtonType.Secondary,
            icon = CmpIcons.Mic,
            fullWidth = true,
        )
    }
}

@Composable
private fun FailedBody(state: VoiceAssistantState, error: VoiceError, color: Color, actions: VoiceAssistantActions) {
    when (error) {
        is VoiceError.Overloaded -> OverloadedBody(error.secondsLeft, color, actions)

        VoiceError.ConnectionLost -> {
            val kept = state.transcript.full
            VoiceNotice(
                color = color,
                icon = CmpIcons.SignalWifiBad,
                title = stringResource(Strings.string.mountassistant_voice_title_dropped),
                text = kept.takeIf { it.isNotBlank() }
                    ?.let { stringResource(Strings.string.mountassistant_voice_msg_dropped, it) },
            ) {
                RetryButton(CmpIcons.Mic, actions)
                if (kept.isNotBlank()) {
                    CmpButton(
                        text = stringResource(Strings.string.mountassistant_voice_btn_send_as_is),
                        onClick = actions.onSendRecognized,
                        type = CmpButtonType.Secondary,
                        icon = CmpIcons.Edit,
                        fullWidth = true,
                    )
                }
            }
        }

        VoiceError.Timeout -> VoiceNotice(
            color = color,
            icon = CmpIcons.TimerOff,
            title = stringResource(Strings.string.mountassistant_voice_title_timeout),
            text = stringResource(Strings.string.mountassistant_voice_msg_timeout),
        ) { RetryButton(CmpIcons.Replay, actions) }

        VoiceError.NotRecognized -> VoiceNotice(
            color = color,
            icon = CmpIcons.Hearing,
            title = stringResource(Strings.string.mountassistant_voice_title_unrecognized),
            text = stringResource(Strings.string.mountassistant_voice_msg_unrecognized),
        ) { RetryButton(CmpIcons.Mic, actions) }

        VoiceError.MicrophoneBusy -> VoiceNotice(
            color = color,
            icon = CmpIcons.PhoneInTalk,
            title = stringResource(Strings.string.mountassistant_voice_title_mic_busy),
            text = stringResource(Strings.string.mountassistant_voice_msg_mic_busy),
        )

        VoiceError.Other -> VoiceNotice(
            color = color,
            icon = CmpIcons.ErrorOutline,
            title = stringResource(Strings.string.common_error_server),
        ) { RetryButton(CmpIcons.Replay, actions) }
    }
}

@Composable
private fun OverloadedBody(secondsLeft: Int, color: Color, actions: VoiceAssistantActions) {
    val waiting = secondsLeft > 0
    val canType = stringResource(Strings.string.mountassistant_voice_msg_can_type)
    VoiceNotice(
        color = color,
        icon = CmpIcons.HourglassTop,
        title = stringResource(Strings.string.mountassistant_voice_title_overload),
        text = if (waiting) {
            pluralStringResource(Strings.plurals.mountassistant_voice_msg_overload, secondsLeft, secondsLeft)
        } else {
            canType
        },
    ) {
        if (waiting) {
            CmpText(
                text = canType,
                style = CmpTextStyle.Paragraph2,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            )
        }
        CmpButton(
            text = if (waiting) {
                stringResource(Strings.string.mountassistant_voice_btn_retry_in, recordTime(secondsLeft))
            } else {
                stringResource(Strings.string.mountassistant_voice_btn_retry)
            },
            onClick = actions.onRetry,
            enabled = !waiting,
            type = CmpButtonType.Secondary,
            icon = CmpIcons.Replay,
            fullWidth = true,
        )
    }
}

@Composable
private fun RetryButton(icon: CmpIcons, actions: VoiceAssistantActions) {
    CmpButton(
        text = stringResource(Strings.string.mountassistant_voice_btn_retry),
        onClick = actions.onRetry,
        type = CmpButtonType.Secondary,
        size = CmpButtonSize.XL,
        icon = icon,
        fullWidth = true,
    )
}
