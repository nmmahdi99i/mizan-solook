package com.solook.mizan.data.repository

import com.solook.mizan.data.local.assets.IranCityDto
import com.solook.mizan.data.local.assets.OfflineAssetsLoader
import com.solook.mizan.data.local.db.DailySnapshotEntity
import com.solook.mizan.data.local.db.HabitConfigEntity
import com.solook.mizan.data.local.db.HabitLogEntity
import com.solook.mizan.data.local.db.JournalEntryEntity
import com.solook.mizan.data.local.db.LeakLogEntity
import com.solook.mizan.data.local.db.MizanConverters
import com.solook.mizan.data.local.db.MizanDatabase
import com.solook.mizan.data.local.db.PrayerLogEntity
import com.solook.mizan.data.local.db.SubjectiveMoodEntity
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.data.local.prefs.UserSettings
import com.solook.mizan.domain.catalog.SeedHabitCatalog
import com.solook.mizan.domain.engine.DailyPrayerSchedule
import com.solook.mizan.domain.engine.DayEvaluationInput
import com.solook.mizan.domain.engine.DayEvaluationResult
import com.solook.mizan.domain.engine.HabitLogInput
import com.solook.mizan.domain.engine.HijriCalendarEngine
import com.solook.mizan.domain.engine.LogicalDayResolver
import com.solook.mizan.domain.engine.PrayerSlotInput
import com.solook.mizan.domain.engine.PrayerTimesEngine
import com.solook.mizan.domain.engine.SixAxisMathEngine
import com.solook.mizan.domain.model.AxisVector
import com.solook.mizan.domain.model.GoldenDayTier
import com.solook.mizan.domain.model.HabitFrequency
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/**
 * Complete live reactive evaluation bundle for a given logical date (Today or Yesterday).
 */
data class DayEvaluationBundle(
    val date: LocalDate,
    val settings: UserSettings,
    val city: IranCityDto,
    val prayerSchedule: DailyPrayerSchedule,
    val goldenDayTier: GoldenDayTier,
    val evaluation: DayEvaluationResult,
    val previousSnapshot: DailySnapshotEntity?,
    val habitConfigs: List<HabitConfigEntity>,
    val prayerLogs: List<PrayerLogEntity>,
    val habitLogs: List<HabitLogEntity>,
    val leakLogs: List<LeakLogEntity>,
    val subjectiveMood: SubjectiveMoodEntity?,
    val effectiveStreaks: Map<String, Int>,
    val isBrakeActive: Boolean
)

/**
 * Central Single Source of Truth coordinating Room, DataStore, Offline Engines,
 * gap-day catch-up, real-time pure recalculation, yesterday-edit ripple, and Tasbih sync.
 */
class MizanRepository(
    private val db: MizanDatabase,
    private val prefs: UserPreferencesDataStore,
    private val assetsLoader: OfflineAssetsLoader
) {
    val settingsFlow: Flow<UserSettings> = prefs.settingsFlow

    fun resolveCity(settings: UserSettings): IranCityDto {
        return if (settings.useCustomCoordinates) {
            IranCityDto(
                id = "custom",
                nameFa = settings.customCityName.ifBlank { "موقعیت دستی" },
                latitude = settings.customLatitude,
                longitude = settings.customLongitude,
                tzOffsetHours = settings.customTzOffsetHours
            )
        } else {
            assetsLoader.findCityById(settings.selectedCityId)
        }
    }

    fun calculateScheduleFor(date: LocalDate, settings: UserSettings): DailyPrayerSchedule {
        val city = resolveCity(settings)
        return PrayerTimesEngine.calculate(
            date = date,
            latitude = city.latitude,
            longitude = city.longitude,
            tzOffsetHours = city.tzOffsetHours
        )
    }

    fun resolveLogicalDate(
        now: LocalDateTime = LocalDateTime.now(),
        settings: UserSettings
    ): LocalDate {
        val boundaryTime = if (settings.useFajrAsDayBoundary) {
            calculateScheduleFor(now.toLocalDate(), settings).fajr
        } else {
            LocalTime.of(settings.dayBoundaryHour, settings.dayBoundaryMinute)
        }
        return LogicalDayResolver.resolveCurrentLogicalDate(now, boundaryTime)
    }

    suspend fun resolveCurrentLogicalDateNow(): LocalDate = withContext(Dispatchers.IO) {
        val settings = prefs.getCurrentSettings()
        resolveLogicalDate(LocalDateTime.now(), settings)
    }

    /**
     * Seeds initial catalog habits, catches up any missed gap days by finalizing sequential
     * daily snapshots, and ensures today's live snapshot is up to date.
     */
    suspend fun ensureInitializedAndCatchUp(
        now: LocalDateTime = LocalDateTime.now()
    ): LocalDate = withContext(Dispatchers.IO) {
        db.seedInitialHabitsIfNeeded()
        val settings = prefs.getCurrentSettings()
        val currentLogicalDate = resolveLogicalDate(now, settings)

        val latestSnapshot = db.dailySnapshotDao().getLatest()
        if (latestSnapshot != null) {
            val latestDate = runCatching { LocalDate.parse(latestSnapshot.logicalDate) }
                .getOrDefault(currentLogicalDate)

            if (latestDate.isBefore(currentLogicalDate)) {
                val startDay = if (latestSnapshot.isFinalized) {
                    latestDate.plusDays(1)
                } else {
                    latestDate
                }
                val daysGap = ChronoUnit.DAYS.between(startDay, currentLogicalDate).coerceAtMost(365L)
                var cursor = currentLogicalDate.minusDays(daysGap)
                while (cursor.isBefore(currentLogicalDate)) {
                    computeAndPersistSnapshot(
                        date = cursor,
                        settings = settings,
                        isFinalizingDay = true
                    )
                    cursor = cursor.plusDays(1)
                }
            }
        }

        // Refresh today's live non-finalized snapshot cache
        computeAndPersistSnapshot(
            date = currentLogicalDate,
            settings = settings,
            isFinalizingDay = false
        )

        currentLogicalDate
    }

    /**
     * Observes a logical date reactively. Every prayer/habit/leak/config/settings update
     * triggers a pure, idempotent recomputation from Snapshot(D - 1) + Logs(D).
     */
    fun observeDayBundle(date: LocalDate): Flow<DayEvaluationBundle> {
        val dateIso = date.toString()
        val coreFlow = combine(
            prefs.settingsFlow,
            db.habitConfigDao().observeAll(),
            db.prayerLogDao().observeByDate(dateIso),
            db.habitLogDao().observeByDate(dateIso),
            db.leakLogDao().observeByDate(dateIso)
        ) { settings, configs, prayers, habits, leaks ->
            CoreDayInputs(settings, configs, prayers, habits, leaks)
        }

        return combine(
            coreFlow,
            db.subjectiveMoodDao().observeByDate(dateIso),
            db.dailySnapshotDao().observeLatest(3)
        ) { core, mood, _ ->
            val currentLogicalDate = resolveLogicalDate(LocalDateTime.now(), core.settings)
            val isToday = !date.isBefore(currentLogicalDate)
            evaluateDateBundle(
                date = date,
                settings = core.settings,
                configs = core.configs,
                prayerLogs = core.prayers,
                habitLogs = core.habits,
                leakLogs = core.leaks,
                subjectiveMood = mood,
                isToday = isToday
            )
        }.flowOn(Dispatchers.IO)
    }

    fun observeHabitConfigs(): Flow<List<HabitConfigEntity>> = db.habitConfigDao().observeAll()

    fun observeSnapshotsRange(
        fromDate: LocalDate,
        toDate: LocalDate
    ): Flow<List<DailySnapshotEntity>> =
        db.dailySnapshotDao().observeRange(fromDate.toString(), toDate.toString())

    fun observeMoodsRange(
        fromDate: LocalDate,
        toDate: LocalDate
    ): Flow<List<SubjectiveMoodEntity>> =
        db.subjectiveMoodDao().observeRange(fromDate.toString(), toDate.toString())

    fun observeJournalEntries(query: String = ""): Flow<List<JournalEntryEntity>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            db.journalEntryDao().observeAll()
        } else {
            db.journalEntryDao().search(trimmed)
        }
    }

    suspend fun upsertPrayerLog(
        date: LocalDate,
        slot: PrayerSlot,
        timing: PrayerTiming,
        isJamaat: Boolean,
        khushu: KhushuLevel
    ) = withContext(Dispatchers.IO) {
        val dateIso = date.toString()
        if (timing == PrayerTiming.UNLOGGED) {
            db.prayerLogDao().deleteSlot(dateIso, slot)
        } else {
            db.prayerLogDao().upsert(
                PrayerLogEntity(
                    logicalDate = dateIso,
                    slot = slot,
                    timing = timing,
                    isJamaat = isJamaat,
                    khushu = khushu,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        val currentLogicalDate = resolveCurrentLogicalDateNow()
        recalculateDateAndRippleForward(date, currentLogicalDate)
    }

    suspend fun toggleOrUpdateHabitLog(
        date: LocalDate,
        habitId: String,
        count: Int,
        variant: HabitVariant = HabitVariant.DEFAULT
    ) = withContext(Dispatchers.IO) {
        val dateIso = date.toString()
        if (count <= 0) {
            db.habitLogDao().delete(dateIso, habitId)
        } else {
            val def = SeedHabitCatalog.getOrNull(habitId)
            val resolvedVariant = if (variant == HabitVariant.DEFAULT && def != null) {
                def.defaultVariant
            } else {
                variant
            }
            db.habitLogDao().upsert(
                HabitLogEntity(
                    logicalDate = dateIso,
                    habitId = habitId,
                    completedCount = count,
                    variant = resolvedVariant,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        val currentLogicalDate = resolveCurrentLogicalDateNow()
        recalculateDateAndRippleForward(date, currentLogicalDate)
    }

    suspend fun incrementTasbihatFromCounter(date: LocalDate) = withContext(Dispatchers.IO) {
        val dateIso = date.toString()
        val existing = db.habitLogDao().getByDateAndHabit(dateIso, SeedHabitCatalog.TASBIHAT_ZAHRA_ID)
        val nextCount = ((existing?.completedCount ?: 0) + 1).coerceAtMost(5)
        db.habitLogDao().upsert(
            HabitLogEntity(
                logicalDate = dateIso,
                habitId = SeedHabitCatalog.TASBIHAT_ZAHRA_ID,
                completedCount = nextCount,
                variant = HabitVariant.DEFAULT,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
        val currentLogicalDate = resolveCurrentLogicalDateNow()
        recalculateDateAndRippleForward(date, currentLogicalDate)
    }

    suspend fun markIstighfarFromCounter(date: LocalDate) = withContext(Dispatchers.IO) {
        val dateIso = date.toString()
        db.habitLogDao().upsert(
            HabitLogEntity(
                logicalDate = dateIso,
                habitId = SeedHabitCatalog.ISTIGHFAR_SALAWAT_ID,
                completedCount = 1,
                variant = HabitVariant.DEFAULT,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
        val currentLogicalDate = resolveCurrentLogicalDateNow()
        recalculateDateAndRippleForward(date, currentLogicalDate)
    }

    suspend fun addLeakLog(
        date: LocalDate,
        leakType: LeakType,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        db.leakLogDao().insert(
            LeakLogEntity(
                logicalDate = date.toString(),
                leakType = leakType,
                note = note.trim(),
                timestampEpochMs = System.currentTimeMillis()
            )
        )
        val currentLogicalDate = resolveCurrentLogicalDateNow()
        recalculateDateAndRippleForward(date, currentLogicalDate)
    }

    suspend fun deleteLeakLog(leakId: Long, date: LocalDate) = withContext(Dispatchers.IO) {
        db.leakLogDao().deleteById(leakId)
        val currentLogicalDate = resolveCurrentLogicalDateNow()
        recalculateDateAndRippleForward(date, currentLogicalDate)
    }

    suspend fun saveSubjectiveMood(
        date: LocalDate,
        peace: Int,
        connection: Int,
        note: String = ""
    ) = withContext(Dispatchers.IO) {
        db.subjectiveMoodDao().upsert(
            SubjectiveMoodEntity(
                logicalDate = date.toString(),
                peaceFeeling = peace.coerceIn(1, 10),
                connectionFeeling = connection.coerceIn(1, 10),
                note = note.trim(),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun setHabitEnabled(habitId: String, enabled: Boolean) = withContext(Dispatchers.IO) {
        db.habitConfigDao().setEnabled(habitId, enabled, System.currentTimeMillis())
        val currentLogicalDate = resolveCurrentLogicalDateNow()
        recalculateDateAndRippleForward(currentLogicalDate, currentLogicalDate)
    }

    suspend fun setChehellehGoal(
        habitId: String,
        active: Boolean,
        startDate: LocalDate?
    ) = withContext(Dispatchers.IO) {
        db.habitConfigDao().updateChehelleh(
            habitId = habitId,
            active = active,
            startDate = if (active) (startDate ?: resolveCurrentLogicalDateNow()).toString() else null
        )
    }

    suspend fun upsertJournalEntry(entry: JournalEntryEntity): Long = withContext(Dispatchers.IO) {
        db.journalEntryDao().upsert(entry)
    }

    suspend fun deleteJournalEntry(id: Long) = withContext(Dispatchers.IO) {
        db.journalEntryDao().deleteById(id)
    }

    /**
     * Recomputes the snapshot for [targetDate] and ripples changes sequentially forward
     * up to [currentLogicalDate] (e.g., when the user edits Yesterday within the 24h window).
     */
    suspend fun recalculateDateAndRippleForward(
        targetDate: LocalDate,
        currentLogicalDate: LocalDate
    ) = withContext(Dispatchers.IO) {
        val settings = prefs.getCurrentSettings()
        var cursor = targetDate
        while (!cursor.isAfter(currentLogicalDate)) {
            val isFinalizing = cursor.isBefore(currentLogicalDate)
            computeAndPersistSnapshot(
                date = cursor,
                settings = settings,
                isFinalizingDay = isFinalizing
            )
            cursor = cursor.plusDays(1)
        }
    }

    private suspend fun computeAndPersistSnapshot(
        date: LocalDate,
        settings: UserSettings,
        isFinalizingDay: Boolean
    ): DailySnapshotEntity {
        val dateIso = date.toString()
        val configs = db.habitConfigDao().getAll()
        val prayerLogs = db.prayerLogDao().getByDate(dateIso)
        val habitLogs = db.habitLogDao().getByDate(dateIso)
        val leakLogs = db.leakLogDao().getByDate(dateIso)

        val bundle = evaluateDateBundle(
            date = date,
            settings = settings,
            configs = configs,
            prayerLogs = prayerLogs,
            habitLogs = habitLogs,
            leakLogs = leakLogs,
            subjectiveMood = null,
            isToday = !isFinalizingDay
        )

        val prevSnapshot = bundle.previousSnapshot
        val prevStreaks = prevSnapshot?.let { MizanConverters.decodeIntMap(it.streaksJson) } ?: emptyMap()
        val prevWeeklyMap = prevSnapshot?.let { MizanConverters.decodeStringMap(it.weeklyLastCompletedJson) } ?: emptyMap()

        val enabledIds = configs.filter { it.isEnabled }.map { it.habitId }.toSet()
        val prayerInputs = toPrayerSlotInputs(prayerLogs)
        val completedCounts = habitLogs.associate { it.habitId to it.completedCount }

        val (nextStreaks, nextWeeklyMap) = SixAxisMathEngine.computeNextStreaks(
            previousStreaks = prevStreaks,
            previousWeeklyMap = prevWeeklyMap,
            currentIsoWeek = LogicalDayResolver.toIsoWeekKey(date),
            enabledHabits = enabledIds,
            prayers = prayerInputs,
            completedHabitCounts = completedCounts,
            isLowEnergyMode = settings.isLowEnergyMode,
            isFinalizingDay = isFinalizingDay
        )

        val eval = bundle.evaluation
        val snapshot = DailySnapshotEntity(
            logicalDate = dateIso,
            peaceScore = eval.newScores.peace,
            connectionScore = eval.newScores.connection,
            metaphysicalScore = eval.newScores.metaphysical,
            shieldScore = eval.newScores.shield,
            jinnDefenseScore = eval.newScores.jinnDefense,
            jinnOffenseScore = eval.newScores.jinnOffense,
            peaceCap = eval.activeCapacity.peace,
            connectionCap = eval.activeCapacity.connection,
            metaphysicalCap = eval.activeCapacity.metaphysical,
            shieldCap = eval.activeCapacity.shield,
            jinnDefenseCap = eval.activeCapacity.jinnDefense,
            jinnOffenseCap = eval.activeCapacity.jinnOffense,
            foundationMultiplier = eval.foundationMultiplier,
            goldenDayMultiplier = bundle.goldenDayTier.multiplier,
            isLowEnergyDay = settings.isLowEnergyMode,
            isFinalized = isFinalizingDay,
            streaksJson = MizanConverters.encodeIntMap(nextStreaks),
            weeklyLastCompletedJson = MizanConverters.encodeStringMap(nextWeeklyMap)
        )
        db.dailySnapshotDao().upsert(snapshot)
        return snapshot
    }

    private suspend fun evaluateDateBundle(
        date: LocalDate,
        settings: UserSettings,
        configs: List<HabitConfigEntity>,
        prayerLogs: List<PrayerLogEntity>,
        habitLogs: List<HabitLogEntity>,
        leakLogs: List<LeakLogEntity>,
        subjectiveMood: SubjectiveMoodEntity?,
        isToday: Boolean
    ): DayEvaluationBundle {
        val dateIso = date.toString()
        val prevDateIso = date.minusDays(1).toString()

        val prevSnapshot = db.dailySnapshotDao().getLatestBefore(dateIso)
        val prevScores = prevSnapshot?.toScoreVector() ?: AxisVector.ZERO
        val prevStreaks = prevSnapshot?.let { MizanConverters.decodeIntMap(it.streaksJson) } ?: emptyMap()
        val prevWeeklyMap = prevSnapshot?.let { MizanConverters.decodeStringMap(it.weeklyLastCompletedJson) } ?: emptyMap()

        val enabledIds = configs.filter { it.isEnabled }.map { it.habitId }.toSet()
        val prayerInputs = toPrayerSlotInputs(prayerLogs)
        val completedCounts = habitLogs.associate { it.habitId to it.completedCount }
        val isoWeek = LogicalDayResolver.toIsoWeekKey(date)

        val (effectiveStreaks, _) = SixAxisMathEngine.computeNextStreaks(
            previousStreaks = prevStreaks,
            previousWeeklyMap = prevWeeklyMap,
            currentIsoWeek = isoWeek,
            enabledHabits = enabledIds,
            prayers = prayerInputs,
            completedHabitCounts = completedCounts,
            isLowEnergyMode = settings.isLowEnergyMode,
            isFinalizingDay = !isToday
        )

        val habitInputs = habitLogs.mapNotNull { log ->
            if (log.habitId == SeedHabitCatalog.DAILY_PRAYERS_ID) return@mapNotNull null
            val def = SeedHabitCatalog.getOrNull(log.habitId) ?: return@mapNotNull null
            val streakForToday = if (def.frequency == HabitFrequency.BOOSTER) {
                1
            } else {
                (effectiveStreaks[log.habitId] ?: 1).coerceAtLeast(1)
            }
            HabitLogInput(
                habitId = log.habitId,
                completedCount = log.completedCount,
                variant = log.variant,
                streakForToday = streakForToday
            )
        }

        // 48-hour brake calculation across D and D - 1 (SPEC.md Section 4.3 Step 4)
        val leaksTwoDays = db.leakLogDao().getByDates(listOf(prevDateIso, dateIso))
        val prevDayHabitLogs = db.habitLogDao().getByDate(prevDateIso)
        val isBrakeActive = computeBrakeActive(
            leaksTwoDays = leaksTwoDays,
            habitLogsTwoDays = prevDayHabitLogs + habitLogs
        )

        val hasTaubahToday = leakLogs.any { it.leakType == LeakType.TAUBAH_COMPENSATION } ||
            habitLogs.any {
                it.habitId == SeedHabitCatalog.BIRR_HAQQ_AL_NAS_ID &&
                    it.completedCount >= 1 &&
                    it.variant == HabitVariant.BOOSTER_HAQQ_AL_NAS
            }

        val negativeLeaksToday = leakLogs
            .map { it.leakType }
            .filter { !it.isCompensation }

        val goldenDayTier = HijriCalendarEngine.resolveGoldenDayTier(
            logicalDate = date,
            hijriOffsetDays = settings.hijriOffsetDays
        )

        val wajibStreakForToday = (effectiveStreaks[SeedHabitCatalog.DAILY_PRAYERS_ID] ?: 1).coerceAtLeast(1)

        val evaluation = SixAxisMathEngine.evaluateDay(
            DayEvaluationInput(
                previousScores = prevScores,
                enabledHabitIds = enabledIds,
                prayers = prayerInputs,
                wajibStreakForToday = wajibStreakForToday,
                habitLogs = habitInputs,
                leaksToday = negativeLeaksToday,
                hasTaubahToday = hasTaubahToday,
                isBrakeActive = isBrakeActive,
                goldenDayMultiplier = goldenDayTier.multiplier,
                isLowEnergyMode = settings.isLowEnergyMode,
                isToday = isToday
            )
        )

        val city = resolveCity(settings)
        val schedule = PrayerTimesEngine.calculate(
            date = date,
            latitude = city.latitude,
            longitude = city.longitude,
            tzOffsetHours = city.tzOffsetHours
        )

        return DayEvaluationBundle(
            date = date,
            settings = settings,
            city = city,
            prayerSchedule = schedule,
            goldenDayTier = goldenDayTier,
            evaluation = evaluation,
            previousSnapshot = prevSnapshot,
            habitConfigs = configs,
            prayerLogs = prayerLogs,
            habitLogs = habitLogs,
            leakLogs = leakLogs,
            subjectiveMood = subjectiveMood,
            effectiveStreaks = effectiveStreaks,
            isBrakeActive = isBrakeActive
        )
    }

    private fun computeBrakeActive(
        leaksTwoDays: List<LeakLogEntity>,
        habitLogsTwoDays: List<HabitLogEntity>
    ): Boolean {
        val latestMajorSinTs = leaksTwoDays
            .filter { it.leakType == LeakType.MAJOR_SIN_OR_HAQQ_AL_NAS }
            .maxOfOrNull { it.timestampEpochMs } ?: return false

        val hasLaterTaubah = leaksTwoDays.any {
            it.leakType == LeakType.TAUBAH_COMPENSATION && it.timestampEpochMs > latestMajorSinTs
        }
        val hasLaterHaqqAlNasComp = habitLogsTwoDays.any {
            it.habitId == SeedHabitCatalog.BIRR_HAQQ_AL_NAS_ID &&
                it.completedCount >= 1 &&
                it.variant == HabitVariant.BOOSTER_HAQQ_AL_NAS &&
                it.updatedAtEpochMs > latestMajorSinTs
        }
        return !hasLaterTaubah && !hasLaterHaqqAlNasComp
    }

    private fun toPrayerSlotInputs(logs: List<PrayerLogEntity>): List<PrayerSlotInput> {
        val bySlot = logs.associateBy { it.slot }
        return PrayerSlot.entries.map { slot ->
            val entity = bySlot[slot]
            if (entity != null) {
                PrayerSlotInput(
                    slot = slot,
                    timing = entity.timing,
                    isJamaat = entity.isJamaat,
                    khushu = entity.khushu
                )
            } else {
                PrayerSlotInput(slot = slot, timing = PrayerTiming.UNLOGGED)
            }
        }
    }

    private data class CoreDayInputs(
        val settings: UserSettings,
        val configs: List<HabitConfigEntity>,
        val prayers: List<PrayerLogEntity>,
        val habits: List<HabitLogEntity>,
        val leaks: List<LeakLogEntity>
    )
}
