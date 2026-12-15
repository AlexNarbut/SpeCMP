package ru.alarmtrade.specmp.feature.main.presentation.screen.main.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.main_common_status_database_update_failed
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_a11y_account
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_a11y_avatar_uploading
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_btn_avatar_change
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_btn_logout
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_btn_refresh_profile
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_error_logout_failed
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_error_profile_refresh
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_account
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_app_update_check
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_app_update_checking
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_app_update_menu
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_appearance
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_database_update
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_database_updating
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_database_version
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_email_missing
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_name_missing
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_profile
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_settings
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_theme
import ru.alarmtrade.specmp.core.localization.resources.main_drawer_label_version
import ru.alarmtrade.specmp.core.ui.error.message
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.image.CmpAsyncImageWithPlaceholder
import ru.alarmtrade.specmp.core.ui.view.input.CmpSwitch
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.surface.CmpSurface
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.main.presentation.model.MainError
import ru.alarmtrade.specmp.feature.main.presentation.model.MainProfile
import ru.alarmtrade.specmp.feature.main.presentation.screen.main.MainAppUpdateActions
import ru.alarmtrade.specmp.feature.main.presentation.screen.main.MainAvatarControl
import ru.alarmtrade.specmp.feature.main.presentation.screen.main.MainScreenState

@Suppress("LongMethod")
@Composable
internal fun MainHomeDrawer(
    state: MainScreenState,
    isDark: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onDatabaseSyncClick: () -> Unit,
    appUpdateActions: MainAppUpdateActions,
    avatar: MainAvatarControl,
    onAccountClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onLogout: () -> Unit,
    onUserDataRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    colors: CmpColors = CmpTheme.colors,
) {
    val dividerColor = colors.borderHighlight

    CmpSurface(
        modifier = modifier
            .fillMaxHeight()
            .widthIn(max = MainHomeTokens.DrawerModalWidth)
            .drawBehind {
                val strokeWidth = CmpBorderWidth.listItem.toPx()
                drawLine(
                    color = dividerColor,
                    start = Offset(size.width - strokeWidth / 2f, 0f),
                    end = Offset(size.width - strokeWidth / 2f, size.height),
                    strokeWidth = strokeWidth,
                )
            },
        color = colors.backgroundPagePrimary,
        contentColor = colors.foregroundOnDarkPrimaryDefault,
    ) {
        // На низком экране (iPhone в ландшафте, крупный шрифт) пункты не должны уходить за край: колонка
        // прокручивается, а подвал прижат вниз за счёт минимальной высоты и SpaceBetween вместо weight.
        BoxWithConstraints(modifier = Modifier.fillMaxHeight().padding(contentPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(
                        start = CmpSpacing.space16,
                        top = CmpSpacing.space20,
                        end = CmpSpacing.space16,
                        bottom = CmpSpacing.space16,
                    ),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    MainDrawerMenu(
                        state = state,
                        isDark = isDark,
                        colors = colors,
                        onThemeChange = onThemeChange,
                        onDatabaseSyncClick = onDatabaseSyncClick,
                        onAppUpdateCheckClick = appUpdateActions.onOpenFromMenu,
                        avatar = avatar,
                        onAccountClick = onAccountClick,
                        onSettingsClick = onSettingsClick,
                        onAppearanceClick = onAppearanceClick,
                        onLogout = onLogout,
                        onUserDataRefreshClick = onUserDataRefreshClick,
                    )
                }

                MainDrawerFooter(
                    state = state,
                    colors = colors,
                    appUpdateActions = appUpdateActions,
                    modifier = Modifier.padding(top = CmpSpacing.space16),
                )
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun MainDrawerMenu(
    state: MainScreenState,
    isDark: Boolean,
    colors: CmpColors,
    onThemeChange: (Boolean) -> Unit,
    onDatabaseSyncClick: () -> Unit,
    onAppUpdateCheckClick: () -> Unit,
    avatar: MainAvatarControl,
    onAccountClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAppearanceClick: () -> Unit,
    onLogout: () -> Unit,
    onUserDataRefreshClick: () -> Unit,
) {
    Column {
        MainDrawerProfileSection(
            state = state,
            colors = colors,
            onUserDataRefreshClick = onUserDataRefreshClick,
            onAccountClick = onAccountClick,
            avatar = avatar,
        )

        CmpDivider(color = colors.borderHighlight)

        Column(
            modifier = Modifier.padding(top = CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        ) {
            CmpListItem(
                flat = true,
                icon = if (isDark) CmpIcons.DarkMode else CmpIcons.LightMode,
                title = stringResource(Strings.string.main_drawer_label_theme),
                trailing = {
                    CmpSwitch(
                        checked = isDark,
                        onCheckedChange = onThemeChange,
                    )
                },
                onClick = { onThemeChange(!isDark) },
            )

            CmpListItem(
                flat = true,
                icon = CmpIcons.Refresh,
                title = if (state.isDatabaseSyncing) {
                    stringResource(Strings.string.main_drawer_label_database_updating)
                } else {
                    stringResource(Strings.string.main_drawer_label_database_update)
                },
                trailing = {
                    if (state.isDatabaseSyncing) {
                        CmpCircularProgressIndicator(
                            modifier = Modifier.size(CmpSize.iconM),
                            strokeWidth = 2.5.dp,
                            color = colors.brandPrimaryDefault,
                        )
                    }
                },
                enabled = !state.isDatabaseSyncing,
                onClick = onDatabaseSyncClick,
            )

            (state.databaseSyncState as? LCEState.Error)?.let { failed ->
                MainDrawerErrorMessage(
                    text = failed.error.text(Strings.string.main_common_status_database_update_failed),
                )
            }

            CmpListItem(
                flat = true,
                icon = CmpIcons.SystemUpdate,
                title = when {
                    state.isAppUpdateChecking -> stringResource(Strings.string.main_drawer_label_app_update_checking)
                    state.appUpdate.installsItself -> stringResource(Strings.string.main_drawer_label_app_update_check)
                    else -> stringResource(Strings.string.main_drawer_label_app_update_menu)
                },
                trailing = {
                    if (state.isAppUpdateChecking) {
                        CmpCircularProgressIndicator(
                            modifier = Modifier.size(CmpSize.iconM),
                            strokeWidth = 2.5.dp,
                            color = colors.brandPrimaryDefault,
                        )
                    } else if (!state.appUpdate.installsItself && state.availableUpdateVersion != null) {
                        MainUpdateMenuDot()
                    }
                },
                onClick = onAppUpdateCheckClick,
            )

            CmpListItem(
                flat = true,
                icon = CmpIcons.AccountCircle,
                title = stringResource(Strings.string.main_drawer_label_account),
                onClick = onAccountClick,
                trailing = {},
                modifier = Modifier.testTag(MAIN_DRAWER_ACCOUNT_TAG),
            )

            CmpListItem(
                flat = true,
                icon = CmpIcons.Settings,
                title = stringResource(Strings.string.main_drawer_label_settings),
                onClick = onSettingsClick,
                trailing = {},
            )

            CmpListItem(
                flat = true,
                icon = CmpIcons.Palette,
                title = stringResource(Strings.string.main_drawer_label_appearance),
                onClick = onAppearanceClick,
                trailing = {},
                modifier = Modifier.testTag("main_drawer_appearance"),
            )

            CmpListItem(
                flat = true,
                icon = CmpIcons.ExitToApp,
                title = stringResource(Strings.string.main_drawer_btn_logout),
                trailing = {
                    if (state.isLogoutInProgress) {
                        CmpCircularProgressIndicator(
                            modifier = Modifier.size(CmpSize.iconM),
                            strokeWidth = 2.5.dp,
                            color = colors.brandPrimaryDefault,
                        )
                    }
                },
                enabled = !state.isLogoutInProgress,
                onClick = onLogout,
            )
        }

        state.logoutError?.let { error ->
            MainDrawerErrorMessage(
                text = error.text(Strings.string.main_drawer_error_logout_failed),
                modifier = Modifier.padding(top = CmpSpacing.space12),
            )
        }
    }
}

@Composable
private fun MainDrawerProfileSection(
    state: MainScreenState,
    colors: CmpColors,
    onUserDataRefreshClick: () -> Unit,
    onAccountClick: () -> Unit,
    avatar: MainAvatarControl,
) {
    Column {
        MainProfileBlock(
            profile = state.profile,
            isRefreshing = state.isUserDataRefreshing,
            isAvatarUploading = avatar.isUploading,
            colors = colors,
            onRefreshClick = onUserDataRefreshClick,
            onAvatarClick = avatar.onClick,
            onAccountClick = onAccountClick,
        )

        avatar.error?.let { error ->
            MainDrawerErrorMessage(
                text = error,
                modifier = Modifier.padding(bottom = CmpSpacing.space12),
                onDismiss = avatar.onErrorDismiss,
            )
        }

        state.userDataError?.let { error ->
            MainDrawerErrorMessage(
                text = error.text(Strings.string.main_drawer_error_profile_refresh),
                modifier = Modifier.padding(bottom = CmpSpacing.space12),
            )
        }
    }
}

@Composable
private fun MainProfileBlock(
    profile: MainProfile,
    isRefreshing: Boolean,
    isAvatarUploading: Boolean,
    colors: CmpColors,
    onRefreshClick: () -> Unit,
    onAvatarClick: () -> Unit,
    onAccountClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = profile.name.trim()
    val email = profile.email.trim()
    val initials = mainProfileInitials(name)
    val fallbackProfile = stringResource(Strings.string.main_drawer_label_profile)
    val nameMissing = stringResource(Strings.string.main_drawer_label_name_missing)
    val emailMissing = stringResource(Strings.string.main_drawer_label_email_missing)
    val primary = when {
        name.isNotBlank() -> name
        email.isNotBlank() -> email
        else -> fallbackProfile
    }
    val accountLabel = stringResource(Strings.string.main_drawer_a11y_account, primary)
    val secondary = if (name.isBlank()) {
        nameMissing
    } else {
        email.ifBlank { emailMissing }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = CmpSpacing.space4, end = CmpSpacing.space4, bottom = CmpSpacing.space16),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainEditableAvatar(
            avatarUrl = profile.avatarUrl,
            initials = initials,
            isUploading = isAvatarUploading,
            colors = colors,
            onClick = onAvatarClick,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .cmpPressable(onClick = onAccountClick, shape = RoundedCornerShape(CmpRadius.cardSmall))
                .semantics { contentDescription = accountLabel }
                .testTag(MAIN_DRAWER_PROFILE_TAG)
                .padding(vertical = CmpSpacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Скринридер читает «Аккаунт: имя» с кнопки, без повтора текстов блока.
            Column(
                modifier = Modifier.weight(1f).clearAndSetSemantics {},
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
            ) {
                CmpText(
                    text = primary,
                    style = CmpTextStyle.Headline2,
                    color = colors.foregroundOnDarkPrimaryDefault,
                )
                CmpText(
                    text = secondary,
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
            CmpIcon(
                icon = CmpIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(CmpSize.iconM),
                tint = colors.foregroundOnDarkSecondaryDefault,
            )
        }

        Box(modifier = Modifier.size(CmpSize.touchMin), contentAlignment = Alignment.Center) {
            if (isRefreshing) {
                CmpCircularProgressIndicator(
                    modifier = Modifier.size(CmpSize.iconM),
                    strokeWidth = 2.5.dp,
                    color = colors.brandPrimaryDefault,
                )
            } else {
                CmpIconButton(
                    onClick = onRefreshClick,
                    icon = CmpIcons.Refresh,
                    contentDescription = stringResource(Strings.string.main_drawer_btn_refresh_profile),
                    tint = colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

@Composable
private fun MainEditableAvatar(
    avatarUrl: String?,
    initials: String,
    isUploading: Boolean,
    colors: CmpColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val changeLabel = stringResource(Strings.string.main_drawer_btn_avatar_change)
    val uploadingLabel = stringResource(Strings.string.main_drawer_a11y_avatar_uploading)
    Box(
        modifier = modifier
            .size(MainHomeTokens.ProfileAvatar)
            .cmpPressable(onClick = onClick, enabled = !isUploading, shape = CircleShape)
            .semantics(mergeDescendants = true) {
                contentDescription = if (isUploading) uploadingLabel else changeLabel
            }
            .testTag(MAIN_DRAWER_AVATAR_TAG),
    ) {
        MainProfileAvatar(avatarUrl = avatarUrl, initials = initials, colors = colors)
        if (isUploading) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .background(colors.backgroundOverlay),
                contentAlignment = Alignment.Center,
            ) {
                CmpCircularProgressIndicator(
                    modifier = Modifier.size(CmpSize.iconM),
                    strokeWidth = 2.5.dp,
                    color = colors.foregroundOnDarkPrimaryDefault,
                )
            }
        } else {
            CmpSurface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(MainHomeTokens.ProfileAvatarBadge),
                color = colors.brandPrimaryDefault,
                contentColor = colors.foregroundOnDarkPrimaryDefault,
                shape = CircleShape,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CmpIcon(
                        icon = CmpIcons.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(MainHomeTokens.ProfileAvatarBadgeIcon),
                        tint = colors.foregroundOnDarkPrimaryDefault,
                    )
                }
            }
        }
    }
}

@Composable
private fun MainProfileAvatar(avatarUrl: String?, initials: String, colors: CmpColors, modifier: Modifier = Modifier) {
    val avatarModifier = modifier
        .size(MainHomeTokens.ProfileAvatar)
        .clip(CircleShape)
    if (avatarUrl == null) {
        MainProfileInitials(initials = initials, colors = colors, modifier = avatarModifier)
    } else {
        CmpAsyncImageWithPlaceholder(
            model = avatarUrl,
            contentDescription = null,
            placeholder = { MainProfileInitials(initials = initials, colors = colors) },
            modifier = avatarModifier,
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
private fun MainProfileInitials(initials: String, colors: CmpColors, modifier: Modifier = Modifier) {
    CmpSurface(
        modifier = modifier.fillMaxSize(),
        color = colors.brandPrimaryHighlight,
        contentColor = colors.foregroundOnDarkPrimaryDefault,
        shape = CircleShape,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (initials.isBlank()) {
                CmpIcon(
                    icon = CmpIcons.Person,
                    contentDescription = null,
                    modifier = Modifier.size(CmpSize.iconL),
                    tint = colors.foregroundOnDarkPrimaryDefault,
                )
            } else {
                CmpText(
                    text = initials,
                    style = CmpTextStyle.Headline3,
                    color = colors.foregroundOnDarkPrimaryDefault,
                )
            }
        }
    }
}

@Composable
private fun MainDrawerFooter(
    state: MainScreenState,
    colors: CmpColors,
    appUpdateActions: MainAppUpdateActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        if (state.appUpdate.installsItself) {
            MainSideUpdateBlock(
                update = state.appUpdate.update,
                actions = appUpdateActions,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CmpSpacing.space12),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        ) {
            CmpText(
                text = stringResource(Strings.string.main_drawer_label_version, state.appVersionName),
                style = CmpTextStyle.Additional1,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
            state.databaseVersion?.let { databaseVersion ->
                CmpText(
                    text = stringResource(
                        Strings.string.main_drawer_label_database_version,
                        databaseVersion.toString(),
                    ),
                    style = CmpTextStyle.Additional1,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

@Composable
private fun MainError.text(fallback: StringResource): String = when (this) {
    is MainError.Common -> error.message()
    MainError.Failed -> stringResource(fallback)
}

@Composable
private fun MainDrawerErrorMessage(text: String, modifier: Modifier = Modifier, onDismiss: (() -> Unit)? = null) {
    CmpBanner(text = text, modifier = modifier, tone = CmpBannerTone.Error, compact = true, onDismiss = onDismiss)
}

private fun mainProfileInitials(name: String): String = name
    .split(" ")
    .filter { it.isNotBlank() }
    .take(2)
    .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
    .joinToString("")

internal const val MAIN_DRAWER_AVATAR_TAG = "main_drawer_avatar"
internal const val MAIN_DRAWER_PROFILE_TAG = "main_drawer_profile"
internal const val MAIN_DRAWER_ACCOUNT_TAG = "main_drawer_account"
