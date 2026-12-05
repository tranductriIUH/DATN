package com.datn.thungracthongminh

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.datn.thungracthongminh.ui.screen.DashboardDestination
import com.datn.thungracthongminh.ui.screen.DashboardNavigationBar
import com.datn.thungracthongminh.ui.theme.ThungRacThongMinhTheme
import com.datn.thungracthongminh.util.Strings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationGestureTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tapOpensHistoryAsAPrimaryDestination() {
        val selection = mutableStateOf(DashboardDestination.Overview)
        setNavigationContent(selection)

        composeRule.onNodeWithContentDescription(Strings.vi.historyTab).performClick()

        composeRule.runOnIdle {
            assertEquals(DashboardDestination.History, selection.value)
        }
    }

    @Test
    fun tapOpensSettings() {
        val selection = mutableStateOf(DashboardDestination.Overview)
        setNavigationContent(selection)

        composeRule.onNodeWithContentDescription(Strings.vi.settingsTab).performClick()

        composeRule.runOnIdle {
            assertEquals(DashboardDestination.Settings, selection.value)
        }
    }

    @Test
    fun tapOpensMaintenanceAsItsOwnDestination() {
        val selection = mutableStateOf(DashboardDestination.Overview)
        setNavigationContent(selection)

        composeRule.onNodeWithContentDescription(Strings.vi.maintenanceTab).performClick()

        composeRule.runOnIdle {
            assertEquals(DashboardDestination.Maintenance, selection.value)
        }
    }

    private fun setNavigationContent(
        selection: androidx.compose.runtime.MutableState<DashboardDestination>
    ) {
        composeRule.setContent {
            ThungRacThongMinhTheme(darkTheme = false) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    DashboardNavigationBar(
                        selectedDestination = selection.value,
                        strings = Strings.vi,
                        onSelectDestination = { selection.value = it }
                    )
                }
            }
        }
    }
}
