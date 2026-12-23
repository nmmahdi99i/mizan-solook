package com.solook.mizan.ui.today

import com.solook.mizan.data.local.db.LeakLogEntity
import com.solook.mizan.domain.model.AxisRank
import com.solook.mizan.domain.model.GoldenDayTier
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming
import com.solook.mizan.domain.model.SpiritualAxis
import com.solook.mizan.domain.model.SynergyCombo
import java.time.LocalDate

data class AxisCardUi(
    val axis: SpiritualAxis,
    val titleFa: String,
    val rawScore: Double,
    val displayedScore: Double,
    val yesterdayDecayed: Double,
    val todayDelta: Double,
    val activeCapacity: Double,
    val fillPercent: Int,
    val spiritualResidue: Double,
    val rank: AxisRank,
    val isDefenseVulnerable: Boolean
)

data class PrayerSlotUi(
    val slot: PrayerSlot,
    val titleFa: String,
    val adhanTimeFa: String,
    val virtuousEndFa: String,
    val timing: PrayerTiming,
    val isJamaat: Boolean,
    val khushu: KhushuLevel
)

data class HabitChecklistItemUi(
    val habitId: String,
    val titleFa: String,
    val frequency: HabitFrequency,
    val completedCount: Int,
    val targetCount: Int,
    val variant: HabitVariant,
    val currentStreak: Int,
    val isChehellehActive: Boolean,
    val isDimmedInLowEnergy: Boolean
)

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val isEditingYesterday: Boolean = false,
    val jalaliDateFa: String = "",
    val hijriDateFa: String = "",
    val cityNameFa: String = "تهران",
    val goldenDayTier: GoldenDayTier = GoldenDayTier.NONE,
    val isLowEnergyMode: Boolean = false,
    val isDiscreetMode: Boolean = false,
    val foundationMultiplier: Double = 0.85,
    val isBrakeActive: Boolean = false,
    val activeCombos: List<SynergyCombo> = emptyList(),
    val activeVirtuousPrayerTitle: String? = null,
    val virtuousCountdownText: String = "",
    val nextAdhanLabel: String = "",
    val ascentAxes: List<AxisCardUi> = emptyList(),
    val fortressAxes: List<AxisCardUi> = emptyList(),
    val prayerSlots: List<PrayerSlotUi> = emptyList(),
    val activeHabits: List<HabitChecklistItemUi> = emptyList(),
    val todayLeaks: List<LeakLogEntity> = emptyList(),
    val subjectivePeace: Int? = null,
    val subjectiveConnection: Int? = null,
    val isLoading: Boolean = true
)

sealed interface TodayUiEvent {
    data object ToggleYesterdayMode : TodayUiEvent
    data object ToggleLowEnergyMode : TodayUiEvent
    data class UpdatePrayer(
        val slot: PrayerSlot,
        val timing: PrayerTiming,
        val isJamaat: Boolean,
        val khushu: KhushuLevel
    ) : TodayUiEvent

    data class ToggleHabit(val habitId: String) : TodayUiEvent
    data class UpdateHabitCount(val habitId: String, val count: Int) : TodayUiEvent
    data class UpdateHabitVariant(val habitId: String, val variant: HabitVariant) : TodayUiEvent
    data class LogLeak(val leakType: LeakType, val note: String) : TodayUiEvent
    data class DeleteLeak(val leakId: Long) : TodayUiEvent
    data class SaveSubjectiveMood(val peace: Int, val connection: Int) : TodayUiEvent
}
