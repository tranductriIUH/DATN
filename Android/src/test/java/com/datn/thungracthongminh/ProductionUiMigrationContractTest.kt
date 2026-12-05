package com.datn.thungracthongminh

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductionUiMigrationContractTest {
    @Test
    fun productionUsesTheApprovedSmartBinApplianceSystem() {
        val dashboard = screenSource("DashboardScreen.kt")
        val components = screenSource("DashboardComponents.kt")
        val history = screenSource("HistoryPage.kt")
        val maintenance = screenSource("MaintenancePage.kt")
        val overview = screenSource("OverviewPage.kt")
        val colors = projectSource("ui/theme/Color.kt")
        val theme = projectSource("ui/theme/Theme.kt")

        assertTrue(dashboard.contains("DashboardNavigationBar"))
        assertTrue(dashboard.contains("DashboardDestination.History"))
        assertTrue(dashboard.contains("Alignment.BottomCenter"))
        assertFalse(dashboard.contains("bottomBar ="))
        assertTrue(components.contains("NavigationBarItem"))
        assertTrue(components.contains("DashboardDestination.entries"))
        assertTrue(components.contains("indicatorColor = Color.Transparent"))
        assertFalse(components.contains("GlassNavigationBar"))
        assertFalse(components.contains("LiquidNavigationIndicator"))
        assertTrue(history.contains("HistoryCloseButtonBottomClearance = 128.dp"))
        assertFalse(maintenance.contains("GlassHistoryLayer"))
        assertTrue(maintenance.contains("sheetPeekHeight = 58.dp"))
        assertTrue(colors.contains("InstrumentDarkPrimary"))
        assertTrue(colors.contains("0xFFFFB59C"))
        assertFalse(colors.contains("Titanium"))
        assertTrue(theme.contains("lightColorScheme"))
        assertTrue(theme.contains("darkColorScheme"))
        assertTrue(theme.contains("Smart Bin Cutaway / Appliance Control"))
        assertTrue(overview.contains("BinCutaway"))
        assertTrue(maintenance.contains("DeviceDetailList"))
        assertFalse(maintenance.contains("DeviceServiceDiagram"))
        assertFalse(overview.contains("CapacityRail"))
        assertFalse(components.contains("SectionLabel"))
    }

    @Test
    fun productionServicesAndRealDataRemainConnected() {
        val activity = projectSource("MainActivity.kt")
        val viewModel = projectSource("viewmodel/DashboardViewModel.kt")
        val dashboard = screenSource("DashboardScreen.kt")
        val refresh = projectSource("ui/wave/WavePullToRefresh.kt")
        val manifest = sequenceOf(
            File("app/src/main/AndroidManifest.xml"),
            File("src/main/AndroidManifest.xml")
        ).first(File::exists).readText()

        assertTrue(activity.contains("MqttForegroundService"))
        assertTrue(activity.contains("NotificationHelper"))
        assertTrue(activity.contains("themeMode"))
        assertTrue(viewModel.contains("mqttManager: MqttManager"))
        assertTrue(viewModel.contains("val themeMode"))
        assertFalse(viewModel.contains("UiOnlyDemoData"))
        assertTrue(dashboard.contains("!maintenanceSheetRaised"))
        assertTrue(dashboard.contains("onSheetRaisedChange = { maintenanceSheetRaised = it }"))
        assertTrue(refresh.contains("FLICKER_ANIMATION_DURATION_MILLIS = 1_800"))
        assertTrue(refresh.contains("FLICKER_FRAME_COUNT = 12"))
        assertTrue(manifest.contains("android.permission.INTERNET"))
        assertTrue(manifest.contains("MqttForegroundService"))
    }

    private fun screenSource(fileName: String): String = sequenceOf(
        File("app/src/main/java/com/datn/thungracthongminh/ui/screen/$fileName"),
        File("src/main/java/com/datn/thungracthongminh/ui/screen/$fileName")
    ).first(File::exists).readText()

    private fun projectSource(relativePath: String): String = sequenceOf(
        File("app/src/main/java/com/datn/thungracthongminh/$relativePath"),
        File("src/main/java/com/datn/thungracthongminh/$relativePath")
    ).first(File::exists).readText()
}
