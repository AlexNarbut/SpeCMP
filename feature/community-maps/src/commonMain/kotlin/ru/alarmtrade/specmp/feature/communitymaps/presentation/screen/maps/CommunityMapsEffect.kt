package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps

import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

internal sealed interface CommunityMapsEffect {
    /** Обновление не удалось — список остаётся прежним. */
    data class RefreshFailed(val error: CommunityMapsError) : CommunityMapsEffect
}
