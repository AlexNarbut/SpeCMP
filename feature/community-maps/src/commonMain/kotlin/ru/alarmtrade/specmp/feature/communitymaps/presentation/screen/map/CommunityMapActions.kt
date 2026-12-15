package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map

import androidx.compose.runtime.Immutable

@Immutable
internal class CommunityMapActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenFile: (url: String) -> Unit,
    val onPhotoOpen: (Int) -> Unit,
    val onViewerChange: (Int) -> Unit,
    val onViewerClose: () -> Unit,
)
