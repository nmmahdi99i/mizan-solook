package com.solook.mizan.data.local.db

import androidx.room.TypeConverter
import com.solook.mizan.domain.model.HabitVariant
import com.solook.mizan.domain.model.KhushuLevel
import com.solook.mizan.domain.model.LeakType
import com.solook.mizan.domain.model.PrayerSlot
import com.solook.mizan.domain.model.PrayerTiming
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Room TypeConverters for domain enums plus safe JSON map helpers for snapshot streaks.
 */
class MizanConverters {

    @TypeConverter
    fun fromPrayerSlot(value: PrayerSlot): String = value.name

    @TypeConverter
    fun toPrayerSlot(value: String): PrayerSlot =
        runCatching { PrayerSlot.valueOf(value) }.getOrDefault(PrayerSlot.FAJR)

    @TypeConverter
    fun fromPrayerTiming(value: PrayerTiming): String = value.name

    @TypeConverter
    fun toPrayerTiming(value: String): PrayerTiming =
        runCatching { PrayerTiming.valueOf(value) }.getOrDefault(PrayerTiming.UNLOGGED)

    @TypeConverter
    fun fromKhushuLevel(value: KhushuLevel): String = value.name

    @TypeConverter
    fun toKhushuLevel(value: String): KhushuLevel =
        runCatching { KhushuLevel.valueOf(value) }.getOrDefault(KhushuLevel.NORMAL)

    @TypeConverter
    fun fromHabitVariant(value: HabitVariant): String = value.name

    @TypeConverter
    fun toHabitVariant(value: String): HabitVariant =
        runCatching { HabitVariant.valueOf(value) }.getOrDefault(HabitVariant.DEFAULT)

    @TypeConverter
    fun fromLeakType(value: LeakType): String = value.name

    @TypeConverter
    fun toLeakType(value: String): LeakType =
        runCatching { LeakType.valueOf(value) }.getOrDefault(LeakType.MINOR_SLIP)

    companion object {
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

        fun encodeIntMap(map: Map<String, Int>): String =
            runCatching { json.encodeToString(map) }.getOrDefault("{}")

        fun decodeIntMap(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            return runCatching { json.decodeFromString<Map<String, Int>>(raw) }
                .getOrDefault(emptyMap())
        }

        fun encodeStringMap(map: Map<String, String>): String =
            runCatching { json.encodeToString(map) }.getOrDefault("{}")

        fun decodeStringMap(raw: String): Map<String, String> {
            if (raw.isBlank()) return emptyMap()
            return runCatching { json.decodeFromString<Map<String, String>>(raw) }
                .getOrDefault(emptyMap())
        }
    }
}
