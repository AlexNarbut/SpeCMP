package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_cmd_status_done
import ru.alarmtrade.specmp.core.localization.resources.devicestate_commands_a11y_close
import ru.alarmtrade.specmp.core.localization.resources.devicestate_commands_title_other
import ru.alarmtrade.specmp.core.localization.resources.devicestate_danger_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.devicestate_danger_format_hold_panic
import ru.alarmtrade.specmp.core.localization.resources.devicestate_danger_format_hold_start
import ru.alarmtrade.specmp.core.localization.resources.devicestate_danger_msg_panic
import ru.alarmtrade.specmp.core.localization.resources.devicestate_danger_msg_start
import ru.alarmtrade.specmp.core.localization.resources.devicestate_danger_title_panic
import ru.alarmtrade.specmp.core.localization.resources.devicestate_danger_title_start
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hold_value_long
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hold_value_normal
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hold_value_short
import ru.alarmtrade.specmp.core.localization.resources.devicestate_pult_format_hold_hint
import ru.alarmtrade.specmp.core.localization.resources.devicestate_setup_btn_open
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandLayout
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandStatus
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpHoldToConfirmButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressScale
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.sheet.CmpBottomSheet
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneTone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandBlocker
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandOutcome
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandStatus
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandUi
import specmp.feature.device.state.generated.resources.Res
import specmp.feature.device.state.generated.resources.devicestate_cmd_alarm
import specmp.feature.device.state.generated.resources.devicestate_cmd_beaper
import specmp.feature.device.state.generated.resources.devicestate_cmd_disalarm
import specmp.feature.device.state.generated.resources.devicestate_cmd_engine_prolong
import specmp.feature.device.state.generated.resources.devicestate_cmd_engine_start
import specmp.feature.device.state.generated.resources.devicestate_cmd_engine_stop
import specmp.feature.device.state.generated.resources.devicestate_cmd_heater
import specmp.feature.device.state.generated.resources.devicestate_cmd_heater_stop
import specmp.feature.device.state.generated.resources.devicestate_cmd_light_way
import specmp.feature.device.state.generated.resources.devicestate_cmd_open_trunk
import specmp.feature.device.state.generated.resources.devicestate_cmd_program_mode_disable
import specmp.feature.device.state.generated.resources.devicestate_cmd_program_mode_enable
import specmp.feature.device.state.generated.resources.devicestate_cmd_service_mode_disable
import specmp.feature.device.state.generated.resources.devicestate_cmd_service_mode_enable
import specmp.feature.device.state.generated.resources.devicestate_cmd_sim
import specmp.feature.device.state.generated.resources.devicestate_cmd_sim_balance
import specmp.feature.device.state.generated.resources.devicestate_ic_speed

internal const val COMMAND_TAG_PREFIX = "devicestate_cmd_"
internal const val SETUP_OPEN_TAG = "devicestate_setup_open"
internal const val CONFIRM_HOLD_TAG = "devicestate_confirm_hold"
private const val HINT_MILLIS = 1_800L

@Composable
internal fun holdText(duration: HoldDuration): String = stringResource(
    when (duration) {
        HoldDuration.SHORT -> Strings.string.devicestate_hold_value_short
        HoldDuration.NORMAL -> Strings.string.devicestate_hold_value_normal
        HoldDuration.LONG -> Strings.string.devicestate_hold_value_long
    },
)

@Composable
internal fun holdHint(duration: HoldDuration): String =
    stringResource(Strings.string.devicestate_pult_format_hold_hint, holdText(duration))

@Stable
internal class HoldState {
    var pressed by mutableStateOf(false)
    var hint by mutableStateOf(false)

    var command by mutableStateOf<StateCommand?>(null)
}

/** Отправка удержанием [millis] — защита от случайного нажатия; для TalkBack — обычное действие «нажать». */
@Composable
internal fun Modifier.holdToFire(
    enabled: Boolean,
    millis: Long,
    label: String,
    state: HoldState,
    owner: StateCommand? = null,
    interactionSource: MutableInteractionSource? = null,
    onFire: () -> Unit,
): Modifier {
    val fire by rememberUpdatedState(onFire)
    return this
        .semantics {
            role = Role.Button
            if (enabled) {
                onClick(label) {
                    fire()
                    true
                }
            } else {
                disabled()
            }
        }
        .pointerInput(enabled, millis, owner) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown()
                val press = PressInteraction.Press(down.position)
                interactionSource?.tryEmit(press)
                state.command = owner
                state.hint = false
                state.pressed = true
                val released = withTimeoutOrNull(millis) {
                    waitForUpOrCancellation()
                    true
                }
                state.pressed = false
                interactionSource?.tryEmit(PressInteraction.Release(press))
                if (released == null) {
                    fire()
                    waitForUpOrCancellation()
                } else {
                    state.hint = true
                }
            }
        }
}

@Composable
internal fun holdProgress(state: HoldState, millis: Long): Float {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(state.pressed) {
        if (state.pressed) progress.animateTo(1f, tween(millis.toInt(), easing = LinearEasing)) else progress.snapTo(0f)
    }
    LaunchedEffect(state.hint) {
        if (state.hint) {
            delay(HINT_MILLIS)
            state.hint = false
        }
    }
    return progress.value
}

@Composable
internal fun commandPainter(command: StateCommand): Painter = painterResource(
    when (command) {
        StateCommand.ARM -> Res.drawable.devicestate_cmd_alarm

        StateCommand.DISARM -> Res.drawable.devicestate_cmd_disalarm

        StateCommand.START_ENGINE,
        StateCommand.EXTEND_AUTOSTART,
        StateCommand.STOP_ENGINE,
        StateCommand.SAVE_IDLE_SPEED,
        -> engineIcon(command)

        StateCommand.OPEN_TRUNK -> Res.drawable.devicestate_cmd_open_trunk

        StateCommand.HEATER_ON -> Res.drawable.devicestate_cmd_heater

        StateCommand.HEATER_OFF -> Res.drawable.devicestate_cmd_heater_stop

        StateCommand.SERVICE_MODE_ON,
        StateCommand.SERVICE_MODE_OFF,
        StateCommand.PROGRAM_MODE_ON,
        StateCommand.PROGRAM_MODE_OFF,
        -> modeIcon(command)

        StateCommand.PANIC -> Res.drawable.devicestate_cmd_beaper

        StateCommand.LIGHT_WAY -> Res.drawable.devicestate_cmd_light_way

        StateCommand.SELECT_SIM -> Res.drawable.devicestate_cmd_sim

        StateCommand.REQUEST_SIM_BALANCE -> Res.drawable.devicestate_cmd_sim_balance
    },
)

private fun engineIcon(command: StateCommand): DrawableResource = when (command) {
    StateCommand.EXTEND_AUTOSTART -> Res.drawable.devicestate_cmd_engine_prolong
    StateCommand.STOP_ENGINE -> Res.drawable.devicestate_cmd_engine_stop
    StateCommand.SAVE_IDLE_SPEED -> Res.drawable.devicestate_ic_speed
    else -> Res.drawable.devicestate_cmd_engine_start
}

private fun modeIcon(command: StateCommand): DrawableResource = when (command) {
    StateCommand.SERVICE_MODE_OFF -> Res.drawable.devicestate_cmd_service_mode_disable
    StateCommand.PROGRAM_MODE_ON -> Res.drawable.devicestate_cmd_program_mode_enable
    StateCommand.PROGRAM_MODE_OFF -> Res.drawable.devicestate_cmd_program_mode_disable
    else -> Res.drawable.devicestate_cmd_service_mode_enable
}

/** [sharedHold] — удержание общее для колонки пульта: прогресс рисует силуэт машины, а не кольцо у значка. */
@Composable
internal fun CommandButton(
    command: CommandUi,
    status: CommandStatus,
    enabled: Boolean,
    holdDuration: HoldDuration,
    onFire: (CommandUi) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    sharedHold: HoldState? = null,
    blocker: CommandBlocker? = null,
) {
    val ownHold = remember(command.command) { HoldState() }
    val hold = sharedHold ?: ownHold
    val progress = if (sharedHold == null) holdProgress(ownHold, holdDuration.millis) else 0f
    val label = stringResource(if (compact) command.command.shortLabel else command.command.label)
    val opensByTap = command.opensSheet || command.tap || blocker != null
    val result = (status as? CommandStatus.Finished)?.outcome?.let { stringResource(it.status) }
    val active = enabled && status != CommandStatus.Sending
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpCommandButton(
        label = label,
        icon = commandPainter(command.command),
        onClick = null,
        modifier = modifier
            .commandGesture(command.command, opensByTap, active, label.replace('\n', ' '), hold, holdDuration, shape) {
                onFire(command)
            }
            .testTag(COMMAND_TAG_PREFIX + command.command.name.lowercase()),
        status = status.toCmp(),
        caption = result ?: blocker?.let { stringResource(it.text) },
        enabled = enabled,
        tone = when {
            blocker != null -> CmpCommandTone.Muted
            command.danger -> CmpCommandTone.Danger
            else -> CmpCommandTone.Normal
        },
        layout = if (compact) CmpCommandLayout.Square else CmpCommandLayout.Tile,
        holdProgress = progress,
    )
}

private fun CommandStatus.toCmp(): CmpCommandStatus = when (this) {
    CommandStatus.Idle -> CmpCommandStatus.Idle
    CommandStatus.Sending -> CmpCommandStatus.Sending
    is CommandStatus.Finished -> if (outcome == CommandOutcome.DONE) CmpCommandStatus.Done else CmpCommandStatus.Failed
}

@Composable
private fun Modifier.commandGesture(
    command: StateCommand,
    opensByTap: Boolean,
    active: Boolean,
    label: String,
    hold: HoldState,
    duration: HoldDuration,
    shape: RoundedCornerShape,
    onFire: () -> Unit,
): Modifier {
    val source = remember { MutableInteractionSource() }
    return if (opensByTap) {
        cmpPressable(onClick = onFire, enabled = active, shape = shape, interactionSource = source)
    } else {
        cmpPressScale(source).holdToFire(
            enabled = active,
            millis = duration.millis,
            label = label,
            state = hold,
            owner = command,
            interactionSource = source,
            onFire = onFire,
        )
    }
}

@Composable
internal fun CommandsGrid(
    commands: List<CommandUi>,
    status: (CommandUi) -> CommandStatus,
    enabled: Boolean,
    holdDuration: HoldDuration,
    columns: Int,
    onFire: (CommandUi) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    blocker: (CommandUi) -> CommandBlocker? = { null },
) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        commands.chunked(columns).forEach { row ->
            CmpRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                row.forEach { command ->
                    CommandButton(
                        command = command,
                        status = status(command),
                        enabled = enabled,
                        holdDuration = holdDuration,
                        onFire = onFire,
                        compact = compact,
                        blocker = blocker(command),
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { CmpBox(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Команда, которая открывает свой лист, сначала прячет этот: листы не лежат друг на друге. [snackbarHost] — тосты
 * поверх листа: хост экрана под ним не виден.
 */
@Composable
internal fun AllCommandsSheet(
    commands: List<CommandUi>,
    status: (CommandUi) -> CommandStatus,
    blocker: (CommandUi) -> CommandBlocker?,
    enabled: Boolean,
    holdDuration: HoldDuration,
    columns: Int,
    onFire: (CommandUi) -> Unit,
    onDismiss: () -> Unit,
    onSetup: () -> Unit,
    snackbarHost: @Composable () -> Unit,
    title: StringResource = Strings.string.devicestate_commands_title_other,
) {
    var next by remember { mutableStateOf<(() -> Unit)?>(null) }
    PanelSheet(
        title = stringResource(title),
        onDismiss = onDismiss,
        visible = next == null,
        onHide = {
            onDismiss()
            next?.invoke()
        },
        snackbarHost = snackbarHost,
        footer = { SetupButton(onClick = { if (next == null) next = onSetup }) },
    ) {
        CommandsGrid(
            commands = commands,
            status = status,
            enabled = enabled,
            holdDuration = holdDuration,
            columns = columns,
            blocker = blocker,
            onFire = { command ->
                when {
                    next != null -> Unit
                    command.opensSheet && blocker(command) == null -> next = { onFire(command) }
                    else -> onFire(command)
                }
            },
            modifier = Modifier.padding(top = CmpSpacing.space4),
        )
    }
}

/**
 * Лист снизу с заголовком и «Закрыть»: все команды, «Подробно», весь чек-лист в низком окне. [visible] `false` —
 * лист уезжает, затем [onHide] (см. [CmpBottomSheet]).
 */
@Composable
internal fun PanelSheet(
    title: String,
    onDismiss: () -> Unit,
    visible: Boolean = true,
    onHide: () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    CmpBottomSheet(onDismissRequest = onDismiss, visible = visible, onHide = onHide) {
        CmpBox {
            CmpColumn(
                modifier = Modifier.fillMaxWidth().padding(
                    start = CmpSpacing.screenPaddingH,
                    end = CmpSpacing.space12,
                    bottom = CmpSpacing.space24,
                ),
            ) {
                CmpRow(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CmpText(
                        text = title,
                        style = CmpTextStyle.Headline1,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    CmpIconButton(
                        onClick = onDismiss,
                        icon = CmpIcons.Close,
                        contentDescription = stringResource(Strings.string.devicestate_commands_a11y_close),
                    )
                }
                CmpColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(end = CmpSpacing.space12),
                    verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
                    content = content,
                )
                if (footer != null) {
                    CmpBox(modifier = Modifier.padding(top = CmpSpacing.space12, end = CmpSpacing.space12)) { footer() }
                }
            }
            CmpBox(modifier = Modifier.align(Alignment.BottomCenter)) { snackbarHost() }
        }
    }
}

@Composable
internal fun SetupButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CmpButton(
        text = stringResource(Strings.string.devicestate_setup_btn_open),
        onClick = onClick,
        type = CmpButtonType.Secondary,
        icon = CmpIcons.Tune,
        fullWidth = true,
        modifier = modifier.testTag(SETUP_OPEN_TAG),
    )
}

@Composable
internal fun DangerSheet(
    command: StateCommand,
    vehicle: VehicleState?,
    holdDuration: HoldDuration,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CmpTheme.colors
    val start = command == StateCommand.START_ENGINE
    CmpBottomSheet(onDismissRequest = onDismiss) {
        CmpColumn(
            modifier = Modifier.fillMaxWidth().padding(
                start = CmpSpacing.screenPaddingH,
                end = CmpSpacing.screenPaddingH,
                bottom = CmpSpacing.space24,
            ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        ) {
            CmpRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            ) {
                CmpBox(
                    modifier = Modifier.size(CmpSize.iconXxl).background(colors.errorHighlight, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    CmpIcon(
                        painter = commandPainter(command),
                        contentDescription = null,
                        tint = colors.errorDefault,
                        modifier = Modifier.size(CmpSize.iconXl),
                    )
                }
                CmpText(
                    text = stringResource(
                        if (start) {
                            Strings.string.devicestate_danger_title_start
                        } else {
                            Strings.string.devicestate_danger_title_panic
                        },
                    ),
                    style = CmpTextStyle.Headline1,
                )
            }
            CmpText(
                text = stringResource(
                    if (start) {
                        Strings.string.devicestate_danger_msg_start
                    } else {
                        Strings.string.devicestate_danger_msg_panic
                    },
                ),
                style = CmpTextStyle.Paragraph2,
            )
            if (start && vehicle != null) StartChecks(vehicle)
            CmpHoldToConfirmButton(
                text = stringResource(
                    if (start) {
                        Strings.string.devicestate_danger_format_hold_start
                    } else {
                        Strings.string.devicestate_danger_format_hold_panic
                    },
                    holdText(holdDuration),
                ),
                doneText = stringResource(Strings.string.devicestate_cmd_status_done),
                onConfirm = onConfirm,
                durationMs = holdDuration.millis.toInt(),
                modifier = Modifier.testTag(CONFIRM_HOLD_TAG),
            )
            CmpButton(
                text = stringResource(Strings.string.devicestate_danger_btn_cancel),
                onClick = onDismiss,
                type = CmpButtonType.Secondary,
                fullWidth = true,
            )
        }
    }
}

@Composable
private fun StartChecks(vehicle: VehicleState) {
    val colors = CmpTheme.colors
    val checks = listOf(
        Zone.NEUTRAL to (vehicle.zone(Zone.NEUTRAL) == ZoneValue.ON),
        Zone.HANDBRAKE to (vehicle.zone(Zone.HANDBRAKE) == ZoneValue.ON),
        Zone.HOOD to (vehicle.zone(Zone.HOOD) == ZoneValue.OFF),
    )
    CmpColumn(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.backgroundSurfaceHighlight, RoundedCornerShape(CmpRadius.cardMedium))
            .padding(horizontal = CmpSpacing.space12, vertical = CmpSpacing.space4),
    ) {
        checks.forEach { (zone, ok) ->
            CmpRow(
                modifier = Modifier.fillMaxWidth().heightIn(min = CmpSize.touchMin),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                CmpIcon(
                    icon = if (ok) CmpIcons.CheckCircle else CmpIcons.ErrorOutline,
                    contentDescription = null,
                    tint = if (ok) colors.successDefault else colors.errorDefault,
                    modifier = Modifier.size(CmpSize.iconM),
                )
                CmpText(
                    text = stringResource(zone.label),
                    style = CmpTextStyle.Paragraph2,
                    modifier = Modifier.weight(1f),
                )
                CmpText(
                    text = zoneValueText(zone, vehicle.zone(zone)),
                    style = CmpTextStyle.Headline3,
                    color = if (ok) colors.foregroundOnDarkPrimaryDefault else colors.errorDefault,
                )
            }
        }
    }
}

@Composable
internal fun PrimaryCommands(
    commands: List<CommandUi>,
    status: (CommandUi) -> CommandStatus,
    enabled: Boolean,
    hold: HoldState,
    holdDuration: HoldDuration,
    onFire: (CommandUi) -> Unit,
    modifier: Modifier = Modifier,
    blocker: (CommandUi) -> CommandBlocker? = { null },
) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        commands.forEach { command ->
            CommandButton(
                command = command,
                status = status(command),
                enabled = enabled,
                holdDuration = holdDuration,
                onFire = onFire,
                compact = true,
                sharedHold = hold,
                blocker = blocker(command),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

internal fun ZoneTone.isOn(): Boolean = this == ZoneTone.ACTIVE || this == ZoneTone.ALARM
