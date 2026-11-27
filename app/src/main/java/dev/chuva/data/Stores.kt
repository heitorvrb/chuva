package dev.chuva.data

import dev.chuva.core.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class City(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val isFromLocation: Boolean = false,
)

private val storeJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

/** Valor guardado num arquivo JSON, com escrita atômica e um StateFlow para observar. */
class JsonFileStore<T>(private val file: File, private val serializer: KSerializer<T>, default: () -> T) {
    private val mutex = Mutex()
    private val state = MutableStateFlow(load() ?: default())
    val flow: StateFlow<T> = state.asStateFlow()

    private fun load(): T? = runCatching {
        if (file.exists()) storeJson.decodeFromString(serializer, file.readText()) else null
    }.getOrNull()

    fun current(): T = state.value

    suspend fun update(transform: (T) -> T): T = mutex.withLock {
        val next = transform(state.value)
        withContext(Dispatchers.IO) {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(storeJson.encodeToString(serializer, next))
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
        state.value = next
        next
    }
}

class CityRepository(dir: File) {
    private val store = JsonFileStore(File(dir, "cities.json"), ListSerializer(City.serializer())) { emptyList() }
    val cities: StateFlow<List<City>> = store.flow

    fun get(id: String): City? = store.current().firstOrNull { it.id == id }

    suspend fun add(name: String, latitude: Double, longitude: Double): City {
        val city = City(UUID.randomUUID().toString(), name, latitude, longitude)
        store.update { it + city }
        return city
    }

    /** Atualiza a cidade vinda do GPS, ou cria uma se ainda não houver. */
    suspend fun upsertLocation(defaultName: String, latitude: Double, longitude: Double): City {
        var result: City? = null
        store.update { list ->
            val existing = list.firstOrNull { it.isFromLocation }
            if (existing != null) {
                val updated = existing.copy(latitude = latitude, longitude = longitude)
                result = updated
                list.map { if (it.id == existing.id) updated else it }
            } else {
                val c = City(UUID.randomUUID().toString(), defaultName, latitude, longitude, isFromLocation = true)
                result = c
                list + c
            }
        }
        return result!!
    }

    suspend fun rename(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        store.update { list -> list.map { if (it.id == id) it.copy(name = clean) else it } }
    }

    suspend fun remove(id: String) {
        store.update { list -> list.filterNot { it.id == id } }
    }
}

class SettingsRepository(dir: File, default: () -> Settings) {
    private val store = JsonFileStore(File(dir, "settings.json"), Settings.serializer(), default)
    val settings: StateFlow<Settings> = store.flow
    suspend fun update(transform: (Settings) -> Settings) { store.update(transform) }
}

/** Última previsão de cada cidade. App e widget leem daqui. */
class ForecastCache(private val dir: File) {
    private val mutex = Mutex()
    private val state = MutableStateFlow<Map<String, Forecast>>(emptyMap())
    val all: StateFlow<Map<String, Forecast>> = state.asStateFlow()
    @Volatile private var loaded = false

    private fun fileOf(cityId: String) = File(dir, "forecast-$cityId.json")

    private suspend fun ensureLoaded() {
        if (loaded) return
        withContext(Dispatchers.IO) {
            val map = dir.listFiles { f -> f.name.startsWith("forecast-") && f.name.endsWith(".json") }
                .orEmpty()
                .mapNotNull { f ->
                    val id = f.name.removePrefix("forecast-").removeSuffix(".json")
                    runCatching { id to storeJson.decodeFromString(Forecast.serializer(), f.readText()) }.getOrNull()
                }.toMap()
            state.value = map + state.value
        }
        loaded = true
    }

    suspend fun get(cityId: String): Forecast? = mutex.withLock { ensureLoaded(); state.value[cityId] }

    suspend fun load() = mutex.withLock { ensureLoaded() }

    suspend fun put(cityId: String, forecast: Forecast) = mutex.withLock {
        ensureLoaded()
        withContext(Dispatchers.IO) {
            dir.mkdirs()
            val tmp = File(dir, "forecast-$cityId.json.tmp")
            tmp.writeText(storeJson.encodeToString(Forecast.serializer(), forecast))
            val target = fileOf(cityId)
            if (!tmp.renameTo(target)) { target.delete(); tmp.renameTo(target) }
        }
        state.value = state.value + (cityId to forecast)
    }

    suspend fun delete(cityId: String) = mutex.withLock {
        ensureLoaded()
        withContext(Dispatchers.IO) { fileOf(cityId).delete() }
        state.value = state.value - cityId
    }
}

class ForecastRepository(
    private val api: OpenMeteo,
    private val cache: ForecastCache,
    private val nowEpochSec: () -> Long = { System.currentTimeMillis() / 1000 },
) {
    suspend fun refresh(city: City): Result<Forecast> = try {
        Result.success(api.forecast(city.latitude, city.longitude, nowEpochSec())).onSuccess { cache.put(city.id, it) }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
