package ru.alarmtrade.specmp.feature.communitymaps.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.InMemorySettings
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SettingsCommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.communitymaps.sportage
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

class SettingsCommunityMapsVehicleRepositoryTest {

    private val settings = InMemorySettings()

    @Test
    fun nothingSavedIsNull() = runTest {
        val response = SettingsCommunityMapsVehicleRepository(settings).lastVehicle()

        assertNull(assertIs<Response.Success<CarSummary?>>(response).value)
    }

    @Test
    fun savedVehicleSurvivesReopen() = runTest {
        SettingsCommunityMapsVehicleRepository(settings).saveLastVehicle(sportage)

        val response = SettingsCommunityMapsVehicleRepository(settings).lastVehicle()

        assertEquals(sportage, assertIs<Response.Success<CarSummary?>>(response).value)
    }

    @Test
    fun laterChoiceReplacesEarlier() = runTest {
        val repository = SettingsCommunityMapsVehicleRepository(settings)
        repository.saveLastVehicle(sportage)
        repository.saveLastVehicle(sportage.copy(id = 7, name = "", years = 2020..2020, imageUrl = null))

        val car = assertIs<Response.Success<CarSummary?>>(repository.lastVehicle()).value

        assertEquals(7, car?.id)
        assertEquals(2020..2020, car?.years)
        assertNull(car?.imageUrl)
    }

    @Test
    fun brokenDataIsNull() = runTest {
        settings.putString("last_vehicle", "{not json")

        val response = SettingsCommunityMapsVehicleRepository(settings).lastVehicle()

        assertNull(assertIs<Response.Success<CarSummary?>>(response).value)
    }
}
