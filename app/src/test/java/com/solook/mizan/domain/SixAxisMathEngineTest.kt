package com.solook.mizan.domain

import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.engine.DayEvaluationInput
import com.solook.mizan.domain.engine.HabitLogInput
import com.solook.mizan.domain.engine.PrayerSlotInput
import com.solook.mizan.domain.engine.SixAxisMathEngine
import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming
import com.solook.mizan.domain.model.SynergyCombo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locked numeric verification suite for SixAxisMathEngine (SPEC.md Section 4.6).
 */
class SixAxisMathEngineTest {

    private val delta = 0.001

    @Test
    fun test0_dailyCatalogCapacitySumOnJinnOffenseIs430() {
        val dailyOffenseSum = SeedHabitCatalog.allHabits
            .filter { it.frequency == HabitFrequency.DAILY }
            .sumOf { it.capacity.jinnOffense }
        assertEquals(430.0, dailyOffenseSum, 1e-6)
    }

    @Test
    fun test1_dayOnePrimeJamaatDeepTaqibatComboShabJumuah() {
        val prayers = listOf(
            PrayerSlotInput(PrayerSlot.FAJR, PrayerTiming.AWWAL_WAQT, isJamaat = true, khushu = KhushuLevel.DEEP),
            PrayerSlotInput(PrayerSlot.DHUHR, PrayerTiming.AWWAL_WAQT),
            PrayerSlotInput(PrayerSlot.ASR, PrayerTiming.AWWAL_WAQT),
            PrayerSlotInput(PrayerSlot.MAGHRIB, PrayerTiming.AWWAL_WAQT),
            PrayerSlotInput(PrayerSlot.ISHA, PrayerTiming.AWWAL_WAQT)
        )

        val input = DayEvaluationInput(
            previousScores = AxisVector.ZERO,
            enabledHabitIds = setOf(
                SeedHabitCatalog.DAILY_PRAYERS_ID,
                SeedHabitCatalog.TASBIHAT_ZAHRA_ID,
                SeedHabitCatalog.QURAN_SHIHAB_ID
            ),
            prayers = prayers,
            wajibStreakForToday = 1,
            habitLogs = listOf(
                HabitLogInput(SeedHabitCatalog.TASBIHAT_ZAHRA_ID, completedCount = 5, streakForToday = 1),
                HabitLogInput(
                    habitId = SeedHabitCatalog.QURAN_SHIHAB_ID,
                    completedCount = 1,
                    variant = HabitVariant.QURAN_FULL_BAQARAH,
                    streakForToday = 1
                )
            ),
            leaksToday = emptyList(),
            hasTaubahToday = false,
            isBrakeActive = false,
            goldenDayMultiplier = 1.15,
            isLowEnergyMode = false,
            isToday = true
        )

        val result = SixAxisMathEngine.evaluateDay(input)

        assertVectorEquals(AxisVector(175.0, 205.0, 140.0, 160.0, 150.0, 115.0), result.activeCapacity)
        assertEquals(1.00, result.foundationMultiplier, delta)
        assertEquals(listOf(SynergyCombo.TAQIBAT_COMBO), result.triggeredCombos)
        assertVectorEquals(
            AxisVector(19.9692, 20.0181, 11.1793, 16.5922, 12.3768, 9.8704),
            result.newScores
        )
        assertTrue(result.isDefenseVulnerable)
        assertEquals(6.9093, result.displayedOffenseScore, delta)
    }

    @Test
    fun test2_spiritualResidueWhenHabitDisabled() {
        val prayers = PrayerSlot.entries.map {
            PrayerSlotInput(it, PrayerTiming.AWWAL_WAQT, isJamaat = false, khushu = KhushuLevel.NORMAL)
        }

        val input = DayEvaluationInput(
            previousScores = AxisVector(60.0, 70.0, 50.0, 50.0, 50.0, 80.0),
            enabledHabitIds = setOf(SeedHabitCatalog.DAILY_PRAYERS_ID),
            prayers = prayers,
            wajibStreakForToday = 10,
            habitLogs = emptyList(),
            leaksToday = emptyList(),
            hasTaubahToday = false,
            isBrakeActive = false,
            goldenDayMultiplier = 1.00,
            isLowEnergyMode = false,
            isToday = true
        )

        val result = SixAxisMathEngine.evaluateDay(input)

        assertVectorEquals(AxisVector(56.1, 66.5, 48.0, 46.5, 47.5, 75.6), result.decayedScores)
        assertVectorEquals(AxisVector(8.96, 10.08, 4.704, 6.72, 5.376, 3.92), result.dayGain)
        assertVectorEquals(
            AxisVector(61.3370, 72.9641, 50.2496, 49.8668, 50.1123, 75.6000),
            result.newScores
        )
        // Offense score remains preserved as spiritual residue (75.6 > cap 45.0)
        assertEquals(45.0, result.activeCapacity.jinnOffense, delta)
        assertEquals(75.6, result.newScores.jinnOffense, delta)
        assertFalse(result.isDefenseVulnerable) // 50.1123 / 65.0 = 0.771 >= 0.50
    }

    @Test
    fun test3_lowEnergyModeHalvedDecayAndShieldBeforeSwordRule() {
        val prayers = PrayerSlot.entries.map {
            PrayerSlotInput(it, PrayerTiming.ON_TIME, isJamaat = false, khushu = KhushuLevel.NORMAL)
        }

        val input = DayEvaluationInput(
            previousScores = AxisVector(100.0, 100.0, 100.0, 100.0, 20.0, 40.0),
            enabledHabitIds = setOf(
                SeedHabitCatalog.DAILY_PRAYERS_ID,
                SeedHabitCatalog.ISTIGHFAR_SALAWAT_ID
            ),
            prayers = prayers,
            wajibStreakForToday = 5,
            habitLogs = emptyList(),
            leaksToday = emptyList(),
            hasTaubahToday = false,
            isBrakeActive = false,
            goldenDayMultiplier = 1.00,
            isLowEnergyMode = true,
            isToday = true
        )

        val result = SixAxisMathEngine.evaluateDay(input)

        assertVectorEquals(AxisVector(140.0, 160.0, 90.0, 95.0, 95.0, 60.0), result.activeCapacity)
        assertVectorEquals(AxisVector(96.75, 97.5, 98.0, 96.5, 19.5, 38.9), result.decayedScores)
        assertVectorEquals(
            AxisVector(99.4754, 100.9884, 98.0000, 96.5000, 22.2497, 40.1804),
            result.newScores
        )
        assertEquals(0.2342, result.defenseFillRatio, delta)
        assertTrue(result.isDefenseVulnerable)
        assertEquals(28.1263, result.displayedOffenseScore, delta)

        // Verify streak freeze in low-energy mode for uncompleted daily mustahab
        val (nextStreaks, _) = SixAxisMathEngine.computeNextStreaks(
            previousStreaks = mapOf(SeedHabitCatalog.ISTIGHFAR_SALAWAT_ID to 12),
            previousWeeklyMap = emptyMap(),
            currentIsoWeek = "2025-W12",
            enabledHabits = input.enabledHabitIds,
            prayers = prayers,
            completedHabitCounts = emptyMap(),
            isLowEnergyMode = true,
            isFinalizingDay = true
        )
        assertEquals(12, nextStreaks[SeedHabitCatalog.ISTIGHFAR_SALAWAT_ID])
    }

    @Test
    fun test4_majorSin48hBrakeMissedPrayerAndTaubahRelease() {
        val prayers = listOf(
            PrayerSlotInput(PrayerSlot.FAJR, PrayerTiming.AWWAL_WAQT),
            PrayerSlotInput(PrayerSlot.DHUHR, PrayerTiming.AWWAL_WAQT),
            PrayerSlotInput(PrayerSlot.ASR, PrayerTiming.ON_TIME),
            PrayerSlotInput(PrayerSlot.MAGHRIB, PrayerTiming.QADA),
            PrayerSlotInput(PrayerSlot.ISHA, PrayerTiming.MISSED)
        )

        val baseInput = DayEvaluationInput(
            previousScores = AxisVector(100.0, 100.0, 100.0, 100.0, 100.0, 100.0),
            enabledHabitIds = setOf(
                SeedHabitCatalog.DAILY_PRAYERS_ID,
                SeedHabitCatalog.ZIYARAT_ASHURA_ID,
                SeedHabitCatalog.DUA_NAD_ALI_ID
            ),
            prayers = prayers,
            wajibStreakForToday = 1,
            habitLogs = listOf(
                HabitLogInput(SeedHabitCatalog.ZIYARAT_ASHURA_ID, completedCount = 1, streakForToday = 14),
                HabitLogInput(SeedHabitCatalog.DUA_NAD_ALI_ID, completedCount = 1, streakForToday = 7)
            ),
            leaksToday = listOf(LeakType.MAJOR_SIN_OR_HAQQ_AL_NAS),
            hasTaubahToday = false,
            isBrakeActive = true,
            goldenDayMultiplier = 1.00,
            isLowEnergyMode = false,
            isToday = true
        )

        // Case 4A: Before Taubah (brake active)
        val result4A = SixAxisMathEngine.evaluateDay(baseInput)
        assertEquals(0.85, result4A.foundationMultiplier, delta)
        assertVectorEquals(AxisVector(17.5, 25.0, 22.0, 22.5, 24.0, 21.5), result4A.dayLeak)
        assertVectorEquals(AxisVector(5.6298, 7.2528, 5.0418, 6.3006, 6.0819, 6.3817), result4A.dayGain)
        assertVectorEquals(AxisVector(79.0706, 75.1500, 76.9640, 73.8150, 74.7057, 76.6936), result4A.newScores)

        // Case 4B: Same day after Taubah logged (brake released + Taubah bonus)
        val result4B = SixAxisMathEngine.evaluateDay(
            baseInput.copy(hasTaubahToday = true, isBrakeActive = false)
        )
        assertVectorEquals(AxisVector(12.3830, 16.0880, 8.4030, 10.5010, 10.1365, 10.6362), result4B.dayGain)
        assertVectorEquals(AxisVector(82.7539, 81.4236, 78.9399, 76.0250, 77.1762, 79.1560), result4B.newScores)
    }

    @Test
    fun test5_undoIdempotencyExactMatch() {
        val basePrayers = listOf(
            PrayerSlotInput(PrayerSlot.FAJR, PrayerTiming.AWWAL_WAQT),
            PrayerSlotInput(PrayerSlot.DHUHR, PrayerTiming.AWWAL_WAQT)
        )
        val baseInput = DayEvaluationInput(
            previousScores = AxisVector(42.5, 58.0, 31.2, 49.0, 38.4, 27.6),
            enabledHabitIds = setOf(
                SeedHabitCatalog.DAILY_PRAYERS_ID,
                SeedHabitCatalog.ZIYARAT_ASHURA_ID
            ),
            prayers = basePrayers,
            wajibStreakForToday = 6,
            habitLogs = emptyList(),
            leaksToday = emptyList(),
            hasTaubahToday = false,
            isBrakeActive = false,
            goldenDayMultiplier = 1.00,
            isLowEnergyMode = false,
            isToday = true
        )

        val beforeToggle = SixAxisMathEngine.evaluateDay(baseInput)
        val afterToggleOn = SixAxisMathEngine.evaluateDay(
            baseInput.copy(
                habitLogs = listOf(
                    HabitLogInput(SeedHabitCatalog.ZIYARAT_ASHURA_ID, completedCount = 1, streakForToday = 8)
                )
            )
        )
        val afterUndo = SixAxisMathEngine.evaluateDay(baseInput)

        assertTrue(afterToggleOn.newScores.jinnOffense > beforeToggle.newScores.jinnOffense)
        val beforeList = beforeToggle.newScores.toList()
        val undoList = afterUndo.newScores.toList()
        for (i in 0 until 6) {
            assertEquals(beforeList[i], undoList[i], 1e-9)
        }
    }

    private fun assertVectorEquals(expected: AxisVector, actual: AxisVector) {
        val exp = expected.toList()
        val act = actual.toList()
        for (i in 0 until 6) {
            assertEquals("Mismatch at axis index $i", exp[i], act[i], delta)
        }
    }
}
