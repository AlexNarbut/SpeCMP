package ru.alarmtrade.specmp.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.communitymaps.AppMapRequestBlockCodeController
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestBlockCodeController

/** «Народные карты» не зависят от сессии блока и его настроек: код модели для формы заявки связывает корень. */
val communityMapsPortsModule = module {
    singleOf(::AppMapRequestBlockCodeController) bind MapRequestBlockCodeController::class
}
