package ru.alarmtrade.specmp.feature.communitymaps.gallery

import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.RequestPhotoActions

internal val NoPhotoActions = RequestPhotoActions(
    onAdd = {},
    onSource = {},
    onOpenSettings = {},
    onSheetDismiss = {},
    onMenu = {},
    onEdit = {},
    onSign = {},
    onEditorStep = {},
    onCaptionChange = { _, _ -> },
    onMove = { _, _ -> },
    onMoveTo = { _, _ -> },
    onReplace = {},
    onRetry = {},
    onDelete = {},
    onDeleteConfirm = {},
    onView = {},
    onDropHover = {},
    onDrop = {},
)
