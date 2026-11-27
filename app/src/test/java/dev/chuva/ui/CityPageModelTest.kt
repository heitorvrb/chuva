package dev.chuva.ui

import dev.chuva.core.PrecipUnit
import dev.chuva.core.Settings
import dev.chuva.core.TempUnit
import dev.chuva.data.City
import dev.chuva.data.parseForecast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class CityPageModelTest {
    private val city = City("a", "São Paulo", 0.0, 0.0)
    private val c = Settings(TempUnit.CELSIUS, PrecipUnit.MM)
    // 2026-11-27T18:00 em São Paulo
    private val now = Instant.parse("2026-11-27T21:00:00Z")
    private val forecast = parseForecast(javaClass.classLoader!!.getResource("forecast.json")!!.readText(), fetchedAtEpochSec = now.epochSecond - 30 * 60)

    @Test fun today() {
        val m = buildCityPageModel(city, forecast, c, DaySelection.TODAY, now)
        assertEquals("São Paulo", m.title)
        assertEquals("23°", m.currentTemp)
        assertEquals("17°", m.minTemp)
        assertEquals("25°", m.maxTemp)
        assertEquals(0.5, m.precipMm!![5], 0.0)
    }

    @Test fun tomorrowHasNoCurrentTemp() {
        val m = buildCityPageModel(city, forecast, c, DaySelection.TOMORROW, now)
        assertNull(m.currentTemp)
        assertEquals("16°", m.minTemp)
        assertNull(m.maxTemp)
    }

    @Test fun fahrenheit() {
        val m = buildCityPageModel(city, forecast, Settings(TempUnit.FAHRENHEIT, PrecipUnit.MM), DaySelection.TODAY, now)
        assertEquals("74°", m.currentTemp)
    }

    @Test fun noForecast() {
        val m = buildCityPageModel(city, null, c, DaySelection.TODAY, now)
        assertNull(m.precipMm)
        assertNull(m.currentTemp)
    }

    @Test fun staleAfterNinetyMinutes() {
        val fresh = buildCityPageModel(city, forecast.copy(fetchedAtEpochSec = now.epochSecond - 60 * 60), c, DaySelection.TODAY, now)
        assertNull(fresh.staleSinceEpochSec)
        val old = buildCityPageModel(city, forecast.copy(fetchedAtEpochSec = now.epochSecond - 3 * 60 * 60), c, DaySelection.TODAY, now)
        assertEquals(now.epochSecond - 3 * 60 * 60, old.staleSinceEpochSec)
    }

    @Test fun oldDataHidesCurrentTemp() {
        val m = buildCityPageModel(city, forecast.copy(fetchedAtEpochSec = now.epochSecond - 4 * 60 * 60), c, DaySelection.TODAY, now)
        assertNull(m.currentTemp)
    }

    @Test fun recentDataKeepsCurrentTemp() {
        val m = buildCityPageModel(city, forecast.copy(fetchedAtEpochSec = now.epochSecond - 2 * 60 * 60), c, DaySelection.TODAY, now)
        assertEquals("23°", m.currentTemp)
    }
}
