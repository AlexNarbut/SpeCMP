package ru.alarmtrade.specmp.feature.device.diagnostics.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.alarmtrade.specmp.core.common.di.appScopeQualifier
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.fuel.FuelCalibrationDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.fuel.SpecialistFuelCalibrationDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.fuel.fuelLevels
import ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.fuel.SpecialistFuelCalibrationRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.data.service.fuel.FuelCalibrationSessionControllerImpl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.service.fuel.FuelCalibrationSessionController
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.FuelViewModel

internal val fuelModule = module {
    // Ленивый провайдер: недоступный на платформе интерактор не должен ронять создание источника.
    single<FuelCalibrationDataSource> { SpecialistFuelCalibrationDataSource(alarmDevice = { get() }) }
    single<FuelCalibrationRepository> { SpecialistFuelCalibrationRepository(get()) }
    single<FuelCalibrationSessionController> {
        FuelCalibrationSessionControllerImpl(repository = get(), appScope = get(appScopeQualifier), dispatchers = get())
    }
    viewModel { FuelViewModel(get(), get(), get(), get(), fuelLevels()) }
}
