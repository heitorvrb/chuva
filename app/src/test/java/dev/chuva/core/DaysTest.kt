package dev.chuva.core

import dev.chuva.data.Forecast
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DaysTest {
    private fun forecast(zone: String, start: LocalDateTime, hours: Int, precip: (Int) -> Double?): Forecast {
        val z = ZoneId.of(zone)
        val startInstant = start.atZone(z).toInstant()
        // Open-Meteo entrega horários locais; em dias de DST eles se repetem ou pulam.
        val times = (0 until hours).map { startInstant.plusSeconds(3600L * it).atZone(z).toLocalDateTime().toString() }
        return Forecast(
            timezone = zone,
            fetchedAtEpochSec = 0,
            currentTempC = 20.0,
            hourlyTimes = times,
            hourlyTempC = List(hours) { 20.0 },
            hourlyPrecipMm = List(hours, precip),
            dailyDates = listOf(start.toLocalDate().toString(), start.toLocalDate().plusDays(1).toString()),
            dailyMinC = listOf(10.0, 11.0),
            dailyMaxC = listOf(20.0, null),
        )
    }

    @Test fun normalDay() {
        val f = forecast("America/Sao_Paulo", LocalDateTime.of(2026, 11, 27, 0, 0), 48) { if (it == 7) 0.7 else 0.0 }
        val d = f.dayView(LocalDate.of(2026, 11, 27))!!
        assertEquals(24, d.precipMm.size)
        assertEquals(0.7, d.precipMm[7], 0.0)
        assertEquals(10.0, d.minC!!, 0.0)
        assertEquals(20.0, d.maxC!!, 0.0)
        val t = f.dayView(LocalDate.of(2026, 11, 28))!!
        assertEquals(11.0, t.minC!!, 0.0)
        assertNull(t.maxC)
    }

    @Test fun nullPrecipIsZero() {
        val f = forecast("UTC", LocalDateTime.of(2026, 11, 27, 0, 0), 48) { null }
        assertEquals(List(24) { 0.0 }, f.dayView(LocalDate.of(2026, 11, 27))!!.precipMm)
    }

    @Test fun shortDstDayStill24Bars() {
        // 2026-03-29: Europa pula 02:00 -> 03:00 (23 horas)
        val f = forecast("Europe/Lisbon", LocalDateTime.of(2026, 3, 29, 0, 0), 47) { 1.0 }
        val d = f.dayView(LocalDate.of(2026, 3, 29))!!
        assertEquals(24, d.precipMm.size)
        assertEquals(0.0, d.precipMm[1], 0.0) // 01:00 em Lisboa vira 02:00 WEST -> hora 1 não existe
    }

    @Test fun longDstDaySumsRepeatedHour() {
        // 2026-10-25: Europa repete 01:00 (25 horas)
        val f = forecast("Europe/Lisbon", LocalDateTime.of(2026, 10, 25, 0, 0), 49) { 1.0 }
        val d = f.dayView(LocalDate.of(2026, 10, 25))!!
        assertEquals(24, d.precipMm.size)
        assertEquals(2.0, d.precipMm[1], 0.0)
    }

    @Test fun missingDateIsNull() {
        val f = forecast("UTC", LocalDateTime.of(2026, 11, 27, 0, 0), 48) { 0.0 }
        assertNull(f.dayView(LocalDate.of(2026, 12, 1)))
    }

    @Test fun localTodayUsesCityZone() {
        val f = forecast("Asia/Tokyo", LocalDateTime.of(2026, 11, 27, 0, 0), 48) { 0.0 }
        // 2026-11-27T20:00Z é 28/11 em Tóquio
        assertEquals(LocalDate.of(2026, 11, 28), f.localToday(Instant.parse("2026-11-27T20:00:00Z")))
    }
}
