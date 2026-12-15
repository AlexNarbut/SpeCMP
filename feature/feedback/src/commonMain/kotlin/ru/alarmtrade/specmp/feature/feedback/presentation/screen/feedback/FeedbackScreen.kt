package ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.common_error_no_connection
import ru.alarmtrade.specmp.core.localization.resources.feedback_done_btn_done
import ru.alarmtrade.specmp.core.localization.resources.feedback_done_msg
import ru.alarmtrade.specmp.core.localization.resources.feedback_done_title
import ru.alarmtrade.specmp.core.localization.resources.feedback_leave_btn_leave
import ru.alarmtrade.specmp.core.localization.resources.feedback_leave_btn_stay
import ru.alarmtrade.specmp.core.localization.resources.feedback_leave_msg
import ru.alarmtrade.specmp.core.localization.resources.feedback_leave_title
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_btn_send
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_error_rating
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_error_send
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_error_text
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_format_counter
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_hint_rating
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_hint_shortcut
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_label_rating
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_label_text
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_loading_send
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_msg_intro
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_msg_kept
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_placeholder_text
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_title
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_value_rating_1
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_value_rating_2
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_value_rating_3
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_value_rating_4
import ru.alarmtrade.specmp.core.localization.resources.feedback_main_value_rating_5
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.cmpDomainColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpBorder
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpRatingBar
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.feedback.domain.model.FeedbackDraft
import ru.alarmtrade.specmp.feature.feedback.domain.model.FeedbackField
import ru.alarmtrade.specmp.feature.feedback.presentation.model.FeedbackActions
import ru.alarmtrade.specmp.feature.feedback.presentation.model.FeedbackFailure
import ru.alarmtrade.specmp.feature.feedback.presentation.model.FeedbackTags
import ru.alarmtrade.specmp.feature.feedback.presentation.platform.showsKeyboardHints

private val WideColumn = 608.dp
private val DoneBadge = 112.dp
private val DoneIcon = 60.dp
private val ErrorIcon = 20.dp
private const val TEXT_MIN_LINES = 6
private const val TEXT_MAX_LINES_COMPACT = 12
private const val TEXT_MAX_LINES_WIDE = 15

@Composable
internal fun FeedbackScreen(state: FeedbackState, actions: FeedbackActions, modifier: Modifier = Modifier) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = actions.onBack,
    )
    FeedbackContent(state = state, actions = actions, keyboardHints = showsKeyboardHints(), modifier = modifier)
}

@Composable
internal fun FeedbackContent(
    state: FeedbackState,
    actions: FeedbackActions,
    keyboardHints: Boolean,
    modifier: Modifier = Modifier,
) {
    CmpScaffold(
        modifier = modifier,
        topBar = {
            CmpTopAppBar(
                title = stringResource(Strings.string.feedback_main_title),
                navigationIcon = {
                    CmpIconButton(
                        onClick = actions.onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.feedback_main_a11y_back),
                    )
                },
            )
        },
    ) { padding ->
        CmpAdaptiveBox(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) { window ->
            val wide = !window.isCompact
            val column = if (wide) Modifier.widthIn(max = WideColumn) else Modifier
            CmpColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { event ->
                        val submit = event.type == KeyEventType.KeyDown && event.key == Key.Enter &&
                            (event.isCtrlPressed || event.isMetaPressed)
                        if (submit && state.phase == FeedbackPhase.Form) actions.onSubmit()
                        submit
                    },
            ) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    if (state.phase == FeedbackPhase.Done) {
                        DoneContent(column.fillMaxWidth())
                    } else {
                        FormContent(
                            state = state,
                            actions = actions,
                            wide = wide,
                            modifier = column.fillMaxWidth().padding(if (wide) WidePadding else CompactPadding),
                        )
                    }
                }
                Footer(state, actions, wide, keyboardHints)
            }
        }
    }
    if (state.leaveDialog) LeaveDialog(actions)
}

private val CompactPadding = PaddingValues(
    start = CmpSpacing.space16,
    end = CmpSpacing.space16,
    top = CmpSpacing.space20,
    bottom = CmpSpacing.space24,
)
private val WidePadding = PaddingValues(horizontal = CmpSpacing.space24, vertical = CmpSpacing.space32)

@Composable
private fun FormContent(state: FeedbackState, actions: FeedbackActions, wide: Boolean, modifier: Modifier) {
    val colors = CmpTheme.colors
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24)) {
        CmpText(
            text = stringResource(Strings.string.feedback_main_msg_intro),
            style = CmpTextStyle.Paragraph1,
            color = colors.foregroundOnDarkSecondaryDefault,
        )
        RatingCard(state, actions.onRatingChange)
        TextBlock(state, actions.onTextChange, wide)
    }
}

@Composable
private fun RatingCard(state: FeedbackState, onRatingChange: (Int) -> Unit) {
    val colors = CmpTheme.colors
    val isError = FeedbackField.Rating in state.errors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.backgroundSurfaceCard, shape)
            .cmpBorder(
                width = if (isError) 2.dp else 1.dp,
                color = if (isError) colors.errorDefault else colors.borderHighlight,
                shape = shape,
            )
            .padding(
                start = CmpSpacing.space8,
                end = CmpSpacing.space8,
                top = CmpSpacing.space20,
                bottom = CmpSpacing.space16,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpRatingBar(
            value = state.draft.rating,
            onValueChange = onRatingChange,
            labels = ratingLabels(),
            placeholder = stringResource(Strings.string.feedback_main_hint_rating),
            error = if (isError) stringResource(Strings.string.feedback_main_error_rating) else null,
            enabled = !state.sending,
            contentDescription = stringResource(Strings.string.feedback_main_label_rating),
            modifier = Modifier.testTag(FeedbackTags.RATING),
        )
    }
}

@Composable
private fun ratingLabels(): List<String> = listOf(
    stringResource(Strings.string.feedback_main_value_rating_1),
    stringResource(Strings.string.feedback_main_value_rating_2),
    stringResource(Strings.string.feedback_main_value_rating_3),
    stringResource(Strings.string.feedback_main_value_rating_4),
    stringResource(Strings.string.feedback_main_value_rating_5),
)

@Composable
private fun TextBlock(state: FeedbackState, onTextChange: (String) -> Unit, wide: Boolean) {
    val colors = CmpTheme.colors
    val isError = FeedbackField.Text in state.errors
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(text = stringResource(Strings.string.feedback_main_label_text), style = CmpTextStyle.Headline3)
        CmpTextField(
            value = state.draft.message,
            onValueChange = onTextChange,
            placeholder = stringResource(Strings.string.feedback_main_placeholder_text),
            enabled = !state.sending,
            isError = isError,
            minLines = TEXT_MIN_LINES,
            maxLines = if (wide) TEXT_MAX_LINES_WIDE else TEXT_MAX_LINES_COMPACT,
            valueStyle = CmpTextStyle.Paragraph1,
            containerColor = colors.backgroundSurfaceCard,
            modifier = Modifier.fillMaxWidth().testTag(FeedbackTags.TEXT),
        )
        CmpRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpRow(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (isError) {
                    CmpIcon(
                        CmpIcons.ErrorOutline,
                        contentDescription = null,
                        tint = colors.errorDefault,
                        modifier = Modifier.size(ErrorIcon),
                    )
                    CmpText(
                        text = stringResource(Strings.string.feedback_main_error_text),
                        style = CmpTextStyle.Headline3,
                        color = colors.errorDefault,
                    )
                }
            }
            CmpText(
                text = stringResource(
                    Strings.string.feedback_main_format_counter,
                    state.draft.message.length,
                    FeedbackDraft.MESSAGE_MAX_LENGTH,
                ),
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
        }
    }
}

@Composable
private fun DoneContent(modifier: Modifier) {
    val colors = CmpTheme.colors
    val domain = cmpDomainColors()
    CmpColumn(
        modifier = modifier.padding(horizontal = CmpSpacing.space24, vertical = CmpSpacing.space32),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
    ) {
        Box(
            modifier = Modifier.size(DoneBadge).background(domain.ratingHighlight, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CmpIcon(
                CmpIcons.VolunteerActivism,
                contentDescription = null,
                tint = domain.rating,
                modifier = Modifier.size(DoneIcon),
            )
        }
        CmpText(
            text = stringResource(Strings.string.feedback_done_title),
            style = CmpTextStyle.Title1,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = CmpSpacing.space8),
        )
        CmpText(
            text = stringResource(Strings.string.feedback_done_msg),
            style = CmpTextStyle.Paragraph1,
            color = colors.foregroundOnDarkSecondaryDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = DoneTextWidth),
        )
    }
}

private val DoneTextWidth: Dp = 420.dp

@Composable
private fun Footer(state: FeedbackState, actions: FeedbackActions, wide: Boolean, keyboardHints: Boolean) {
    val colors = CmpTheme.colors
    val done = state.phase == FeedbackPhase.Done
    CmpColumn(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.backgroundPagePrimary)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpDivider()
        CmpColumn(
            modifier = Modifier
                .then(if (wide) Modifier.widthIn(max = WideColumn) else Modifier)
                .fillMaxWidth()
                .padding(
                    horizontal = if (wide) CmpSpacing.space24 else CmpSpacing.space16,
                    vertical = if (wide) CmpSpacing.space16 else CmpSpacing.space12,
                ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            val failure = state.failure
            if (!done && failure != null && !state.sending) FailureBanner(failure)
            MainButton(state, actions)
            if (keyboardHints && !done) {
                CmpText(
                    text = stringResource(Strings.string.feedback_main_hint_shortcut),
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun MainButton(state: FeedbackState, actions: FeedbackActions) {
    val done = state.phase == FeedbackPhase.Done
    val failure = state.failure
    CmpButton(
        text = stringResource(
            when {
                done -> Strings.string.feedback_done_btn_done
                failure != null -> Strings.string.feedback_main_btn_retry
                else -> Strings.string.feedback_main_btn_send
            },
        ),
        onClick = if (done) actions.onDone else actions.onSubmit,
        type = CmpButtonType.Accent,
        size = CmpButtonSize.XL,
        icon = when {
            done -> CmpIcons.Check
            failure != null -> CmpIcons.Refresh
            else -> CmpIcons.Send
        },
        loading = state.sending,
        loadingText = stringResource(Strings.string.feedback_main_loading_send),
        fullWidth = true,
        modifier = Modifier.fillMaxWidth().testTag(FeedbackTags.SUBMIT),
    )
}

@Composable
private fun FailureBanner(failure: FeedbackFailure) {
    CmpBanner(
        title = stringResource(
            when (failure) {
                FeedbackFailure.Network -> Strings.string.common_error_no_connection
                FeedbackFailure.Send -> Strings.string.feedback_main_error_send
            },
        ),
        text = stringResource(Strings.string.feedback_main_msg_kept),
        tone = CmpBannerTone.Error,
        icon = if (failure == FeedbackFailure.Network) CmpIcons.WifiOff else CmpIcons.ErrorOutline,
    )
}

@Composable
private fun LeaveDialog(actions: FeedbackActions) {
    CmpDialog(
        onDismissRequest = actions.onLeaveDismiss,
        title = { CmpText(text = stringResource(Strings.string.feedback_leave_title), style = CmpTextStyle.Headline1) },
        text = { CmpText(text = stringResource(Strings.string.feedback_leave_msg), style = CmpTextStyle.Paragraph2) },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.feedback_leave_btn_leave),
                onClick = actions.onLeaveConfirm,
                type = CmpButtonType.Danger,
                size = CmpButtonSize.S,
                modifier = Modifier.testTag(FeedbackTags.LEAVE_YES),
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.feedback_leave_btn_stay),
                onClick = actions.onLeaveDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                modifier = Modifier.testTag(FeedbackTags.LEAVE_NO),
            )
        },
    )
}
