package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_format_alarm
import ru.alarmtrade.specmp.core.speech.Speaker
import ru.alarmtrade.specmp.core.speech.SpeechMode
import ru.alarmtrade.specmp.feature.device.presentation.core.voice.VoicePhrase
import ru.alarmtrade.specmp.feature.device.presentation.core.voice.follow
import ru.alarmtrade.specmp.feature.device.presentation.core.voice.say
import ru.alarmtrade.specmp.feature.device.presentation.core.voice.voicePhrase
import ru.alarmtrade.specmp.feature.device.presentation.core.voice.voiceText
import ru.alarmtrade.specmp.feature.device.state.domain.model.DeviceEventKind
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneTone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.label
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.text

private val ZONE_SPEECH_WINDOW = 2.seconds

internal fun Flow<VehicleState>.withVoice(speaker: Speaker, enabled: StateFlow<Boolean>): Flow<VehicleState> = flow {
    coroutineScope {
        val latest = MutableStateFlow<VehicleState?>(null)
        val zones = launch(start = CoroutineStart.UNDISPATCHED) {
            speaker.follow(
                enabled,
                latest.filterNotNull().distinctUntilChangedBy { it.zones }.settled(ZONE_SPEECH_WINDOW),
            ) { previous, current ->
                val phrase = changedZonesPhrase(previous, current)
                if (speaker.speaking.value) phrase?.copy(mode = SpeechMode.QUEUE) else phrase
            }
        }
        try {
            this@withVoice.collect { current ->
                emit(current)
                val previous = latest.value
                latest.update { current }
                if (previous != null && enabled.value) speaker.announceEvent(previous, current)
            }
        } finally {
            zones.cancel()
        }
    }
}

private suspend fun Speaker.announceEvent(previous: VehicleState, current: VehicleState) {
    val event = current.event
    val newEvent = event != null && event != previous.event && event != DeviceEventKind.CAR_STATE
    val alarm = current.alarm || event == DeviceEventKind.ALARM
    val previousAlarm = previous.alarm || previous.event == DeviceEventKind.ALARM
    val newAlarmZone = Zone.entries.any {
        current.zone(it).tone == ZoneTone.ALARM && previous.zone(it).tone != ZoneTone.ALARM
    }
    when {
        alarm && (!previousAlarm || newAlarmZone) -> {
            stop()
            say(current.alarmPhrase())
        }

        newEvent && !alarm -> say(voicePhrase(voiceText(event.text), mode = SpeechMode.QUEUE))
    }
}

private suspend fun VehicleState.alarmPhrase(): VoicePhrase {
    val names = alarmZones().map { getString(it.label) }
    return if (names.isEmpty()) {
        voicePhrase(voiceText(DeviceEventKind.ALARM.text))
    } else {
        voicePhrase(voiceText(Strings.string.devicestate_hero_format_alarm, names.joinToString()))
    }
}

private fun changedZonesPhrase(previous: VehicleState?, current: VehicleState): VoicePhrase? {
    if (previous == null) return null
    val values = current.zoneValues()
    val spoken = values.filter { (zone, value) ->
        val alarm = current.alarm || current.event == DeviceEventKind.ALARM
        val trunk = current.event == DeviceEventKind.TRUNK_OPEN && zone == Zone.TRUNK && value == ZoneValue.ON
        (alarm && value.tone == ZoneTone.ALARM) || trunk
    }
    return zonesPhrase(previous.zoneValues() + spoken, values)
}
