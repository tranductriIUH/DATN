package com.datn.thungracthongminh

import com.datn.thungracthongminh.ui.screen.maintenanceSheetProgress
import org.junit.Assert.assertEquals
import org.junit.Test

class MaintenanceMotionTest {
    @Test
    fun sheetProgressFollowsThePhysicalSheetOffsetWithoutVisualBlur() {
        assertEquals(
            0f,
            maintenanceSheetProgress(
                sheetOffsetPx = 900f,
                containerHeightPx = 1_000f,
                peekHeightPx = 100f
            ),
            0.001f
        )
        assertEquals(
            1f,
            maintenanceSheetProgress(
                sheetOffsetPx = 0f,
                containerHeightPx = 1_000f,
                peekHeightPx = 100f
            ),
            0.001f
        )
        assertEquals(
            0.875f,
            maintenanceSheetProgress(
                sheetOffsetPx = 450f,
                containerHeightPx = 1_000f,
                peekHeightPx = 100f
            ),
            0.001f
        )
    }
}
