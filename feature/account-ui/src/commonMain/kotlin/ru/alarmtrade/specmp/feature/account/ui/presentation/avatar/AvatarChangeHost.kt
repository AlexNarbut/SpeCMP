package ru.alarmtrade.specmp.feature.account.ui.presentation.avatar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.alarmtrade.specmp.core.files.ImagePicker
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_photo_error_camera
import ru.alarmtrade.specmp.core.localization.resources.account_photo_error_image
import ru.alarmtrade.specmp.core.localization.resources.account_photo_error_upload
import ru.alarmtrade.specmp.core.localization.resources.common_error_no_connection
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

/**
 * Смена аватара: шторка источника, системный пикер, обрезка и загрузка; [content] рисует аватар по [AvatarChangeControl].
 * VM живёт в записи навигации вызывающего экрана. [imagePicker] создаёт `composeApp` (`rememberImagePicker`).
 */
@Composable
fun AvatarChangeHost(imagePicker: ImagePicker, content: @Composable (AvatarChangeControl) -> Unit) {
    val viewModel = koinViewModel<AvatarChangeViewModel> { parametersOf(imagePicker) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val error = state.error?.text()
    val control = remember(viewModel, state.isUploading, error) {
        AvatarChangeControl(
            onClick = viewModel::onClick,
            isUploading = state.isUploading,
            error = error,
            onErrorDismiss = viewModel::onErrorDismiss,
        )
    }

    content(control)

    AvatarSource(
        isOpen = state.isSourceChoiceOpen,
        pendingPick = state.pendingPick,
        onSourceSelect = viewModel::onSourceSelect,
        onDismiss = viewModel::onSourceDismiss,
        onSheetClose = viewModel::onSourceSheetClose,
    )

    state.crop?.let { image ->
        AvatarCropScreen(image = image, onConfirm = viewModel::onCropConfirm, onCancel = viewModel::onCropCancel)
    }
}

@Composable
private fun AvatarSource(
    isOpen: Boolean,
    pendingPick: ImageSource?,
    onSourceSelect: (ImageSource) -> Unit,
    onDismiss: () -> Unit,
    onSheetClose: () -> Unit,
) {
    if (isOpen) AvatarSourceSheet(onSourceSelect = onSourceSelect, onDismiss = onDismiss)

    // Системный пикер — только после ухода шторки из композиции: на iOS её окно в этот момент
    // ещё закрывается, и презентованный из него пикер исчезает вместе с ним (CMP-10135).
    val currentOnSheetClose by rememberUpdatedState(onSheetClose)
    LaunchedEffect(isOpen, pendingPick) {
        if (!isOpen && pendingPick != null) currentOnSheetClose()
    }
}

@Composable
private fun AvatarError.text(): String = when (this) {
    AvatarError.ImageNotRead -> stringResource(Strings.string.account_photo_error_image)

    AvatarError.CameraDenied -> stringResource(Strings.string.account_photo_error_camera)

    is AvatarError.UploadFailed -> if (failure == AccountFailure.Network) {
        stringResource(Strings.string.common_error_no_connection)
    } else {
        stringResource(Strings.string.account_photo_error_upload)
    }
}
