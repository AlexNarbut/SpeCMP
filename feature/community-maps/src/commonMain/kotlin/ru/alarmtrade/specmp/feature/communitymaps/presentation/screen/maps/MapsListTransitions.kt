package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps

import kotlinx.collections.immutable.toImmutableList
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.refreshing
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

internal fun MapsList.refreshing(): MapsList = MapsList(maps = maps.refreshing(), hasMore = hasMore)

internal fun withFirstPage(page: CommunityMapsPage): MapsList =
    MapsList(maps = LCEState.Content(page.items.distinctBy { it.id }.toImmutableList()), hasMore = page.hasMore)

/** Ошибка обновления показанного списка его не стирает. */
internal fun MapsList.withFirstPageError(error: CommunityMapsError): MapsList = when (maps) {
    is LCEState.Content -> copy(maps = maps.copy(isUpdating = false))
    else -> MapsList(maps = LCEState.Error(error))
}

internal fun MapsList.withMoreLoading(): MapsList = copy(loadingMore = true, moreError = null)

/** Сдвиг страниц на сервере даёт повторы — уникальность по `id`, первое вхождение остаётся. */
internal fun MapsList.withNextPage(page: CommunityMapsPage): MapsList = when (maps) {
    is LCEState.Content -> copy(
        maps = LCEState.Content(merge(maps.content, page.items)),
        hasMore = page.hasMore,
        loadingMore = false,
    )

    else -> copy(loadingMore = false)
}

internal fun MapsList.withNextPageError(error: CommunityMapsError): MapsList =
    copy(loadingMore = false, moreError = error)

private fun merge(shown: List<CommunityMap>, next: List<CommunityMap>) =
    (shown + next).distinctBy { it.id }.toImmutableList()
