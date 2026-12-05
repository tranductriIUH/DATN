package com.datn.thungracthongminh.ui.screen

internal enum class OverviewHistoryMode {
    SUMMARY,
    HISTORY
}

internal enum class OverviewHistoryAction {
    HISTORY_ICON,
    UPWARD_SWIPE,
    CLOSE
}

internal fun reduceOverviewHistoryMode(
    current: OverviewHistoryMode,
    action: OverviewHistoryAction
): OverviewHistoryMode = when (action) {
    OverviewHistoryAction.HISTORY_ICON -> OverviewHistoryMode.HISTORY
    OverviewHistoryAction.UPWARD_SWIPE -> when (current) {
        OverviewHistoryMode.SUMMARY -> OverviewHistoryMode.HISTORY
        OverviewHistoryMode.HISTORY -> OverviewHistoryMode.SUMMARY
    }

    OverviewHistoryAction.CLOSE -> OverviewHistoryMode.SUMMARY
}
