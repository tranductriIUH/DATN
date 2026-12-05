package com.datn.thungracthongminh.ui.wave

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal const val FLICKER_ANIMATION_DURATION_MILLIS = 1_800
private const val FLICKER_FRAME_COUNT = 12

internal fun refreshRevealHeightPx(
    distanceFraction: Float,
    isRefreshing: Boolean,
    maxPullPx: Float,
    refreshingPx: Float
): Float {
    val progress = distanceFraction.coerceIn(0f, 1f)
    val easedProgress = 1f - (1f - progress) * (1f - progress)
    val pulledHeight = maxPullPx.coerceAtLeast(0f) * easedProgress
    return if (isRefreshing) {
        maxOf(pulledHeight, refreshingPx.coerceAtLeast(0f))
    } else {
        pulledHeight
    }
}

internal fun refreshIndicatorCenterYPx(
    revealHeightPx: Float,
    indicatorDiameterPx: Float,
    bottomPaddingPx: Float
): Float = (
    revealHeightPx - bottomPaddingPx - indicatorDiameterPx / 2f
    ).coerceAtLeast(indicatorDiameterPx / 2f)

internal fun refreshIndicatorAlpha(
    revealHeightPx: Float,
    indicatorDiameterPx: Float,
    bottomPaddingPx: Float
): Float {
    val fullyContainedHeight = indicatorDiameterPx + bottomPaddingPx
    val fadeDistance = indicatorDiameterPx / 2f
    return (
        (revealHeightPx - fullyContainedHeight) / fadeDistance
        ).coerceIn(0f, 1f)
}

/** Returns whether a Flicker dot has an illuminated overlay in its 12-frame SVG cycle. */
internal fun flickerDotIsOn(row: Int, column: Int, frame: Int): Boolean {
    val pattern = when (row to column) {
        0 to 4 -> "000001100000"
        1 to 2, 1 to 4 -> "000011110000"
        2 to 0, 2 to 2, 2 to 4 -> "000111111000"
        3 to 0, 3 to 1, 3 to 2, 3 to 3, 3 to 4 -> "001111111100"
        4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4 -> "011111111110"
        else -> return false
    }
    return pattern[frame.mod(pattern.length)] == '1'
}

internal fun refreshContentBlurDp(
    pullProgress: Float,
    maxBlurDp: Float
): Float = pullProgress.coerceIn(0f, 1f) * maxBlurDp.coerceAtLeast(0f)

internal fun refreshProgressTrackWidthPx(
    trackWidthPx: Float,
    pullProgress: Float
): Float = trackWidthPx.coerceAtLeast(0f) * pullProgress.coerceIn(0f, 1f)

internal fun flickerAnimationFrame(
    cycleProgress: Float,
    isRefreshing: Boolean
): Int {
    if (!isRefreshing) return 0
    return (cycleProgress.coerceIn(0f, 1f) * FLICKER_FRAME_COUNT)
        .toInt()
        .coerceAtMost(FLICKER_FRAME_COUNT - 1)
}

@Stable
private class SmoothPullToRefreshState : PullToRefreshState {
    private val progress = Animatable(0f)

    override val distanceFraction: Float
        get() = progress.value

    override val isAnimating: Boolean
        get() = progress.isRunning

    override suspend fun animateToThreshold() {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = 260f
            )
        )
    }

    override suspend fun animateToHidden() {
        progress.animateTo(
            targetValue = 0f,
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = 230f
            )
        )
    }

    override suspend fun snapTo(targetValue: Float) {
        progress.snapTo(targetValue)
    }
}

@Composable
private fun rememberSmoothPullToRefreshState(): PullToRefreshState =
    remember { SmoothPullToRefreshState() }

@Composable
internal fun WavePullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val state = rememberSmoothPullToRefreshState()
    val density = LocalDensity.current
    val maxPullPx = with(density) { 132.dp.toPx() }
    val refreshingPx = with(density) { 104.dp.toPx() }
    val targetPullProgress = if (isRefreshing) {
        maxOf(state.distanceFraction, 1f)
    } else {
        state.distanceFraction
    }
    val visualPullProgress by animateFloatAsState(
        targetValue = targetPullProgress,
        animationSpec = spring(
            dampingRatio = 0.80f,
            stiffness = 720f
        ),
        label = "refresh-visual-progress"
    )
    val revealHeightPx = refreshRevealHeightPx(
        distanceFraction = visualPullProgress,
        isRefreshing = isRefreshing,
        maxPullPx = maxPullPx,
        refreshingPx = refreshingPx
    )
    val contentBlurRadius = refreshContentBlurDp(
        pullProgress = visualPullProgress,
        maxBlurDp = 4f
    ).dp

    Box(
        modifier = modifier.pullToRefresh(
            isRefreshing = isRefreshing,
            state = state,
            enabled = enabled,
            onRefresh = onRefresh
        )
    ) {
        WaveRefreshHeader(
            isRefreshing = isRefreshing,
            description = description,
            revealHeightPx = revealHeightPx,
            pullProgress = visualPullProgress,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset {
                    IntOffset(
                        x = 0,
                        y = revealHeightPx.roundToInt()
                    )
                }
                .then(
                    if (contentBlurRadius.value > 0.01f) {
                        Modifier.blur(
                            radius = contentBlurRadius,
                            edgeTreatment = BlurredEdgeTreatment.Rectangle
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            content()
        }
    }
}

@Composable
private fun WaveRefreshHeader(
    isRefreshing: Boolean,
    description: String,
    revealHeightPx: Float,
    pullProgress: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val animationCycleProgress = if (isRefreshing && revealHeightPx > 0f) {
        val transition = rememberInfiniteTransition(label = "refresh-flicker")
        val cycleProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(FLICKER_ANIMATION_DURATION_MILLIS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "refresh-flicker-cycle"
        )
        cycleProgress
    } else {
        0f
    }
    val colors = MaterialTheme.colorScheme
    val graphite = colors.onSurface
    val champagne = colors.primary
    val platinum = colors.outlineVariant
    val indicatorProgress = pullProgress.coerceIn(0f, 1f)
    val revealHeight = with(density) { revealHeightPx.toDp() }
    val indicatorDiameterPx = with(density) { 48.dp.toPx() }
    val bottomPaddingPx = with(density) { 10.dp.toPx() }
    val indicatorCenterY = refreshIndicatorCenterYPx(
        revealHeightPx = revealHeightPx,
        indicatorDiameterPx = indicatorDiameterPx,
        bottomPaddingPx = bottomPaddingPx
    )
    val indicatorAlpha = refreshIndicatorAlpha(
        revealHeightPx = revealHeightPx,
        indicatorDiameterPx = indicatorDiameterPx,
        bottomPaddingPx = bottomPaddingPx
    )

    Canvas(
        modifier = modifier
            .semantics { contentDescription = description }
            .height(revealHeight)
    ) {
        if (size.height <= 0f) return@Canvas

        if (indicatorAlpha <= 0f) return@Canvas

        val center = Offset(size.width / 2f, indicatorCenterY)
        val animationFrame = flickerAnimationFrame(animationCycleProgress, isRefreshing)
        val railHalfWidth = minOf(54.dp.toPx(), size.width * 0.32f)
        // Keep the 2 dp rail inside a 104 dp header while clearing the 30-unit grid.
        val railY = minOf(
            center.y + indicatorDiameterPx * 0.62f,
            size.height - 1.dp.toPx()
        )
        val railStartX = center.x - railHalfWidth
        val activeRailWidth = refreshProgressTrackWidthPx(
            trackWidthPx = railHalfWidth * 2f,
            pullProgress = indicatorProgress
        )

        drawLine(
            color = platinum.copy(alpha = indicatorAlpha * 0.82f),
            start = Offset(railStartX, railY),
            end = Offset(railStartX + railHalfWidth * 2f, railY),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            color = champagne.copy(alpha = indicatorAlpha),
            start = Offset(railStartX, railY),
            end = Offset(railStartX + activeRailWidth, railY),
            strokeWidth = 2.dp.toPx()
        )

        // SVG viewBox is 30 × 30: centres are 3 + 6n and dot radius is 2.
        val svgUnit = indicatorDiameterPx / 30f
        val dotRadius = svgUnit * 2f
        for (row in 0 until 5) {
            for (column in 0 until 5) {
                val dotCenter = Offset(
                    x = center.x + (3f + column * 6f - 15f) * svgUnit,
                    y = center.y + (3f + row * 6f - 15f) * svgUnit
                )
                drawCircle(
                    color = platinum.copy(alpha = indicatorAlpha * 0.72f),
                    radius = dotRadius,
                    center = dotCenter
                )
                if (flickerDotIsOn(row, column, animationFrame)) {
                    drawCircle(
                        color = if (isRefreshing) champagne else graphite,
                        alpha = indicatorAlpha * (0.32f + indicatorProgress * 0.68f),
                        radius = dotRadius,
                        center = dotCenter
                    )
                }
            }
        }
    }
}
