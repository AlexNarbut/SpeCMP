package ru.alarmtrade.specmp.feature.account.ui

import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.AppException
import ru.alarmtrade.specmp.core.common.AuthCloseable
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.authstate.domain.repository.SessionMarkRepository
import ru.alarmtrade.specmp.feature.authstate.domain.service.AccountDeletionNotice

internal val noConnection = Response.Error(AppException(ApiError.NoConnection, IllegalStateException("offline")))

internal val serverFailure = Response.Error(IllegalStateException("server"))

internal class MarkedSession : SessionMarkRepository {
    var marked = true

    override suspend fun isMarked(): Response<Boolean> = Response.Success(marked)

    override suspend fun mark(): Response<Unit> = Response.Success(Unit).also { marked = true }

    override suspend fun clear(): Response<Unit> = Response.Success(Unit).also { marked = false }
}

internal class CountingCloseable : AuthCloseable {
    var releases = 0

    override suspend fun release() {
        releases++
    }
}

internal class FakeDeletionNotice : AccountDeletionNotice {
    var pending = false

    override fun expect() {
        pending = true
    }

    override fun cancel() {
        pending = false
    }

    override fun consume(): Boolean = pending.also { pending = false }
}
