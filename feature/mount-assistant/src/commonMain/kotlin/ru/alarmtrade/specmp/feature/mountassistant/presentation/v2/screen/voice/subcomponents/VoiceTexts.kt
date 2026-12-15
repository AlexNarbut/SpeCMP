package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_mic_connecting
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_mic_done
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_mic_processing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_mic_speak
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_mic_unavailable
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_format_quote
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_format_time
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_back_to_voice
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_done_or_cancel
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_fix
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_moved
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_processing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_tap_and_speak
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_tap_for_reason
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_typed_kept
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_connecting
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_dictating
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_done
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_editing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_error
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_hearing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_length_limit
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_listening
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_mic_access
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_mic_blocked
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_no_speech
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_processing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_ready
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_recording_stopped
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_text
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_status_unavailable
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_ask
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_speak
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_title_wait
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceHint
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceMicKind
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceTag
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceTitle
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceTone

private const val SECONDS_IN_MINUTE = 60
private const val SECONDS_WIDTH = 2

@Composable
@ReadOnlyComposable
internal fun VoiceTone.color(): Color {
    val colors = CmpTheme.colors
    return when (this) {
        VoiceTone.IDLE, VoiceTone.THINK -> colors.brandPrimaryDefault
        VoiceTone.CONNECT, VoiceTone.OFF -> colors.foregroundOnDarkSecondaryDefault
        VoiceTone.LISTEN, VoiceTone.DONE -> colors.infoDefault
        VoiceTone.WARNING -> colors.warningDefault
        VoiceTone.ERROR -> colors.errorDefault
    }
}

private val TagTexts = mapOf(
    VoiceTag.READY to Strings.string.mountassistant_voice_status_ready,
    VoiceTag.UNAVAILABLE to Strings.string.mountassistant_voice_status_unavailable,
    VoiceTag.MIC_ACCESS to Strings.string.mountassistant_voice_status_mic_access,
    VoiceTag.MIC_BLOCKED to Strings.string.mountassistant_voice_status_mic_blocked,
    VoiceTag.CONNECTING to Strings.string.mountassistant_voice_status_connecting,
    VoiceTag.LISTENING to Strings.string.mountassistant_voice_status_listening,
    VoiceTag.HEARING to Strings.string.mountassistant_voice_status_hearing,
    VoiceTag.DICTATING to Strings.string.mountassistant_voice_status_dictating,
    VoiceTag.PROCESSING to Strings.string.mountassistant_voice_status_processing,
    VoiceTag.DONE to Strings.string.mountassistant_voice_status_done,
    VoiceTag.NO_SPEECH to Strings.string.mountassistant_voice_status_no_speech,
    VoiceTag.LENGTH_LIMIT to Strings.string.mountassistant_voice_status_length_limit,
    VoiceTag.ERROR to Strings.string.mountassistant_voice_status_error,
    VoiceTag.TEXT to Strings.string.mountassistant_voice_status_text,
    VoiceTag.RECORDING_STOPPED to Strings.string.mountassistant_voice_status_recording_stopped,
    VoiceTag.EDITING to Strings.string.mountassistant_voice_status_editing,
)

internal fun VoiceTag.text(): StringResource = TagTexts.getValue(this)

internal fun VoiceTitle.text(): StringResource = when (this) {
    VoiceTitle.ASK -> Strings.string.mountassistant_voice_title_ask
    VoiceTitle.WAIT -> Strings.string.mountassistant_voice_title_wait
    VoiceTitle.SPEAK -> Strings.string.mountassistant_voice_title_speak
}

internal fun VoiceMicKind.caption(): StringResource = when (this) {
    VoiceMicKind.IDLE -> Strings.string.mountassistant_voice_btn_mic_speak
    VoiceMicKind.LISTEN -> Strings.string.mountassistant_voice_btn_mic_done
    VoiceMicKind.BUSY -> Strings.string.mountassistant_voice_btn_mic_processing
    VoiceMicKind.CONNECT -> Strings.string.mountassistant_voice_btn_mic_connecting
    VoiceMicKind.OFF -> Strings.string.mountassistant_voice_btn_mic_unavailable
}

internal fun VoiceHint.text(): StringResource = when (this) {
    VoiceHint.TAP_AND_SPEAK -> Strings.string.mountassistant_voice_hint_tap_and_speak
    VoiceHint.TAP_FOR_REASON -> Strings.string.mountassistant_voice_hint_tap_for_reason
    VoiceHint.DONE_OR_CANCEL -> Strings.string.mountassistant_voice_hint_done_or_cancel
    VoiceHint.PROCESSING -> Strings.string.mountassistant_voice_hint_processing
    VoiceHint.TYPED_KEPT -> Strings.string.mountassistant_voice_hint_typed_kept
    VoiceHint.BACK_TO_VOICE -> Strings.string.mountassistant_voice_hint_back_to_voice
    VoiceHint.MOVED -> Strings.string.mountassistant_voice_hint_moved
    VoiceHint.FIX -> Strings.string.mountassistant_voice_hint_fix
}

@Composable
internal fun recordTime(seconds: Int): String = stringResource(
    Strings.string.mountassistant_voice_format_time,
    seconds / SECONDS_IN_MINUTE,
    (seconds % SECONDS_IN_MINUTE).toString().padStart(SECONDS_WIDTH, '0'),
)

@Composable
internal fun quoted(text: String): String = stringResource(Strings.string.mountassistant_voice_format_quote, text)
