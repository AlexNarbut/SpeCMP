package ru.alarmtrade.specmp.feature.account.ui.presentation.avatar

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.files.PickedImage
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

internal sealed interface AvatarError {
    data object ImageNotRead : AvatarError

    data object CameraDenied : AvatarError

    data class UploadFailed(val failure: AccountFailure) : AvatarError
}

/** [pendingPick] — источник выбран, системный пикер ждёт, пока шторка уйдёт из композиции. */
@Immutable
internal data class AvatarChangeState(
    val isSourceChoiceOpen: Boolean = false,
    val pendingPick: ImageSource? = null,
    val crop: PickedImage? = null,
    val isUploading: Boolean = false,
    val error: AvatarError? = null,
)
