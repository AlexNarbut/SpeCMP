package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests

import kotlinx.collections.immutable.toImmutableList
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest

internal fun groupRequests(requests: List<MapRequest>): MapRequestGroups {
    val (needsAction, others) = requests
        .distinctBy { it.id }
        .sortedWith(compareByDescending<MapRequest> { it.createdAt }.thenByDescending { it.id })
        .partition { it.status.needsAction }
    return MapRequestGroups(needsAction.toImmutableList(), others.toImmutableList())
}
