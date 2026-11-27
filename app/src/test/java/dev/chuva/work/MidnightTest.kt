package dev.chuva.work

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

class MidnightTest {
    @Test fun untilMidnightInCityZone() {
        // 2026-11-27T20:00Z = 17:00 em São Paulo -> faltam 7 h
        assertEquals(Duration.ofHours(7), delayUntilNextMidnight(ZoneId.of("America/Sao_Paulo"), Instant.parse("2026-11-27T20:00:00Z")))
    }

    @Test fun dstShortNight() {
        // Lisboa 2026-03-28 22:00 WET -> meia-noite de 29/03 ainda é WET: 2 h
        assertEquals(Duration.ofHours(2), delayUntilNextMidnight(ZoneId.of("Europe/Lisbon"), Instant.parse("2026-03-28T22:00:00Z")))
    }

    @Test fun exactlyMidnightSchedulesNextDay() {
        assertEquals(Duration.ofHours(24), delayUntilNextMidnight(ZoneId.of("UTC"), Instant.parse("2026-11-27T00:00:00Z")))
    }
}
