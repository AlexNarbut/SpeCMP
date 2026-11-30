package ru.alarmtrade.specmp.feature.communitymaps.data.service

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestDraftController

internal class MapRequestDraftControllerImpl(
    private val repository: MapRequestsRepository,
    private val appScope: CoroutineScope,
    private val dispatchers: AppDispatchers,
) : MapRequestDraftController {

    private val logger = Logger.withTag(this::class.simpleName.orEmpty())
    private val mutex = Mutex()

    override suspend fun save(draft: MapRequestDraft): Response<MapRequest> =
        appScope.async(dispatchers.io) { mutex.withLock { repository.saveDraft(draft) } }.await()

    override fun saveInBackground(draft: MapRequestDraft) {
        appScope.launch(dispatchers.io) {
            mutex.withLock { repository.saveDraft(draft) }
                .onError { logger.w(it) { "Failed to save the map request draft on leave" } }
        }
    }
}
