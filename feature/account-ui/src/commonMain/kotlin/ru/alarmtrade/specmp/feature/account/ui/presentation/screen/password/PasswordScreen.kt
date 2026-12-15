package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_main_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.account_password_a11y_hide
import ru.alarmtrade.specmp.core.localization.resources.account_password_a11y_show
import ru.alarmtrade.specmp.core.localization.resources.account_password_btn_submit
import ru.alarmtrade.specmp.core.localization.resources.account_password_error_current_empty
import ru.alarmtrade.specmp.core.localization.resources.account_password_error_failed
import ru.alarmtrade.specmp.core.localization.resources.account_password_error_mismatch
import ru.alarmtrade.specmp.core.localization.resources.account_password_error_same
import ru.alarmtrade.specmp.core.localization.resources.account_password_error_short
import ru.alarmtrade.specmp.core.localization.resources.account_password_error_wrong
import ru.alarmtrade.specmp.core.localization.resources.account_password_hint_new
import ru.alarmtrade.specmp.core.localization.resources.account_password_label_current
import ru.alarmtrade.specmp.core.localization.resources.account_password_label_new
import ru.alarmtrade.specmp.core.localization.resources.account_password_label_repeat
import ru.alarmtrade.specmp.core.localization.resources.account_password_loading_submit
import ru.alarmtrade.specmp.core.localization.resources.account_password_msg_failed
import ru.alarmtrade.specmp.core.localization.resources.account_password_title
import ru.alarmtrade.specmp.core.localization.resources.common_error_no_connection
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpPasswordField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordError
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordField
import ru.alarmtrade.specmp.feature.account.ui.presentation.AccountTags
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

private val WideColumn = 608.dp

@Composable
internal fun PasswordScreen(state: PasswordState, actions: PasswordActions, modifier: Modifier = Modifier) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        onBackCompleted = actions.onBack,
    )
    PasswordContent(state = state, actions = actions, modifier = modifier)
}

@Composable
internal fun PasswordContent(state: PasswordState, actions: PasswordActions, modifier: Modifier = Modifier) {
    CmpScaffold(
        modifier = modifier,
        topBar = {
            CmpTopAppBar(
                title = stringResource(Strings.string.account_password_title),
                navigationIcon = {
                    CmpIconButton(
                        onClick = actions.onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.account_main_a11y_back),
                        enabled = !state.saving,
                    )
                },
            )
        },
    ) { padding ->
        CmpAdaptiveBox(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) { window ->
            val wide = !window.isCompact
            val column = if (wide) Modifier.widthIn(max = WideColumn) else Modifier
            CmpColumn(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Form(state, actions, column.fillMaxWidth().padding(if (wide) WidePadding else CompactPadding))
                }
                Footer(state, actions, wide)
            }
        }
    }
}

@Composable
private fun Form(state: PasswordState, actions: PasswordActions, modifier: Modifier) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space20)) {
        state.failure?.let { FailureBanner(it) }
        val errors = state.errors
        val currentError = errors[PasswordField.Current]?.text ?: Strings.string.account_password_error_wrong.takeIf {
            state.wrongCurrent
        }
        PasswordInput(
            field = PasswordField.Current,
            label = Strings.string.account_password_label_current,
            error = currentError,
            state = state,
            actions = actions,
            tag = AccountTags.PASSWORD_CURRENT,
        )
        PasswordInput(
            field = PasswordField.New,
            label = Strings.string.account_password_label_new,
            error = errors[PasswordField.New]?.text,
            hint = Strings.string.account_password_hint_new,
            state = state,
            actions = actions,
            tag = AccountTags.PASSWORD_NEW,
        )
        PasswordInput(
            field = PasswordField.Repeat,
            label = Strings.string.account_password_label_repeat,
            error = errors[PasswordField.Repeat]?.text,
            state = state,
            actions = actions,
            tag = AccountTags.PASSWORD_REPEAT,
            last = true,
        )
    }
}

@Composable
private fun PasswordInput(
    field: PasswordField,
    label: StringResource,
    error: StringResource?,
    state: PasswordState,
    actions: PasswordActions,
    tag: String,
    hint: StringResource? = null,
    last: Boolean = false,
) {
    val colors = CmpTheme.colors
    val value = when (field) {
        PasswordField.Current -> state.draft.current
        PasswordField.New -> state.draft.new
        PasswordField.Repeat -> state.draft.repeat
    }
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(text = stringResource(label), style = CmpTextStyle.Headline3)
        CmpPasswordField(
            value = value,
            onValueChange = { actions.onValueChange(field, it) },
            isPasswordVisible = field in state.visible,
            onPasswordVisibilityChange = { actions.onVisibilityToggle(field) },
            showDescription = stringResource(Strings.string.account_password_a11y_show),
            hideDescription = stringResource(Strings.string.account_password_a11y_hide),
            enabled = !state.saving,
            isError = error != null,
            supportingText = when {
                error != null -> ({ CmpText(text = stringResource(error), style = CmpTextStyle.Paragraph3) })
                hint != null -> ({ CmpText(text = stringResource(hint), style = CmpTextStyle.Paragraph3) })
                else -> null
            },
            imeAction = if (last) ImeAction.Done else ImeAction.Next,
            keyboardActions = if (last) KeyboardActions(onDone = { actions.onSubmit() }) else KeyboardActions.Default,
            containerColor = colors.backgroundSurfaceCard,
            modifier = Modifier.fillMaxWidth().testTag(tag),
        )
    }
}

@Composable
private fun FailureBanner(failure: AccountFailure) {
    CmpBanner(
        title = stringResource(
            if (failure == AccountFailure.Network) {
                Strings.string.common_error_no_connection
            } else {
                Strings.string.account_password_error_failed
            },
        ),
        text = stringResource(Strings.string.account_password_msg_failed),
        tone = CmpBannerTone.Error,
        icon = if (failure == AccountFailure.Network) CmpIcons.WifiOff else CmpIcons.ErrorOutline,
    )
}

@Composable
private fun Footer(state: PasswordState, actions: PasswordActions, wide: Boolean) {
    val colors = CmpTheme.colors
    val column = if (wide) Modifier.widthIn(max = WideColumn) else Modifier
    CmpColumn(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.backgroundPagePrimary)
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpDivider()
        CmpButton(
            text = stringResource(Strings.string.account_password_btn_submit),
            onClick = actions.onSubmit,
            type = CmpButtonType.Accent,
            size = CmpButtonSize.XL,
            loading = state.saving,
            loadingText = stringResource(Strings.string.account_password_loading_submit),
            fullWidth = true,
            modifier = column
                .fillMaxWidth()
                .padding(
                    horizontal = if (wide) CmpSpacing.space24 else CmpSpacing.space16,
                    vertical = if (wide) CmpSpacing.space16 else CmpSpacing.space12,
                )
                .testTag(AccountTags.PASSWORD_SUBMIT),
        )
    }
}

private val PasswordError.text: StringResource
    get() = when (this) {
        PasswordError.CurrentEmpty -> Strings.string.account_password_error_current_empty
        PasswordError.TooShort -> Strings.string.account_password_error_short
        PasswordError.SameAsCurrent -> Strings.string.account_password_error_same
        PasswordError.Mismatch -> Strings.string.account_password_error_mismatch
    }

private val CompactPadding = PaddingValues(
    start = CmpSpacing.space16,
    end = CmpSpacing.space16,
    top = CmpSpacing.space20,
    bottom = CmpSpacing.space24,
)
private val WidePadding = PaddingValues(horizontal = CmpSpacing.space24, vertical = CmpSpacing.space32)
