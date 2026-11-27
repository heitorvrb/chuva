package dev.chuva.data

import dev.chuva.core.PrecipUnit
import dev.chuva.core.Settings
import dev.chuva.core.TempUnit
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class StoresTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun citiesPersistAcrossInstances() = runTest {
        val dir = tmp.root
        val repo = CityRepository(dir)
        val a = repo.add("São Paulo", -23.5, -46.6)
        repo.add("Lisboa", 38.7, -9.1)
        repo.rename(a.id, "Sampa")
        val again = CityRepository(dir)
        assertEquals(listOf("Sampa", "Lisboa"), again.cities.value.map { it.name })
    }

    @Test fun renameIgnoresBlank() = runTest {
        val repo = CityRepository(tmp.root)
        val a = repo.add("Recife", 0.0, 0.0)
        repo.rename(a.id, "   ")
        assertEquals("Recife", repo.get(a.id)!!.name)
    }

    @Test fun locationCityIsReusedNotDuplicated() = runTest {
        val repo = CityRepository(tmp.root)
        val first = repo.upsertLocation("Minha localização", 1.0, 2.0)
        repo.rename(first.id, "Casa")
        val second = repo.upsertLocation("Minha localização", 3.0, 4.0)
        assertEquals(first.id, second.id)
        assertEquals(1, repo.cities.value.size)
        assertEquals("Casa", second.name)
        assertEquals(3.0, second.latitude, 0.0)
    }

    @Test fun removeCity() = runTest {
        val repo = CityRepository(tmp.root)
        val a = repo.add("A", 0.0, 0.0)
        repo.remove(a.id)
        assertTrue(repo.cities.value.isEmpty())
    }

    @Test fun settingsDefaultThenPersist() = runTest {
        val repo = SettingsRepository(tmp.root) { Settings(TempUnit.CELSIUS, PrecipUnit.MM) }
        repo.update { it.copy(tempUnit = TempUnit.FAHRENHEIT) }
        val again = SettingsRepository(tmp.root) { Settings(TempUnit.CELSIUS, PrecipUnit.MM) }
        assertEquals(TempUnit.FAHRENHEIT, again.settings.value.tempUnit)
    }

    @Test fun corruptFileFallsBackToDefault() = runTest {
        tmp.newFile("cities.json").writeText("{not json")
        assertTrue(CityRepository(tmp.root).cities.value.isEmpty())
    }

    private fun forecast(t: Long) = Forecast("UTC", t, 1.0, emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

    @Test fun forecastCachePersistsAndDeletes() = runTest {
        val cache = ForecastCache(tmp.root)
        cache.put("a", forecast(5))
        assertEquals(5L, ForecastCache(tmp.root).get("a")!!.fetchedAtEpochSec)
        cache.delete("a")
        assertNull(ForecastCache(tmp.root).get("a"))
    }

    @Test fun refreshFailureKeepsCache() = runTest {
        val cache = ForecastCache(tmp.root)
        cache.put("a", forecast(5))
        val repo = ForecastRepository(OpenMeteo { throw java.io.IOException("offline") }, cache)
        val r = repo.refresh(City("a", "A", 0.0, 0.0))
        assertTrue(r.isFailure)
        assertEquals(5L, cache.get("a")!!.fetchedAtEpochSec)
    }

    @Test fun refreshSuccessStores() = runTest {
        val body = javaClass.classLoader!!.getResource("forecast.json")!!.readText()
        val cache = ForecastCache(tmp.root)
        val repo = ForecastRepository(OpenMeteo { body }, cache) { 42 }
        assertTrue(repo.refresh(City("a", "A", 0.0, 0.0)).isSuccess)
        assertEquals(42L, cache.get("a")!!.fetchedAtEpochSec)
    }
}
