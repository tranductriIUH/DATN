package com.datn.thungracthongminh.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.datn.thungracthongminh.data.local.TelemetryEntity
import com.datn.thungracthongminh.util.AppStrings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

internal data class HistoryAxisScale(
    val fillPercentTicks: List<Int>,
    val weightKgTicks: List<Float>
)

private val HistoryCloseButtonBottomClearance = 128.dp

internal fun historyAxisScale(entries: List<TelemetryEntity>): HistoryAxisScale {
    val maximumKg = entries.maxOfOrNull { it.weightG.coerceAtLeast(0f) / 1000f } ?: 0f
    val roundedMaximumKg = (ceil(maximumKg.coerceAtLeast(1f) * 2f) / 2f).toFloat()
    return HistoryAxisScale(
        fillPercentTicks = listOf(0, 25, 50, 75, 100),
        weightKgTicks = listOf(0f, roundedMaximumKg / 2f, roundedMaximumKg)
    )
}

internal fun isHistoryDateSelectable(
    utcTimeMillis: Long,
    today: LocalDate
): Boolean = Instant.ofEpochMilli(utcTimeMillis)
    .atZone(ZoneOffset.UTC)
    .toLocalDate() <= today

internal fun todayHistoryEntries(
    history: List<TelemetryEntity>,
    today: LocalDate
): List<TelemetryEntity> = history.filter {
    Instant.ofEpochMilli(it.timestamp)
        .atZone(ZoneId.systemDefault())
        .toLocalDate() == today
}.take(12).reversed()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryPanel(
    history: List<TelemetryEntity>,
    selectedDate: LocalDate?,
    strings: AppStrings,
    onSelectDate: (LocalDate?) -> Unit,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val effectiveDate = selectedDate ?: today
    val expandedTextLayout = useExpandedTextLayout(LocalDensity.current.fontScale)
    var showDatePicker by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = 16.dp,
                end = 16.dp,
                bottom = if (onClose == null) 96.dp else 200.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (effectiveDate == today) {
                                "${strings.todayLabel}  ·  ${effectiveDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))}"
                            } else {
                                effectiveDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (expandedTextLayout) 2 else 1
                        )
                        CalendarButton(
                            description = strings.calendarTitle,
                            onClick = { showDatePicker = true }
                        )
                    }
                }
            }
            item {
                DailyHistoryChart(
                    entries = history.take(12).reversed(),
                    strings = strings,
                    showWeight = true
                )
            }
        }

        if (onClose != null) {
            HistoryBottomBar(
                label = strings.closeHistoryAction,
                onClose = onClose,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 12.dp,
                        top = 8.dp,
                        end = 12.dp,
                        bottom = HistoryCloseButtonBottomClearance
                    )
            )
        }
    }

    if (showDatePicker) {
        val selectableDates = remember(today) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    isHistoryDateSelectable(utcTimeMillis, today)

                override fun isSelectableYear(year: Int): Boolean = year <= today.year
            }
        }
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = effectiveDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
            selectableDates = selectableDates
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onSelectDate(
                                Instant.ofEpochMilli(millis)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDate()
                            )
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.applyAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(strings.cancelAction)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
internal fun DailyHistoryChart(
    entries: List<TelemetryEntity>,
    strings: AppStrings,
    showWeight: Boolean
) {
    val fontScale = LocalDensity.current.fontScale
    val expandedTextLayout = useExpandedTextLayout(fontScale)
    val displayEntries = remember(entries) { entries.takeLast(8) }
    val description = if (displayEntries.isEmpty()) {
        strings.historyEmpty
    } else {
        val fillDescription = strings.historyChartDescription.format(
            displayEntries.minOf { it.fillPct }.toInt(),
            displayEntries.maxOf { it.fillPct }.toInt()
        )
        if (showWeight) {
            val minimumKg = displayEntries.minOf { it.weightG }.coerceAtLeast(0f) / 1000f
            val maximumKg = displayEntries.maxOf { it.weightG }.coerceAtLeast(0f) / 1000f
            "$fillDescription ${strings.weightHistoryLegend}: " +
                String.format(Locale.getDefault(), "%.1f–%.1f kg.", minimumKg, maximumKg)
        } else {
            fillDescription
        }
    }
    val containerColor = if (showWeight) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.background
    }
    val contentPadding = if (showWeight) 16.dp else 0.dp

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (displayEntries.isEmpty()) {
                HistoryEmptyState(strings)
            } else {
                WasteTrendRows(
                    entries = displayEntries,
                    showWeight = showWeight,
                    expandedTextLayout = expandedTextLayout,
                    description = description
                )
            }
        }
    }
}

@Composable
private fun WasteTrendRows(
    entries: List<TelemetryEntity>,
    showWeight: Boolean,
    expandedTextLayout: Boolean,
    description: String
) {
    val timeColumnWidth = if (expandedTextLayout) 88.dp else 72.dp
    val valueColumnWidth = if (expandedTextLayout) 64.dp else 52.dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clearAndSetSemantics { contentDescription = description }
    ) {
        entries.forEachIndexed { index, entry ->
            WasteTrendRow(
                entry = entry,
                showWeight = showWeight,
                timeColumnWidth = timeColumnWidth,
                valueColumnWidth = valueColumnWidth
            )
            if (index != entries.lastIndex && showWeight) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun WasteTrendRow(
    entry: TelemetryEntity,
    showWeight: Boolean,
    timeColumnWidth: androidx.compose.ui.unit.Dp,
    valueColumnWidth: androidx.compose.ui.unit.Dp
) {
    val time = remember(entry.timestamp) {
        Instant.ofEpochMilli(entry.timestamp)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("HH:mm"))
    }
    val fillPercent = entry.fillPct.coerceIn(0f, 100f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showWeight) {
            Column(modifier = Modifier.width(timeColumnWidth)) {
                Text(
                    text = time,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = String.format(
                        Locale.getDefault(),
                        "%.1f kg",
                        entry.weightG.coerceAtLeast(0f) / 1000f
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        } else {
            Text(
                text = time,
                modifier = Modifier.width(timeColumnWidth),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .height(18.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fillPercent / 100f)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
        Text(
            text = String.format(Locale.getDefault(), "%.0f%%", fillPercent),
            modifier = Modifier.width(valueColumnWidth),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            maxLines = 1
        )
    }
}

@Composable
private fun HistoryEmptyState(strings: AppStrings) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = strings.historyEmpty,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun CalendarButton(
    description: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .semantics {
                contentDescription = description
                role = Role.Button
            },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.primary,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            CalendarGlyph(modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun CalendarGlyph(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(1.dp.toPx(), 3.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(size.width - 2.dp.toPx(), size.height - 4.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
            style = Stroke(stroke)
        )
        drawLine(color, Offset(1.dp.toPx(), size.height * 0.38f), Offset(size.width - 1.dp.toPx(), size.height * 0.38f), stroke)
        drawLine(color, Offset(size.width * 0.30f, 0f), Offset(size.width * 0.30f, 6.dp.toPx()), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(size.width * 0.70f, 0f), Offset(size.width * 0.70f, 6.dp.toPx()), stroke, cap = StrokeCap.Round)
        listOf(0.30f, 0.50f, 0.70f).forEach { x ->
            drawCircle(color, radius = 1.2.dp.toPx(), center = Offset(size.width * x, size.height * 0.64f))
        }
    }
}

@Composable
private fun HistoryBottomBar(
    label: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClose,
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
