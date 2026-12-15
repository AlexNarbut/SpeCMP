package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests

import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.refreshing
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

/**
 * Свои заявки целиком (все страницы), в памяти, пока жив раздел: без сети показываются загруженные ранее. Сохранение
 * и отправка заявки в форме обновляют заявки SDK — показанный список подхватывает их.
 */
internal class MapRequestsViewModel(
    private val repository: MapRequestsRepository,
    private val dispatchers: AppDispatchers,
) : BaseViewModel<MapRequestsState, MapRequestsEffect>(MapRequestsState()) {

    override suspend fun IntentScope.onStart() {
        repository.requests().flowOn(dispatchers.io).collectIntoState(onError = { this }) { requests ->
            val shown = this.requests as? LCEState.Content ?: return@collectIntoState this
            copy(requests = shown.copy(content = groupRequests(requests)))
        }
        load()
    }

    fun onRetry() {
        intent { load() }
    }

    fun onRefresh() {
        intent { load() }
    }

    private fun load() {
        launchReplacing(LOAD) {
            reduce { copy(requests = requests.refreshing()) }
            val response = withContext(dispatchers.io) { repository.allRequests() }
            when (response) {
                is Response.Success -> reduce { copy(requests = LCEState.Content(groupRequests(response.value))) }

                is Response.Error -> {
                    val error = CommunityMapsError.from(response.exception)
                    val shown = currentState.requests
                    if (shown !is LCEState.Content) {
                        reduce { copy(requests = LCEState.Error(error)) }
                    } else if (error.isOffline) {
                        reduce { copy(requests = shown.copy(isUpdating = false, updateError = error)) }
                    } else {
                        postSideEffect(MapRequestsEffect.RefreshFailed(error))
                        reduce { copy(requests = shown.copy(isUpdating = false)) }
                    }
                }
            }
        }
    }

    private companion object {
        const val LOAD = "load"
    }
}
