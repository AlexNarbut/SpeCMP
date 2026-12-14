package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_main_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.account_main_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.account_main_error_load
import ru.alarmtrade.specmp.core.localization.resources.account_main_msg_load_error
import ru.alarmtrade.specmp.core.localization.resources.account_main_title
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.scroll.CmpPullToRefreshBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.ui.presentation.AccountTags
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarChangeControl
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents.AccountDeleteDialog
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents.AccountEditSheet
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents.AccountFooter
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents.AccountHeader
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents.AccountSections
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents.AccountSkeleton

private val WideColumn = 768.dp

/** [photo] — смена аватара; без него аватар только показывается. */
@Composable
internal fun AccountContent(
    state: AccountState,
    actions: AccountActions,
    snackbarHostState: CmpSnackbarHostState,
    modifier: Modifier = Modifier,
    photo: AvatarChangeControl? = null,
) {
    CmpScaffold(
        modifier = modifier,
        topBar = {
            CmpTopAppBar(
                title = stringResource(Strings.string.account_main_title),
                navigationIcon = {
                    CmpIconButton(
                        onClick = actions.onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.account_main_a11y_back),
                    )
                },
            )
        },
        snackbarHost = { CmpSnackbarHost(snackbarHostState) },
    ) { padding ->
        CmpAdaptiveBox(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) { window ->
            val wide = !window.isCompact
            when (val profile = state.profile) {
                LCEState.None, LCEState.Loading -> AccountSkeleton(wide = wide, modifier = Modifier.fillMaxSize())

                is LCEState.Error -> LoadError(actions.onRetry)

                is LCEState.Content -> if (wide) {
                    AccountBody(profile.content, actions, photo, wide = true)
                } else {
                    CmpPullToRefreshBox(
                        isRefreshing = profile.isUpdating,
                        onRefresh = actions.onRefresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        AccountBody(profile.content, actions, photo, wide = false)
                    }
                }
            }
            state.edit?.let { AccountEditSheet(edit = it, actions = actions, compact = !wide) }
        }
    }
    state.delete?.let { AccountDeleteDialog(delete = it, actions = actions) }
}

@Composable
private fun AccountBody(profile: AccountProfile, actions: AccountActions, photo: AvatarChangeControl?, wide: Boolean) {
    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        CmpColumn(
            modifier = Modifier
                .then(if (wide) Modifier.widthIn(max = WideColumn) else Modifier)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(if (wide) WidePadding else CompactPadding),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
        ) {
            AccountHeader(profile = profile, photo = photo, wide = wide)
            photo?.error?.let { error ->
                CmpBanner(text = error, tone = CmpBannerTone.Error, compact = true, onDismiss = photo.onErrorDismiss)
            }
            AccountSections(profile = profile, actions = actions)
            AccountFooter(registrationDate = profile.registrationDate, onDelete = actions.onDeleteClick, wide = wide)
        }
    }
}

@Composable
private fun LoadError(onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(CmpSpacing.space24), contentAlignment = Alignment.Center) {
        CmpStateBox(
            icon = CmpIcons.CloudOff,
            title = stringResource(Strings.string.account_main_error_load),
            text = stringResource(Strings.string.account_main_msg_load_error),
            tone = CmpStateTone.Error,
        ) {
            CmpButton(
                text = stringResource(Strings.string.account_main_btn_retry),
                onClick = onRetry,
                type = CmpButtonType.Accent,
                icon = CmpIcons.Refresh,
                modifier = Modifier.testTag(AccountTags.RETRY),
            )
        }
    }
}

private val CompactPadding = PaddingValues(
    start = CmpSpacing.space16,
    end = CmpSpacing.space16,
    top = CmpSpacing.space20,
    bottom = CmpSpacing.space24,
)
private val WidePadding = PaddingValues(horizontal = CmpSpacing.space24, vertical = CmpSpacing.space32)
