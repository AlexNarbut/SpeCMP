package ru.alarmtrade.specmp.feature.device.state.ui.gallery

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import ru.alarmtrade.specmp.core.speech.SpeechAvailability
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.voice.HandsFreeVoice
import ru.alarmtrade.specmp.feature.device.presentation.core.voice.HandsFreeVoiceState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.CameraInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.CanInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.DeviceEventKind
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.EvCharging
import ru.alarmtrade.specmp.feature.device.state.domain.model.EvInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.HandsFreeMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.HeaterInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.SecurityState
import ru.alarmtrade.specmp.feature.device.state.domain.model.SimBalance
import ru.alarmtrade.specmp.feature.device.state.domain.model.SirenMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.TirePressure
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Window
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.CheckStateChecklist
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.CheckStateDiagnostics
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.CheckStateFastMount
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.ChecklistStatus
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.ChecklistTask
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.ButtonSetup
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateActions
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateContent
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateDialog
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateState
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateTab
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandOutcome
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandStatus
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.PultButton
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.commandsFor
import ru.alarmtrade.specmp.feature.device.state.ui.stubDiagnostics
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

/**
 * Состояния экрана «Проверка состояния» (бриф S1–S14, F1–F6); PNG — в `build/state-gallery/device-state`.
 * `_pult` — вкладка «Пульт», `_details` — «Подробно» (на узком окне), широкие окна показывают обе колонки.
 */
class CheckStateGallery {

    private val outDir = File("build/state-gallery/device-state")

    private val normal = vehicle(
        zones = mapOf(Zone.HANDBRAKE to ZoneValue.ON, Zone.NEUTRAL to ZoneValue.ON),
    ).copy(event = DeviceEventKind.DISARMING)

    private fun state(vehicle: VehicleState?, fastMount: Boolean = false) = CheckStateState(
        deviceName = "Pandora DX-4GS",
        deviceId = 107131,
        fastMount = fastMount,
        linked = true,
        vehicle = vehicle,
        tick = 5,
        commands = commandsFor(vehicle, fastMount),
    )

    private fun render(
        name: String,
        state: CheckStateState,
        tab: CheckStateTab? = null,
        fastMount: CheckStateFastMount? = null,
        voice: HandsFreeVoice? = null,
        diagnostics: CheckStateDiagnostics? = null,
    ) = StateGallery.render(outDir, "check_$name") {
        CheckStateContent(
            state = state,
            actions = CheckStateActions(),
            fastMount = fastMount,
            initialTab = tab,
            voice = voice,
            diagnostics = diagnostics,
        )
    }

    /** Вкладки диагностики расширенного монтажа (`?tab=` макета `CheckStateFinal`); панели — заглушки слота. */
    private fun diagnosticsTab(
        name: String,
        tab: CheckStateTab,
        diagnostics: CheckStateDiagnostics? = stubDiagnostics(),
    ) = render("d_$name", state(normal), tab = tab, diagnostics = diagnostics)

    @Test
    fun d01Can() = diagnosticsTab("01_can", CheckStateTab.CAN)

    @Test
    fun d02Outputs() = diagnosticsTab("02_outputs", CheckStateTab.OUTPUTS)

    @Test
    fun d03Details() = diagnosticsTab("03_details", CheckStateTab.DETAILS)

    @Test
    fun d04Pult() = diagnosticsTab("04_pult", CheckStateTab.PULT)

    @Test
    fun d05NoDiagnostics() = diagnosticsTab("05_no_diag", CheckStateTab.CAN, diagnostics = null)

    @Test
    fun d06Climate() = diagnosticsTab("06_climate", CheckStateTab.CLIMATE)

    private fun both(name: String, state: CheckStateState, fastMount: CheckStateFastMount? = null) {
        render("${name}_pult", state, tab = CheckStateTab.PULT, fastMount = fastMount)
        render("${name}_details", state, tab = CheckStateTab.DETAILS, fastMount = fastMount)
    }

    @Test
    fun s01Loading() = both("s01_loading", state(null))

    @Test
    fun s02Normal() = both("s02_normal", state(normal))

    @Test
    fun s03Changed() = both(
        "s03_changed",
        state(normal.copy(zones = normal.zones + (Zone.DOOR_FRONT_LEFT to ZoneValue.ON) + (Zone.BRAKE to ZoneValue.ON)))
            .copy(changedZones = setOf(Zone.DOOR_FRONT_LEFT, Zone.BRAKE)),
    )

    @Test
    fun s04Armed() =
        both("s04_armed", state(normal.copy(security = SecurityState.ARMED, event = DeviceEventKind.ARMING)))

    @Test
    fun s05Alarm() = both(
        "s05_alarm",
        state(
            normal.copy(
                security = SecurityState.ARMED,
                alarm = true,
                zones = normal.zones + (Zone.TRUNK to ZoneValue.ALARM) + (Zone.SHOCK to ZoneValue.MAIN),
            ),
        ),
    )

    private val program = normal.copy(programMode = true)
    private val service = normal.copy(serviceMode = true)

    /** Состояния карточки статуса и шитов (`?state=` макета `CheckStateFinal`); [large] — ещё крупный шрифт на 412. */
    private fun mode(name: String, state: CheckStateState, large: Boolean = false) {
        render("m_$name", state, tab = CheckStateTab.PULT)
        if (!large) return
        StateGallery.render(outDir, "check_m_${name}_large", windows = listOf(412 to 915)) {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = LARGE_FONT)) {
                CheckStateContent(state = state, actions = CheckStateActions(), initialTab = CheckStateTab.PULT)
            }
        }
    }

    @Test
    fun m01Normal() = mode("01_normal", state(normal))

    @Test
    fun m02Loading() = mode("02_loading", state(null))

    @Test
    fun m03Alarm() = mode(
        "03_alarm",
        state(
            normal.copy(
                security = SecurityState.ARMED,
                alarm = true,
                zones =
                    normal.zones + (Zone.TRUNK to ZoneValue.ALARM),
            ),
        ),
    )

    @Test
    fun m04Program() = mode("04_program", state(program), large = true)

    @Test
    fun m05ProgramSheet() = mode("05_program_sheet", state(program).copy(dialog = CheckStateDialog.ProgramMode()))

    @Test
    fun m06ProgramSheetError() =
        mode("06_program_sheet_error", state(program).copy(dialog = CheckStateDialog.ProgramMode(error = true)))

    @Test
    fun m07Stale() = mode("07_stale", state(normal).copy(staleSeconds = 14), large = true)

    @Test
    fun m08StaleSheet() = mode("08_stale_sheet", state(normal).copy(staleSeconds = 14, dialog = CheckStateDialog.Stale))

    @Test
    fun m09Service() = mode("09_service", state(service), large = true)

    @Test
    fun m10ServiceSheet() = mode("10_service_sheet", state(service).copy(dialog = CheckStateDialog.ServiceMode()))

    @Test
    fun m11ServiceSheetBusy() =
        mode("11_service_sheet_busy", state(service).copy(dialog = CheckStateDialog.ServiceMode(busy = true)))

    @Test
    fun m12ProgramExitFastMount() =
        mode("12_program_exit_fast", state(program, fastMount = true).copy(programExiting = true))

    @Test
    fun m13Offline() = mode("13_offline_program", state(program).copy(linked = false))

    @Test
    fun s07Autostart() = both(
        "s07_autostart",
        state(normal.copy(engine = EngineInfo(EngineStatus.RUNNING, 82, 900, Autostart.Running(452)))),
    )

    @Test
    fun s07bEngineByKey() = both(
        "s07b_engine_by_key",
        state(normal.copy(engine = EngineInfo(EngineStatus.RUNNING, 64, 820, Autostart.Enabled))),
    )

    @Test
    fun s19SirenHandsFree() = both(
        "s19_siren_hands_free",
        state(
            normal.copy(
                security = SecurityState.ARMED,
                siren = SirenMode.WARNINGS,
                handsFree = HandsFreeMode.BOTH,
                zones = normal.zones + (Zone.EXTRA_SENSOR to ZoneValue.MAIN),
            ),
        ),
    )

    @Test
    fun s20SirenSignalsHandsFreeArming() = render(
        "s20_siren_signals_hf_arming",
        state(normal.copy(siren = SirenMode.SIGNALS, handsFree = HandsFreeMode.ARMING)),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s21HandsFreeDisarmingNoSiren() = render(
        "s21_hf_disarming_no_siren",
        state(normal.copy(siren = SirenMode.OFF, handsFree = HandsFreeMode.DISARMING)),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s22PultNarrow() = StateGallery.render(outDir, "check_s22_pult_narrow", windows = NarrowPhones) {
        val engine = EngineInfo(EngineStatus.RUNNING, 55, 693, Autostart.Enabled)
        val zones = normal.zones + (Zone.IGNITION to ZoneValue.ON) - Zone.NEUTRAL
        val vehicle = normal.copy(engine = engine, zones = zones)
        CheckStateContent(
            state = state(vehicle),
            actions = CheckStateActions(),
            fastMount = null,
            initialTab = CheckStateTab.PULT,
        )
    }

    @Test
    fun s09Max() = both(
        "s09_max",
        state(
            normal.copy(
                can = CanInfo(
                    84_210,
                    410,
                    8,
                    true,
                    setOf(Window.FRONT_LEFT),
                    TirePressure(2.3f, 2.3f, 2.2f, 2.4f, 2.5f),
                ),
                ev = EvInfo(
                    EvCharging.SLOW,
                    ready = true,
                    socPercent = 78.4f,
                    sohPercent = 96f,
                    batteryTemp = 24,
                    rangeKm = 312,
                ),
                heater = HeaterInfo(on = false, temperature = 18, voltage = 12.5f, powerPercent = 0, hasErrors = true),
                camera = CameraInfo(recording = true, minutes = 42),
                speedKmh = 42,
            ),
        ),
    )

    @Test
    fun s23SpeedWithoutGpsFix() = both(
        "s23_speed_no_gps",
        state(normal.copy(speedKmh = 57, link = normal.link.copy(gpsFix = false))),
    )

    @Test
    fun s11Commands() = render(
        "s11_commands",
        state(normal).copy(
            pending = StateCommand.ARM,
            statuses = mapOf(
                StateCommand.ARM to CommandStatus.Sending,
                StateCommand.OPEN_TRUNK to CommandStatus.Finished(CommandOutcome.DONE, 1),
                StateCommand.PANIC to CommandStatus.Finished(CommandOutcome.NO_REPLY, 2),
            ),
        ),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s12Confirm() = render(
        "s12_confirm",
        state(normal).copy(dialog = CheckStateDialog.Confirm(StateCommand.START_ENGINE)),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s13Pin() = render(
        "s13_pin",
        state(normal).copy(dialog = CheckStateDialog.Pin(ServicePinDialogState())),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s14Exit() = render(
        "s14_exit",
        state(normal.copy(serviceMode = true)).copy(dialog = CheckStateDialog.Exit(service = true, program = false)),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s15CommandLabels() = render(
        "s15_command_labels",
        state(
            normal.copy(
                serviceMode = true,
                heater = HeaterInfo(on = true, temperature = 18, voltage = 12.5f, powerPercent = 40, hasErrors = false),
            ),
        ),
        tab = CheckStateTab.PULT,
    )

    private val twoSims = normal.copy(link = normal.link.copy(simCount = 2, activeSim = 0))

    @Test
    fun s16SimCommands() = render(
        "s16_sim_commands",
        state(twoSims).copy(
            statuses = mapOf(StateCommand.REQUEST_SIM_BALANCE to CommandStatus.Finished(CommandOutcome.DONE, 1)),
        ),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s17SelectSim() = render(
        "s17_select_sim",
        state(twoSims).copy(dialog = CheckStateDialog.SelectSim(count = 2, active = 0)),
        tab = CheckStateTab.PULT,
    )

    @Test
    fun s18SimBalance() = render(
        "s18_sim_balance",
        state(twoSims).copy(simBalance = SimBalance(simNumber = 1, text = "Баланс 245,30 р. Тариф «Мой онлайн»")),
        tab = CheckStateTab.PULT,
    )

    private val idling = normal.copy(engine = EngineInfo(EngineStatus.RUNNING, 64, 820, Autostart.Enabled))

    private fun idleSpeed(
        name: String,
        vehicle: VehicleState = idling,
        dialog: CheckStateDialog.IdleSpeed = CheckStateDialog.IdleSpeed(),
        change: CheckStateState.() -> CheckStateState = { this },
    ) = render("i_$name", state(vehicle).copy(dialog = dialog).change(), tab = CheckStateTab.PULT)

    @Test
    fun i01Ready() = idleSpeed("01_ready")

    @Test
    fun i02High() =
        idleSpeed("02_high", idling.copy(engine = EngineInfo(EngineStatus.RUNNING, 9, 1340, Autostart.Enabled)))

    @Test
    fun i03Low() =
        idleSpeed("03_low", idling.copy(engine = EngineInfo(EngineStatus.RUNNING, 64, 450, Autostart.Enabled)))

    @Test
    fun i04Saving() = idleSpeed("04_saving", dialog = CheckStateDialog.IdleSpeed(saving = true)) {
        copy(pending = StateCommand.SAVE_IDLE_SPEED)
    }

    @Test
    fun i05Saved() = idleSpeed("05_saved", dialog = CheckStateDialog.IdleSpeed(result = CommandOutcome.DONE)) {
        copy(savedIdleSpeed = 820)
    }

    @Test
    fun i06Failed() = idleSpeed("06_failed", dialog = CheckStateDialog.IdleSpeed(result = CommandOutcome.NO_REPLY))

    @Test
    fun i07EngineStopped() = idleSpeed("07_engine_stopped", vehicle = normal)

    @Test
    fun i08Stale() = idleSpeed("08_stale") { copy(staleSeconds = 16) }

    @Test
    fun i09LargeFont() = StateGallery.render(outDir, "check_i_09_large_font") {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1.6f)) {
            CheckStateContent(
                state = state(idling).copy(dialog = CheckStateDialog.IdleSpeed()),
                actions = CheckStateActions(),
            )
        }
    }

    private fun allCommands(name: String, vehicle: VehicleState, toast: String? = null) =
        StateGallery.render(outDir, "check_$name") {
            val snackbar = rememberCmpSnackbarHostState()
            LaunchedEffect(Unit) { toast?.let { snackbar.showSnackbar(it) } }
            CheckStateContent(
                state = state(vehicle),
                actions = CheckStateActions(),
                snackbar = snackbar,
                initialAllCommands = true,
            )
        }

    private val heated = normal.copy(
        heater = HeaterInfo(on = false, temperature = 18, voltage = 12.5f, powerPercent = 0, hasErrors = false),
    )

    private fun setup(name: String, vehicle: VehicleState, setup: ButtonSetup?, custom: List<PultButton>? = null) =
        render("b_$name", state(vehicle).copy(setup = setup, customButtons = custom), tab = CheckStateTab.PULT)

    private val ownButtons =
        listOf(
            PultButton.HEATER,
            PultButton.IDLE_SPEED,
            PultButton.PROGRAM_MODE,
            PultButton.SIM_BALANCE,
            PultButton.PANIC,
        )

    @Test
    fun b01Default() = setup("01_default", heated, setup = null)

    @Test
    fun b02Setup() = setup("02_setup", heated, ButtonSetup())

    @Test
    fun b03ButtonSelected() = setup("03_button_selected", heated, ButtonSetup(selected = PultButton.HEATER))

    @Test
    fun b04CommandSelected() = setup("04_command_selected", heated, ButtonSetup(selected = PultButton.TRUNK))

    @Test
    fun b05Placed() = setup("05_placed", normal, ButtonSetup(placed = PultButton.PANIC), ownButtons)

    @Test
    fun b06OwnButtonsBlocked() = setup("06_own_blocked", normal, setup = null, custom = ownButtons)

    @Test
    fun b07SetupNarrow() = StateGallery.render(outDir, "check_b_07_setup_narrow", windows = NarrowPhones) {
        CheckStateContent(
            state = state(heated).copy(setup = ButtonSetup(selected = PultButton.ENGINE)),
            actions = CheckStateActions(),
        )
    }

    @Test
    fun i10AllCommands() = allCommands("i_10_all_commands", idling)

    @Test
    fun i11AllCommandsBlocked() =
        allCommands("i_11_all_commands_blocked", normal, toast = "Сначала запустите двигатель")

    private val tasks = listOf(
        ChecklistTask("t1", "Откройте водительскую дверь", ChecklistStatus.PASSED, zone = Zone.DOOR_FRONT_LEFT),
        ChecklistTask("t2", "Откройте капот", zone = Zone.HOOD),
        ChecklistTask("t3", "Нажмите педаль тормоза", zone = Zone.BRAKE),
        ChecklistTask("t4", "Поставьте на охрану брелоком", guard = true),
        ChecklistTask("t5", "Сработала ли сирена при постановке на охрану?", options = listOf("Да", "Нет")),
        ChecklistTask("t6", "Затяните ручник", ChecklistStatus.SKIPPED, zone = Zone.HANDBRAKE),
    )

    private fun fast(tasks: List<ChecklistTask>) = CheckStateFastMount(CheckStateChecklist(tasks), {
    }, {}, { }, { _, _ -> })

    @Test
    fun f01Checklist() =
        render("f01_checklist", state(normal, fastMount = true), tab = CheckStateTab.CHECKS, fastMount = fast(tasks))

    /** Строгий порядок (курсор SDK): текущее задание выделено, остальные — «Ожидает». */
    @Test
    fun f02Sequential() = render(
        "f02_sequential",
        state(normal, fastMount = true),
        tab = CheckStateTab.CHECKS,
        fastMount = CheckStateFastMount(
            CheckStateChecklist(
                tasks.mapIndexed { index, task ->
                    task.copy(
                        status = if (index ==
                            0
                        ) {
                            ChecklistStatus.PASSED
                        } else {
                            ChecklistStatus.PENDING
                        },
                        active = index == 1,
                    )
                },
                sequential = true,
            ),
            {},
            {},
            {},
            { _, _ -> },
        ),
    )

    @Test
    fun f04AllDone() = render(
        "f04_all_done",
        state(normal, fastMount = true),
        tab = CheckStateTab.CHECKS,
        fastMount = fast(tasks.map { it.copy(status = ChecklistStatus.PASSED) }),
    )

    @Test
    fun f05Finish() = render(
        "f05_finish",
        state(normal, fastMount = true).copy(dialog = CheckStateDialog.FastFinish(4, 6)),
        tab = CheckStateTab.CHECKS,
        fastMount = fast(tasks),
    )

    @Test
    fun f06NoTasks() =
        render("f06_no_tasks", state(normal, fastMount = true), tab = CheckStateTab.PULT, fastMount = fast(emptyList()))

    @Test
    fun s23VoiceSpeaking() = render(
        "s23_voice_speaking",
        state(normal),
        voice = HandsFreeVoice(
            HandsFreeVoiceState(availability = SpeechAvailability.Ready, enabled = true, speaking = true),
        ),
    )

    @Test
    fun s24VoiceOff() = render(
        "s24_voice_off",
        state(normal),
        voice = HandsFreeVoice(HandsFreeVoiceState(availability = SpeechAvailability.Ready)),
    )

    @Test
    fun f07IdleSpeed() = render(
        "f07_idle_speed",
        state(idling, fastMount = true).copy(dialog = CheckStateDialog.IdleSpeed()),
        tab = CheckStateTab.PULT,
        fastMount = fast(tasks),
    )

    private companion object {
        val NarrowPhones = listOf(360 to 800, 393 to 852)
        const val LARGE_FONT = 1.6f
    }
}
