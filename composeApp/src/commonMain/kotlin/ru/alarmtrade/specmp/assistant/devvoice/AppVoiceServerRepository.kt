package ru.alarmtrade.specmp.assistant.devvoice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerChoice
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind
import ru.alarmtrade.specmp.feature.appsettings.domain.repository.VoiceServerRepository

/** Порт `feature/app-settings` над [DevVoiceServerStore]; [available] `false` — релиз или iOS: выбора нет. */
internal class AppVoiceServerRepository(private val store: DevVoiceServerStore, private val available: Boolean) :
    VoiceServerRepository {

    override fun choice(): Flow<Response<VoiceServerChoice?>> =
        if (available) store.current.map { Response.Success(it) } else flowOf(Response.Success(null))

    override suspend fun selectKind(kind: VoiceServerKind): Response<Unit> {
        store.selectKind(kind)
        return Response.Success(Unit)
    }

    override suspend fun saveBaseUrl(url: String): Response<Unit> {
        store.saveBaseUrl(url)
        return Response.Success(Unit)
    }
}
