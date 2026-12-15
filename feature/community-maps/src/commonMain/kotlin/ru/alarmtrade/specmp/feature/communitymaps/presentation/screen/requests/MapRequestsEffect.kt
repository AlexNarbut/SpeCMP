package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests

import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

internal sealed interface MapRequestsEffect {
    /** Обновление не удалось по ответу сервера — список остаётся прежним. */
    data class RefreshFailed(val error: CommunityMapsError) : MapRequestsEffect
}
