/*
 * Hallmark Android · Technical 1 diagnostic stream · adapted for production wiring
 * Pre-emit critique: P5 H5 E5 S5 R5 V5
 */
package com.datn.thungracthongminh.ui.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.datn.thungracthongminh.data.local.MaintenanceLogEntity
import com.datn.thungracthongminh.domain.maintenance.HardwareHealthLevel
import com.datn.thungracthongminh.domain.maintenance.HardwareHealthEvaluator
import com.datn.thungracthongminh.domain.maintenance.HardwareHealthParameter
import com.datn.thungracthongminh.domain.maintenance.HardwareHealthSnapshot
import com.datn.thungracthongminh.domain.maintenance.SelfTestPhase
import com.datn.thungracthongminh.domain.maintenance.SelfTestUiState
import com.datn.thungracthongminh.util.AppStrings
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

internal fun maintenanceSheetProgress(
    sheetOffsetPx: Float,
    containerHeightPx: Float,
    peekHeightPx: Float
): Float {
    if (!sheetOffsetPx.isFinite() || containerHeightPx <= 0f || peekHeightPx < 0f) {
        return 0f
    }
    val partialOffset = (containerHeightPx - peekHeightPx).coerceAtLeast(1f)
    val rawProgress = ((partialOffset - sheetOffsetPx) / partialOffset).coerceIn(0f, 1f)
    return 1f - (1f - rawProgress) * (1f - rawProgress) * (1f - rawProgress)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MaintenancePage(
    selfTestState: SelfTestUiState,
    hardwareHealth: HardwareHealthSnapshot,
    maintenanceLogs: List<MaintenanceLogEntity>,
    strings: AppStrings,
    onTriggerSelfTest: () -> Unit,
    onSheetRaisedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )
    val scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = sheetState)
    val scope = rememberCoroutineScope()
    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue == SheetValue.Expanded }
            .distinctUntilChanged()
            .collect(onSheetRaisedChange)
    }

    BottomSheetScaffold(
        modifier = modifier.fillMaxSize(),
        scaffoldState = scaffoldState,
        sheetPeekHeight = 58.dp,
        sheetShape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetContentColor = MaterialTheme.colorScheme.onSurface,
        sheetDragHandle = null,
        sheetContent = {
            MaintenanceHistorySheet(
                entries = maintenanceLogs,
                strings = strings,
                expanded = sheetState.currentValue == SheetValue.Expanded,
                onHeaderClick = {
                    scope.launch {
                        if (sheetState.currentValue == SheetValue.Expanded) {
                            sheetState.partialExpand()
                        } else {
                            sheetState.expand()
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ApplianceServicePanel(
                state = selfTestState,
                hardwareHealth = hardwareHealth,
                strings = strings,
                onTriggerSelfTest = onTriggerSelfTest
            )
        }
    }
}

@Composable
private fun ApplianceServicePanel(
    state: SelfTestUiState,
    hardwareHealth: HardwareHealthSnapshot,
    strings: AppStrings,
    onTriggerSelfTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val canRun = state.phase !in setOf(SelfTestPhase.RUNNING, SelfTestPhase.COOLDOWN)
    val expandedTextLayout = useExpandedTextLayout(LocalDensity.current.fontScale)
    val actionLabel = when (state.phase) {
        SelfTestPhase.RUNNING, SelfTestPhase.COOLDOWN -> strings.selfTestRunning
        SelfTestPhase.COMPLETED -> "Đã xong. Kiểm tra lại?"
        else -> strings.selfTestAction
    }
    val completed = state.phase == SelfTestPhase.COMPLETED
    Column(
        modifier = modifier
            .fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SelfDiagnosticSummary(
            passedCount = hardwareHealth.passedCount,
            totalCount = hardwareHealth.parameters.size,
            strings = strings
        )
        SectionHeading(title = strings.currentFeedbackTitle)
        DeviceDetailList(
            parameters = hardwareHealth.parameters,
            strings = strings,
            expandedTextLayout = expandedTextLayout
        )
        Surface(
            onClick = onTriggerSelfTest,
            enabled = canRun,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .semantics { stateDescription = state.message },
            shape = MaterialTheme.shapes.small,
            color = when {
                !canRun -> MaterialTheme.colorScheme.surfaceVariant
                completed -> MaterialTheme.colorScheme.tertiaryContainer
                else -> MaterialTheme.colorScheme.primaryContainer
            },
            contentColor = when {
                !canRun -> MaterialTheme.colorScheme.onSurfaceVariant
                completed -> MaterialTheme.colorScheme.onTertiaryContainer
                else -> MaterialTheme.colorScheme.onPrimaryContainer
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        state.phase in setOf(SelfTestPhase.RUNNING, SelfTestPhase.COOLDOWN) -> "…"
                        completed -> "↻"
                        else -> "→"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

@Composable
private fun SelfDiagnosticSummary(
    passedCount: Int,
    totalCount: Int,
    strings: AppStrings
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val safePassed = passedCount.coerceIn(0, safeTotal)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = strings.selfTestTitle,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = safePassed.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.displayMedium
                    )
                    Text(
                        text = " / ${safeTotal.toString().padStart(2, '0')}",
                        modifier = Modifier.padding(bottom = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(safeTotal) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(
                                color = if (index < safePassed) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(50)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun DeviceDetailList(
    parameters: List<HardwareHealthParameter>,
    strings: AppStrings,
    expandedTextLayout: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        parameters.forEachIndexed { index, parameter ->
            HardwareParameterLine(
                index = index,
                parameter = parameter,
                strings = strings,
                expandedTextLayout = expandedTextLayout
            )
        }
    }
}

@Composable
private fun HardwareParameterLine(
    index: Int,
    parameter: HardwareHealthParameter,
    strings: AppStrings,
    expandedTextLayout: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val (label, color) = when (parameter.level) {
        HardwareHealthLevel.UNKNOWN -> strings.notChecked to colors.secondary
        HardwareHealthLevel.HEALTHY -> strings.healthyStatus to colors.tertiary
        HardwareHealthLevel.DEGRADED -> strings.attentionStatus to colors.error
    }
    val consumerLabel = maintenanceParameterLabel(parameter.key)
    val detail = parameter.value.takeIf {
        parameter.level == HardwareHealthLevel.DEGRADED &&
            it.isNotBlank() &&
            !it.equals(label, ignoreCase = true)
    }
    if (expandedTextLayout) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "0${index + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = consumerLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            MaintenanceStatusReadout(label = label, color = color)
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "0${index + 1}",
                modifier = Modifier.width(28.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = consumerLabel,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            MaintenanceStatusReadout(label = label, color = color)
        }
        if (detail != null) {
            Text(
                text = detail,
                modifier = Modifier.padding(bottom = 8.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MaintenanceStatusReadout(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(width = 18.dp, height = 2.dp)
                .background(color, RoundedCornerShape(50))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun maintenanceParameterLabel(key: String): String = when (key) {
    "servo" -> "Đóng mở nắp"
    "ultrasonic" -> "Đo mức rác"
    "hx711" -> "Đo cân nặng rác"
    "pir" -> "Phát hiện người đến gần"
    else -> key
}

@Composable
private fun MaintenanceHistorySheet(
    entries: List<MaintenanceLogEntity>,
    strings: AppStrings,
    expanded: Boolean,
    onHeaderClick: () -> Unit
) {
    val entryIds = entries.take(12).map(MaintenanceLogEntity::id)
    val expandedTextLayout = useExpandedTextLayout(LocalDensity.current.fontScale)
    var expandedEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    LaunchedEffect(expanded, entryIds) {
        expandedEntryId = when {
            !expanded -> null
            expandedEntryId !in entryIds -> defaultExpandedMaintenanceLogId(entryIds)
            else -> expandedEntryId
        }
    }
    val bodyAlpha by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = tween(160),
        label = "maintenance history visibility"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 420.dp, max = 590.dp)
    ) {
        Surface(
            onClick = onHeaderClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    modifier = Modifier.size(width = 42.dp, height = 4.dp),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                ) {}
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.maintenanceLogTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!expandedTextLayout) {
                        Text(
                            text = if (expanded) {
                                strings.maintenanceSheetCollapseHint
                            } else {
                                strings.maintenanceSheetHint
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .graphicsLayer { alpha = bodyAlpha }
        ) {
            if (entries.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.maintenanceLogEmpty,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(entries.take(12), key = { it.id }) { entry ->
                        MaintenanceLogRow(
                            entry = entry,
                            strings = strings,
                            expanded = entry.id == expandedEntryId,
                            onClick = {
                                expandedEntryId = toggledMaintenanceLogId(
                                    currentId = expandedEntryId,
                                    selectedId = entry.id
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceLogRow(
    entry: MaintenanceLogEntity,
    strings: AppStrings,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val expandedTextLayout = useExpandedTextLayout(LocalDensity.current.fontScale)
    val time = Instant.ofEpochMilli(entry.timestamp)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm • dd/MM"))
    val details = HardwareHealthEvaluator.fromSummary(entry.resultSummary).parameters
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                stateDescription = if (expanded) {
                    strings.maintenanceSheetExpandedState
                } else {
                    strings.maintenanceSheetCollapsedState
                }
            },
        shape = MaterialTheme.shapes.small,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (expandedTextLayout) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = entry.message,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.message,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = maintenanceResultCount(entry.resultSummary),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MaterialTheme.typography.displaySmall.fontFamily
                )
                Text(
                    text = if (expanded) "−" else "+",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    details.forEach { parameter ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = maintenanceParameterLabel(parameter.key),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = when (parameter.level) {
                                    HardwareHealthLevel.HEALTHY -> strings.healthyStatus
                                    HardwareHealthLevel.UNKNOWN -> strings.notChecked
                                    HardwareHealthLevel.DEGRADED -> parameter.value
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when (parameter.level) {
                                    HardwareHealthLevel.HEALTHY -> MaterialTheme.colorScheme.tertiary
                                    HardwareHealthLevel.UNKNOWN -> MaterialTheme.colorScheme.secondary
                                    HardwareHealthLevel.DEGRADED -> MaterialTheme.colorScheme.error
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun defaultExpandedMaintenanceLogId(entryIds: List<Long>): Long? =
    entryIds.singleOrNull()

internal fun toggledMaintenanceLogId(currentId: Long?, selectedId: Long): Long? =
    selectedId.takeUnless { it == currentId }

internal fun maintenanceResultCount(resultSummary: String): String {
    val health = HardwareHealthEvaluator.fromSummary(resultSummary)
    return "${health.passedCount}/${health.parameters.size}"
}
