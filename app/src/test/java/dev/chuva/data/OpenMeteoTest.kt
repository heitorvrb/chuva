package dev.chuva.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class OpenMeteoTest {
    private fun fixture(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()

    @Test fun parsesForecast() {
        val f = parseForecast(fixture("forecast.json"), fetchedAtEpochSec = 100)
        assertEquals("America/Sao_Paulo", f.timezone)
        assertEquals(100L, f.fetchedAtEpochSec)
        assertEquals(23.4, f.currentTempC!!, 0.0)
        assertEquals("2026-11-27T00:00", f.hourlyTimes[0])
        assertEquals(0.5, f.hourlyPrecipMm[5]!!, 0.0)
        assertNull(f.hourlyPrecipMm[6])
        assertEquals(listOf("2026-11-27", "2026-11-28"), f.dailyDates)
        assertEquals(17.0, f.dailyMinC[0]!!, 0.0)
    }

    @Test fun forecastUrlUsesDotEvenInPtBr() {
        val old = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))
        try {
            val url = forecastUrl(-23.5505, -46.6333)
            assertTrue(url, url.contains("latitude=-23.5505&longitude=-46.6333"))
            assertTrue(url.contains("hourly=temperature_2m,precipitation"))
            assertTrue(url.contains("timezone=auto"))
            assertTrue(url.contains("forecast_days=3"))
        } finally {
            Locale.setDefault(old)
        }
    }

    @Test fun parsesGeocoding() {
        val r = parseGeocoding(fixture("geocoding.json"))
        assertEquals(2, r.size)
        assertEquals("São Paulo", r[0].name)
        assertEquals("Brazil", r[0].country)
        assertNull(r[1].admin1)
    }

    @Test fun geocodingWithoutResultsIsEmpty() {
        assertEquals(emptyList<CityCandidate>(), parseGeocoding("""{"generationtime_ms":0.1}"""))
    }

    @Test fun geocodingUrlEncodes() {
        assertEquals(
            "https://geocoding-api.open-meteo.com/v1/search?name=S%C3%A3o+Paulo&count=10&language=pt&format=json",
            geocodingUrl("São Paulo", "pt"),
        )
    }
}
