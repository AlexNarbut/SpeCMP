package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests

import androidx.compose.runtime.Immutable

/** [onCreate] / [onOpen] — `null`: формы ещё нет, «Новая заявка» скрыта, карточки не нажимаются. */
@Immutable
internal class MapRequestsActions(
    val onRetry: () -> Unit,
    val onRefresh: () -> Unit,
    val onCreate: (() -> Unit)?,
    val onOpen: ((Int) -> Unit)?,
)
