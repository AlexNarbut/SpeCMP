package ru.alarmtrade.specmp.voicelab

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.rememberWindowState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ru.alarmtrade.specmp.assistant.devvoice.jvmDevVoiceEnabled
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title

@Composable
fun VoiceLabEntry() {
    if (!jvmDevVoiceEnabled()) return
    val services = koinInject<VoiceLabServices>()
    val scope = rememberCoroutineScope()
    VoiceLabLauncher { VoiceLabSession(scope, services) }
}

@Composable
private fun VoiceLabLauncher(create: () -> VoiceLabSession) {
    var open by remember { mutableStateOf(false) }
    VoiceLabButton { open = true }
    if (open) {
        val lab = remember { create() }
        DisposableEffect(lab) { onDispose { lab.close() } }
        LaunchedEffect(lab) { lab.monitor() }
        Window(
            onCloseRequest = { open = false },
            state = rememberWindowState(width = 1040.dp, height = 780.dp),
            title = stringResource(Strings.string.appsettings_voicelab_title),
        ) {
            VoiceLabScreen(lab)
        }
    }
}
