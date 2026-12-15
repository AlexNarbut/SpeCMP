package ru.alarmtrade.specmp.voicelab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.Flow
import org.koin.compose.koinInject
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpFullScreenDialog

internal class VoiceLabFactory(val services: VoiceLabServices, private val backgroundEntries: Flow<Unit>) {
    suspend fun releaseOnBackground(lab: VoiceLabSession) {
        backgroundEntries.collect { lab.unload() }
    }
}

@Composable
internal fun MobileVoiceLab() {
    var open by remember { mutableStateOf(false) }
    VoiceLabButton { open = true }
    if (open) {
        val scope = rememberCoroutineScope()
        val factory = koinInject<VoiceLabFactory>()
        val lab = remember(scope, factory) { VoiceLabSession(scope, factory.services) }
        DisposableEffect(lab) { onDispose { lab.close() } }
        LaunchedEffect(lab) { lab.monitor() }
        LaunchedEffect(lab, factory) { factory.releaseOnBackground(lab) }
        CmpFullScreenDialog(onDismissRequest = { open = false }) {
            VoiceLabScreen(lab, onBack = { open = false })
        }
    }
}
