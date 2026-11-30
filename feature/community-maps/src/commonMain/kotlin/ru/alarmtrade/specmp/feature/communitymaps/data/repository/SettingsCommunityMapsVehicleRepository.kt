package ru.alarmtrade.specmp.feature.communitymaps.data.repository

import com.russhwolf.settings.Settings
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/** Битые данные — как будто авто не выбирали. */
internal class SettingsCommunityMapsVehicleRepository(private val settings: Settings) :
    CommunityMapsVehicleRepository {

    override suspend fun lastVehicle(): Response<CarSummary?> = safeRun {
        settings.getStringOrNull(LAST_VEHICLE_KEY)?.let(::decode)
    }

    override suspend fun saveLastVehicle(car: CarSummary): Response<Unit> = safeRun {
        settings.putString(LAST_VEHICLE_KEY, json.encodeToString(LastVehicle.serializer(), LastVehicle.of(car)))
    }

    private fun decode(raw: String): CarSummary? =
        safeRun { json.decodeFromString(LastVehicle.serializer(), raw) }.getValueIfSuccess()?.toCar()

    @Serializable
    @SerialName("community-maps.SettingsCommunityMapsVehicleRepository.LastVehicle")
    private data class LastVehicle(
        val equipmentId: Int,
        val brand: String,
        val model: String,
        val trim: String,
        val firstYear: Int,
        val lastYear: Int,
        val can: String,
        val image: String? = null,
    ) {
        fun toCar() = CarSummary(equipmentId, brand, model, trim, firstYear..lastYear, can, image)

        companion object {
            fun of(car: CarSummary) = LastVehicle(
                equipmentId = car.id,
                brand = car.brand,
                model = car.model,
                trim = car.name,
                firstYear = car.years.first,
                lastYear = car.years.last,
                can = car.canCode,
                image = car.imageUrl,
            )
        }
    }

    private companion object {
        const val LAST_VEHICLE_KEY = "last_vehicle"
        val json = Json { ignoreUnknownKeys = true }
    }
}
