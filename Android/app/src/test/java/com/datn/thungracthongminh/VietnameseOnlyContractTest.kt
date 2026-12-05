package com.datn.thungracthongminh

import com.datn.thungracthongminh.data.local.TelemetryEntity
import com.datn.thungracthongminh.domain.PredictionEngine
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VietnameseOnlyContractTest {
    @Test
    fun productionHasNoLanguageSwitchingSurface() {
        val strings = projectSource("util/Strings.kt")
        val viewModel = projectSource("viewmodel/DashboardViewModel.kt")
        val dashboard = projectSource("ui/screen/DashboardScreen.kt")
        val settings = projectSource("ui/screen/SettingsPage.kt")
        val notifications = projectSource("service/NotificationHelper.kt")
        val widget = projectSource("widget/BinWidgetProvider.kt")

        assertFalse(strings.contains("AppLocale"))
        assertFalse(strings.contains("val en ="))
        assertFalse(strings.contains("fun forLocale"))
        assertFalse(viewModel.contains("LocaleManager"))
        assertFalse(viewModel.contains("toggleLanguage"))
        assertFalse(dashboard.contains("activeLocale"))
        assertFalse(dashboard.contains("onToggleLanguage"))
        assertFalse(settings.contains("AppLocale"))
        assertFalse(settings.contains("strings.language"))
        assertFalse(settings.contains("strings.uiScaleDescription"))
        assertFalse(settings.contains("SettingsGroup(title = strings.dndSetting)"))
        assertFalse(settings.contains("strings.dndHoursLabel"))
        assertTrue(settings.contains("Chế độ ban đêm (22h00 - 6h00)"))
        assertFalse(notifications.contains("LocaleManager"))
        assertFalse(widget.contains("LocaleManager"))
        assertFalse(
            File("app/src/main/java/com/datn/thungracthongminh/util/LocaleManager.kt").exists() ||
                File("src/main/java/com/datn/thungracthongminh/util/LocaleManager.kt").exists()
        )
    }

    @Test
    fun forecastApiIsVietnameseOnly() {
        val method = PredictionEngine::class.java.declaredMethods.single {
            it.name == "calculateFillForecast"
        }

        assertEquals(1, method.parameterCount)
    }

    @Test
    fun forecastUsesVietnameseTimeUnits() {
        val forecast = PredictionEngine.calculateFillForecast(
            listOf(
                telemetry(timestamp = 0L, fillPct = 50f),
                telemetry(timestamp = 3_600_000L, fillPct = 60f)
            )
        )

        assertEquals("~3h 0p", forecast)
    }

    private fun telemetry(timestamp: Long, fillPct: Float) = TelemetryEntity(
        timestamp = timestamp,
        fillPct = fillPct,
        weightG = 0f,
        distanceCm = 0f,
        lidState = "closed",
        stuck = false,
        binFull = false
    )

    private fun projectSource(relativePath: String): String {
        val candidates = listOf(
            File("app/src/main/java/com/datn/thungracthongminh/$relativePath"),
            File("src/main/java/com/datn/thungracthongminh/$relativePath")
        )
        return candidates.first(File::exists).readText()
    }
}
