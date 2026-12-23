package com.solook.mizan.domain.engine

import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming
import com.solook.mizan.domain.model.SpiritualAxis
import com.solook.mizan.domain.model.SynergyCombo
import kotlin.math.max
import kotlin.math.pow

data class PrayerSlotInput(
    val slot: PrayerSlot,
    val timing: PrayerTiming,
    val isJamaat: Boolean = false,
    val khushu: KhushuLevel = KhushuLevel.NORMAL
)

data class HabitLogInput(
    val habitId: String,
    val completedCount: Int,
    val variant: HabitVariant = HabitVariant.DEFAULT,
    val streakForToday: Int = 1
)

data class DayEvaluationInput(
    val previousScores: AxisVector,
    val enabledHabitIds: Set<String>,
    val prayers: List<PrayerSlotInput>,
    val wajibStreakForToday: Int,
    val habitLogs: List<HabitLogInput>,
    val leaksToday: List<LeakType>,
    val hasTaubahToday: Boolean,
    val isBrakeActive: Boolean,
    val goldenDayMultiplier: Double,
    val isLowEnergyMode: Boolean,
    val isToday: Boolean
)

data class DayEvaluationResult(
    val activeCapacity: AxisVector,
    val decayedScores: AxisVector,
    val dayGain: AxisVector,
    val dayLeak: AxisVector,
    val newScores: AxisVector,
    val foundationMultiplier: Double,
    val triggeredCombos: List<SynergyCombo>,
    val defenseFillRatio: Double,
    val isDefenseVulnerable: Boolean,
    val displayedOffenseScore: Double
)

/**
 * Pure, stateless, Android-free math engine implementing the unified 6-axis
 * "Vessel & Contents" (ظرف و مظروف) spiritual progression model (SPEC.md Chapter 4).
 */
object SixAxisMathEngine {

    private const val SATURATION_EXPONENT = 0.55
    private const val BRAKE_MULTIPLIER = 0.60
    private const val JAMAAT_MULTIPLIER = 1.30
    private const val VULNERABLE_DEFENSE_THRESHOLD = 0.50
    private const val VULNERABLE_OFFENSE_FACTOR = 0.70

    private val MISSED_PRAYER_LEAK = AxisVector(3.5, 5.0, 4.0, 4.5, 4.0, 3.5)
    private val MINOR_SLIP_LEAK = AxisVector(6.0, 5.0, 3.0, 4.0, 3.0, 3.0)
    private val FEAR_WASWAS_LEAK = AxisVector(8.0, 4.0, 4.0, 12.0, 14.0, 12.0)
    private val MAJOR_SIN_LEAK = AxisVector(14.0, 20.0, 18.0, 18.0, 20.0, 18.0)
    private val TAUBAH_BONUS = AxisVector(3.0, 4.0, 0.0, 0.0, 0.0, 0.0)

    fun evaluateDay(input: DayEvaluationInput): DayEvaluationResult {
        val normalizedPrayers = normalizePrayers(input.prayers)
        val logsById = input.habitLogs.associateBy { it.habitId }

        val completedBoosters = input.habitLogs
            .asSequence()
            .filter { it.completedCount > 0 && it.habitId in input.enabledHabitIds }
            .mapNotNull { SeedHabitCatalog.getOrNull(it.habitId) }
            .filter { it.frequency == HabitFrequency.BOOSTER }
            .map { it.id }
            .toSet()

        val activeCapacity = computeActiveCapacity(
            enabledHabits = input.enabledHabitIds,
            completedBoosters = completedBoosters
        )

        val foundationMultiplier = computeFoundationMultiplier(
            prayers = normalizedPrayers,
            isToday = input.isToday
        )

        // Step 1: Obligatory daily prayers gain (G_wajib)
        val wajibGain = if (SeedHabitCatalog.DAILY_PRAYERS_ID in input.enabledHabitIds) {
            val prayersDef = SeedHabitCatalog.getOrNull(SeedHabitCatalog.DAILY_PRAYERS_ID)!!
            val avgSlotScore = normalizedPrayers.sumOf { slot ->
                val timingFactor = slot.timing.timingFactor
                val jamaatMult = if (
                    slot.isJamaat &&
                    (slot.timing == PrayerTiming.AWWAL_WAQT || slot.timing == PrayerTiming.ON_TIME)
                ) {
                    JAMAAT_MULTIPLIER
                } else {
                    1.0
                }
                timingFactor * jamaatMult * slot.khushu.multiplier
            } / 5.0

            val wajibStreakMult = computeStreakMultiplier(
                streak = input.wajibStreakForToday.coerceAtLeast(1),
                frequency = HabitFrequency.DAILY,
                isWajibPrayer = true
            )
            prayersDef.dailyBaseGain * (avgSlotScore * wajibStreakMult)
        } else {
            AxisVector.ZERO
        }

        // Step 2: Mustahab / Weekly / Booster gains (G_mustahab) scaled by foundationMultiplier
        var rawMustahabSum = AxisVector.ZERO
        for (log in input.habitLogs) {
            if (log.habitId == SeedHabitCatalog.DAILY_PRAYERS_ID) continue
            if (log.habitId !in input.enabledHabitIds) continue
            if (log.completedCount <= 0) continue

            val def = SeedHabitCatalog.getOrNull(log.habitId) ?: continue
            val completionFactor = computeCompletionFactor(def.id, log.completedCount, log.variant)
            if (completionFactor <= 0.0) continue

            val streakMult = computeStreakMultiplier(
                streak = log.streakForToday.coerceAtLeast(1),
                frequency = def.frequency,
                isWajibPrayer = false
            )
            rawMustahabSum = rawMustahabSum + (def.dailyBaseGain * (completionFactor * streakMult))
        }
        val mustahabGain = rawMustahabSum * foundationMultiplier

        // Step 3: Synergy combos
        val triggeredCombos = detectCombos(
            prayers = normalizedPrayers,
            enabledHabits = input.enabledHabitIds,
            logsById = logsById
        )
        val comboMultipliers = computeComboMultipliers(triggeredCombos)

        // Step 4: Brake, Golden Day, Taubah, and Leaks
        val brakeMult = if (input.isBrakeActive) BRAKE_MULTIPLIER else 1.0
        val taubahBonus = if (input.hasTaubahToday) TAUBAH_BONUS else AxisVector.ZERO
        val goldenMult = input.goldenDayMultiplier.coerceAtLeast(1.0)

        val baseCombinedList = (wajibGain + mustahabGain).toList()
        val taubahList = taubahBonus.toList()
        val dayGainList = List(6) { k ->
            baseCombinedList[k] * goldenMult * comboMultipliers[k] * brakeMult + taubahList[k]
        }
        val dayGain = AxisVector.fromList(dayGainList)

        val dayLeak = computeDayLeak(normalizedPrayers, input.leaksToday)

        // Step 5: Decay, Saturation, Spiritual Residue, and Clamping
        val prevList = input.previousScores.toList()
        val capList = activeCapacity.toList()
        val leakList = dayLeak.toList()
        val axes = SpiritualAxis.entries

        val decayedList = DoubleArray(6)
        val newList = DoubleArray(6)

        for (k in 0 until 6) {
            val effDecay = if (input.isLowEnergyMode) {
                axes[k].dailyDecayRate * 0.5
            } else {
                axes[k].dailyDecayRate
            }
            val pDec = prevList[k] * (1.0 - effDecay)
            decayedList[k] = pDec

            val cActive = capList[k]
            val ratio = if (cActive > 0.0) {
                (pDec / cActive).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val sat = (1.0 - ratio).pow(SATURATION_EXPONENT)
            val upperBound = max(cActive, pDec)
            val pNew = (pDec + dayGainList[k] * sat - leakList[k]).coerceIn(0.0, upperBound)
            newList[k] = pNew
        }

        val decayedScores = AxisVector.fromList(decayedList.toList())
        val newScores = AxisVector.fromList(newList.toList())

        // Shield before Sword rule (Axis 5 -> Axis 6)
        val defenseCap = activeCapacity.jinnDefense
        val defenseFillRatio = if (defenseCap > 0.0) {
            (newScores.jinnDefense / defenseCap).coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        val isDefenseVulnerable = defenseFillRatio < VULNERABLE_DEFENSE_THRESHOLD
        val displayedOffenseScore = if (isDefenseVulnerable) {
            newScores.jinnOffense * VULNERABLE_OFFENSE_FACTOR
        } else {
            newScores.jinnOffense
        }

        return DayEvaluationResult(
            activeCapacity = activeCapacity,
            decayedScores = decayedScores,
            dayGain = dayGain,
            dayLeak = dayLeak,
            newScores = newScores,
            foundationMultiplier = foundationMultiplier,
            triggeredCombos = triggeredCombos,
            defenseFillRatio = defenseFillRatio,
            isDefenseVulnerable = isDefenseVulnerable,
            displayedOffenseScore = displayedOffenseScore
        )
    }

    fun computeFoundationMultiplier(prayers: List<PrayerSlotInput>, isToday: Boolean): Double {
        val normalized = normalizePrayers(prayers)
        val evaluated = if (isToday) {
            normalized.filter { it.timing != PrayerTiming.UNLOGGED }
        } else {
            normalized
        }
        if (evaluated.isEmpty()) return 0.85

        val meanQuality = evaluated.sumOf { it.timing.timingFactor } / evaluated.size.toDouble()
        return when {
            meanQuality >= 0.85 -> 1.00
            meanQuality >= 0.45 -> 0.85
            meanQuality >= 0.10 -> 0.55
            else -> 0.35
        }
    }

    fun computeStreakMultiplier(
        streak: Int,
        frequency: HabitFrequency,
        isWajibPrayer: Boolean
    ): Double {
        val s = streak.coerceAtLeast(1)
        if (frequency == HabitFrequency.BOOSTER) return 1.00

        if (isWajibPrayer) {
            return when {
                s <= 6 -> 1.00
                s <= 13 -> 1.12
                s <= 20 -> 1.25
                s <= 29 -> 1.40
                s <= 39 -> 1.58
                else -> 1.75
            }
        }

        if (frequency == HabitFrequency.WEEKLY) {
            return when {
                s <= 1 -> 1.00
                s == 2 -> 1.25
                s == 3 -> 1.50
                s == 4 -> 1.80
                s == 5 -> 2.15
                else -> 2.50
            }
        }

        // Daily mustahabs (Chehelleh scaling)
        return when {
            s <= 6 -> 1.00
            s <= 13 -> 1.30
            s <= 20 -> 1.65
            s <= 29 -> 2.05
            s <= 39 -> 2.55
            else -> 3.10
        }
    }

    fun computeActiveCapacity(
        enabledHabits: Set<String>,
        completedBoosters: Set<String>
    ): AxisVector {
        var total = AxisVector.ZERO
        for (def in SeedHabitCatalog.allHabits) {
            val contributes = when (def.frequency) {
                HabitFrequency.DAILY, HabitFrequency.WEEKLY -> def.id in enabledHabits
                HabitFrequency.BOOSTER -> def.id in enabledHabits && def.id in completedBoosters
            }
            if (contributes) {
                total = total + def.capacity
            }
        }
        return total
    }

    fun computeCompletionFactor(
        habitId: String,
        completedCount: Int,
        variant: HabitVariant
    ): Double {
        if (completedCount <= 0) return 0.0
        return when (habitId) {
            SeedHabitCatalog.TASBIHAT_ZAHRA_ID ->
                completedCount.coerceIn(0, 5) / 5.0
            SeedHabitCatalog.MOAVIZAT_FOUR_QUL_ID ->
                completedCount.coerceIn(0, 2) / 2.0
            SeedHabitCatalog.NAMAZ_SHAB_ID -> when (variant) {
                HabitVariant.NAMAZ_SHAB_11,
                HabitVariant.NAMAZ_SHAB_3,
                HabitVariant.NAMAZ_SHAB_QADA -> variant.completionFactor
                else -> HabitVariant.NAMAZ_SHAB_11.completionFactor
            }
            SeedHabitCatalog.QURAN_SHIHAB_ID -> when (variant) {
                HabitVariant.QURAN_KURSI_ONLY,
                HabitVariant.QURAN_SHIHAB_KURSI,
                HabitVariant.QURAN_FULL_BAQARAH -> variant.completionFactor
                else -> HabitVariant.QURAN_SHIHAB_KURSI.completionFactor
            }
            else -> 1.0
        }
    }

    fun computeNextStreaks(
        previousStreaks: Map<String, Int>,
        previousWeeklyMap: Map<String, String>,
        currentIsoWeek: String,
        enabledHabits: Set<String>,
        prayers: List<PrayerSlotInput>,
        completedHabitCounts: Map<String, Int>,
        isLowEnergyMode: Boolean,
        isFinalizingDay: Boolean
    ): Pair<Map<String, Int>, Map<String, String>> {
        val normalizedPrayers = normalizePrayers(prayers)
        val nextStreaks = previousStreaks.toMutableMap()
        val nextWeekly = previousWeeklyMap.toMutableMap()

        // 1. Obligatory daily prayers streak
        if (SeedHabitCatalog.DAILY_PRAYERS_ID in enabledHabits) {
            val prev = previousStreaks[SeedHabitCatalog.DAILY_PRAYERS_ID] ?: 0
            val missedCount = normalizedPrayers.count { it.timing == PrayerTiming.MISSED }
            val unloggedCount = normalizedPrayers.count { it.timing == PrayerTiming.UNLOGGED }
            val qadaCount = normalizedPrayers.count { it.timing == PrayerTiming.QADA }
            val onTimeOrPrimeCount = normalizedPrayers.count {
                it.timing == PrayerTiming.AWWAL_WAQT || it.timing == PrayerTiming.ON_TIME
            }

            val updatedWajibStreak = when {
                missedCount > 0 -> 0
                isFinalizingDay && unloggedCount > 0 -> 0
                qadaCount > 0 -> prev // Qada prevents growth but does not break streak
                isFinalizingDay && onTimeOrPrimeCount == 5 -> prev + 1
                !isFinalizingDay && onTimeOrPrimeCount > 0 -> prev + 1
                else -> prev
            }
            nextStreaks[SeedHabitCatalog.DAILY_PRAYERS_ID] = updatedWajibStreak
        }

        // 2. Other habits (DAILY & WEEKLY)
        for (def in SeedHabitCatalog.allHabits) {
            if (def.id == SeedHabitCatalog.DAILY_PRAYERS_ID) continue
            if (def.frequency == HabitFrequency.BOOSTER) continue

            val prev = previousStreaks[def.id] ?: 0
            val count = completedHabitCounts[def.id] ?: 0

            when (def.frequency) {
                HabitFrequency.DAILY -> {
                    nextStreaks[def.id] = when {
                        count >= 1 -> prev + 1
                        isLowEnergyMode -> prev
                        isFinalizingDay -> 0
                        else -> prev
                    }
                }
                HabitFrequency.WEEKLY -> {
                    val lastWeek = previousWeeklyMap[def.id]
                    if (count >= 1) {
                        val updated = when {
                            lastWeek == null -> 1
                            lastWeek == currentIsoWeek -> max(1, prev)
                            isConsecutiveIsoWeek(lastWeek, currentIsoWeek) -> prev + 1
                            else -> 1
                        }
                        nextStreaks[def.id] = updated
                        nextWeekly[def.id] = currentIsoWeek
                    } else if (
                        isFinalizingDay &&
                        !isLowEnergyMode &&
                        lastWeek != null &&
                        lastWeek != currentIsoWeek &&
                        !isConsecutiveIsoWeek(lastWeek, currentIsoWeek)
                    ) {
                        nextStreaks[def.id] = 0
                    }
                }
                HabitFrequency.BOOSTER -> Unit
            }
        }

        return nextStreaks to nextWeekly
    }

    private fun normalizePrayers(prayers: List<PrayerSlotInput>): List<PrayerSlotInput> {
        val bySlot = prayers.associateBy { it.slot }
        return PrayerSlot.entries.map { slot ->
            bySlot[slot] ?: PrayerSlotInput(slot = slot, timing = PrayerTiming.UNLOGGED)
        }
    }

    private fun detectCombos(
        prayers: List<PrayerSlotInput>,
        enabledHabits: Set<String>,
        logsById: Map<String, HabitLogInput>
    ): List<SynergyCombo> {
        val combos = mutableListOf<SynergyCombo>()

        fun isDone(habitId: String): Boolean =
            habitId in enabledHabits && (logsById[habitId]?.completedCount ?: 0) >= 1

        // 1. TAQIBAT_COMBO
        val hasPrimePrayer = prayers.any { it.timing == PrayerTiming.AWWAL_WAQT }
        val hasNoMissedPrayer = prayers.none { it.timing == PrayerTiming.MISSED }
        if (
            SeedHabitCatalog.DAILY_PRAYERS_ID in enabledHabits &&
            hasPrimePrayer &&
            hasNoMissedPrayer &&
            isDone(SeedHabitCatalog.TASBIHAT_ZAHRA_ID) &&
            isDone(SeedHabitCatalog.QURAN_SHIHAB_ID)
        ) {
            combos += SynergyCombo.TAQIBAT_COMBO
        }

        // 2. FORTRESS_24H_COMBO
        if (
            isDone(SeedHabitCatalog.MOAVIZAT_FOUR_QUL_ID) &&
            isDone(SeedHabitCatalog.SADAQAH_ID) &&
            isDone(SeedHabitCatalog.DAIM_AL_WUDU_ID)
        ) {
            combos += SynergyCombo.FORTRESS_24H_COMBO
        }

        // 3. NIGHT_COMBAT_COMBO
        val quranLog = logsById[SeedHabitCatalog.QURAN_SHIHAB_ID]
        val hasShihabOrFullQuran = isDone(SeedHabitCatalog.QURAN_SHIHAB_ID) &&
            (quranLog?.variant == HabitVariant.QURAN_SHIHAB_KURSI ||
                quranLog?.variant == HabitVariant.QURAN_FULL_BAQARAH)
        val hasWilayahWeapon = isDone(SeedHabitCatalog.DUA_NAD_ALI_ID) ||
            isDone(SeedHabitCatalog.ZIYARAT_ASHURA_ID)
        if (isDone(SeedHabitCatalog.NAMAZ_SHAB_ID) && hasShihabOrFullQuran && hasWilayahWeapon) {
            combos += SynergyCombo.NIGHT_COMBAT_COMBO
        }

        return combos
    }

    private fun computeComboMultipliers(combos: List<SynergyCombo>): DoubleArray {
        val mult = DoubleArray(6) { 1.0 }
        for (combo in combos) {
            when (combo) {
                SynergyCombo.TAQIBAT_COMBO -> {
                    mult[SpiritualAxis.PEACE.index] += 0.12
                    mult[SpiritualAxis.CONNECTION.index] += 0.12
                    mult[SpiritualAxis.METAPHYSICAL.index] += 0.12
                }
                SynergyCombo.FORTRESS_24H_COMBO -> {
                    mult[SpiritualAxis.SHIELD.index] += 0.15
                    mult[SpiritualAxis.JINN_DEFENSE.index] += 0.15
                }
                SynergyCombo.NIGHT_COMBAT_COMBO -> {
                    mult[SpiritualAxis.METAPHYSICAL.index] += 0.15
                    mult[SpiritualAxis.JINN_DEFENSE.index] += 0.15
                    mult[SpiritualAxis.JINN_OFFENSE.index] += 0.15
                }
            }
        }
        return mult
    }

    private fun computeDayLeak(
        prayers: List<PrayerSlotInput>,
        leaksToday: List<LeakType>
    ): AxisVector {
        var total = AxisVector.ZERO
        val missedCount = prayers.count { it.timing == PrayerTiming.MISSED }
        if (missedCount > 0) {
            total = total + (MISSED_PRAYER_LEAK * missedCount.toDouble())
        }
        for (leak in leaksToday) {
            when (leak) {
                LeakType.MINOR_SLIP -> total = total + MINOR_SLIP_LEAK
                LeakType.FEAR_WASWAS -> total = total + FEAR_WASWAS_LEAK
                LeakType.MAJOR_SIN_OR_HAQQ_AL_NAS -> total = total + MAJOR_SIN_LEAK
                LeakType.TAUBAH_COMPENSATION -> Unit
            }
        }
        return total
    }

    /**
     * Checks whether [currentWeek] is immediately after [previousWeek] in "YYYY-Www" ISO format.
     */
    private fun isConsecutiveIsoWeek(previousWeek: String, currentWeek: String): Boolean {
        val prevParts = previousWeek.split("-W")
        val currParts = currentWeek.split("-W")
        if (prevParts.size != 2 || currParts.size != 2) return false
        val py = prevParts[0].toIntOrNull() ?: return false
        val pw = prevParts[1].toIntOrNull() ?: return false
        val cy = currParts[0].toIntOrNull() ?: return false
        val cw = currParts[1].toIntOrNull() ?: return false

        return (cy == py && cw == pw + 1) || (cy == py + 1 && cw == 1 && pw >= 52)
    }
}
