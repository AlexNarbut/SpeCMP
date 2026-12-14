package ru.alarmtrade.specmp.feature.feedback.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.feedback.data.datasource.FeedbackDataSource
import ru.alarmtrade.specmp.feature.feedback.data.datasource.SpecialistFeedbackDataSource
import ru.alarmtrade.specmp.feature.feedback.data.repository.SpecialistFeedbackRepository
import ru.alarmtrade.specmp.feature.feedback.domain.repository.FeedbackRepository
import ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback.FeedbackViewModel

val feedbackModule = module {
    singleOf(::SpecialistFeedbackDataSource) bind FeedbackDataSource::class
    singleOf(::SpecialistFeedbackRepository) bind FeedbackRepository::class
    viewModelOf(::FeedbackViewModel)
}
