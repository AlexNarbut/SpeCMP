package ru.alarmtrade.specmp.feature.communitymaps.presentation

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

internal class FakeCommunityMapsVehicleRepository(var last: CarSummary? = null) : CommunityMapsVehicleRepository {
    val saved = mutableListOf<CarSummary>()

    override suspend fun lastVehicle(): Response<CarSummary?> = Response.Success(last)

    override suspend fun saveLastVehicle(car: CarSummary): Response<Unit> {
        saved += car
        last = car
        return Response.Success(Unit)
    }
}
