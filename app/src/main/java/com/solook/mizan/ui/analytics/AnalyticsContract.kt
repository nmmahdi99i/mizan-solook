package com.solook.mizan.ui.analytics

import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.SpiritualAxis
import java.time.LocalDate

enum class AnalyticsRange(val days: Int, val labelFa: String) {
    DAYS_7(7, "۷ روز"),
    DAYS_30(30, "۳۰ روز"),
    DAYS_90(90, "۹۰ روز")
}

data class ChartDayPoint(
    val date: LocalDate,
    val labelFa: String,
    val scores: AxisVector,
    val capacities: AxisVector,
    val subjectivePeace: Int?,
    val subjectiveConnection: Int?
)

data class ChehellehTrackerUi(
    val habitId: String,
    val titleFa: String,
    val currentDay: Int,
    val targetDays: Int = 40,
    val progressFraction: Float
)

data class OfflineInsightUi(
    val id: String,
    val titleFa: String,
    val bodyFa: String,
    val severity: String // "POSITIVE" | "INFO" | "WARNING"
)

data class AnalyticsUiState(
    val selectedRange: AnalyticsRange = AnalyticsRange.DAYS_30,
    val selectedAxes: Set<SpiritualAxis> = setOf(
        SpiritualAxis.PEACE,
        SpiritualAxis.CONNECTION,
        SpiritualAxis.JINN_DEFENSE
    ),
    val showMoodOverlay: Boolean = true,
    val isDiscreetMode: Boolean = false,
    val points: List<ChartDayPoint> = emptyList(),
    val chehellehTrackers: List<ChehellehTrackerUi> = emptyList(),
    val insights: List<OfflineInsightUi> = emptyList(),
    val averageFoundationPercent: Int = 0
)

sealed interface AnalyticsUiEvent {
    data class SelectRange(val range: AnalyticsRange) : AnalyticsUiEvent
    data class ToggleAxisVisibility(val axis: SpiritualAxis) : AnalyticsUiEvent
    data object ToggleMoodOverlay : AnalyticsUiEvent
}
