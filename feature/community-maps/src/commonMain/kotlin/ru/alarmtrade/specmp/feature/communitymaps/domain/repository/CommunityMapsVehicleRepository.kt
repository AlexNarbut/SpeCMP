package ru.alarmtrade.specmp.feature.communitymaps.domain.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/** Последний автомобиль, выбранный на вкладке «Карты». */
interface CommunityMapsVehicleRepository {
    /** `null` — ещё не выбирали или сохранённое не читается. */
    suspend fun lastVehicle(): Response<CarSummary?>

    suspend fun saveLastVehicle(car: CarSummary): Response<Unit>
}
