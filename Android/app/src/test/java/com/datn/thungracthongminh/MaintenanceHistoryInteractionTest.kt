package com.datn.thungracthongminh

import com.datn.thungracthongminh.ui.screen.defaultExpandedMaintenanceLogId
import com.datn.thungracthongminh.ui.screen.maintenanceResultCount
import com.datn.thungracthongminh.ui.screen.toggledMaintenanceLogId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MaintenanceHistoryInteractionTest {
    @Test
    fun oneEntryStartsExpandedButMultipleEntriesStartCollapsed() {
        assertEquals(7L, defaultExpandedMaintenanceLogId(listOf(7L)))
        assertNull(defaultExpandedMaintenanceLogId(emptyList()))
        assertNull(defaultExpandedMaintenanceLogId(listOf(7L, 8L)))
    }

    @Test
    fun selectingSameEntryCollapsesAndSelectingAnotherMovesExpansion() {
        assertEquals(7L, toggledMaintenanceLogId(currentId = null, selectedId = 7L))
        assertNull(toggledMaintenanceLogId(currentId = 7L, selectedId = 7L))
        assertEquals(8L, toggledMaintenanceLogId(currentId = 7L, selectedId = 8L))
    }

    @Test
    fun collapsedResultShowsPassedFunctionsOnly() {
        assertEquals(
            "3/4",
            maintenanceResultCount("servo: OK | ultrasonic: OK | hx711: ERROR | pir: OK")
        )
    }
}
