package ru.alarmtrade.specmp.feature.authstate.data.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import ru.alarmtrade.specmp.feature.authstate.domain.service.AccountDeletionNotice

internal class InMemoryAccountDeletionNotice : AccountDeletionNotice {
    private val pending = MutableStateFlow(false)

    override fun expect() {
        pending.update { true }
    }

    override fun cancel() {
        pending.update { false }
    }

    override fun consume(): Boolean = pending.getAndUpdate { false }
}
