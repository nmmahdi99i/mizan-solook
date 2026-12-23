package com.solook.mizan.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.solook.mizan.domain.model.PrayerSlot
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitConfigDao {

    @Query("SELECT * FROM habit_configs ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<HabitConfigEntity>>

    @Query("SELECT * FROM habit_configs ORDER BY sortOrder ASC")
    suspend fun getAll(): List<HabitConfigEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<HabitConfigEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(items: List<HabitConfigEntity>)

    @Query("UPDATE habit_configs SET isEnabled = :enabled, enabledAtEpochMs = :epochMs WHERE habitId = :habitId")
    suspend fun setEnabled(habitId: String, enabled: Boolean, epochMs: Long)

    @Query("UPDATE habit_configs SET isChehellehGoalActive = :active, chehellehStartDate = :startDate WHERE habitId = :habitId")
    suspend fun updateChehelleh(habitId: String, active: Boolean, startDate: String?)

    @Query("DELETE FROM habit_configs")
    suspend fun clearAll()
}

@Dao
interface PrayerLogDao {

    @Query("SELECT * FROM prayer_logs WHERE logicalDate = :date")
    fun observeByDate(date: String): Flow<List<PrayerLogEntity>>

    @Query("SELECT * FROM prayer_logs WHERE logicalDate = :date")
    suspend fun getByDate(date: String): List<PrayerLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PrayerLogEntity)

    @Query("DELETE FROM prayer_logs WHERE logicalDate = :date AND slot = :slot")
    suspend fun deleteSlot(date: String, slot: PrayerSlot)

    @Query("SELECT * FROM prayer_logs ORDER BY logicalDate ASC")
    suspend fun getAll(): List<PrayerLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PrayerLogEntity>)

    @Query("DELETE FROM prayer_logs")
    suspend fun clearAll()
}

@Dao
interface HabitLogDao {

    @Query("SELECT * FROM habit_logs WHERE logicalDate = :date")
    fun observeByDate(date: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE logicalDate = :date")
    suspend fun getByDate(date: String): List<HabitLogEntity>

    @Query("SELECT * FROM habit_logs WHERE logicalDate = :date AND habitId = :habitId LIMIT 1")
    suspend fun getByDateAndHabit(date: String, habitId: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE logicalDate = :date AND habitId = :habitId")
    suspend fun delete(date: String, habitId: String)

    @Query("SELECT * FROM habit_logs ORDER BY logicalDate ASC")
    suspend fun getAll(): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HabitLogEntity>)

    @Query("DELETE FROM habit_logs")
    suspend fun clearAll()
}

@Dao
interface LeakLogDao {

    @Query("SELECT * FROM leak_logs WHERE logicalDate = :date ORDER BY timestampEpochMs DESC")
    fun observeByDate(date: String): Flow<List<LeakLogEntity>>

    @Query("SELECT * FROM leak_logs WHERE logicalDate = :date ORDER BY timestampEpochMs ASC")
    suspend fun getByDate(date: String): List<LeakLogEntity>

    @Query("SELECT * FROM leak_logs WHERE logicalDate IN (:dates) ORDER BY timestampEpochMs ASC")
    suspend fun getByDates(dates: List<String>): List<LeakLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: LeakLogEntity): Long

    @Query("DELETE FROM leak_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM leak_logs ORDER BY timestampEpochMs ASC")
    suspend fun getAll(): List<LeakLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LeakLogEntity>)

    @Query("DELETE FROM leak_logs")
    suspend fun clearAll()
}

@Dao
interface DailySnapshotDao {

    @Query("SELECT * FROM daily_snapshots ORDER BY logicalDate DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<DailySnapshotEntity>>

    @Query("SELECT * FROM daily_snapshots WHERE logicalDate BETWEEN :fromDate AND :toDate ORDER BY logicalDate ASC")
    fun observeRange(fromDate: String, toDate: String): Flow<List<DailySnapshotEntity>>

    @Query("SELECT * FROM daily_snapshots WHERE logicalDate = :date LIMIT 1")
    suspend fun getByDate(date: String): DailySnapshotEntity?

    @Query("SELECT * FROM daily_snapshots WHERE logicalDate < :date AND isFinalized = 1 ORDER BY logicalDate DESC LIMIT 1")
    suspend fun getLatestFinalizedBefore(date: String): DailySnapshotEntity?

    @Query("SELECT * FROM daily_snapshots WHERE logicalDate < :date ORDER BY logicalDate DESC LIMIT 1")
    suspend fun getLatestBefore(date: String): DailySnapshotEntity?

    @Query("SELECT * FROM daily_snapshots ORDER BY logicalDate DESC LIMIT 1")
    suspend fun getLatest(): DailySnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailySnapshotEntity)

    @Query("SELECT * FROM daily_snapshots ORDER BY logicalDate ASC")
    suspend fun getAll(): List<DailySnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DailySnapshotEntity>)

    @Query("DELETE FROM daily_snapshots")
    suspend fun clearAll()
}

@Dao
interface SubjectiveMoodDao {

    @Query("SELECT * FROM subjective_moods WHERE logicalDate = :date LIMIT 1")
    fun observeByDate(date: String): Flow<SubjectiveMoodEntity?>

    @Query("SELECT * FROM subjective_moods WHERE logicalDate BETWEEN :fromDate AND :toDate ORDER BY logicalDate ASC")
    fun observeRange(fromDate: String, toDate: String): Flow<List<SubjectiveMoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SubjectiveMoodEntity)

    @Query("SELECT * FROM subjective_moods ORDER BY logicalDate ASC")
    suspend fun getAll(): List<SubjectiveMoodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SubjectiveMoodEntity>)

    @Query("DELETE FROM subjective_moods")
    suspend fun clearAll()
}

@Dao
interface JournalEntryDao {

    @Query("SELECT * FROM journal_entries ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query(
        "SELECT * FROM journal_entries " +
            "WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' " +
            "ORDER BY createdAtEpochMs DESC"
    )
    fun search(query: String): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: JournalEntryEntity): Long

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM journal_entries ORDER BY createdAtEpochMs ASC")
    suspend fun getAll(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<JournalEntryEntity>)

    @Query("DELETE FROM journal_entries")
    suspend fun clearAll()
}
