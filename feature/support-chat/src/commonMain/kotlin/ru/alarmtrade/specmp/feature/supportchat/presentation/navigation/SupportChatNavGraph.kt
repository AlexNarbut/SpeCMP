@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.feature.supportchat.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.alarmtrade.specmp.feature.supportchat.presentation.model.SupportChatActions
import ru.alarmtrade.specmp.feature.supportchat.presentation.platform.SupportChatAttachmentFiles
import ru.alarmtrade.specmp.feature.supportchat.presentation.platform.SupportChatFileOpener
import ru.alarmtrade.specmp.feature.supportchat.presentation.platform.SupportChatFilePicker
import ru.alarmtrade.specmp.feature.supportchat.presentation.platform.SupportChatFileSaver
import ru.alarmtrade.specmp.feature.supportchat.presentation.platform.SupportChatPickKind
import ru.alarmtrade.specmp.feature.supportchat.presentation.platform.SupportChatPickedFileResult
import ru.alarmtrade.specmp.feature.supportchat.presentation.screen.supportchat.SupportChatScreen
import ru.alarmtrade.specmp.feature.supportchat.presentation.screen.supportchat.SupportChatScreenViewModel

@Serializable
@SerialName("support-chat.SupportChatRoute")
data object SupportChatRoute : NavKey

/** Порты не должны держать Activity-контекст: VM переживает пересоздание Activity. */
@Composable
fun SupportChatEntry(
    onBack: () -> Unit,
    onOpenTechRequest: () -> Unit,
    filePicker: SupportChatFilePicker,
    fileSaver: SupportChatFileSaver,
    attachmentFiles: SupportChatAttachmentFiles,
    fileOpener: SupportChatFileOpener,
) {
    val viewModel = koinViewModel<SupportChatScreenViewModel> {
        parametersOf(fileSaver, attachmentFiles, fileOpener)
    }
    val state = viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnOpenTechRequest by rememberUpdatedState(onOpenTechRequest)
    val currentPicker by rememberUpdatedState(filePicker)

    // Поток, а не колбэк: на Android результат пикера может прийти уже в новый процесс.
    LaunchedEffect(filePicker, viewModel) {
        filePicker.results.collect { viewModel.onPickerResult(it) }
    }

    val actions = remember(viewModel) {
        SupportChatActions(
            onBack = { currentOnBack() },
            onAttachFile = { currentPicker.launchDocument() },
            onAttachPhoto = { currentPicker.launchImage() },
            onRemoveAttachment = viewModel::onRemoveAttachment,
            onSend = viewModel::onSend,
            onRetry = viewModel::onRetry,
            onDeleteFailed = viewModel::onDeleteFailed,
            onHistoryRetry = viewModel::onHistoryRetry,
            onLoadMore = viewModel::onLoadMore,
            onMessagesVisible = viewModel::onMessagesVisible,
            onDownloadAttachment = viewModel::onDownloadAttachment,
            onOpenAttachment = viewModel::onOpenAttachment,
            onOpenTechRequest = viewModel::onOpenTechRequest,
            onHideRequestHint = viewModel::onHideHint,
        )
    }

    SupportChatScreen(
        state = state,
        sideEffect = viewModel.sideEffect,
        actions = actions,
        onOpenTechRequest = { currentOnOpenTechRequest() },
    )
}

private fun SupportChatScreenViewModel.onPickerResult(result: SupportChatPickedFileResult) {
    when (result) {
        is SupportChatPickedFileResult.Picked -> when (result.kind) {
            SupportChatPickKind.Image -> onImagePicked(result.file)
            SupportChatPickKind.Document -> onDocumentPicked(result.file)
        }

        SupportChatPickedFileResult.Cancelled -> Unit

        SupportChatPickedFileResult.TooLarge -> onAttachmentRejected(tooLarge = true)

        SupportChatPickedFileResult.Failed -> onAttachmentRejected(tooLarge = false)
    }
}
