package com.datn.thungracthongminh.ui.screen

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.datn.thungracthongminh.data.local.TelemetryEntity
import com.datn.thungracthongminh.data.model.TelemetryData
import com.datn.thungracthongminh.domain.maintenance.DeviceFreshness
import com.datn.thungracthongminh.util.AppStrings
import java.time.LocalDate
import java.util.Locale

internal data class FillDisplayState(
    val label: String,
    val color: Color
)

@Composable
internal fun OverviewPage(
    telemetry: TelemetryData?,
    deviceFreshness: DeviceFreshness,
    dataAgeSeconds: Long?,
    fillForecast: String,
    isSensorUnstable: Boolean,
    history: List<TelemetryEntity>,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val fillPct = telemetry?.fill_pct?.coerceIn(0f, 100f)
    val fillState = fillDisplayState(
        fillPct = fillPct,
        binFull = telemetry?.bin_full == true,
        strings = strings
    )
    val freshnessValue = when (deviceFreshness) {
        DeviceFreshness.FRESH -> dataAgeSeconds?.let { strings.secondsAgo.format(it) }
            ?: strings.deviceOnline
        DeviceFreshness.STALE -> dataAgeSeconds?.let { strings.staleSecondsAgo.format(it) }
            ?: strings.sensorOfflineWarning
        DeviceFreshness.WAITING -> strings.noDataYet
    }
    val warning = if (isSensorUnstable) strings.sensorNeedsCheckTitle else null
    val today = LocalDate.now()
    val expandedTextLayout = useExpandedTextLayout(LocalDensity.current.fontScale)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            top = 16.dp,
            end = 16.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            BinInstrument(
                fillPct = fillPct,
                state = fillState,
                strings = strings,
                expandedTextLayout = expandedTextLayout
            )
        }

        if (warning != null) {
            item {
                InlineWarning(text = warning)
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading(title = strings.latestDataTitle)
                LatestDataLedger(
                    weight = formatWeight(telemetry?.weight_g),
                    freshness = freshnessValue,
                    forecast = fillForecast.ifBlank { "—" },
                    freshnessNeedsAttention = deviceFreshness != DeviceFreshness.FRESH,
                    strings = strings,
                    expandedTextLayout = expandedTextLayout
                )
            }
        }

        item {
            DailyHistoryChart(
                entries = todayHistoryEntries(history, today),
                strings = strings,
                showWeight = false
            )
        }
    }
}

@Composable
private fun BinInstrument(
    fillPct: Float?,
    state: FillDisplayState,
    strings: AppStrings,
    expandedTextLayout: Boolean,
    modifier: Modifier = Modifier
) {
    val target = (fillPct ?: 0f).coerceIn(0f, 100f)
    val animatedValue by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 200, easing = LinearOutSlowInEasing),
        label = "bin fill"
    )
    val description = if (fillPct == null) {
        strings.noDataYet
    } else {
        strings.fillProgressDescription.format(fillPct.toInt(), state.label)
    }
    val readings: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = strings.fillPercentTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = fillPct?.let { "${it.toInt()}%" } ?: "—%",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        if (expandedTextLayout) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    BinCutaway(
                        progress = animatedValue,
                        fillPct = fillPct,
                        color = state.color,
                        description = description,
                        modifier = Modifier.size(width = 128.dp, height = 152.dp)
                    )
                }
                readings()
            }
        } else {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BinCutaway(
                    progress = animatedValue,
                    fillPct = fillPct,
                    color = state.color,
                    description = description,
                    modifier = Modifier.size(width = 112.dp, height = 160.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    readings()
                }
            }
        }
    }
}

@Composable
private fun BinCutaway(
    progress: Float,
    fillPct: Float?,
    color: Color,
    description: String,
    modifier: Modifier = Modifier
) {
    val outline = MaterialTheme.colorScheme.outline
    val rule = MaterialTheme.colorScheme.outlineVariant
    BoxWithConstraints(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            progressBarRangeInfo = if (fillPct == null) {
                ProgressBarRangeInfo.Indeterminate
            } else {
                ProgressBarRangeInfo(progress, 0f..100f)
            }
        }
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 32.dp)
        ) {
            val inset = 4.dp.toPx()
            val bodyWidth = size.width - inset * 2
            val bodyHeight = size.height - inset * 2
            val fillHeight = bodyHeight * progress / 100f
            if (fillPct != null) {
                drawRect(
                    color = color.copy(alpha = 0.28f),
                    topLeft = Offset(inset, inset + bodyHeight - fillHeight),
                    size = Size(bodyWidth, fillHeight)
                )
                drawLine(
                    color = color,
                    start = Offset(inset, inset + bodyHeight - fillHeight),
                    end = Offset(inset + bodyWidth, inset + bodyHeight - fillHeight),
                    strokeWidth = 3.dp.toPx()
                )
            }
            listOf(25, 50, 75).forEach { level ->
                val y = inset + bodyHeight * (1f - level / 100f)
                drawLine(
                    color = rule,
                    start = Offset(inset, y),
                    end = Offset(inset + bodyWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            drawRect(
                color = outline,
                topLeft = Offset(inset, inset),
                size = Size(bodyWidth, bodyHeight),
                style = Stroke(2.dp.toPx())
            )
        }
        val usableHeight = maxHeight - 8.dp
        LevelMarker(
            label = "75",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = 4.dp + usableHeight * 0.25f - 8.dp)
        )
        LevelMarker(
            label = "50",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = 4.dp + usableHeight * 0.50f - 8.dp)
        )
        LevelMarker(
            label = "25",
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(y = 4.dp + usableHeight * 0.75f - 8.dp)
        )
    }
}

@Composable
private fun LevelMarker(
    label: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        modifier = modifier.width(28.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End
    )
}

@Composable
private fun LatestDataLedger(
    weight: String,
    freshness: String,
    forecast: String,
    freshnessNeedsAttention: Boolean,
    strings: AppStrings,
    expandedTextLayout: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        LatestDataRow(
            label = strings.weightTitle,
            value = "$weight kg",
            expandedTextLayout = expandedTextLayout,
            monospaced = true
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LatestDataRow(
            label = strings.lastUpdated,
            value = freshness,
            expandedTextLayout = expandedTextLayout,
            valueColor = if (freshnessNeedsAttention) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LatestDataRow(
            label = strings.forecastLabel,
            value = forecast,
            expandedTextLayout = expandedTextLayout
        )
    }
}

@Composable
private fun LatestDataRow(
    label: String,
    value: String,
    expandedTextLayout: Boolean,
    monospaced: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    val valueContent: @Composable () -> Unit = {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = if (monospaced) {
                MaterialTheme.typography.displaySmall.fontFamily
            } else {
                MaterialTheme.typography.titleMedium.fontFamily
            },
            color = valueColor
        )
    }
    if (expandedTextLayout) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            valueContent()
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(16.dp))
            valueContent()
        }
    }
}

@Composable
private fun InlineWarning(text: String) {
    val warningColor = MaterialTheme.colorScheme.secondary
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = androidx.compose.foundation.BorderStroke(1.dp, warningColor)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "!",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = warningColor
            )
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun fillDisplayState(
    fillPct: Float?,
    binFull: Boolean,
    strings: AppStrings
): FillDisplayState {
    val colors = MaterialTheme.colorScheme
    return when {
        fillPct == null -> FillDisplayState(strings.noDataYet, colors.secondary)
        binFull || fillPct >= 80f -> FillDisplayState(strings.fillStateFull, colors.error)
        fillPct >= 60f -> FillDisplayState(strings.fillStateAlmostFull, colors.secondary)
        else -> FillDisplayState(strings.fillStateNormal, colors.tertiary)
    }
}

private fun formatWeight(weightG: Float?): String = when {
    weightG == null -> "—"
    else -> String.format(Locale.US, "%.2f", weightG / 1000f)
}
