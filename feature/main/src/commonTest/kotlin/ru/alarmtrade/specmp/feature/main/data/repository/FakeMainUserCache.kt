package ru.alarmtrade.specmp.feature.main.data.repository

import ru.alarmtrade.specmp.feature.main.data.cache.MainUserCache
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserAppFeatures
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserCommercial
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserProfile

internal class FakeMainUserCache : MainUserCache {
    var profile: MainUserProfile? = null
    var features: MainUserAppFeatures? = null
    var commercial: MainUserCommercial? = null
    var readCrash: Throwable? = null
    var saveCrash: Throwable? = null

    override suspend fun profile(): MainUserProfile? {
        readCrash?.let { throw it }
        return profile
    }
    override suspend fun appFeatures(): MainUserAppFeatures? = features
    override suspend fun commercial(): MainUserCommercial? = commercial

    override suspend fun saveProfile(profile: MainUserProfile) {
        saveCrash?.let { throw it }
        this.profile = profile
    }

    override suspend fun saveAppFeatures(features: MainUserAppFeatures) {
        saveCrash?.let { throw it }
        this.features = features
    }

    override suspend fun saveCommercial(commercial: MainUserCommercial) {
        saveCrash?.let { throw it }
        this.commercial = commercial
    }

    override suspend fun release() {
        profile = null
        features = null
        commercial = null
    }
}
