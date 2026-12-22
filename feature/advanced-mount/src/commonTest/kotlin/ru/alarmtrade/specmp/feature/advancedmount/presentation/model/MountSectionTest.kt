package ru.alarmtrade.specmp.feature.advancedmount.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceFeature

class MountSectionTest {

    @Test
    fun `all features give all sections in grid order`() {
        assertEquals(MountSection.entries.toList(), DeviceFeature.entries.toSet().toSections(bluetooth = true))
    }

    @Test
    fun `settings feature brings configurator, tech requests and community maps`() {
        assertEquals(
            listOf(
                MountSection.ASSISTANT,
                MountSection.FIRMWARE_UPDATE,
                MountSection.SETTINGS,
                MountSection.CONFIGURATOR,
                MountSection.VEHICLES,
                MountSection.MOUNT_PASSPORT,
                MountSection.COMMUNITY_MAPS,
                MountSection.TECH_REQUESTS,
                MountSection.SUPPORT_CHAT,
            ),
            setOf(DeviceFeature.FIRMWARE_UPDATE, DeviceFeature.SETTINGS).toSections(bluetooth = false),
        )
    }

    @Test
    fun `assistant, mount passport, chat and vehicles are always shown`() {
        assertEquals(
            listOf(
                MountSection.ASSISTANT,
                MountSection.VEHICLES,
                MountSection.MOUNT_PASSPORT,
                MountSection.SUPPORT_CHAT,
            ),
            emptySet<DeviceFeature>().toSections(bluetooth = false),
        )
    }

    @Test
    fun `state check is shown only over bluetooth`() {
        val features = setOf(DeviceFeature.SETTINGS)
        assertEquals(true, MountSection.CHECK_STATE in features.toSections(bluetooth = true))
        assertEquals(false, MountSection.CHECK_STATE in features.toSections(bluetooth = false))
    }

    @Test
    fun `system devices are shown only over bluetooth, pairing follows the feature`() {
        val features = setOf(DeviceFeature.DYNAMIC_DEVICES)
        assertEquals(true, MountSection.SYSTEM_DEVICES in emptySet<DeviceFeature>().toSections(bluetooth = true))
        assertEquals(false, MountSection.SYSTEM_DEVICES in features.toSections(bluetooth = false))
        assertEquals(true, MountSection.DYNAMIC_DEVICES in features.toSections(bluetooth = false))
        assertEquals(false, MountSection.DYNAMIC_DEVICES in emptySet<DeviceFeature>().toSections(bluetooth = true))
    }

    @Test
    fun `microbot hides state check and system devices even over bluetooth`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true, microbot = true)
        assertEquals(
            MountSection.entries - MountSection.CHECK_STATE - MountSection.EVENT_HISTORY - MountSection.SYSTEM_DEVICES -
                diagnostics,
            sections,
        )
        assertEquals(
            DeviceFeature.entries.toSet().toSections(bluetooth = false),
            DeviceFeature.entries.toSet().toSections(bluetooth = false, microbot = true),
        )
        assertEquals(UnsupportedSections, (null as Set<DeviceFeature>?).toSections(bluetooth = true, microbot = true))
    }

    @Test
    fun `non microbot keeps state check and system devices over bluetooth`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true, microbot = false)
        assertEquals(true, MountSection.CHECK_STATE in sections)
        assertEquals(true, MountSection.SYSTEM_DEVICES in sections)
    }

    @Test
    fun `diagnostics are shown only over bluetooth for any unit features`() {
        val all = DeviceFeature.entries.toSet()
        assertEquals(diagnostics, emptySet<DeviceFeature>().toSections(bluetooth = true).filter { it in diagnostics })
        assertEquals(emptyList(), all.toSections(bluetooth = false).filter { it in diagnostics })
        val unread: Set<DeviceFeature>? = null
        assertEquals(emptyList(), unread.toSections(bluetooth = true).filter { it in diagnostics })
    }

    @Test
    fun `microbot has no diagnostics even over bluetooth`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true, microbot = true)
        assertEquals(emptyList(), sections.filter { it in diagnostics })
    }

    @Test
    fun `only diagnostics carry the firmware note`() {
        assertEquals(diagnostics, MountSection.entries.filter { it.firmwareDependent })
    }

    @Test
    fun `diagnostics are locked until the CAN firmware is flashed`() {
        assertEquals(diagnostics, diagnostics.filter { it.needsCan })
    }

    @Test
    fun `signal log is shown only over bluetooth, for any unit features`() {
        assertEquals(true, MountSection.SIGNAL_LOG in emptySet<DeviceFeature>().toSections(bluetooth = true))
        assertEquals(true, MountSection.SIGNAL_LOG in DeviceFeature.entries.toSet().toSections(bluetooth = true))
        assertEquals(false, MountSection.SIGNAL_LOG in DeviceFeature.entries.toSet().toSections(bluetooth = false))
        assertEquals(false, MountSection.SIGNAL_LOG in (null as Set<DeviceFeature>?).toSections(bluetooth = true))
    }

    @Test
    fun `event history is shown only over bluetooth and not for microbot`() {
        val all = DeviceFeature.entries.toSet()
        assertEquals(true, MountSection.EVENT_HISTORY in emptySet<DeviceFeature>().toSections(bluetooth = true))
        assertEquals(true, MountSection.EVENT_HISTORY in all.toSections(bluetooth = true))
        assertEquals(false, MountSection.EVENT_HISTORY in all.toSections(bluetooth = false))
        assertEquals(false, MountSection.EVENT_HISTORY in all.toSections(bluetooth = true, microbot = true))
        assertEquals(false, MountSection.EVENT_HISTORY in (null as Set<DeviceFeature>?).toSections(bluetooth = true))
    }

    @Test
    fun `event history tile follows the state check`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true)
        assertEquals(sections.indexOf(MountSection.CHECK_STATE) + 1, sections.indexOf(MountSection.EVENT_HISTORY))
    }

    @Test
    fun `event history needs neither CAN firmware nor the firmware note`() {
        assertEquals(false, MountSection.EVENT_HISTORY.needsCan)
        assertEquals(false, MountSection.EVENT_HISTORY.firmwareDependent)
    }

    @Test
    fun `signal log tile follows pairing`() {
        val sections = MountSection.entries
        assertEquals(sections.indexOf(MountSection.DYNAMIC_DEVICES) + 1, sections.indexOf(MountSection.SIGNAL_LOG))
    }

    @Test
    fun `unread features give the unsupported fallback`() {
        assertEquals(
            listOf(
                MountSection.ASSISTANT,
                MountSection.FIRMWARE_UPDATE,
                MountSection.VEHICLES,
                MountSection.SUPPORT_CHAT,
            ),
            (null as Set<DeviceFeature>?).toSections(bluetooth = true),
        )
    }

    @Test
    fun `mount passport is shown for any transport but not for an unsupported unit`() {
        assertEquals(true, MountSection.MOUNT_PASSPORT in emptySet<DeviceFeature>().toSections(bluetooth = true))
        assertEquals(true, MountSection.MOUNT_PASSPORT in emptySet<DeviceFeature>().toSections(bluetooth = false))
        assertEquals(false, MountSection.MOUNT_PASSPORT in (null as Set<DeviceFeature>?).toSections(bluetooth = true))
    }

    @Test
    fun `sections follow the owner order`() {
        assertEquals(
            listOf(
                MountSection.ASSISTANT,
                MountSection.FIRMWARE_UPDATE,
                MountSection.CHECK_STATE,
                MountSection.EVENT_HISTORY,
                MountSection.SETTINGS,
                MountSection.CONFIGURATOR,
                MountSection.BYPASS_LEARNING,
                MountSection.CLONE,
                MountSection.VEHICLES,
                MountSection.SYSTEM_DEVICES,
                MountSection.DYNAMIC_DEVICES,
                MountSection.SIGNAL_LOG,
            ) + diagnostics + listOf(
                MountSection.MOUNT_PASSPORT,
                MountSection.VOICE_FIRMWARE,
                MountSection.COMMUNITY_MAPS,
                MountSection.TECH_REQUESTS,
                MountSection.SUPPORT_CHAT,
            ),
            MountSection.entries,
        )
    }

    @Test
    fun `assistant is the first tile`() {
        assertEquals(MountSection.ASSISTANT, MountSection.entries.first())
    }

    @Test
    fun `only device configuration and diagnostics sections need CAN firmware`() {
        assertEquals(
            setOf(
                MountSection.SETTINGS,
                MountSection.BYPASS_LEARNING,
                MountSection.CLONE,
                MountSection.DYNAMIC_DEVICES,
            ) + diagnostics,
            MountSection.entries.filter { it.needsCan }.toSet(),
        )
    }

    private val diagnostics = listOf(
        MountSection.CLIMATE,
        MountSection.CAN_DIAGNOSTICS,
        MountSection.OUTPUTS_DIAGNOSTICS,
        MountSection.HEATER,
        MountSection.FUEL_CALIBRATION,
    )

    @Test
    fun `state check diagnostics - bluetooth with CAN firmware`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true)
        assertEquals(true, sections.hasCheckStateDiagnostics(canLocked = false))
    }

    @Test
    fun `state check diagnostics - none over usb`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = false)
        assertEquals(false, sections.hasCheckStateDiagnostics(canLocked = false))
    }

    @Test
    fun `state check diagnostics - none for microbot`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true, microbot = true)
        assertEquals(false, sections.hasCheckStateDiagnostics(canLocked = false))
    }

    @Test
    fun `state check diagnostics - none with factory CAN`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true)
        assertEquals(false, sections.hasCheckStateDiagnostics(canLocked = true))
    }

    @Test
    fun `state check diagnostics - none while features are not read`() {
        val sections = (null as Set<DeviceFeature>?).toSections(bluetooth = true)
        assertEquals(false, sections.hasCheckStateDiagnostics(canLocked = false))
    }

    @Test
    fun `state check diagnostics - none without the climate section`() {
        val sections = DeviceFeature.entries.toSet().toSections(bluetooth = true) - MountSection.CLIMATE
        assertEquals(false, sections.hasCheckStateDiagnostics(canLocked = false))
    }
}
