package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_a11y_by_voice
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_a11y_send
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_placeholder_text
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpBorder
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.input.keepFocusOnTap
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VOICE_MORPH_MS
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceAssistantActions
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceHint

internal const val VOICE_FIELD_TAG = "mountassistant_voice_field"
internal const val VOICE_SEND_TAG = "mountassistant_voice_send"
internal const val VOICE_FIELD_MIC_TAG = "mountassistant_voice_field_mic"

private const val COMPOSER_LINES = 4
private const val MIC_TINT = 0.1f
private const val HINT_IN_MS = 350
private val RoundStroke = 1.5.dp
private val ButtonsGap = 10.dp
private val FieldMin = 122.dp
private val FieldMinKeyboard = 104.dp
private val HintRise = 10.dp

/**
 * Текстовый режим: поле до 4 строк, справа — вернуться к голосу и «Отправить». [keyboard] — открыта системная
 * клавиатура: поле ниже, чтобы над клавиатурой оставалось место; [wide] — широкое окно, [still] — без анимаций.
 */
@Composable
internal fun VoiceComposer(
    draft: String,
    hint: VoiceHint?,
    micEnabled: Boolean,
    keyboard: Boolean,
    wide: Boolean,
    still: Boolean,
    actions: VoiceAssistantActions,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    val fieldMin by animateDpAsState(
        targetValue = if (keyboard) FieldMinKeyboard else FieldMin,
        animationSpec = if (still) snap() else tween(VOICE_MORPH_MS, easing = CmpMotion.standardEasing),
        label = "composer",
    )
    CmpColumn(modifier = modifier.fillMaxWidth().background(colors.backgroundPagePrimary)) {
        CmpDivider()
        CmpColumn(
            modifier = Modifier.padding(
                start = if (wide) CmpSpacing.space24 else CmpSpacing.space12,
                end = if (wide) CmpSpacing.space24 else CmpSpacing.space12,
                top = if (wide) CmpSpacing.space12 else CmpSpacing.space8,
                bottom = if (wide) CmpSpacing.space20 else CmpSpacing.space8,
            ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            if (hint != null) VoiceHintText(hint, still)
            CmpRow(
                modifier = Modifier.keepFocusOnTap(),
                horizontalArrangement = Arrangement.spacedBy(ButtonsGap),
                verticalAlignment = Alignment.Bottom,
            ) {
                CmpTextField(
                    value = draft,
                    onValueChange = actions.onDraftChange,
                    modifier = Modifier.weight(1f)
                        .heightIn(min = fieldMin)
                        .focusRequester(focusRequester)
                        .onPreviewKeyEvent { event -> event.sendsOnEnter(draft, actions.onSend) }
                        .testTag(VOICE_FIELD_TAG),
                    placeholder = stringResource(Strings.string.mountassistant_voice_placeholder_text),
                    maxLines = COMPOSER_LINES,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (draft.isNotBlank()) actions.onSend() }),
                    valueStyle = CmpTextStyle.Paragraph1,
                    containerColor = colors.backgroundSurfaceUltraHighlight,
                )
                CmpColumn(verticalArrangement = Arrangement.spacedBy(ButtonsGap)) {
                    ComposerButton(
                        icon = CmpIcons.Mic,
                        description = stringResource(Strings.string.mountassistant_voice_a11y_by_voice),
                        filled = false,
                        enabled = micEnabled,
                        onClick = actions.onMic,
                        modifier = Modifier.testTag(VOICE_FIELD_MIC_TAG),
                    )
                    ComposerButton(
                        icon = CmpIcons.Send,
                        description = stringResource(Strings.string.mountassistant_voice_a11y_send),
                        filled = true,
                        enabled = draft.isNotBlank(),
                        onClick = actions.onSend,
                        modifier = Modifier.testTag(VOICE_SEND_TAG),
                    )
                }
            }
        }
    }
}

/** Подсказка под микрофоном и над полем: новая всплывает снизу за 350 мс. */
@Composable
internal fun VoiceHintText(
    hint: VoiceHint,
    still: Boolean,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start,
) {
    key(hint) {
        val shown = remember { MutableTransitionState(still) }
        shown.targetState = true
        val rise = with(LocalDensity.current) { HintRise.roundToPx() }
        AnimatedVisibility(
            visibleState = shown,
            modifier = modifier,
            enter = fadeIn(tween(HINT_IN_MS, easing = CmpMotion.standardEasing)) +
                slideInVertically(tween(HINT_IN_MS, easing = CmpMotion.standardEasing)) { rise },
        ) {
            CmpText(
                text = stringResource(hint.text()),
                style = CmpTextStyle.Paragraph3,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                textAlign = textAlign,
            )
        }
    }
}

@Composable
private fun ComposerButton(
    icon: CmpIcons,
    description: String,
    filled: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val accent = if (enabled) colors.brandPrimaryDefault else colors.brandPrimaryDisabled
    val background = when {
        !filled -> accent.copy(alpha = MIC_TINT)
        enabled -> accent
        else -> colors.borderHighlight
    }
    CmpBox(
        modifier = modifier.size(CmpSize.input)
            .cmpPressable(onClick = onClick, enabled = enabled, shape = CircleShape)
            .background(background, CircleShape)
            .then(if (filled) Modifier else Modifier.cmpBorder(RoundStroke, accent, CircleShape))
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        CmpIcon(
            icon = icon,
            contentDescription = null,
            modifier = Modifier.size(CmpSize.iconM),
            tint = if (filled) colors.onBrand else accent,
        )
    }
}

/** Строка запроса внутри голосового режима: голос недоступен или запись прервана. */
@Composable
internal fun VoiceInlineField(draft: String, actions: VoiceAssistantActions, modifier: Modifier = Modifier) {
    CmpTextField(
        value = draft,
        onValueChange = actions.onDraftChange,
        modifier = modifier.fillMaxWidth().testTag(VOICE_FIELD_TAG),
        placeholder = stringResource(Strings.string.mountassistant_voice_placeholder_text),
        singleLine = true,
        trailingIcon = {
            CmpIconButton(
                onClick = actions.onSend,
                icon = CmpIcons.Send,
                contentDescription = stringResource(Strings.string.mountassistant_voice_a11y_send),
                enabled = draft.isNotBlank(),
            )
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions = KeyboardActions(onSend = { actions.onSend() }),
    )
}

// Enter — отправить, Shift+Enter — перенос строки (его вставляет само поле).
private fun KeyEvent.sendsOnEnter(draft: String, onSend: () -> Unit): Boolean {
    if (key != Key.Enter && key != Key.NumPadEnter) return false
    if (isShiftPressed) return false
    if (type == KeyEventType.KeyDown && draft.isNotBlank()) onSend()
    return true
}
