package dev.chuva.core

import dev.chuva.data.Forecast
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Um dia na cidade: sempre 24 posições de chuva (mm), indexadas pela hora local. */
data class DayView(
    val date: LocalDate,
    val precipMm: List<Double>,
    val minC: Double?,
    val maxC: Double?,
)

fun Forecast.zone(): ZoneId = runCatching { ZoneId.of(timezone) }.getOrDefault(ZoneId.of("UTC"))

fun Forecast.localToday(now: Instant): LocalDate = now.atZone(zone()).toLocalDate()

fun Forecast.dayView(date: LocalDate): DayView? {
    val dayIndex = dailyDates.indexOf(date.toString())
    val bars = DoubleArray(24)
    var found = false
    hourlyTimes.forEachIndexed { i, t ->
        val time = runCatching { LocalDateTime.parse(t) }.getOrNull() ?: return@forEachIndexed
        if (time.toLocalDate() == date) {
            found = true
            // Hora repetida (fim do horário de verão) soma; hora pulada fica 0.
            bars[time.hour] += hourlyPrecipMm.getOrNull(i) ?: 0.0
        }
    }
    if (!found && dayIndex < 0) return null
    return DayView(
        date = date,
        precipMm = bars.toList(),
        minC = dailyMinC.getOrNull(dayIndex),
        maxC = dailyMaxC.getOrNull(dayIndex),
    )
}
