package com.solook.mizan.data.local.assets

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class IranCityDto(
    val id: String,
    val nameFa: String,
    val latitude: Double,
    val longitude: Double,
    val tzOffsetHours: Double
)

@Serializable
data class DuaVerseDto(
    val arabic: String,
    val persian: String
)

@Serializable
data class DuaItemDto(
    val id: String,
    val titleFa: String,
    val subtitleFa: String,
    val linkedHabitId: String? = null,
    val category: String,
    val verses: List<DuaVerseDto>
)

/**
 * Loads and caches 100% offline JSON catalogs from assets/ (iran_cities.json & duas_catalog.json).
 */
class OfflineAssetsLoader(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Volatile
    private var cachedCities: List<IranCityDto>? = null

    @Volatile
    private var cachedDuas: List<DuaItemDto>? = null

    fun loadCities(): List<IranCityDto> {
        cachedCities?.let { return it }
        val loaded = runCatching {
            val raw = appContext.assets.open(CITIES_ASSET_FILE)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<List<IranCityDto>>(raw)
        }.getOrElse { listOf(DEFAULT_TEHRAN) }
            .ifEmpty { listOf(DEFAULT_TEHRAN) }

        cachedCities = loaded
        return loaded
    }

    fun findCityById(cityId: String): IranCityDto {
        val cities = loadCities()
        return cities.firstOrNull { it.id == cityId } ?: cities.firstOrNull() ?: DEFAULT_TEHRAN
    }

    fun loadDuas(): List<DuaItemDto> {
        cachedDuas?.let { return it }
        val loaded = runCatching {
            val raw = appContext.assets.open(DUAS_ASSET_FILE)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            json.decodeFromString<List<DuaItemDto>>(raw)
        }.getOrDefault(emptyList())

        cachedDuas = loaded
        return loaded
    }

    fun findDuaById(duaId: String): DuaItemDto? {
        return loadDuas().firstOrNull { it.id == duaId }
    }

    companion object {
        private const val CITIES_ASSET_FILE = "iran_cities.json"
        private const val DUAS_ASSET_FILE = "duas_catalog.json"

        val DEFAULT_TEHRAN = IranCityDto(
            id = "tehran",
            nameFa = "تهران",
            latitude = 35.6892,
            longitude = 51.3890,
            tzOffsetHours = 3.5
        )
    }
}
