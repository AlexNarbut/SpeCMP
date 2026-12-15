package ru.alarmtrade.specmp.voicelab

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_ask
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_finish
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_open
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_record
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_sample
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_speak
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_transfer
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_btn_unload
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_access
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_asr
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_audio
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_certificate
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_dns
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_empty
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_mic
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_network
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_pandora
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_setup
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_timeout
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_tls
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_hint_activation
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_hint_ai
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_hint_echo
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_hint_question
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_hint_record
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_answer
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_echo
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_first
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_result
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_placeholder_text
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_listening
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_loaded
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_off
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_pause
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_playback
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_recognition
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_recording
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_synthesis
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_thinking
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_status_waiting
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_subtitle
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title_asr
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title_mobile
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title_tts
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_value_ai
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_value_example
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_value_female
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_value_male
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_value_repeat
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpSwitch
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTabItem
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTabRow
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTagTone
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.core.voice.SpeechVoice

private const val TEXT_LIMIT = 1000
private const val SECOND_MS = 1000

@Composable
internal fun VoiceLabButton(onClick: () -> Unit) {
    CmpButton(
        text = stringResource(Strings.string.appsettings_voicelab_btn_open),
        onClick = onClick,
        modifier = Modifier.testTag("appsettings_voice_lab"),
        type = CmpButtonType.Secondary,
        fullWidth = true,
    )
}

@Composable
internal fun VoiceLabScreen(lab: VoiceLabSession, onBack: (() -> Unit)? = null) {
    CmpScaffold(
        topBar = {
            CmpTopAppBar(
                title = stringResource(
                    if (onBack == null) {
                        Strings.string.appsettings_voicelab_title
                    } else {
                        Strings.string.appsettings_voicelab_title_mobile
                    },
                ),
                navigationIcon = {
                    if (onBack != null) {
                        CmpIconButton(
                            icon = CmpIcons.ArrowBack,
                            onClick = onBack,
                            contentDescription = stringResource(Strings.string.appsettings_main_a11y_back),
                        )
                    }
                },
                subtitle = if (onBack == null) stringResource(Strings.string.appsettings_voicelab_subtitle) else null,
                actions = { UnloadButton(lab) },
            )
        },
    ) { padding ->
        CmpAdaptiveBox(modifier = Modifier.fillMaxSize().padding(padding).imePadding()) { window ->
            CmpColumn(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(CmpSpacing.space20),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            ) {
                val wide = window.atLeast(CmpWidthClass.Expanded)
                LabControls(lab, wide)
                lab.error?.let { LabFailure(it) }
                VoiceMonitor(lab, wide)
            }
        }
    }
}

@Composable
private fun UnloadButton(lab: VoiceLabSession) {
    val latest = lab.trace.samples.lastOrNull()
    CmpButton(
        text = stringResource(Strings.string.appsettings_voicelab_btn_unload),
        onClick = lab::unload,
        modifier = Modifier.testTag("voicelab_unload").padding(end = CmpSpacing.space8),
        enabled = lab.busy || latest?.ttsLoaded == true || latest?.asrLoaded == true || lab.metricsFailed,
        type = CmpButtonType.Secondary,
        size = CmpButtonSize.S,
        uppercase = false,
    )
}

@Composable
internal fun LabPair(wide: Boolean, left: @Composable (Modifier) -> Unit, right: @Composable (Modifier) -> Unit) {
    val gap = Arrangement.spacedBy(CmpSpacing.space16)
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = gap,
        verticalArrangement = gap,
        maxItemsInEachRow = if (wide) 2 else 1,
    ) {
        left(Modifier.weight(1f))
        right(Modifier.weight(1f))
    }
}

@Composable
private fun LabControls(lab: VoiceLabSession, wide: Boolean) {
    val example = stringResource(Strings.string.appsettings_voicelab_value_example)
    var text by remember { mutableStateOf(example) }
    var showRecognition by remember { mutableStateOf(false) }
    val onText: (String) -> Unit = { text = it.take(TEXT_LIMIT) }
    val onTransfer = {
        onText(lab.transcript)
        showRecognition = false
    }
    if (wide) {
        LabPair(
            wide = true,
            left = { SynthesisPanel(lab, text, onText, it) },
            right = { RecognitionPanel(lab, onTransfer, it) },
        )
    } else {
        CmpColumn(modifier = Modifier.fillMaxWidth()) {
            CmpTabRow(
                selectedTabIndex = if (showRecognition) 1 else 0,
                tabs = listOf(
                    CmpTabItem(stringResource(Strings.string.appsettings_voicelab_title_tts)),
                    CmpTabItem(stringResource(Strings.string.appsettings_voicelab_title_asr)),
                ),
                onTabSelect = { if (!lab.busy) showRecognition = it == 1 },
                inset = 0.dp,
            )
            if (showRecognition) {
                RecognitionPanel(lab, onTransfer)
            } else {
                SynthesisPanel(lab, text, onText)
            }
        }
    }
}

@Composable
private fun ModelTitle(title: String, loaded: Boolean) {
    CmpRow(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CmpText(title, style = CmpTextStyle.Headline2, modifier = Modifier.weight(1f))
        CmpTag(
            text = stringResource(
                if (loaded) {
                    Strings.string.appsettings_voicelab_status_loaded
                } else {
                    Strings.string.appsettings_voicelab_status_off
                },
            ),
            tone = if (loaded) CmpTagTone.Success else CmpTagTone.Neutral,
            uppercase = false,
        )
    }
}

@Composable
private fun SynthesisPanel(
    lab: VoiceLabSession,
    text: String,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    CmpCard(modifier = modifier) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            ModelTitle(
                stringResource(Strings.string.appsettings_voicelab_title_tts),
                lab.trace.samples.lastOrNull()?.ttsLoaded == true,
            )
            CmpTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.fillMaxWidth().testTag("voicelab_input"),
                placeholder = stringResource(Strings.string.appsettings_voicelab_placeholder_text),
                minLines = 3,
                maxLines = 3,
            )
            CmpTabRow(
                selectedTabIndex = if (lab.voice == SpeechVoice.FEMALE) 0 else 1,
                tabs = listOf(
                    CmpTabItem(stringResource(Strings.string.appsettings_voicelab_value_female)),
                    CmpTabItem(stringResource(Strings.string.appsettings_voicelab_value_male)),
                ),
                onTabSelect = { index ->
                    if (!lab.busy) lab.voice = if (index == 0) SpeechVoice.FEMALE else SpeechVoice.MALE
                },
                inset = 0.dp,
            )
            CmpRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                CmpButton(
                    text = stringResource(
                        when (lab.phase) {
                            LabPhase.SYNTHESIS -> Strings.string.appsettings_voicelab_status_synthesis
                            LabPhase.PLAYBACK -> Strings.string.appsettings_voicelab_status_playback
                            else -> Strings.string.appsettings_voicelab_btn_speak
                        },
                    ),
                    onClick = { lab.speak(text) },
                    modifier = Modifier.testTag("voicelab_speak"),
                    enabled = !lab.busy && text.isNotBlank(),
                    size = CmpButtonSize.M,
                    type = CmpButtonType.Accent,
                    uppercase = false,
                )
                lab.firstAudioMs?.let {
                    LabCaption(stringResource(Strings.string.appsettings_voicelab_label_first, it.toInt()))
                }
            }
        }
    }
}

@Composable
private fun RecognitionPanel(lab: VoiceLabSession, onTransfer: () -> Unit, modifier: Modifier = Modifier) {
    val recording = lab.phase == LabPhase.RECORDING
    CmpCard(modifier = modifier) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            ModelTitle(
                stringResource(Strings.string.appsettings_voicelab_title_asr),
                lab.trace.samples.lastOrNull()?.asrLoaded == true,
            )
            ReplyMode(lab)
            EchoSwitch(lab)
            VoiceTranscript(lab)
            if (lab.useAi) AiAnswer(lab)
            TranscriptActions(lab, onTransfer)
            if (!lab.echoEnabled) RecordButtons(lab, recording)
        }
    }
}

@Composable
private fun ReplyMode(lab: VoiceLabSession) {
    CmpColumn(modifier = Modifier.fillMaxWidth()) {
        CmpTabRow(
            selectedTabIndex = if (lab.useAi) 0 else 1,
            tabs = listOf(
                CmpTabItem(stringResource(Strings.string.appsettings_voicelab_value_ai)),
                CmpTabItem(stringResource(Strings.string.appsettings_voicelab_value_repeat)),
            ),
            onTabSelect = { lab.selectAi(it == 0) },
            modifier = Modifier.testTag("voicelab_reply_mode"),
            inset = 0.dp,
        )
        if (lab.useAi) LabCaption(stringResource(Strings.string.appsettings_voicelab_hint_ai))
    }
}

@Composable
private fun VoiceTranscript(lab: VoiceLabSession) {
    val hint = when {
        !lab.echoEnabled -> Strings.string.appsettings_voicelab_hint_record
        lab.useAi -> Strings.string.appsettings_voicelab_hint_question
        else -> Strings.string.appsettings_voicelab_hint_echo
    }
    val text = when (lab.phase) {
        LabPhase.RECORDING -> stringResource(
            Strings.string.appsettings_voicelab_status_recording,
            (lab.recordedMs / SECOND_MS).toInt(),
        )

        LabPhase.RECOGNITION -> stringResource(Strings.string.appsettings_voicelab_status_recognition)

        else -> lab.transcript.ifBlank { stringResource(hint) }
    }
    CmpText(
        text = text,
        style = CmpTextStyle.Paragraph2,
        modifier = Modifier.fillMaxWidth().heightIn(max = 100.dp)
            .verticalScroll(rememberScrollState()).testTag("voicelab_result"),
        color = if (lab.transcript.isBlank()) {
            CmpTheme.colors.foregroundOnDarkSecondaryDefault
        } else {
            CmpTheme.colors.foregroundOnDarkPrimaryDefault
        },
    )
}

@Composable
private fun AiAnswer(lab: VoiceLabSession) {
    if (lab.phase == LabPhase.THINKING) {
        LabCaption(stringResource(Strings.string.appsettings_voicelab_status_thinking))
    } else if (lab.answer.isNotBlank()) {
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(
                text = stringResource(Strings.string.appsettings_voicelab_label_answer, lab.replyMs?.toInt() ?: 0),
                style = CmpTextStyle.Additional0,
                color = CmpTheme.colors.brandPrimaryDefault,
            )
            CmpText(
                text = lab.answer,
                style = CmpTextStyle.Paragraph2,
                modifier = Modifier.fillMaxWidth().heightIn(max = 156.dp).verticalScroll(rememberScrollState())
                    .testTag("voicelab_answer"),
            )
        }
    }
}

@Composable
private fun TranscriptActions(lab: VoiceLabSession, onTransfer: () -> Unit) {
    if (lab.transcript.isBlank()) return
    CmpRow(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        lab.recognitionMs?.let {
            LabCaption(stringResource(Strings.string.appsettings_voicelab_label_result, it.toInt()))
        }
        if (!lab.echoEnabled) {
            CmpButton(
                text = stringResource(
                    if (lab.useAi) {
                        Strings.string.appsettings_voicelab_btn_ask
                    } else {
                        Strings.string.appsettings_voicelab_btn_transfer
                    },
                ),
                onClick = if (lab.useAi) lab::ask else onTransfer,
                modifier = Modifier.testTag("voicelab_transcript_action"),
                enabled = !lab.busy,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                uppercase = false,
            )
        }
    }
}

@Composable
private fun EchoSwitch(lab: VoiceLabSession) {
    CmpRow(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CmpColumn(modifier = Modifier.weight(1f).padding(end = CmpSpacing.space8)) {
            CmpText(
                text = stringResource(Strings.string.appsettings_voicelab_label_echo),
                style = CmpTextStyle.Headline3,
            )
            val state = when {
                !lab.echoEnabled -> Strings.string.appsettings_voicelab_hint_activation
                lab.phase == LabPhase.THINKING -> Strings.string.appsettings_voicelab_status_thinking
                lab.phase == LabPhase.LISTENING -> Strings.string.appsettings_voicelab_status_listening
                lab.phase == LabPhase.RECOGNITION -> Strings.string.appsettings_voicelab_status_recognition
                lab.phase == LabPhase.PAUSE -> Strings.string.appsettings_voicelab_status_pause
                lab.phase == LabPhase.SYNTHESIS -> Strings.string.appsettings_voicelab_status_synthesis
                lab.phase == LabPhase.PLAYBACK -> Strings.string.appsettings_voicelab_status_playback
                else -> Strings.string.appsettings_voicelab_status_waiting
            }
            CmpText(
                text = stringResource(state),
                style = CmpTextStyle.Paragraph3,
                color = if (lab.echoEnabled) {
                    CmpTheme.colors.brandPrimaryDefault
                } else {
                    CmpTheme.colors.foregroundOnDarkSecondaryDefault
                },
                modifier = Modifier.testTag("voicelab_echo_phase"),
            )
        }
        CmpSwitch(
            checked = lab.echoEnabled,
            onCheckedChange = { lab.toggleEcho() },
            modifier = Modifier.testTag("voicelab_echo"),
            enabled = lab.echoEnabled || !lab.busy,
        )
    }
}

@Composable
private fun RecordButtons(lab: VoiceLabSession, recording: Boolean) {
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpButton(
            text = stringResource(
                if (recording) {
                    Strings.string.appsettings_voicelab_btn_finish
                } else {
                    Strings.string.appsettings_voicelab_btn_record
                },
            ),
            onClick = lab::record,
            modifier = Modifier.testTag("voicelab_record"),
            enabled = recording || !lab.busy,
            size = CmpButtonSize.M,
            type = if (recording) CmpButtonType.Danger else CmpButtonType.Accent,
            uppercase = false,
        )
        CmpButton(
            text = stringResource(Strings.string.appsettings_voicelab_btn_sample),
            onClick = lab::sample,
            modifier = Modifier.testTag("voicelab_sample"),
            enabled = !lab.busy,
            type = CmpButtonType.Secondary,
            size = CmpButtonSize.M,
            uppercase = false,
        )
    }
}

@Composable
internal fun LabCaption(text: String) {
    CmpText(text, style = CmpTextStyle.Paragraph3, color = CmpTheme.colors.foregroundOnDarkSecondaryDefault)
}

@Composable
private fun LabFailure(error: LabError) {
    val resource = when (error) {
        LabError.SETUP -> Strings.string.appsettings_voicelab_error_setup
        LabError.AUDIO -> Strings.string.appsettings_voicelab_error_audio
        LabError.MIC -> Strings.string.appsettings_voicelab_error_mic
        LabError.EMPTY -> Strings.string.appsettings_voicelab_error_empty
        LabError.ASR -> Strings.string.appsettings_voicelab_error_asr
        LabError.TIMEOUT -> Strings.string.appsettings_voicelab_error_timeout
        LabError.CERTIFICATE -> Strings.string.appsettings_voicelab_error_certificate
        LabError.TLS -> Strings.string.appsettings_voicelab_error_tls
        LabError.DNS -> Strings.string.appsettings_voicelab_error_dns
        LabError.NETWORK -> Strings.string.appsettings_voicelab_error_network
        LabError.ACCESS -> Strings.string.appsettings_voicelab_error_access
        LabError.AI -> Strings.string.appsettings_voicelab_error_pandora
    }
    CmpText(stringResource(resource), style = CmpTextStyle.Paragraph2, color = CmpTheme.colors.errorDefault)
}
