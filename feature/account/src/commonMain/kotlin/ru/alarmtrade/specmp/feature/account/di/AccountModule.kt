package ru.alarmtrade.specmp.feature.account.di

import org.koin.dsl.binds
import org.koin.dsl.module
import ru.alarmtrade.specmp.core.common.AuthCloseable
import ru.alarmtrade.specmp.feature.account.data.datasource.AccountDataSource
import ru.alarmtrade.specmp.feature.account.data.datasource.SpecialistAccountDataSource
import ru.alarmtrade.specmp.feature.account.data.repository.SpecialistAccountRepository
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository

val accountModule = module {
    single<AccountDataSource> { SpecialistAccountDataSource(get(), get()) }
    single { SpecialistAccountRepository(get()) }.binds(arrayOf(AccountRepository::class, AuthCloseable::class))
}
