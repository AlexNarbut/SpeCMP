package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

/** [viewer] — фото, открытое в полноэкранной галерее; `null` — галерея закрыта. */
@Immutable
internal data class CommunityMapState(
    val map: LCEState<CommunityMap, CommunityMapsError> = LCEState.Loading,
    val viewer: Int? = null,
)
