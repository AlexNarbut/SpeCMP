package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentListOf
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandTone
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.CommandErrorNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandButton
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNoticeTone
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsResultPanel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold

/**
 * Общие компоненты диагностики; PNG — в `build/state-gallery/diagnostics`. Экранные галереи — рядом,
 * `<Экран>Gallery.kt` с префиксом файла экрана (`climate_c01_loading`, `can_n01_normal`…).
 */
class DiagnosticsCommonGallery {

    private val outDir = File("build/state-gallery/diagnostics")

    private fun render(name: String, content: @Composable () -> Unit) =
        StateGallery.render(outDir, "common_$name", content)

    @Test
    fun c01CommandButtons() = render("c01_command_buttons") {
        DiagnosticsScaffold(title = "Диагностика CAN", onBack = {}) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).widthIn(max = 640.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CommandPair(DiagnosticsCommandStatus.IDLE, DiagnosticsCommandStatus.SENDING)
                CommandPair(DiagnosticsCommandStatus.SENT, DiagnosticsCommandStatus.UNSUPPORTED)
                CommandErrorNotice(
                    status = DiagnosticsCommandStatus.UNSUPPORTED,
                    command = "Отпереть замки дверей",
                    onOpenFirmware = {},
                )
                CommandPair(DiagnosticsCommandStatus.FAILED, DiagnosticsCommandStatus.IDLE)
                CommandErrorNotice(status = DiagnosticsCommandStatus.FAILED, command = "Запереть", onOpenFirmware = {})
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val icon = rememberVectorPainter(CmpIcons.KeyboardArrowDown.imageVector())
                    DiagnosticsCommandButton(
                        label = "Открыть",
                        icon = icon,
                        status = DiagnosticsCommandStatus.IDLE,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        tone = CmpCommandTone.Caution,
                        caption = "Движение",
                    )
                    DiagnosticsCommandButton(
                        label = "Закрыть",
                        icon = icon,
                        status = DiagnosticsCommandStatus.IDLE,
                        onClick = {},
                        modifier = Modifier.weight(1f),
                        enabled = false,
                    )
                }
            }
        }
    }

    @Test
    fun c02ResultPanel() = DiagnosticsNoticeTone.entries.forEach { tone ->
        render("c02_result_panel_${tone.name.lowercase()}") {
            DiagnosticsScaffold(
                title = "Предпусковой подогреватель",
                onBack = {},
                bottomBar = {
                    DiagnosticsResultPanel(
                        notices = persistentListOf(
                            DiagnosticsNotice(tone, title = "Команда отправлена", subtitle = "Ждём новый статус"),
                        ),
                    ) {
                        CmpButton(
                            text = "Удалить 50 %",
                            onClick = {},
                            type = CmpButtonType.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                        CmpButton(
                            text = "Добавить 50 %",
                            onClick = {},
                            type = CmpButtonType.Accent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
            ) {}
        }
    }

    @Test
    fun c03ResultPanelWithoutNotice() = render("c03_result_panel_empty") {
        DiagnosticsScaffold(
            title = "Обучение холостому ходу",
            onBack = {},
            bottomBar = {
                DiagnosticsResultPanel(notices = persistentListOf()) {
                    CmpButton(
                        text = "Записать холостой ход",
                        onClick = {},
                        type = CmpButtonType.Accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
        ) {}
    }

    @Test
    fun c04ResultPanelStack() = render("c04_result_panel_stack") {
        DiagnosticsScaffold(
            title = "Обучение холостому ходу",
            onBack = {},
            bottomBar = {
                DiagnosticsResultPanel(
                    notices = persistentListOf(
                        DiagnosticsNotice(
                            DiagnosticsNoticeTone.WARNING,
                            title = "Некорректное значение оборотов",
                            subtitle = "Допустимо 500–1500 об/мин",
                            key = "rpm",
                        ),
                        DiagnosticsNotice(DiagnosticsNoticeTone.SUCCESS, title = "Холостой ход записан"),
                    ),
                ) {
                    CmpButton(
                        text = "Записать холостой ход",
                        onClick = {},
                        type = CmpButtonType.Accent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
        ) {}
    }

    @Composable
    private fun CommandPair(left: DiagnosticsCommandStatus, right: DiagnosticsCommandStatus) {
        val icon = rememberVectorPainter(CmpIcons.Lock.imageVector())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DiagnosticsCommandButton(
                label = "Запереть",
                icon = icon,
                status = left,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
            DiagnosticsCommandButton(
                label = "Отпереть",
                icon = icon,
                status = right,
                onClick = {},
                modifier = Modifier.weight(1f),
            )
        }
    }
}
