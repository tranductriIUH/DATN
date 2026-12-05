package com.datn.thungracthongminh.ui.wave

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

internal enum class WaveGaugeShape {
    BIN,
    CIRCLE
}

internal fun normalizedWaveLevel(percent: Float?): Float =
    ((percent ?: 0f).coerceIn(0f, 100f)) / 100f

internal fun waveSurfaceTiltPx(normalizedGravityX: Float, widthPx: Float): Float =
    normalizedGravityX.coerceIn(-1f, 1f) * widthPx * 0.10f

@Composable
internal fun MotionWaveGauge(
    percent: Float?,
    label: String,
    status: String,
    color: Color,
    modifier: Modifier = Modifier,
    shape: WaveGaugeShape = WaveGaugeShape.CIRCLE,
    showStatus: Boolean = true
) {
    val motionTilt = rememberGravityTilt()
    val transition = rememberInfiniteTransition(label = "wave-phase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (PI * 2f).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave-shift"
    )
    val progress = normalizedWaveLevel(percent)
    val outlineColor = MaterialTheme.colorScheme.outline
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant
    val textColor = MaterialTheme.colorScheme.onSurface
    val description = "$label: ${percent?.toInt()?.let { "$it%" } ?: "--"}, $status"

    Box(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = description
            progressBarRangeInfo = if (percent == null) {
                ProgressBarRangeInfo.Indeterminate
            } else {
                ProgressBarRangeInfo(
                    current = percent.coerceIn(0f, 100f),
                    range = 0f..100f
                )
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawMotionWave(
                progress = progress,
                phase = phase,
                normalizedTilt = motionTilt,
                waveColor = color,
                backgroundColor = backgroundColor,
                outlineColor = outlineColor,
                shape = shape
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = percent?.toInt()?.let { "$it%" } ?: "--",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (shape == WaveGaugeShape.CIRCLE) 46.sp else 34.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                textAlign = TextAlign.Center
            )
            if (showStatus) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = textColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun rememberGravityTilt(): Float {
    val context = LocalContext.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val gravitySensor = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_GRAVITY)
    }
    var tilt by remember { mutableFloatStateOf(0f) }

    DisposableEffect(sensorManager, gravitySensor) {
        if (gravitySensor == null) {
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val measuredTilt = (
                        event.values[0] / SensorManager.GRAVITY_EARTH
                        ).coerceIn(-1f, 1f)
                    tilt = tilt * 0.82f + measuredTilt * 0.18f
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(
                listener,
                gravitySensor,
                SensorManager.SENSOR_DELAY_UI
            )
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    return tilt
}

private fun DrawScope.drawMotionWave(
    progress: Float,
    phase: Float,
    normalizedTilt: Float,
    waveColor: Color,
    backgroundColor: Color,
    outlineColor: Color,
    shape: WaveGaugeShape
) {
    val borderWidth = 3.dp.toPx()
    val gaugeRect = when (shape) {
        WaveGaugeShape.BIN -> Rect(
            left = size.width * 0.17f,
            top = size.height * 0.15f,
            right = size.width * 0.83f,
            bottom = size.height * 0.93f
        )

        WaveGaugeShape.CIRCLE -> {
            val diameter = minOf(size.width, size.height) - borderWidth * 2f
            Rect(
                left = (size.width - diameter) / 2f,
                top = (size.height - diameter) / 2f,
                right = (size.width + diameter) / 2f,
                bottom = (size.height + diameter) / 2f
            )
        }
    }
    val clip = Path().apply {
        when (shape) {
            WaveGaugeShape.BIN -> addRoundRect(
                RoundRect(
                    rect = gaugeRect,
                    cornerRadius = CornerRadius(15.dp.toPx())
                )
            )

            WaveGaugeShape.CIRCLE -> addOval(gaugeRect)
        }
    }

    clipPath(clip) {
        drawRect(
            color = backgroundColor,
            topLeft = gaugeRect.topLeft,
            size = gaugeRect.size
        )
        if (progress > 0f) {
            drawWaveLayer(
                rect = gaugeRect,
                progress = progress,
                phase = phase + 1.15f,
                normalizedTilt = normalizedTilt,
                amplitudePx = gaugeRect.height * 0.028f,
                color = waveColor.copy(alpha = 0.38f)
            )
            drawWaveLayer(
                rect = gaugeRect,
                progress = progress,
                phase = phase,
                normalizedTilt = normalizedTilt,
                amplitudePx = gaugeRect.height * 0.042f,
                color = waveColor.copy(alpha = 0.78f)
            )
        }
    }

    when (shape) {
        WaveGaugeShape.BIN -> {
            drawRoundRect(
                color = outlineColor,
                topLeft = gaugeRect.topLeft,
                size = gaugeRect.size,
                cornerRadius = CornerRadius(15.dp.toPx()),
                style = Stroke(width = borderWidth)
            )
            drawLine(
                color = outlineColor,
                start = Offset(size.width * 0.10f, gaugeRect.top),
                end = Offset(size.width * 0.90f, gaugeRect.top),
                strokeWidth = borderWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = outlineColor,
                start = Offset(size.width * 0.39f, size.height * 0.07f),
                end = Offset(size.width * 0.61f, size.height * 0.07f),
                strokeWidth = borderWidth,
                cap = StrokeCap.Round
            )
        }

        WaveGaugeShape.CIRCLE -> drawCircle(
            color = outlineColor,
            radius = gaugeRect.width / 2f,
            center = gaugeRect.center,
            style = Stroke(width = borderWidth)
        )
    }
}

private fun DrawScope.drawWaveLayer(
    rect: Rect,
    progress: Float,
    phase: Float,
    normalizedTilt: Float,
    amplitudePx: Float,
    color: Color
) {
    val baseY = rect.bottom - rect.height * progress
    val tiltPx = waveSurfaceTiltPx(normalizedTilt, rect.width)
    val path = Path().apply {
        moveTo(rect.left, rect.bottom)
        lineTo(rect.left, baseY - tiltPx)
        val steps = 48
        for (index in 0..steps) {
            val fraction = index / steps.toFloat()
            val x = rect.left + rect.width * fraction
            val slope = (fraction - 0.5f) * 2f * tiltPx
            val y = baseY + slope + sin(fraction * PI.toFloat() * 2.2f + phase) * amplitudePx
            lineTo(x, y)
        }
        lineTo(rect.right, rect.bottom)
        close()
    }
    drawPath(path = path, color = color)
}
