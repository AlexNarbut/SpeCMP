package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.asLCEState
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsRepository
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

internal class CommunityMapViewModel(
    private val repository: CommunityMapsRepository,
    private val dispatchers: AppDispatchers,
    private val id: Int,
) : BaseViewModel<CommunityMapState, Nothing>(CommunityMapState()) {

    override suspend fun IntentScope.onStart() {
        load()
    }

    fun onRetry() {
        load()
    }

    fun onPhotoOpen(index: Int) {
        intent { reduce { copy(viewer = index) } }
    }

    fun onViewerChange(index: Int) {
        intent { reduce { if (viewer == null) this else copy(viewer = index) } }
    }

    fun onViewerClose() {
        intent { reduce { copy(viewer = null) } }
    }

    private fun load() {
        launchReplacing(LOAD) {
            reduce { copy(map = LCEState.Loading) }
            val response = withContext(dispatchers.io) { repository.map(id) }
            reduce { copy(map = response.asLCEState(CommunityMapsError::from)) }
        }
    }

    private companion object {
        const val LOAD = "load"
    }
}
