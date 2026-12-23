package com.solook.mizan.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.solook.mizan.domain.catalog.SeedHabitCatalog

@Database(
    entities = [
        HabitConfigEntity::class,
        PrayerLogEntity::class,
        HabitLogEntity::class,
        LeakLogEntity::class,
        DailySnapshotEntity::class,
        SubjectiveMoodEntity::class,
        JournalEntryEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(MizanConverters::class)
abstract class MizanDatabase : RoomDatabase() {

    abstract fun habitConfigDao(): HabitConfigDao
    abstract fun prayerLogDao(): PrayerLogDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun leakLogDao(): LeakLogDao
    abstract fun dailySnapshotDao(): DailySnapshotDao
    abstract fun subjectiveMoodDao(): SubjectiveMoodDao
    abstract fun journalEntryDao(): JournalEntryDao

    /**
     * Inserts any missing catalog habits without overwriting existing user enable/Chehelleh settings.
     */
    suspend fun seedInitialHabitsIfNeeded() {
        val now = System.currentTimeMillis()
        val seedEntities = SeedHabitCatalog.allHabits.map { def ->
            HabitConfigEntity(
                habitId = def.id,
                isEnabled = def.defaultEnabled,
                isChehellehGoalActive = false,
                chehellehStartDate = null,
                enabledAtEpochMs = if (def.defaultEnabled) now else 0L,
                sortOrder = def.sortOrder
            )
        }
        habitConfigDao().insertMissing(seedEntities)
    }

    companion object {
        private const val DB_NAME = "mizan_solook.db"

        fun create(context: Context): MizanDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                MizanDatabase::class.java,
                DB_NAME
            ).build()
        }
    }
}
