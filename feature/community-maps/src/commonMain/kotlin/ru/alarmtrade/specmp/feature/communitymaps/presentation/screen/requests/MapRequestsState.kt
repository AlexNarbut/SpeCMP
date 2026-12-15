package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

/** «Требуют действия» (черновики и доработка) и «Остальные»; в обеих группах новые первыми. */
@Immutable
internal data class MapRequestGroups(
    val needsAction: ImmutableList<MapRequest> = persistentListOf(),
    val others: ImmutableList<MapRequest> = persistentListOf(),
) {
    val isEmpty: Boolean
        get() = needsAction.isEmpty() && others.isEmpty()
}

/** Обновление без сети оставляет показанный список: `Content.updateError` — плашка «Нет сети». */
@Immutable
internal data class MapRequestsState(val requests: LCEState<MapRequestGroups, CommunityMapsError> = LCEState.Loading) {
    val needsActionCount: Int
        get() = requests.content?.needsAction?.size ?: 0

    val offline: Boolean
        get() = (requests as? LCEState.Content)?.updateError?.isOffline == true
}
