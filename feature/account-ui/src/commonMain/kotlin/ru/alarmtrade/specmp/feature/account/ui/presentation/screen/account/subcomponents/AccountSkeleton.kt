package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_main_a11y_loading
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton

private const val ROWS = 4
private val WideColumn = 768.dp

@Composable
internal fun AccountSkeleton(wide: Boolean, modifier: Modifier = Modifier) {
    val loading = stringResource(Strings.string.account_main_a11y_loading)
    Box(modifier = modifier.semantics { contentDescription = loading }, contentAlignment = Alignment.TopCenter) {
        CmpColumn(
            modifier = Modifier
                .then(if (wide) Modifier.widthIn(max = WideColumn) else Modifier)
                .fillMaxWidth()
                .padding(
                    horizontal = if (wide) CmpSpacing.space24 else CmpSpacing.space16,
                    vertical = CmpSpacing.space24,
                ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
        ) {
            if (wide) {
                CmpRow(
                    horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space20),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CmpSkeleton(modifier = Modifier.size(128.dp), shape = CircleShape)
                    HeaderLines(Alignment.Start)
                }
            } else {
                CmpColumn(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    CmpSkeleton(modifier = Modifier.size(112.dp), shape = CircleShape)
                    HeaderLines(Alignment.CenterHorizontally, Modifier.padding(top = CmpSpacing.space16))
                }
            }
            repeat(ROWS) {
                CmpRow(
                    horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CmpSkeleton(modifier = Modifier.size(24.dp), shape = CircleShape)
                    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                        CmpSkeleton(modifier = Modifier.width(80.dp).height(12.dp))
                        CmpSkeleton(modifier = Modifier.width(200.dp).height(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderLines(alignment: Alignment.Horizontal, modifier: Modifier = Modifier) {
    CmpColumn(
        modifier = modifier,
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpSkeleton(modifier = Modifier.width(200.dp).height(28.dp), shape = RoundedCornerShape(CmpRadius.tags))
        CmpSkeleton(modifier = Modifier.width(160.dp).height(16.dp))
    }
}
