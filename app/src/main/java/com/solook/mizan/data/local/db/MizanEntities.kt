package com.solook.mizan.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming

@Entity(tableName = "habit_configs")
data class HabitConfigEntity(
    @PrimaryKey val habitId: String,
    val isEnabled: Boolean,
    val isChehellehGoalActive: Boolean = false,
    val chehellehStartDate: String? = null, // ISO yyyy-MM-dd
    val enabledAtEpochMs: Long = 0L,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "prayer_logs",
    primaryKeys = ["logicalDate", "slot"],
    indices = [Index(value = ["logicalDate"])]
)
data class PrayerLogEntity(
    val logicalDate: String, // ISO yyyy-MM-dd
    val slot: PrayerSlot,
    val timing: PrayerTiming,
    val isJamaat: Boolean = false,
    val khushu: KhushuLevel = KhushuLevel.NORMAL,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["logicalDate", "habitId"],
    indices = [Index(value = ["logicalDate"]), Index(value = ["habitId"])]
)
data class HabitLogEntity(
    val logicalDate: String, // ISO yyyy-MM-dd
    val habitId: String,
    val completedCount: Int,
    val variant: HabitVariant = HabitVariant.DEFAULT,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "leak_logs",
    indices = [Index(value = ["logicalDate"]), Index(value = ["timestampEpochMs"])]
)
data class LeakLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val logicalDate: String, // ISO yyyy-MM-dd
    val leakType: LeakType,
    val note: String = "",
    val timestampEpochMs: Long
)

@Entity(tableName = "daily_snapshots")
data class DailySnapshotEntity(
    @PrimaryKey val logicalDate: String, // ISO yyyy-MM-dd
    val peaceScore: Double,
    val connectionScore: Double,
    val metaphysicalScore: Double,
    val shieldScore: Double,
    val jinnDefenseScore: Double,
    val jinnOffenseScore: Double,
    val peaceCap: Double,
    val connectionCap: Double,
    val metaphysicalCap: Double,
    val shieldCap: Double,
    val jinnDefenseCap: Double,
    val jinnOffenseCap: Double,
    val foundationMultiplier: Double,
    val goldenDayMultiplier: Double,
    val isLowEnergyDay: Boolean,
    val isFinalized: Boolean,
    val streaksJson: String,
    val weeklyLastCompletedJson: String
) {
    fun toScoreVector(): AxisVector = AxisVector(
        peace = peaceScore,
        connection = connectionScore,
        metaphysical = metaphysicalScore,
        shield = shieldScore,
        jinnDefense = jinnDefenseScore,
        jinnOffense = jinnOffenseScore
    )

    fun toCapacityVector(): AxisVector = AxisVector(
        peace = peaceCap,
        connection = connectionCap,
        metaphysical = metaphysicalCap,
        shield = shieldCap,
        jinnDefense = jinnDefenseCap,
        jinnOffense = jinnOffenseCap
    )
}

@Entity(tableName = "subjective_moods")
data class SubjectiveMoodEntity(
    @PrimaryKey val logicalDate: String, // ISO yyyy-MM-dd
    val peaceFeeling: Int, // 1..10
    val connectionFeeling: Int, // 1..10
    val note: String = "",
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "journal_entries",
    indices = [Index(value = ["logicalDate"]), Index(value = ["createdAtEpochMs"])]
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val logicalDate: String,
    val title: String,
    val content: String,
    val category: String, // "REFLECTION" | "DREAM" | "EXPERIENCE" | "GRATITUDE"
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)
