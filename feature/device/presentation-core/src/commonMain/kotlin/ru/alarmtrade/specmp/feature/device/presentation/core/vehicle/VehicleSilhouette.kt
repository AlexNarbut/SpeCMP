package ru.alarmtrade.specmp.feature.device.presentation.core.vehicle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import specmp.feature.device.presentation_core.generated.resources.Res
import specmp.feature.device.presentation_core.generated.resources.vehicle_alarm_off
import specmp.feature.device.presentation_core.generated.resources.vehicle_alarm_on
import specmp.feature.device.presentation_core.generated.resources.vehicle_angle_sensor
import specmp.feature.device.presentation_core.generated.resources.vehicle_body
import specmp.feature.device.presentation_core.generated.resources.vehicle_bottom_left_close
import specmp.feature.device.presentation_core.generated.resources.vehicle_bottom_left_open
import specmp.feature.device.presentation_core.generated.resources.vehicle_bottom_right_close
import specmp.feature.device.presentation_core.generated.resources.vehicle_bottom_right_open
import specmp.feature.device.presentation_core.generated.resources.vehicle_brake
import specmp.feature.device.presentation_core.generated.resources.vehicle_engine_running
import specmp.feature.device.presentation_core.generated.resources.vehicle_ext_sensor_alert_zone
import specmp.feature.device.presentation_core.generated.resources.vehicle_ext_sensor_alert_zone_off
import specmp.feature.device.presentation_core.generated.resources.vehicle_ext_sensor_main_zone_alarm
import specmp.feature.device.presentation_core.generated.resources.vehicle_ext_sensor_main_zone_off
import specmp.feature.device.presentation_core.generated.resources.vehicle_heater
import specmp.feature.device.presentation_core.generated.resources.vehicle_hf_close
import specmp.feature.device.presentation_core.generated.resources.vehicle_hf_open
import specmp.feature.device.presentation_core.generated.resources.vehicle_hf_open_close
import specmp.feature.device.presentation_core.generated.resources.vehicle_hood
import specmp.feature.device.presentation_core.generated.resources.vehicle_ignition
import specmp.feature.device.presentation_core.generated.resources.vehicle_light
import specmp.feature.device.presentation_core.generated.resources.vehicle_moving_sens
import specmp.feature.device.presentation_core.generated.resources.vehicle_parking
import specmp.feature.device.presentation_core.generated.resources.vehicle_progm_mode
import specmp.feature.device.presentation_core.generated.resources.vehicle_sensor_alert_zone
import specmp.feature.device.presentation_core.generated.resources.vehicle_sensor_alert_zone_off
import specmp.feature.device.presentation_core.generated.resources.vehicle_sensor_main_zone
import specmp.feature.device.presentation_core.generated.resources.vehicle_sensor_main_zone_off
import specmp.feature.device.presentation_core.generated.resources.vehicle_service_mode
import specmp.feature.device.presentation_core.generated.resources.vehicle_siren_1
import specmp.feature.device.presentation_core.generated.resources.vehicle_siren_2
import specmp.feature.device.presentation_core.generated.resources.vehicle_top_left_close
import specmp.feature.device.presentation_core.generated.resources.vehicle_top_left_open
import specmp.feature.device.presentation_core.generated.resources.vehicle_top_right_close
import specmp.feature.device.presentation_core.generated.resources.vehicle_top_right_open
import specmp.feature.device.presentation_core.generated.resources.vehicle_trunk

/** Пропорции поля силуэта 522×1000: ширина к высоте. */
const val VEHICLE_ASPECT_RATIO = 522f / 1000f

private const val PROPELLER_TURN_MILLIS = 1200

// Ось пропеллера в поле силуэта 522×1000.
private val PropellerHub = TransformOrigin(261f / 522f, 172.8f / 1000f)

/**
 * Машина сверху слоями иллюстрации «Проверки состояния» (`design/features/check-state/vehicle`): размер задаёт
 * вызывающий (пропорции — [VEHICLE_ASPECT_RATIO]). [spinPropeller] — пропеллер работающего двигателя вращается
 * (при «Уменьшить движение» стоит всегда); `false` — снимок, как в событии журнала.
 */
@Composable
fun VehicleSilhouette(scheme: VehicleScheme, modifier: Modifier = Modifier, spinPropeller: Boolean = true) {
    val layers = vehicleLayers(scheme)
    val angle = if (spinPropeller && VehiclePart.ENGINE_RUNNING in scheme.parts) propellerAngle() else null
    CmpBox(modifier = modifier) {
        layers.forEach { layer ->
            CmpIcon(
                painter = painterResource(layer.drawable),
                contentDescription = null,
                tint = layer.color,
                modifier = Modifier.matchParentSize().then(
                    if (layer.spins && angle != null) Modifier.propellerSpin(angle) else Modifier,
                ),
            )
        }
    }
}

/** Угол поворота; `null` — «Уменьшить движение», пропеллер стоит. */
@Composable
private fun propellerAngle(): State<Float>? {
    if (cmpReduceMotion()) return null
    return rememberInfiniteTransition(label = "propeller").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(PROPELLER_TURN_MILLIS, easing = LinearEasing),
            RepeatMode.Restart,
        ),
        label = "propellerAngle",
    )
}

// Угол читается только при отрисовке слоя: силуэт не пересобирается на каждом кадре.
private fun Modifier.propellerSpin(angle: State<Float>): Modifier = graphicsLayer {
    transformOrigin = PropellerHub
    rotationZ = angle.value
}

private data class Layer(val drawable: DrawableResource, val color: Color, val spins: Boolean = false)

@Composable
private fun toneColor(tone: VehicleTone): Color {
    val theme = CmpTheme.colors
    return when (tone) {
        VehicleTone.REST -> theme.foregroundOnDarkSecondaryDefault
        VehicleTone.ACTIVE -> theme.brandPrimaryDefault
        VehicleTone.ALARM -> theme.errorDefault
        VehicleTone.MUTED -> theme.foregroundOnDarkTertiary
    }
}

@Composable
private fun vehicleLayers(scheme: VehicleScheme): List<Layer> {
    val doors = VehicleDoor.entries.map { door ->
        val tone = scheme.doors[door] ?: VehicleTone.REST
        val (closed, open) = DoorLayers.getValue(door)
        Layer(if (tone == VehicleTone.REST) closed else open, toneColor(tone))
    }
    val (under, over) = VehiclePart.entries
        .mapNotNull { part -> scheme.parts[part]?.let { part to it } }
        .partition { (part, _) -> !part.overLock }
    return listOf(Layer(Res.drawable.vehicle_body, toneColor(VehicleTone.REST))) +
        doors +
        under.map { (part, tone) -> partLayer(part, tone, scheme) } +
        lockLayer(scheme.lock) +
        over.map { (part, tone) -> partLayer(part, tone, scheme) }
}

@Composable
private fun partLayer(part: VehiclePart, tone: VehicleTone, scheme: VehicleScheme): Layer {
    val drawable = PartLayers.getValue(part)
    return when (part) {
        VehiclePart.ENGINE_RUNNING -> Layer(
            drawable = drawable,
            color = if (scheme.hoodFilled) CmpTheme.colors.onBrand else toneColor(tone),
            spins = true,
        )

        else -> Layer(drawable, toneColor(tone))
    }
}

@Composable
private fun lockLayer(lock: VehicleLock): Layer = when (lock) {
    VehicleLock.PROGRAM -> Layer(Res.drawable.vehicle_progm_mode, CmpTheme.colors.warningDefault)
    VehicleLock.SERVICE -> Layer(Res.drawable.vehicle_service_mode, CmpTheme.colors.warningDefault)
    VehicleLock.ALARM -> Layer(Res.drawable.vehicle_alarm_on, toneColor(VehicleTone.ALARM))
    VehicleLock.ARMED -> Layer(Res.drawable.vehicle_alarm_on, toneColor(VehicleTone.ACTIVE))
    VehicleLock.DISARMED -> Layer(Res.drawable.vehicle_alarm_off, toneColor(VehicleTone.REST))
}

private val DoorLayers = mapOf(
    VehicleDoor.FRONT_LEFT to (Res.drawable.vehicle_top_left_close to Res.drawable.vehicle_top_left_open),
    VehicleDoor.FRONT_RIGHT to (Res.drawable.vehicle_top_right_close to Res.drawable.vehicle_top_right_open),
    VehicleDoor.REAR_LEFT to (Res.drawable.vehicle_bottom_left_close to Res.drawable.vehicle_bottom_left_open),
    VehicleDoor.REAR_RIGHT to (Res.drawable.vehicle_bottom_right_close to Res.drawable.vehicle_bottom_right_open),
)

private val PartLayers = mapOf(
    VehiclePart.HOOD to Res.drawable.vehicle_hood,
    VehiclePart.TRUNK to Res.drawable.vehicle_trunk,
    VehiclePart.IGNITION to Res.drawable.vehicle_ignition,
    VehiclePart.BRAKE to Res.drawable.vehicle_brake,
    VehiclePart.NEUTRAL to Res.drawable.vehicle_parking,
    VehiclePart.LIGHTS to Res.drawable.vehicle_light,
    VehiclePart.MOTION to Res.drawable.vehicle_moving_sens,
    VehiclePart.TILT to Res.drawable.vehicle_angle_sensor,
    VehiclePart.SHOCK_WARNING to Res.drawable.vehicle_sensor_alert_zone,
    VehiclePart.SHOCK_MAIN to Res.drawable.vehicle_sensor_main_zone,
    VehiclePart.SHOCK_WARNING_OFF to Res.drawable.vehicle_sensor_alert_zone_off,
    VehiclePart.SHOCK_MAIN_OFF to Res.drawable.vehicle_sensor_main_zone_off,
    VehiclePart.EXTRA_SENSOR_WARNING to Res.drawable.vehicle_ext_sensor_alert_zone,
    VehiclePart.EXTRA_SENSOR_MAIN to Res.drawable.vehicle_ext_sensor_main_zone_alarm,
    VehiclePart.EXTRA_SENSOR_WARNING_OFF to Res.drawable.vehicle_ext_sensor_alert_zone_off,
    VehiclePart.EXTRA_SENSOR_MAIN_OFF to Res.drawable.vehicle_ext_sensor_main_zone_off,
    VehiclePart.HEATER to Res.drawable.vehicle_heater,
    VehiclePart.ENGINE_RUNNING to Res.drawable.vehicle_engine_running,
    VehiclePart.SIREN_SIGNALS to Res.drawable.vehicle_siren_1,
    VehiclePart.SIREN_WARNINGS to Res.drawable.vehicle_siren_2,
    VehiclePart.HANDS_FREE_ARMING to Res.drawable.vehicle_hf_open,
    VehiclePart.HANDS_FREE_DISARMING to Res.drawable.vehicle_hf_close,
    VehiclePart.HANDS_FREE_BOTH to Res.drawable.vehicle_hf_open_close,
)
