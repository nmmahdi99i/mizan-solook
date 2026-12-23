package com.solook.mizan.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.solook.mizan.BuildConfig
import com.solook.mizan.data.local.db.DailySnapshotEntity
import com.solook.mizan.data.local.db.HabitConfigEntity
import com.solook.mizan.data.local.db.HabitLogEntity
import com.solook.mizan.data.local.db.JournalEntryEntity
import com.solook.mizan.data.local.db.LeakLogEntity
import com.solook.mizan.data.local.db.MizanDatabase
import com.solook.mizan.data.local.db.PrayerLogEntity
import com.solook.mizan.data.local.db.SubjectiveMoodEntity
import com.solook.mizan.data.local.prefs.AppThemeMode
import com.solook.mizan.data.local.prefs.UserPreferencesDataStore
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Serializable
data class BackupSettingsDto(
    val themeMode: String = AppThemeMode.SYSTEM.name,
    val isDiscreetMode: Boolean = false,
    val isLowEnergyMode: Boolean = false,
    val selectedCityId: String = "tehran",
    val useCustomCoordinates: Boolean = false,
    val customCityName: String = "موقعیت دستی",
    val customLatitude: Double = 35.6892,
    val customLongitude: Double = 51.3890,
    val customTzOffsetHours: Double = 3.5,
    val useFajrAsDayBoundary: Boolean = false,
    val dayBoundaryHour: Int = 4,
    val dayBoundaryMinute: Int = 0,
    val hijriOffsetDays: Int = 0,
    val duaFontSizeSp: Int = 22,
    val duaNightContrast: Boolean = false
)

@Serializable
data class BackupHabitConfigDto(
    val habitId: String,
    val isEnabled: Boolean,
    val isChehellehGoalActive: Boolean = false,
    val chehellehStartDate: String? = null,
    val enabledAtEpochMs: Long = 0L,
    val sortOrder: Int = 0
)

@Serializable
data class BackupPrayerLogDto(
    val logicalDate: String,
    val slot: String,
    val timing: String,
    val isJamaat: Boolean = false,
    val khushu: String = KhushuLevel.NORMAL.name,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupHabitLogDto(
    val logicalDate: String,
    val habitId: String,
    val completedCount: Int,
    val variant: String = HabitVariant.DEFAULT.name,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupLeakLogDto(
    val id: Long = 0L,
    val logicalDate: String,
    val leakType: String,
    val note: String = "",
    val timestampEpochMs: Long
)

@Serializable
data class BackupDailySnapshotDto(
    val logicalDate: String,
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
)

@Serializable
data class BackupSubjectiveMoodDto(
    val logicalDate: String,
    val peaceFeeling: Int,
    val connectionFeeling: Int,
    val note: String = "",
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupJournalEntryDto(
    val id: Long = 0L,
    val logicalDate: String,
    val title: String,
    val content: String,
    val category: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class MizanBackupDto(
    val schemaVersion: Int = 1,
    val appVersionName: String,
    val exportedAtEpochMs: Long,
    val settings: BackupSettingsDto,
    val habitConfigs: List<BackupHabitConfigDto>,
    val prayerLogs: List<BackupPrayerLogDto>,
    val habitLogs: List<BackupHabitLogDto>,
    val leakLogs: List<BackupLeakLogDto>,
    val dailySnapshots: List<BackupDailySnapshotDto>,
    val subjectiveMoods: List<BackupSubjectiveMoodDto>,
    val journalEntries: List<BackupJournalEntryDto>
)

data class BackupSummary(
    val habitConfigsCount: Int,
    val prayerLogsCount: Int,
    val habitLogsCount: Int,
    val snapshotsCount: Int,
    val journalEntriesCount: Int
)

/**
 * 100% offline JSON Backup & Atomic Transactional Restore via Android Storage Access Framework (SAF).
 * PIN hashes and salts are intentionally excluded from backups for device-local security.
 */
class BackupManager(
    context: Context,
    private val database: MizanDatabase,
    private val prefs: UserPreferencesDataStore
) {
    private val appContext = context.applicationContext
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun defaultBackupFileName(now: LocalDateTime = LocalDateTime.now()): String {
        val formatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmm", Locale.US)
        return "mizan_solook_backup_${now.format(formatter)}.json"
    }

    suspend fun exportToUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val currentSettings = prefs.getCurrentSettings()
            val habitConfigs = database.habitConfigDao().getAll()
            val prayerLogs = database.prayerLogDao().getAll()
            val habitLogs = database.habitLogDao().getAll()
            val leakLogs = database.leakLogDao().getAll()
            val snapshots = database.dailySnapshotDao().getAll()
            val moods = database.subjectiveMoodDao().getAll()
            val journals = database.journalEntryDao().getAll()

            val backupDto = MizanBackupDto(
                schemaVersion = CURRENT_SCHEMA_VERSION,
                appVersionName = BuildConfig.VERSION_NAME,
                exportedAtEpochMs = System.currentTimeMillis(),
                settings = BackupSettingsDto(
                    themeMode = currentSettings.themeMode.name,
                    isDiscreetMode = currentSettings.isDiscreetMode,
                    isLowEnergyMode = currentSettings.isLowEnergyMode,
                    selectedCityId = currentSettings.selectedCityId,
                    useCustomCoordinates = currentSettings.useCustomCoordinates,
                    customCityName = currentSettings.customCityName,
                    customLatitude = currentSettings.customLatitude,
                    customLongitude = currentSettings.customLongitude,
                    customTzOffsetHours = currentSettings.customTzOffsetHours,
                    useFajrAsDayBoundary = currentSettings.useFajrAsDayBoundary,
                    dayBoundaryHour = currentSettings.dayBoundaryHour,
                    dayBoundaryMinute = currentSettings.dayBoundaryMinute,
                    hijriOffsetDays = currentSettings.hijriOffsetDays,
                    duaFontSizeSp = currentSettings.duaFontSizeSp,
                    duaNightContrast = currentSettings.duaNightContrast
                ),
                habitConfigs = habitConfigs.map {
                    BackupHabitConfigDto(
                        habitId = it.habitId,
                        isEnabled = it.isEnabled,
                        isChehellehGoalActive = it.isChehellehGoalActive,
                        chehellehStartDate = it.chehellehStartDate,
                        enabledAtEpochMs = it.enabledAtEpochMs,
                        sortOrder = it.sortOrder
                    )
                },
                prayerLogs = prayerLogs.map {
                    BackupPrayerLogDto(
                        logicalDate = it.logicalDate,
                        slot = it.slot.name,
                        timing = it.timing.name,
                        isJamaat = it.isJamaat,
                        khushu = it.khushu.name,
                        updatedAtEpochMs = it.updatedAtEpochMs
                    )
                },
                habitLogs = habitLogs.map {
                    BackupHabitLogDto(
                        logicalDate = it.logicalDate,
                        habitId = it.habitId,
                        completedCount = it.completedCount,
                        variant = it.variant.name,
                        updatedAtEpochMs = it.updatedAtEpochMs
                    )
                },
                leakLogs = leakLogs.map {
                    BackupLeakLogDto(
                        id = it.id,
                        logicalDate = it.logicalDate,
                        leakType = it.leakType.name,
                        note = it.note,
                        timestampEpochMs = it.timestampEpochMs
                    )
                },
                dailySnapshots = snapshots.map {
                    BackupDailySnapshotDto(
                        logicalDate = it.logicalDate,
                        peaceScore = it.peaceScore,
                        connectionScore = it.connectionScore,
                        metaphysicalScore = it.metaphysicalScore,
                        shieldScore = it.shieldScore,
                        jinnDefenseScore = it.jinnDefenseScore,
                        jinnOffenseScore = it.jinnOffenseScore,
                        peaceCap = it.peaceCap,
                        connectionCap = it.connectionCap,
                        metaphysicalCap = it.metaphysicalCap,
                        shieldCap = it.shieldCap,
                        jinnDefenseCap = it.jinnDefenseCap,
                        jinnOffenseCap = it.jinnOffenseCap,
                        foundationMultiplier = it.foundationMultiplier,
                        goldenDayMultiplier = it.goldenDayMultiplier,
                        isLowEnergyDay = it.isLowEnergyDay,
                        isFinalized = it.isFinalized,
                        streaksJson = it.streaksJson,
                        weeklyLastCompletedJson = it.weeklyLastCompletedJson
                    )
                },
                subjectiveMoods = moods.map {
                    BackupSubjectiveMoodDto(
                        logicalDate = it.logicalDate,
                        peaceFeeling = it.peaceFeeling,
                        connectionFeeling = it.connectionFeeling,
                        note = it.note,
                        updatedAtEpochMs = it.updatedAtEpochMs
                    )
                },
                journalEntries = journals.map {
                    BackupJournalEntryDto(
                        id = it.id,
                        logicalDate = it.logicalDate,
                        title = it.title,
                        content = it.content,
                        category = it.category,
                        createdAtEpochMs = it.createdAtEpochMs,
                        updatedAtEpochMs = it.updatedAtEpochMs
                    )
                }
            )

            val payload = json.encodeToString(backupDto)
            val stream = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: error("امکان باز کردن مسیر ذخیره‌سازی وجود ندارد.")
            stream.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(payload)
            }

            BackupSummary(
                habitConfigsCount = habitConfigs.size,
                prayerLogsCount = prayerLogs.size,
                habitLogsCount = habitLogs.size,
                snapshotsCount = snapshots.size,
                journalEntriesCount = journals.size
            )
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = appContext.contentResolver.openInputStream(uri)
                ?: error("امکان خواندن فایل بکاپ وجود ندارد.")
            val rawText = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val dto = json.decodeFromString<MizanBackupDto>(rawText)

            require(dto.schemaVersion in 1..CURRENT_SCHEMA_VERSION) {
                "نسخه فایل بکاپ (${dto.schemaVersion}) با این نسخه از اپلیکیشن سازگار نیست."
            }

            val habitEntities = dto.habitConfigs.map {
                HabitConfigEntity(
                    habitId = it.habitId,
                    isEnabled = it.isEnabled,
                    isChehellehGoalActive = it.isChehellehGoalActive,
                    chehellehStartDate = it.chehellehStartDate,
                    enabledAtEpochMs = it.enabledAtEpochMs,
                    sortOrder = it.sortOrder
                )
            }
            val prayerEntities = dto.prayerLogs.map {
                PrayerLogEntity(
                    logicalDate = it.logicalDate,
                    slot = runCatching { PrayerSlot.valueOf(it.slot) }.getOrDefault(PrayerSlot.FAJR),
                    timing = runCatching { PrayerTiming.valueOf(it.timing) }.getOrDefault(PrayerTiming.UNLOGGED),
                    isJamaat = it.isJamaat,
                    khushu = runCatching { KhushuLevel.valueOf(it.khushu) }.getOrDefault(KhushuLevel.NORMAL),
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            }
            val habitLogEntities = dto.habitLogs.map {
                HabitLogEntity(
                    logicalDate = it.logicalDate,
                    habitId = it.habitId,
                    completedCount = it.completedCount,
                    variant = runCatching { HabitVariant.valueOf(it.variant) }.getOrDefault(HabitVariant.DEFAULT),
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            }
            val leakEntities = dto.leakLogs.map {
                LeakLogEntity(
                    id = it.id,
                    logicalDate = it.logicalDate,
                    leakType = runCatching { LeakType.valueOf(it.leakType) }.getOrDefault(LeakType.MINOR_SLIP),
                    note = it.note,
                    timestampEpochMs = it.timestampEpochMs
                )
            }
            val snapshotEntities = dto.dailySnapshots.map {
                DailySnapshotEntity(
                    logicalDate = it.logicalDate,
                    peaceScore = it.peaceScore,
                    connectionScore = it.connectionScore,
                    metaphysicalScore = it.metaphysicalScore,
                    shieldScore = it.shieldScore,
                    jinnDefenseScore = it.jinnDefenseScore,
                    jinnOffenseScore = it.jinnOffenseScore,
                    peaceCap = it.peaceCap,
                    connectionCap = it.connectionCap,
                    metaphysicalCap = it.metaphysicalCap,
                    shieldCap = it.shieldCap,
                    jinnDefenseCap = it.jinnDefenseCap,
                    jinnOffenseCap = it.jinnOffenseCap,
                    foundationMultiplier = it.foundationMultiplier,
                    goldenDayMultiplier = it.goldenDayMultiplier,
                    isLowEnergyDay = it.isLowEnergyDay,
                    isFinalized = it.isFinalized,
                    streaksJson = it.streaksJson,
                    weeklyLastCompletedJson = it.weeklyLastCompletedJson
                )
            }
            val moodEntities = dto.subjectiveMoods.map {
                SubjectiveMoodEntity(
                    logicalDate = it.logicalDate,
                    peaceFeeling = it.peaceFeeling.coerceIn(1, 10),
                    connectionFeeling = it.connectionFeeling.coerceIn(1, 10),
                    note = it.note,
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            }
            val journalEntities = dto.journalEntries.map {
                JournalEntryEntity(
                    id = it.id,
                    logicalDate = it.logicalDate,
                    title = it.title,
                    content = it.content,
                    category = it.category,
                    createdAtEpochMs = it.createdAtEpochMs,
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            }

            // Atomic transactional replace of all 7 Room tables
            database.withTransaction {
                database.habitConfigDao().clearAll()
                database.prayerLogDao().clearAll()
                database.habitLogDao().clearAll()
                database.leakLogDao().clearAll()
                database.dailySnapshotDao().clearAll()
                database.subjectiveMoodDao().clearAll()
                database.journalEntryDao().clearAll()

                database.habitConfigDao().upsertAll(habitEntities)
                database.prayerLogDao().insertAll(prayerEntities)
                database.habitLogDao().insertAll(habitLogEntities)
                database.leakLogDao().insertAll(leakEntities)
                database.dailySnapshotDao().insertAll(snapshotEntities)
                database.subjectiveMoodDao().insertAll(moodEntities)
                database.journalEntryDao().insertAll(journalEntities)
            }

            // Ensure any catalog habits added in newer versions are seeded without overwriting restored configs
            database.seedInitialHabitsIfNeeded()

            // Restore non-security preferences
            val s = dto.settings
            val theme = runCatching { AppThemeMode.valueOf(s.themeMode) }.getOrDefault(AppThemeMode.SYSTEM)
            prefs.restoreNonSecuritySettings(
                themeMode = theme,
                isDiscreetMode = s.isDiscreetMode,
                isLowEnergyMode = s.isLowEnergyMode,
                selectedCityId = s.selectedCityId,
                useCustomCoordinates = s.useCustomCoordinates,
                customCityName = s.customCityName,
                customLatitude = s.customLatitude,
                customLongitude = s.customLongitude,
                customTzOffsetHours = s.customTzOffsetHours,
                useFajrAsDayBoundary = s.useFajrAsDayBoundary,
                dayBoundaryHour = s.dayBoundaryHour,
                dayBoundaryMinute = s.dayBoundaryMinute,
                hijriOffsetDays = s.hijriOffsetDays,
                duaFontSizeSp = s.duaFontSizeSp,
                duaNightContrast = s.duaNightContrast
            )

            BackupSummary(
                habitConfigsCount = habitEntities.size,
                prayerLogsCount = prayerEntities.size,
                habitLogsCount = habitLogEntities.size,
                snapshotsCount = snapshotEntities.size,
                journalEntriesCount = journalEntities.size
            )
        }
    }

    companion object {
        private const val CURRENT_SCHEMA_VERSION = 1
    }
}
