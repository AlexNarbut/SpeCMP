package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_title_screen
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold

/** Все карты авто из карточки авто: без вкладок и блока авто, авто — в подзаголовке. */
@Composable
internal fun CarCommunityMapsScreen(
    state: CommunityMapsState,
    carTitle: String,
    actions: CommunityMapsActions,
    snackbar: CmpSnackbarHostState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    selectedMapId: Int? = null,
) {
    CmpScaffold(
        modifier = modifier,
        topBar = {
            CmpTopAppBar(
                title = stringResource(Strings.string.communitymaps_maps_title_screen),
                subtitle = carTitle,
                navigationIcon = {
                    CmpIconButton(
                        onClick = onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.communitymaps_common_a11y_back),
                    )
                },
            )
        },
        snackbarHost = { CmpSnackbarHost(hostState = snackbar) },
    ) { padding ->
        CommunityMapsBody(
            state = state,
            actions = actions,
            showVehicle = false,
            contentPadding = padding,
            selectedMapId = selectedMapId,
        )
    }
}
