package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ModelOption

class MineStateTest {

    private val time = LocalDateTime(2026, 10, 21, 14, 20)
    private fun item(id: Long, name: String, description: String, model: String) =
        LocalConfiguration(id, name, description, model, time, time)

    private val items = listOf(
        item(1, "Нива — без автозапуска", "Сирена тише", "DX-9X"),
        item(2, "Камри", "Автозапуск по температуре", "DX-4GS"),
        item(3, "Веста", "", "dx-9x"),
    )

    @Test
    fun `search covers name and description, model filter ignores case`() {
        val state = MineState(list = LCEState.Content(items))

        assertEquals(listOf(2L), state.copy(query = "автозапуск по").withLists().filtered.map { it.id })
        assertEquals(listOf(1L, 2L), state.copy(query = "АВТОЗАПУСК").withLists().filtered.map { it.id })
        assertEquals(listOf(1L, 3L), state.copy(modelFilter = "DX-9X").withLists().filtered.map { it.id })
        assertEquals(listOf("DX-4GS", "DX-9X", "dx-9x"), state.withLists().models.map { it.systemName })
    }

    @Test
    fun `model filter matches the system name exactly, not a longer one or the product title`() {
        val state = MineState(
            list = LCEState.Content(
                listOf(
                    item(1, "Мини", "", "X-1000BT"),
                    item(2, "Мини b64", "", "X-1000BT b64"),
                    item(3, "Старая", "", "Mini"),
                ),
            ),
            modelFilter = "X-1000BT",
        )

        assertEquals(listOf(1L), state.withLists().filtered.map { it.id })
    }

    @Test
    fun `model options show the full name of a single matching model, otherwise the value as is`() {
        val state = MineState(
            list = LCEState.Content(
                listOf(
                    item(1, "Нива", "", "DX-9X"),
                    item(2, "Мини", "", "X-1000BT"),
                    item(3, "Старая", "", "Mini"),
                ),
            ),
            catalog = listOf(
                DeviceModel("DX-9X", "Pro (DX-9X)"),
                DeviceModel("X-1000BT", "X-1000 BT (X-1000BT)"),
                DeviceModel("X-1000BT", "Mini (X-1000BT)"),
            ),
        ).withLists()

        assertEquals(
            listOf(
                ModelOption("Mini", "Mini"),
                ModelOption("DX-9X", "Pro (DX-9X)"),
                ModelOption("X-1000BT", "X-1000BT"),
            ),
            state.models,
        )
    }

    @Test
    fun `selected model keeps the system name for filtering and shows the full name`() {
        val state = MineState(
            list = LCEState.Content(listOf(item(1, "Нива", "", "DX-9X"), item(2, "Камри", "", "DX-4GS"))),
            catalog = listOf(DeviceModel("DX-9X", "Pro (DX-9X)")),
            modelFilter = "DX-9X",
        ).withLists()

        assertEquals("Pro (DX-9X)", state.modelFilterName)
        assertEquals(listOf(1L), state.filtered.map { it.id })
    }

    @Test
    fun `filter missing from the configurations is still offered with its full name`() {
        val state = MineState(
            list = LCEState.Content(listOf(item(1, "Камри", "", "DX-4GS"))),
            catalog = listOf(DeviceModel("DX-9X", "Pro (DX-9X)")),
            modelFilter = "DX-9X",
        ).withLists()

        assertEquals(listOf(ModelOption("DX-4GS", "DX-4GS"), ModelOption("DX-9X", "Pro (DX-9X)")), state.models)
        assertEquals(emptyList(), state.filtered)
    }

    @Test
    fun `without the model list the chip shows the stored values`() {
        val state = MineState(
            list = LCEState.Content(listOf(item(1, "Нива", "", "DX-9X"))),
            modelFilter = "DX-9X",
        ).withLists()

        assertEquals(listOf(ModelOption("DX-9X", "DX-9X")), state.models)
        assertEquals("DX-9X", state.modelFilterName)
    }

    @Test
    fun `filter by the full name or product title finds nothing`() {
        val state = MineState(
            list = LCEState.Content(listOf(item(1, "Нива", "", "DX-9X"))),
            catalog = listOf(DeviceModel("DX-9X", "Pro (DX-9X)")),
        )

        assertEquals(emptyList(), state.copy(modelFilter = "Pro (DX-9X)").withLists().filtered)
        assertEquals(emptyList(), state.copy(modelFilter = "Pro").withLists().filtered)
    }

    @Test
    fun `card model shows the full name only for one matching model`() {
        val state = MineState(
            catalog = listOf(
                DeviceModel("DX-9X", "Pro (DX-9X)"),
                DeviceModel("X-1000BT", "X-1000 BT (X-1000BT)"),
                DeviceModel("X-1000BT", "Mini (X-1000BT)"),
            ),
        )

        assertEquals("Pro (DX-9X)", state.modelName("DX-9X"))
        assertEquals("X-1000BT", state.modelName("X-1000BT"))
        assertEquals("Mini", state.modelName("Mini"))
        assertEquals("Pro (DX-9X)", state.modelName("dx-9x"))
        assertEquals("DX-9", state.modelName("DX-9"))
        assertEquals("DX-9X", MineState().modelName("DX-9X"))
    }
}
