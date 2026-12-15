package ru.alarmtrade.specmp.feature.configurator.ui.presentation.navigation

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** «Записать в блок»: при закрытой записи ([locked]) — диалог блокировки вместо редактора блока. */
@Stable
internal class DeviceWriteGate(private val locked: () -> Boolean, private val navigate: (DeviceWriteRoute) -> Unit) {
    var lockShown by mutableStateOf(false)
        private set

    fun open(source: SourceKey) {
        if (locked()) lockShown = true else navigate(DeviceWriteRoute(source))
    }

    fun onLockDismiss() {
        lockShown = false
    }
}
