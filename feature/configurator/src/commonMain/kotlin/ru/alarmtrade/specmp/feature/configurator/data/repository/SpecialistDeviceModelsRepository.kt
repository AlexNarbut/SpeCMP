package ru.alarmtrade.specmp.feature.configurator.data.repository

import com.russhwolf.settings.Settings
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import ru.alarmtrade.specmp.core.common.RecentList
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.specialist.mapper.toDeviceModels
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.configurator.data.datasource.DeviceModelsDataSource
import ru.alarmtrade.specmp.feature.configurator.domain.repository.DeviceModelsRepository

/** Недавние — JSON-список в именованном хранилище (битые данные — пустой список). */
internal class SpecialistDeviceModelsRepository(private val dataSource: DeviceModelsDataSource, settings: Settings) :
    DeviceModelsRepository {

    private val recent = RecentList<DeviceModel, String>(
        max = DeviceModelsRepository.MAX_RECENT,
        key = { it.name },
        read = { settings.getStringOrNull(RECENT_KEY)?.let(::decodeRecent).orEmpty() },
        write = { models ->
            settings.putString(RECENT_KEY, json.encodeToString(recentSerializer, models.map(RecentModel::of)))
        },
    )

    override suspend fun models(): Response<List<DeviceModel>> =
        dataSource.subsystems().toResponseOrUnavailable().map { it.toDeviceModels() }

    override suspend fun recent(): Response<List<DeviceModel>> = safeRun { recent.all() }

    override suspend fun pushRecent(model: DeviceModel): Response<List<DeviceModel>> = safeRun { recent.push(model) }

    override suspend fun removeRecent(model: DeviceModel): Response<List<DeviceModel>> =
        safeRun { recent.remove(model.name) }

    // Прежняя версия хранила строки — одно имя и для показа, и для запроса.
    private fun decodeRecent(raw: String): List<DeviceModel>? =
        safeRun { json.decodeFromString(recentSerializer, raw) }.getValueIfSuccess()?.map(RecentModel::toModel)
            ?: safeRun { json.decodeFromString(legacySerializer, raw) }.getValueIfSuccess()?.map { DeviceModel(it, it) }

    @Serializable
    @SerialName("configurator.SpecialistDeviceModelsRepository.RecentModel")
    private data class RecentModel(val systemName: String, val name: String) {
        fun toModel() = DeviceModel(systemName = systemName, name = name)

        companion object {
            fun of(model: DeviceModel) = RecentModel(systemName = model.systemName, name = model.name)
        }
    }

    private companion object {
        const val RECENT_KEY = "recent_models"
        val json = Json { ignoreUnknownKeys = true }
        val recentSerializer = ListSerializer(RecentModel.serializer())
        val legacySerializer = ListSerializer(String.serializer())
    }
}
