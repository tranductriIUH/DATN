package com.datn.thungracthongminh

import com.datn.thungracthongminh.ui.wave.normalizedWaveLevel
import com.datn.thungracthongminh.ui.wave.FLICKER_ANIMATION_DURATION_MILLIS
import com.datn.thungracthongminh.ui.wave.flickerAnimationFrame
import com.datn.thungracthongminh.ui.wave.refreshContentBlurDp
import com.datn.thungracthongminh.ui.wave.refreshIndicatorAlpha
import com.datn.thungracthongminh.ui.wave.refreshIndicatorCenterYPx
import com.datn.thungracthongminh.ui.wave.refreshProgressTrackWidthPx
import com.datn.thungracthongminh.ui.wave.flickerDotIsOn
import com.datn.thungracthongminh.ui.wave.refreshRevealHeightPx
import com.datn.thungracthongminh.ui.wave.waveSurfaceTiltPx
import org.junit.Assert.assertEquals
import org.junit.Test

class WaveMathTest {
    @Test
    fun waveLevelClampsMissingAndOutOfRangePercentages() {
        assertEquals(0f, normalizedWaveLevel(null), 0.001f)
        assertEquals(0f, normalizedWaveLevel(-20f), 0.001f)
        assertEquals(0.42f, normalizedWaveLevel(42f), 0.001f)
        assertEquals(1f, normalizedWaveLevel(130f), 0.001f)
    }

    @Test
    fun deviceTiltIsBoundedToKeepWaveReadable() {
        assertEquals(-24f, waveSurfaceTiltPx(-1f, 240f), 0.001f)
        assertEquals(0f, waveSurfaceTiltPx(0f, 240f), 0.001f)
        assertEquals(24f, waveSurfaceTiltPx(1f, 240f), 0.001f)
        assertEquals(24f, waveSurfaceTiltPx(4f, 240f), 0.001f)
    }

    @Test
    fun refreshRevealPushesContentBelowTheWaveInsteadOfOverlayingIt() {
        assertEquals(
            0f,
            refreshRevealHeightPx(
                distanceFraction = 0f,
                isRefreshing = false,
                maxPullPx = 180f,
                refreshingPx = 104f
            ),
            0.001f
        )
        assertEquals(
            180f,
            refreshRevealHeightPx(
                distanceFraction = 1f,
                isRefreshing = false,
                maxPullPx = 180f,
                refreshingPx = 104f
            ),
            0.001f
        )
        assertEquals(
            104f,
            refreshRevealHeightPx(
                distanceFraction = 0f,
                isRefreshing = true,
                maxPullPx = 180f,
                refreshingPx = 104f
            ),
            0.001f
        )
    }

    @Test
    fun refreshTransitionKeepsTheUsersPulledPositionContinuous() {
        val pulledHeight = refreshRevealHeightPx(
            distanceFraction = 1f,
            isRefreshing = false,
            maxPullPx = 180f,
            refreshingPx = 104f
        )
        val refreshingHeight = refreshRevealHeightPx(
            distanceFraction = 1f,
            isRefreshing = true,
            maxPullPx = 180f,
            refreshingPx = 104f
        )

        assertEquals(180f, pulledHeight, 0.001f)
        assertEquals(pulledHeight, refreshingHeight, 0.001f)
    }

    @Test
    fun visibleRefreshIndicatorStaysInsideTheRevealedHeader() {
        val revealHeight = 104f
        val indicatorDiameter = 48f
        val centerY = refreshIndicatorCenterYPx(
            revealHeightPx = revealHeight,
            indicatorDiameterPx = indicatorDiameter,
            bottomPaddingPx = 10f
        )

        assertEquals(70f, centerY, 0.001f)
        assertEquals(true, centerY + indicatorDiameter / 2f <= revealHeight)
        assertEquals(
            0f,
            refreshIndicatorAlpha(
                revealHeightPx = 50f,
                indicatorDiameterPx = indicatorDiameter,
                bottomPaddingPx = 10f
            ),
            0.001f
        )
        assertEquals(
            1f,
            refreshIndicatorAlpha(
                revealHeightPx = 82f,
                indicatorDiameterPx = indicatorDiameter,
                bottomPaddingPx = 10f
            ),
            0.001f
        )
    }

    @Test
    fun flickerDotsFollowTheExportedFiveByFiveSvgPatterns() {
        val patterns = mapOf(
            0 to 4 to "000001100000",
            1 to 2 to "000011110000",
            1 to 4 to "000011110000",
            2 to 0 to "000111111000",
            2 to 2 to "000111111000",
            2 to 4 to "000111111000",
            3 to 0 to "001111111100",
            3 to 1 to "001111111100",
            3 to 2 to "001111111100",
            3 to 3 to "001111111100",
            3 to 4 to "001111111100",
            4 to 0 to "011111111110",
            4 to 1 to "011111111110",
            4 to 2 to "011111111110",
            4 to 3 to "011111111110",
            4 to 4 to "011111111110"
        )

        for (row in 0 until 5) {
            for (column in 0 until 5) {
                val pattern = patterns[row to column] ?: "000000000000"
                for (frame in pattern.indices) {
                    assertEquals(
                        "row=$row, column=$column, frame=$frame",
                        pattern[frame] == '1',
                        flickerDotIsOn(row, column, frame)
                    )
                }
            }
        }

        assertEquals(false, flickerDotIsOn(row = 5, column = 0, frame = 0))

        assertEquals(0f, refreshContentBlurDp(0f, 4f), 0.001f)
        assertEquals(2f, refreshContentBlurDp(0.5f, 4f), 0.001f)
        assertEquals(4f, refreshContentBlurDp(1f, 4f), 0.001f)
        assertEquals(4f, refreshContentBlurDp(2f, 4f), 0.001f)
    }

    @Test
    fun refreshProgressRailShowsClampedDragProgress() {
        assertEquals(0f, refreshProgressTrackWidthPx(96f, -0.25f), 0.001f)
        assertEquals(48f, refreshProgressTrackWidthPx(96f, 0.5f), 0.001f)
        assertEquals(96f, refreshProgressTrackWidthPx(96f, 1.5f), 0.001f)
        assertEquals(0f, refreshProgressTrackWidthPx(-96f, 1f), 0.001f)
    }

    @Test
    fun flickerAnimationIsStaticUntilRefreshingThenUsesTheFullEighteenHundredMillisecondCycle() {
        assertEquals(1_800, FLICKER_ANIMATION_DURATION_MILLIS)
        assertEquals(0, flickerAnimationFrame(cycleProgress = 0.8f, isRefreshing = false))
        assertEquals(0, flickerAnimationFrame(cycleProgress = 0f, isRefreshing = true))
        assertEquals(1, flickerAnimationFrame(cycleProgress = 1f / 12f, isRefreshing = true))
        assertEquals(6, flickerAnimationFrame(cycleProgress = 0.5f, isRefreshing = true))
        assertEquals(11, flickerAnimationFrame(cycleProgress = 1f, isRefreshing = true))
    }

}
