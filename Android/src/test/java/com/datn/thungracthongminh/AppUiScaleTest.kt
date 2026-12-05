package com.datn.thungracthongminh

import com.datn.thungracthongminh.util.AppUiScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppUiScaleTest {
    @Test
    fun storedScaleRestoresKnownValuesAndFallsBackToDefault() {
        assertEquals(AppUiScale.SMALL, AppUiScale.fromStorage("small"))
        assertEquals(AppUiScale.DEFAULT, AppUiScale.fromStorage("default"))
        assertEquals(AppUiScale.LARGE, AppUiScale.fromStorage("large"))
        assertEquals(AppUiScale.LARGE, AppUiScale.fromStorage("unexpected"))
    }

    @Test
    fun scaleFactorsIncreaseInDisplayOrder() {
        assertTrue(AppUiScale.SMALL.factor >= 1f)
        assertTrue(AppUiScale.SMALL.factor < AppUiScale.DEFAULT.factor)
        assertTrue(AppUiScale.DEFAULT.factor < AppUiScale.LARGE.factor)
    }
}
