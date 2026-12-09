package ru.alarmtrade.specmp.feature.device.diagnostics.di

import org.koin.dsl.module

val diagnosticsModule = module {
    includes(climateModule, canModule, outputsModule, heaterModule, idleSpeedModule, fuelModule)
}
