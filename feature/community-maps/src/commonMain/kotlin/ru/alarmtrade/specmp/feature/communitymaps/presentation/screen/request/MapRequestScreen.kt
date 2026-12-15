package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Instant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.files.imageFilesDropSupported
import ru.alarmtrade.specmp.core.files.imageFilesDropTarget
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_a11y_photo
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_btn_confirm
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_btn_resubmit
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_btn_submit
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_load
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_loading_submit
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_confirm
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_status_needs_title
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_status_not_saved
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_status_saved
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_status_saved_at
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_status_saving
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_confirm
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_confirm_again
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_new
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_number
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.time.currentTimeZone
import ru.alarmtrade.specmp.core.ui.view.banner.CmpActionBar
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.image.CmpGalleryImage
import ru.alarmtrade.specmp.core.ui.view.image.CmpImageGallery
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.BackButton
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.ScreenShortcut
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.rememberScreenShortcuts
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.reason
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.FieldCallbacks
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.PhotoDropOverlay
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.RequestForm
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.RequestPhotoSheet
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.RequestView

/**
 * Форма заявки или просмотр: шапка с номером и автосохранением, тело по режиму, «Отправить на проверку» внизу.
 * Клавиши: Esc — закрыть, Ctrl/Cmd+Enter — отправить (с подтверждением), Ctrl/Cmd+S — сохранить сейчас.
 */
@Suppress("LongParameterList") // разметка экрана: всё приходит из MapRequestEntry
@Composable
internal fun MapRequestScreen(
    state: MapRequestState,
    actions: MapRequestActions,
    fields: FieldCallbacks,
    snackbar: CmpSnackbarHostState,
    modifier: Modifier = Modifier,
    inPane: Boolean = false,
) {
    val photos = state.request?.photos.orEmpty()
    val uploaded = remember(photos) { photos.filter { it.url != null } }
    // Галерея листает только загруженные фото: номер плитки — в номер фото галереи.
    val openPhoto: (Int) -> Unit = remember(photos, uploaded, actions) {
        { index -> uploaded.indexOf(photos[index]).takeIf { it >= 0 }?.let(actions.onPhotoOpen) }
    }
    val gallery = if (state.isEditing) {
        remember(state.photos) {
            state.photos.filter { it.ready }.mapNotNull { photo ->
                photo.id?.let { MapRequestPhoto(it, photo.url, photo.caption.ifBlank { null }) }
            }
        }
    } else {
        uploaded
    }
    val dropping = imageFilesDropSupported && state.canEditPhotos
    val keys = rememberRequestShortcuts(editing = state.isEditing, actions = actions)
    CmpBox(
        modifier = modifier.fillMaxSize().then(keys).then(
            if (dropping) {
                Modifier.imageFilesDropTarget(actions.photos.onDropHover, actions.photos.onDrop)
            } else {
                Modifier
            },
        ),
    ) {
        RequestScaffold(state, actions, fields, snackbar, openPhoto, inPane)
        if (dropping && state.dropHover) PhotoDropOverlay(state.photosRoom)
    }
    if (state.submit == MapRequestSubmit.CONFIRM) ConfirmDialog(state.isRevision, actions)
    val sheet = state.photoSheet
    if (sheet != null && state.isEditing) RequestPhotoSheet(sheet, state.photos, state.photosRoom, actions.photos)
    val viewer = state.viewer
    if (viewer != null && gallery.isNotEmpty()) PhotoGallery(gallery, viewer, actions)
}

@Composable
private fun rememberRequestShortcuts(editing: Boolean, actions: MapRequestActions): Modifier =
    rememberScreenShortcuts { shortcut ->
        when (shortcut) {
            ScreenShortcut.CLOSE -> actions.onBack()
            ScreenShortcut.SUBMIT -> if (editing) actions.onSubmit()
            ScreenShortcut.SAVE -> if (editing) actions.onSaveNow()
        }
        shortcut == ScreenShortcut.CLOSE || editing
    }

@Composable
private fun RequestScaffold(
    state: MapRequestState,
    actions: MapRequestActions,
    fields: FieldCallbacks,
    snackbar: CmpSnackbarHostState,
    openPhoto: (Int) -> Unit,
    inPane: Boolean,
) {
    val mode = state.mode
    CmpScaffold(
        topBar = { RequestTopBar(state, actions, inPane) },
        bottomBar = { if (state.isEditing) SubmitBar(state, actions.onSubmit) },
        snackbarHost = { CmpSnackbarHost(hostState = snackbar) },
    ) { padding ->
        when (mode) {
            LCEState.None, LCEState.Loading -> RequestSkeleton(Modifier.padding(padding))

            is LCEState.Error -> CmpColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                CmpStateBox(
                    icon = CmpIcons.CloudOff,
                    title = stringResource(Strings.string.communitymaps_request_error_load),
                    text = mode.error.reason(),
                    tone = CmpStateTone.Error,
                ) {
                    CmpButton(
                        text = stringResource(Strings.string.communitymaps_common_btn_retry),
                        onClick = actions.onRetry,
                        type = CmpButtonType.Secondary,
                        icon = CmpIcons.Refresh,
                        modifier = Modifier.testTag(CommunityMapsTags.REQUEST_RETRY),
                    )
                }
            }

            is LCEState.Content -> CmpBox(
                modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                val body = Modifier
                    .widthIn(max = BodyMaxWidth)
                    .fillMaxWidth()
                    .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space16)
                val request = state.request
                if (mode.content == MapRequestMode.VIEW && request != null) {
                    RequestView(request = request, onPhotoOpen = openPhoto, modifier = body)
                } else {
                    RequestForm(
                        state = state,
                        callbacks = fields,
                        onPickVehicle = actions.onPickVehicle,
                        photoActions = actions.photos,
                        modifier = body,
                    )
                }
            }
        }
    }
}

@Composable
private fun RequestTopBar(state: MapRequestState, actions: MapRequestActions, inPane: Boolean) {
    val id = state.requestId
    CmpTopAppBar(
        title = {
            CmpColumn(verticalArrangement = Arrangement.spacedBy(TitleGap)) {
                CmpText(
                    text = if (id == null) {
                        stringResource(Strings.string.communitymaps_request_title_new)
                    } else {
                        stringResource(Strings.string.communitymaps_request_title_number, id.toString())
                    },
                    style = CmpTextStyle.Headline1,
                    maxLines = 1,
                )
                if (state.isEditing) SaveIndicator(state.save)
            }
        },
        navigationIcon = { BackButton(inPane = inPane, onClick = actions.onBack) },
        actions = {
            if (state.isEditing && state.save is MapRequestSave.Failed) {
                CmpButton(
                    text = stringResource(Strings.string.communitymaps_common_btn_retry),
                    onClick = actions.onRetrySave,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                    uppercase = false,
                    modifier = Modifier.testTag(CommunityMapsTags.REQUEST_SAVE_RETRY),
                )
            }
        },
    )
}

@Composable
private fun SaveIndicator(save: MapRequestSave) {
    val colors = CmpTheme.colors
    val color = if (save is MapRequestSave.Failed) colors.errorDefault else colors.foregroundOnDarkSecondaryDefault
    CmpRow(
        modifier = Modifier.height(SaveRowHeight),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (save) {
            MapRequestSave.Pending -> CmpCircularProgressIndicator(modifier = Modifier.size(SaveIconSize))
            is MapRequestSave.Saved -> SaveIcon(CmpIcons.CloudDone, color)
            is MapRequestSave.Failed -> SaveIcon(CmpIcons.CloudOff, color)
            MapRequestSave.NeedsTitle -> Unit
        }
        CmpText(text = saveText(save), style = CmpTextStyle.Paragraph3, color = color, maxLines = 1)
    }
}

@Composable
private fun SaveIcon(icon: CmpIcons, tint: Color) {
    CmpIcon(icon = icon, contentDescription = null, tint = tint, modifier = Modifier.size(SaveIconSize))
}

@Composable
private fun saveText(save: MapRequestSave): String = when (save) {
    MapRequestSave.NeedsTitle -> stringResource(Strings.string.communitymaps_request_status_needs_title)

    MapRequestSave.Pending -> stringResource(Strings.string.communitymaps_request_status_saving)

    is MapRequestSave.Saved -> save.at?.let {
        stringResource(Strings.string.communitymaps_request_status_saved_at, timeText(it))
    } ?: stringResource(Strings.string.communitymaps_request_status_saved)

    is MapRequestSave.Failed -> stringResource(Strings.string.communitymaps_request_status_not_saved)
}

@Composable
private fun timeText(at: Instant): String {
    val local = at.toLocalDateTime(currentTimeZone())
    return "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
}

@Composable
private fun SubmitBar(state: MapRequestState, onSubmit: () -> Unit) {
    val sending = state.submit == MapRequestSubmit.SENDING
    CmpActionBar {
        CmpBox(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            CmpButton(
                text = stringResource(
                    if (state.isRevision) {
                        Strings.string.communitymaps_request_btn_resubmit
                    } else {
                        Strings.string.communitymaps_request_btn_submit
                    },
                ),
                onClick = onSubmit,
                loading = sending,
                loadingText = stringResource(Strings.string.communitymaps_request_loading_submit),
                enabled = !sending,
                icon = CmpIcons.Send,
                fullWidth = true,
                modifier = Modifier.widthIn(max = BodyMaxWidth).testTag(CommunityMapsTags.REQUEST_SUBMIT),
                type = CmpButtonType.Accent,
            )
        }
    }
}

@Composable
private fun ConfirmDialog(again: Boolean, actions: MapRequestActions) {
    CmpDialog(
        onDismissRequest = actions.onSubmitDismiss,
        title = {
            CmpText(
                text = stringResource(
                    if (again) {
                        Strings.string.communitymaps_request_title_confirm_again
                    } else {
                        Strings.string.communitymaps_request_title_confirm
                    },
                ),
                style = CmpTextStyle.Headline1,
            )
        },
        text = {
            CmpText(
                text = stringResource(Strings.string.communitymaps_request_msg_confirm),
                style = CmpTextStyle.Paragraph1,
            )
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.communitymaps_request_btn_confirm),
                onClick = actions.onSubmitConfirm,
                size = CmpButtonSize.S,
                modifier = Modifier.testTag(CommunityMapsTags.REQUEST_CONFIRM),
                type = CmpButtonType.Accent,
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.communitymaps_request_btn_cancel),
                onClick = actions.onSubmitDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
            )
        },
    )
}

@Composable
private fun PhotoGallery(photos: List<MapRequestPhoto>, index: Int, actions: MapRequestActions) {
    val descriptions = photos.mapIndexed { i, photo ->
        photo.caption ?: stringResource(Strings.string.communitymaps_request_a11y_photo, i + 1)
    }
    val images = remember(photos, descriptions) {
        photos.mapIndexed { i, photo ->
            CmpGalleryImage(url = photo.url.orEmpty(), caption = photo.caption, contentDescription = descriptions[i])
        }
    }
    CmpImageGallery(
        images = images,
        initialIndex = index,
        onDismiss = actions.onViewerClose,
        onIndexChange = actions.onViewerChange,
    )
}

@Composable
private fun RequestSkeleton(modifier: Modifier = Modifier) {
    CmpBox(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        CmpColumn(
            modifier = Modifier.widthIn(max = BodyMaxWidth).fillMaxWidth().padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        ) {
            CmpSkeleton(modifier = Modifier.fillMaxWidth(SKELETON_TITLE).height(SkeletonLine))
            repeat(SKELETON_BLOCKS) { CmpSkeleton(modifier = Modifier.fillMaxWidth().height(SkeletonBlock)) }
        }
    }
}

private val MapRequestState.isRevision: Boolean
    get() = request?.status == MapRequestStatus.REVISION

private val BodyMaxWidth = 720.dp
private val TitleGap = 2.dp
private val SaveRowHeight = 18.dp
private val SaveIconSize = 14.dp
private val SkeletonLine = 28.dp
private val SkeletonBlock = 160.dp
private const val SKELETON_TITLE = 0.6f
private const val SKELETON_BLOCKS = 3
