package ru.alarmtrade.specmp.feature.account.ui.presentation.avatar

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.files.ImageCropRect
import ru.alarmtrade.specmp.core.files.ImagePickResult
import ru.alarmtrade.specmp.core.files.ImagePicker
import ru.alarmtrade.specmp.core.files.ImagePrepareResult
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.files.PickedImage
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

internal class AvatarChangeViewModel(
    private val repository: AccountRepository,
    private val permissionsProvider: PermissionsProvider,
    private val dispatchers: AppDispatchers,
    private val imagePicker: ImagePicker,
) : BaseViewModel<AvatarChangeState, Nothing>(AvatarChangeState()) {

    fun onClick() {
        if (currentState.isUploading) return

        if (imagePicker.canTakePhoto) {
            intent { reduce { copy(isSourceChoiceOpen = true, error = null) } }
        } else {
            onSourceSelect(ImageSource.Gallery)
        }
    }

    fun onSourceDismiss() {
        intent { reduce { copy(isSourceChoiceOpen = false) } }
    }

    fun onSourceSelect(source: ImageSource) {
        if (currentState.isUploading) return

        intent { reduce { copy(isSourceChoiceOpen = false, error = null, pendingPick = source) } }
    }

    fun onSourceSheetClose() {
        val source = currentState.pendingPick ?: return

        intent {
            reduce { copy(pendingPick = null) }
            executeWithProceedLock { pick(source) }
        }
    }

    /** [crop] — в пикселях превью. */
    fun onCropConfirm(crop: ImageCropRect) {
        val image = currentState.crop ?: return
        if (currentState.isUploading) return

        intent {
            reduce { copy(crop = null, isUploading = true) }
            executeWithProceedLock { upload(image, crop) }
        }
    }

    fun onCropCancel() {
        intent { reduce { copy(crop = null) } }
    }

    fun onErrorDismiss() {
        intent { reduce { copy(error = null) } }
    }

    private suspend fun pick(source: ImageSource) = subIntent {
        if (source == ImageSource.Camera && permissionsProvider.requestCameraPermission() is PermissionResult.Denied) {
            reduce { copy(error = AvatarError.CameraDenied) }
            return@subIntent
        }
        when (val picked = imagePicker.pick(source)) {
            ImagePickResult.Cancelled -> Unit
            ImagePickResult.Failed -> reduce { copy(error = AvatarError.ImageNotRead) }
            is ImagePickResult.Picked -> reduce { copy(crop = picked.image) }
        }
    }

    private suspend fun upload(image: PickedImage, crop: ImageCropRect) = subIntent {
        val prepared = imagePicker.prepare(image, crop)
        if (prepared !is ImagePrepareResult.Prepared) {
            reduce { copy(isUploading = false, error = AvatarError.ImageNotRead) }
            return@subIntent
        }
        val response = withContext(dispatchers.io) {
            repository.uploadAvatar(prepared.bytes, prepared.name, prepared.mimeType)
        }
        reduce {
            when (response) {
                is Response.Success -> copy(isUploading = false)

                is Response.Error -> copy(
                    isUploading = false,
                    error = AvatarError.UploadFailed(AccountFailure.from(response.exception)),
                )
            }
        }
    }
}
