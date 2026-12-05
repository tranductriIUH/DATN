/*
 * Hallmark Android · component: header connection readout · tone: technical
 * States: connected · waiting-for-device · signal-lost · connecting · offline
 * Pre-emit critique: P5 H5 E5 S5 R5 V5
 */
package com.datn.thungracthongminh.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.datn.thungracthongminh.data.mqtt.MqttConnectionStatus
import com.datn.thungracthongminh.domain.maintenance.DeviceFreshness
import com.datn.thungracthongminh.util.AppStrings

internal fun useExpandedTextLayout(fontScale: Float): Boolean = fontScale >= 1.3f

internal fun showNavigationLabels(fontScale: Float): Boolean = fontScale < 1.5f

internal enum class HeaderConnectionState {
    CONNECTED,
    WAITING_FOR_DEVICE,
    SIGNAL_LOST,
    CONNECTING,
    OFFLINE
}

internal fun headerConnectionState(
    connectionStatus: MqttConnectionStatus,
    deviceFreshness: DeviceFreshness
): HeaderConnectionState = when (connectionStatus) {
    MqttConnectionStatus.ONLINE -> when (deviceFreshness) {
        DeviceFreshness.FRESH -> HeaderConnectionState.CONNECTED
        DeviceFreshness.WAITING -> HeaderConnectionState.WAITING_FOR_DEVICE
        DeviceFreshness.STALE -> HeaderConnectionState.SIGNAL_LOST
    }
    MqttConnectionStatus.CONNECTING -> HeaderConnectionState.CONNECTING
    MqttConnectionStatus.OFFLINE -> HeaderConnectionState.OFFLINE
}

@Composable
internal fun DashboardHeader(
    title: String,
    currentTime: String,
    currentDate: String,
    connectionStatus: MqttConnectionStatus,
    deviceFreshness: DeviceFreshness,
    batteryPct: Int?,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val expandedTextLayout = useExpandedTextLayout(LocalDensity.current.fontScale)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$currentDate  ·  $currentTime",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!expandedTextLayout) {
                HeaderSignals(
                    connectionStatus = connectionStatus,
                    deviceFreshness = deviceFreshness,
                    percent = batteryPct,
                    strings = strings
                )
            }
        }
        if (expandedTextLayout) {
            HeaderSignals(
                connectionStatus = connectionStatus,
                deviceFreshness = deviceFreshness,
                percent = batteryPct,
                strings = strings
            )
        }
    }
}

@Composable
private fun HeaderSignals(
    connectionStatus: MqttConnectionStatus,
    deviceFreshness: DeviceFreshness,
    percent: Int?,
    strings: AppStrings
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ConnectionStatus(
            connectionStatus = connectionStatus,
            deviceFreshness = deviceFreshness,
            strings = strings
        )
        if (percent != null) {
            BatteryIndicator(
                percent = percent,
                description = strings.batteryContentDescription.format("$percent%")
            )
        }
    }
}

@Composable
private fun ConnectionStatus(
    connectionStatus: MqttConnectionStatus,
    deviceFreshness: DeviceFreshness,
    strings: AppStrings
) {
    val colors = MaterialTheme.colorScheme
    val (label, color) = when (headerConnectionState(connectionStatus, deviceFreshness)) {
        HeaderConnectionState.CONNECTED -> strings.connectionOnline to colors.tertiary
        HeaderConnectionState.WAITING_FOR_DEVICE -> strings.connectionWaitingForDevice to colors.primary
        HeaderConnectionState.SIGNAL_LOST -> strings.connectionSignalLost to colors.error
        HeaderConnectionState.CONNECTING -> strings.connectionConnecting to colors.primary
        HeaderConnectionState.OFFLINE -> strings.connectionOffline to colors.error
    }
    StatusLabel(
        label = label,
        color = color,
        contentDescription = strings.connectionStatusContentDescription.format(label)
    )
}

@Composable
private fun BatteryIndicator(
    percent: Int,
    description: String,
    modifier: Modifier = Modifier
) {
    val clamped = percent.coerceIn(0, 100)
    val colors = MaterialTheme.colorScheme
    val fillColor = when {
        clamped <= 20 -> colors.error
        clamped <= 45 -> colors.secondary
        else -> colors.tertiary
    }
    val outlineColor = colors.outline
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 23.dp, height = 12.dp)) {
            val bodyWidth = size.width - 3.dp.toPx()
            drawRect(
                color = outlineColor,
                size = Size(bodyWidth, size.height),
                style = Stroke(1.dp.toPx())
            )
            drawRect(
                color = fillColor,
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(
                    (bodyWidth - 4.dp.toPx()) * clamped / 100f,
                    size.height - 4.dp.toPx()
                )
            )
            drawRect(
                color = outlineColor,
                topLeft = Offset(bodyWidth, size.height * 0.3f),
                size = Size(3.dp.toPx(), size.height * 0.4f)
            )
        }
        Text(
            text = "$clamped%",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun DashboardNavigationBar(
    selectedDestination: DashboardDestination,
    strings: AppStrings,
    onSelectDestination: (DashboardDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val showLabels = showNavigationLabels(LocalDensity.current.fontScale)
    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp
    ) {
        DashboardDestination.entries.forEach { destination ->
            val selected = selectedDestination == destination
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectDestination(destination) },
                modifier = Modifier
                    .defaultMinSize(minWidth = 72.dp, minHeight = 56.dp)
                    .semantics {
                        this.selected = selected
                        role = Role.Tab
                        contentDescription = destinationLabel(destination, strings)
                    },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = Color.Transparent,
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                icon = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(2.dp)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                        )
                        Spacer(Modifier.height(4.dp))
                        NavigationGlyph(destination = destination, selected = selected)
                    }
                },
                label = if (showLabels) {
                    {
                        Text(
                            text = destinationLabel(destination, strings),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                } else {
                    null
                },
                alwaysShowLabel = showLabels
            )
        }
    }
}

@Composable
private fun NavigationGlyph(
    destination: DashboardDestination,
    selected: Boolean
) {
    val color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Canvas(modifier = Modifier.size(19.dp)) {
        val stroke = if (selected) 2.2.dp.toPx() else 1.7.dp.toPx()
        when (destination) {
            DashboardDestination.Overview -> {
                drawRect(color, style = Stroke(stroke))
                drawLine(
                    color,
                    Offset(0f, size.height * 0.38f),
                    Offset(size.width, size.height * 0.38f),
                    stroke
                )
                drawLine(
                    color,
                    Offset(size.width * 0.46f, size.height * 0.38f),
                    Offset(size.width * 0.46f, size.height),
                    stroke
                )
            }
            DashboardDestination.History -> {
                val points = listOf(
                    Offset(size.width * 0.06f, size.height * 0.76f),
                    Offset(size.width * 0.34f, size.height * 0.48f),
                    Offset(size.width * 0.62f, size.height * 0.61f),
                    Offset(size.width * 0.94f, size.height * 0.20f)
                )
                points.zipWithNext().forEach { (start, end) ->
                    drawLine(color, start, end, stroke, cap = StrokeCap.Square)
                }
                points.forEach { drawCircle(color, stroke * 0.8f, it) }
            }
            DashboardDestination.Maintenance -> {
                drawCircle(color, style = Stroke(stroke))
                val check = Path().apply {
                    moveTo(size.width * 0.24f, size.height * 0.52f)
                    lineTo(size.width * 0.43f, size.height * 0.70f)
                    lineTo(size.width * 0.77f, size.height * 0.33f)
                }
                drawPath(check, color, style = Stroke(stroke, cap = StrokeCap.Square))
            }
            DashboardDestination.Settings -> {
                listOf(0.22f to 0.34f, 0.50f to 0.68f, 0.78f to 0.46f)
                    .forEach { (y, knob) ->
                        drawLine(
                            color,
                            Offset(size.width * 0.05f, size.height * y),
                            Offset(size.width * 0.95f, size.height * y),
                            stroke
                        )
                        drawCircle(color, stroke * 1.15f, Offset(size.width * knob, size.height * y))
                    }
            }
        }
    }
}

@Composable
internal fun ScreenIntro(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun StatusLabel(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    contentDescription: String = label
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clearAndSetSemantics { this.contentDescription = contentDescription },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(8.dp)) {
            drawRect(color = color, size = size)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
internal fun SectionHeading(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
}
