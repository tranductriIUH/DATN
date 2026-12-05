package com.datn.thungracthongminh

import com.datn.thungracthongminh.ui.theme.AppThemeMode
import com.datn.thungracthongminh.util.Strings
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardUiContractTest {
    @Test
    fun themePreferenceHasStableStorageValues() {
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorage("light"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromStorage("dark"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromStorage("unknown"))
    }

    @Test
    fun vietnameseUiContractKeepsTheMainAppFeatureLanguage() {
        val strings = Strings.vi

        assertEquals("Thùng rác thông minh", strings.appTitle)
        assertEquals("Tổng quan", strings.overviewTab)
        assertEquals("Lịch sử", strings.historyTab)
        assertEquals("Bảo trì", strings.maintenanceTab)
        assertEquals("Cài đặt", strings.settingsTab)
        assertEquals("Mức rác", strings.fillPercentTitle)
        assertEquals("Khối lượng", strings.weightTitle)
        assertEquals("Tự chẩn đoán", strings.selfTestTitle)
    }

    @Test
    fun shellUsesFourEqualMaterialDestinations() {
        val dashboard = source("DashboardScreen.kt")
        val components = source("DashboardComponents.kt")

        assertTrue(dashboard.contains("AnimatedContent"))
        assertTrue(dashboard.contains("DashboardDestination.Overview"))
        assertTrue(dashboard.contains("DashboardDestination.History"))
        assertTrue(dashboard.contains("DashboardDestination.Maintenance"))
        assertTrue(dashboard.contains("DashboardDestination.Settings"))
        assertTrue(dashboard.contains("DashboardNavigationBar"))
        assertFalse(dashboard.contains("GlassNavigationBar("))
        assertTrue(components.contains("NavigationBarItem"))
        assertTrue(components.contains("DashboardDestination.entries"))
        assertTrue(components.contains("indicatorColor = Color.Transparent"))
        assertTrue(components.contains("defaultMinSize(minWidth = 72.dp, minHeight = 56.dp)"))
        assertFalse(components.contains("LiquidNavigationIndicator"))
        assertFalse(components.contains("detectDragGestures"))
        assertFalse(components.contains("spring("))
        assertTrue(dashboard.contains("Alignment.BottomCenter"))
        assertTrue(dashboard.contains("innerPadding.calculateTopPadding()"))
        assertFalse(dashboard.contains("bottomBar ="))
    }

    @Test
    fun overviewUsesAProductDerivedBinCutaway() {
        val overview = source("OverviewPage.kt")

        assertTrue(overview.contains("BinInstrument"))
        assertTrue(overview.contains("BinCutaway"))
        assertTrue(overview.contains("ProgressBarRangeInfo"))
        assertTrue(overview.contains("progressBarRangeInfo"))
        assertTrue(overview.contains("LatestDataLedger"))
        assertTrue(overview.contains("LatestDataRow"))
        assertTrue(overview.contains("todayHistoryEntries"))
        assertTrue(overview.contains("DailyHistoryChart"))
        assertTrue(overview.contains("showWeight = false"))
        assertFalse(overview.contains("DestinationAction"))
        assertTrue(overview.contains("InlineWarning"))
        assertTrue(overview.contains("LevelMarker"))
        assertTrue(overview.contains("label = \"25\""))
        assertTrue(overview.contains("label = \"50\""))
        assertTrue(overview.contains("label = \"75\""))
        assertFalse(overview.contains("strings.lidTitle"))
        assertFalse(overview.contains("strings.hardwareDetailsTitle"))
        assertFalse(overview.contains("strings.waitingForData"))
        assertFalse(overview.contains("MqttConnectionStatus"))
        assertFalse(overview.contains("connectionStatus == MqttConnectionStatus"))
        assertFalse(overview.contains("CapacityRail"))
        assertFalse(overview.contains("LedgerRow"))
        assertFalse(overview.contains("TelemetrySummary"))
        assertFalse(overview.contains("SectionLabel"))
        assertFalse(overview.contains("PrimaryMetricHero"))
        assertFalse(overview.contains("AnimatedSmartBin"))
        assertFalse(overview.contains("RoundedCornerShape(20.dp)"))
        assertFalse(overview.contains("HistoryPanel("))
        assertTrue(
            overview.indexOf("BinInstrument(") <
                overview.indexOf("LatestDataLedger(")
        )
    }

    @Test
    fun historyIsTopLevelAndChartedByDay() {
        val history = source("HistoryPage.kt")
        val dashboard = source("DashboardScreen.kt")

        assertTrue(dashboard.contains("DashboardDestination.History -> HistoryPanel"))
        assertFalse(history.contains("HistoryDetailList"))
        assertTrue(history.contains("DailyHistoryChart"))
        assertTrue(history.contains("showWeight = true"))
        assertTrue(history.contains("WasteTrendRows"))
        assertFalse(history.contains("ChartPlot("))
        assertFalse(history.contains("ChartLineKey("))
        assertTrue(history.contains("HistoryBottomBar"))
        assertTrue(history.contains("if (onClose != null)"))
        assertTrue(history.contains("CalendarGlyph"))
        assertTrue(history.contains("SelectableDates"))
        assertTrue(history.contains("historyAxisScale"))
        assertTrue(history.contains("strings.closeHistoryAction"))
        assertFalse(history.contains("ScreenIntro"))
        assertFalse(history.contains("SectionLabel"))
        assertFalse(history.contains("PageHeader"))
        assertFalse(history.contains("AppCard(modifier = Modifier.fillMaxWidth())"))
        assertFalse(history.contains("strings.historyDetailTitle"))
        assertFalse(history.contains("strings.trendTitle"))
        assertFalse(history.contains("strings.noHistoryForDate"))
        assertFalse(history.contains("entry.lidState"))
    }

    @Test
    fun chartBlendsIntoOverviewAndKeepsHistoryGrouped() {
        val history = source("HistoryPage.kt")

        assertTrue(history.contains("val containerColor = if (showWeight)"))
        assertTrue(history.contains("MaterialTheme.colorScheme.background"))
        assertTrue(history.contains("val contentPadding = if (showWeight) 16.dp else 0.dp"))
        assertFalse(history.contains("fun stackChartHeader"))
        assertTrue(
            history.contains(
                "val timeColumnWidth = if (expandedTextLayout) 88.dp else 72.dp"
            )
        )
    }

    @Test
    fun maintenanceUnifiesHealthChecksAndHidesLogsInSheet() {
        val maintenance = source("MaintenancePage.kt")

        assertTrue(maintenance.contains("BottomSheetScaffold"))
        assertTrue(maintenance.contains("sheetPeekHeight = 58.dp"))
        assertTrue(maintenance.contains("sheetContainerColor = MaterialTheme.colorScheme.surface"))
        assertTrue(maintenance.contains("maintenanceSheetProgress"))
        assertFalse(maintenance.contains("GlassHistoryLayer"))
        assertFalse(maintenance.contains("BlurredEdgeTreatment"))
        assertFalse(maintenance.contains("Brush.verticalGradient"))
        assertFalse(maintenance.contains("CircleShape"))
        assertTrue(maintenance.contains("Modifier.weight(1f)"))
        assertTrue(maintenance.contains("ApplianceServicePanel"))
        assertTrue(maintenance.contains("DeviceDetailList"))
        assertTrue(maintenance.contains("HardwareParameterLine"))
        assertTrue(maintenance.contains("maintenanceParameterLabel"))
        assertFalse(maintenance.contains("DeviceServiceDiagram"))
        assertFalse(maintenance.contains("text = parameter.value"))
        assertFalse(maintenance.contains("IntegratedHealthControl"))
        assertFalse(maintenance.contains("UnifiedHealthFrame"))
        assertFalse(maintenance.contains("SectionLabel"))
        assertTrue(maintenance.contains("MaintenanceHistorySheet"))
        assertTrue(maintenance.contains("expandedEntryId"))
        assertTrue(maintenance.contains("MaintenanceLogRow("))
        assertTrue(maintenance.contains("expanded = entry.id == expandedEntryId"))
        assertTrue(maintenance.contains("maintenanceResultCount(entry.resultSummary)"))
        assertTrue(maintenance.contains("if (expanded)"))
        assertFalse(maintenance.contains("SelfTestActionCard"))
        assertFalse(maintenance.contains("HardwareParametersCard"))
    }

    @Test
    fun maintenanceAdaptsTechnicalStreamSampleWithoutChangingItsWiring() {
        val maintenance = source("MaintenancePage.kt")
        val strings = projectSource("util/Strings.kt")

        assertFalse(strings.contains("diagnosticStreamTitle"))
        assertFalse(strings.contains("diagnosticStreamDescription"))
        assertTrue(strings.contains("currentFeedbackTitle"))
        assertTrue(maintenance.contains("SelfDiagnosticSummary"))
        assertTrue(maintenance.contains("MaintenanceStatusReadout"))
        assertTrue(maintenance.contains("SectionHeading(title = strings.currentFeedbackTitle)"))
        assertTrue(maintenance.contains("index = index"))
        assertTrue(maintenance.contains("text = \"0\${index + 1}\""))
        assertFalse(maintenance.contains("HorizontalDivider"))
        assertFalse(maintenance.contains("targetState = state.message"))
        assertTrue(
            maintenance.contains(
                "SelfTestPhase.COMPLETED -> \"Đã xong. Kiểm tra lại?\""
            )
        )
        assertTrue(
            maintenance.indexOf("SectionHeading(title = strings.currentFeedbackTitle)") <
                maintenance.indexOf("onClick = onTriggerSelfTest")
        )
        assertTrue(maintenance.contains("onTriggerSelfTest = onTriggerSelfTest"))
        assertTrue(maintenance.contains("onSheetRaisedChange"))
    }

    @Test
    fun headerShowsSecondsDateAndBatteryIcon() {
        val dashboard = source("DashboardScreen.kt")
        val components = source("DashboardComponents.kt")
        val viewModel = projectSource("viewmodel/DashboardViewModel.kt")

        assertTrue(dashboard.contains("currentDate"))
        assertTrue(viewModel.contains("val currentDate: StateFlow<String>"))
        assertTrue(components.contains("BatteryIndicator"))
        assertTrue(components.contains("currentDate"))
        assertFalse(components.contains("currentTime.take(5)"))
    }

    @Test
    fun appProvidesSmartBinApplianceLightAndDarkThemes() {
        val colors = projectSource("ui/theme/Color.kt")
        val theme = projectSource("ui/theme/Theme.kt")
        val settings = source("SettingsPage.kt")
        val activity = projectSource("MainActivity.kt")
        val viewModel = projectSource("viewmodel/DashboardViewModel.kt")

        assertTrue(colors.contains("InstrumentLightPrimary"))
        assertTrue(colors.contains("InstrumentLightBackground"))
        assertTrue(colors.contains("InstrumentDarkBackground"))
        assertTrue(colors.contains("0xFF9A3416"))
        assertTrue(colors.contains("0xFFF0F3F1"))
        assertFalse(colors.contains("Titanium"))
        assertFalse(colors.contains("Zalo"))
        assertTrue(theme.contains("lightColorScheme"))
        assertTrue(theme.contains("darkColorScheme"))
        assertTrue(theme.contains("Smart Bin Cutaway / Appliance Control"))
        assertTrue(theme.contains("RoundedCornerShape(4.dp)"))
        assertTrue(theme.contains("RoundedCornerShape(8.dp)"))
        assertFalse(theme.contains("RoundedCornerShape(24.dp)"))
        assertTrue(theme.contains("darkTheme: Boolean"))
        assertTrue(settings.contains("RadioButton"))
        assertTrue(settings.contains("SettingsGroup"))
        assertTrue(settings.contains("AppThemeMode"))
        assertTrue(activity.contains("darkTheme = giao_dien == AppThemeMode.DARK"))
        assertTrue(viewModel.contains("val themeMode: StateFlow<AppThemeMode>"))
    }

    @Test
    fun topLevelHistoryUsesNavigationClearanceAndKeepsLegacyCloseClearance() {
        val history = source("HistoryPage.kt")

        assertTrue(history.contains("HistoryCloseButtonBottomClearance = 128.dp"))
        assertTrue(history.contains("bottom = HistoryCloseButtonBottomClearance"))
        assertTrue(history.contains("if (onClose == null) 96.dp else 200.dp"))
    }

    @Test
    fun controlsKeepAccessibleTouchTargetsAndVisibleLabels() {
        val components = source("DashboardComponents.kt")
        val maintenance = source("MaintenancePage.kt")
        val settings = source("SettingsPage.kt")

        assertTrue(components.contains("contentDescription"))
        assertTrue(components.contains("clearAndSetSemantics"))
        assertTrue(components.contains("destinationLabel"))
        assertTrue(maintenance.contains("defaultMinSize(minHeight = 56.dp)"))
        assertTrue(maintenance.contains("MaintenanceStatusReadout"))
        assertTrue(settings.contains("defaultMinSize(minHeight = 48.dp)"))
        assertTrue(settings.contains("Role.Switch"))
        assertTrue(settings.contains("Role.RadioButton"))
    }

    @Test
    fun statusAndBatteryOwnOneTalkBackAnnouncement() {
        val components = source("DashboardComponents.kt")

        assertTrue(
            components.contains(
                ".clearAndSetSemantics { contentDescription = description }"
            )
        )
        assertTrue(
            components.contains(
                ".clearAndSetSemantics { this.contentDescription = contentDescription }"
            )
        )
        assertFalse(components.contains(".semantics { contentDescription = description }"))
        assertTrue(components.contains("text = \"\$clamped%\""))
        assertTrue(components.contains("text = label"))
    }

    @Test
    fun screenLayoutSpacingStaysOnTheFourDpRhythm() {
        val files = listOf(
            "DashboardComponents.kt",
            "OverviewPage.kt",
            "HistoryPage.kt",
            "MaintenancePage.kt",
            "SettingsPage.kt",
            "DashboardScreen.kt"
        )

        files.forEach { fileName ->
            val offScale = layoutSpacingValues(source(fileName)).filter { it % 4 != 0 }
            assertTrue("$fileName contains off-scale layout spacing: $offScale", offScale.isEmpty())
        }
    }

    @Test
    fun largeSystemTextKeepsAllDashboardContentReachable() {
        val components = source("DashboardComponents.kt")
        val history = source("HistoryPage.kt")
        val maintenance = source("MaintenancePage.kt")

        assertTrue(components.contains("showNavigationLabels"))
        assertTrue(components.contains("useExpandedTextLayout"))
        assertTrue(history.contains("useExpandedTextLayout"))
        assertTrue(maintenance.contains("verticalScroll(rememberScrollState())"))
        assertTrue(maintenance.contains("maxLines = 2"))
        assertTrue(maintenance.contains("if (!expandedTextLayout)"))
        assertTrue(maintenance.contains("text = actionLabel"))
        assertTrue(maintenance.contains("maxLines = 1"))
    }

    @Test
    fun maintenanceStacksItsSummaryAtLargeText() {
        assertTrue(source("MaintenancePage.kt").contains("if (expandedTextLayout)"))
    }

    @Test
    fun removedManualControlConceptsStayOutOfTheUi() {
        val dashboard = source("DashboardScreen.kt")
        val overview = source("OverviewPage.kt")
        val maintenance = source("MaintenancePage.kt")

        assertFalse(dashboard.contains("openLid"))
        assertFalse(dashboard.contains("closeLid"))
        assertFalse(overview.contains("manualControl"))
        assertFalse(maintenance.contains("lockBin"))
        assertFalse(maintenance.contains("unlockBin"))
    }

    private fun source(fileName: String): String = sequenceOf(
        File("app/src/main/java/com/datn/thungracthongminh/ui/screen/$fileName"),
        File("src/main/java/com/datn/thungracthongminh/ui/screen/$fileName")
    ).first(File::exists).readText()

    private fun projectSource(relativePath: String): String = sequenceOf(
        File("app/src/main/java/com/datn/thungracthongminh/$relativePath"),
        File("src/main/java/com/datn/thungracthongminh/$relativePath")
    ).first(File::exists).readText()

    private fun layoutSpacingValues(source: String): List<Int> {
        val callPrefixes = listOf(
            ".padding(",
            "PaddingValues(",
            "Arrangement.spacedBy(",
            "Spacer(Modifier.width(",
            "Spacer(Modifier.height("
        )
        return callPrefixes.flatMap { prefix ->
            buildList {
                var cursor = source.indexOf(prefix)
                while (cursor >= 0) {
                    val open = source.indexOf('(', cursor)
                    var depth = 0
                    var end = open
                    while (end < source.length) {
                        when (source[end]) {
                            '(' -> depth++
                            ')' -> if (--depth == 0) break
                        }
                        end++
                    }
                    Regex("""(\d+)\.dp""")
                        .findAll(source.substring(open, end.coerceAtMost(source.length)))
                        .forEach { add(it.groupValues[1].toInt()) }
                    cursor = source.indexOf(prefix, end + 1)
                }
            }
        }
    }
}
