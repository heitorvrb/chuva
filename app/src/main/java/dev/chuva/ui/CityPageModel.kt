package dev.chuva.ui

import dev.chuva.core.Settings
import dev.chuva.core.dayView
import dev.chuva.core.formatTemp
import dev.chuva.core.localToday
import dev.chuva.data.City
import dev.chuva.data.Forecast
import java.time.Instant

enum class DaySelection { TODAY, TOMORROW }

data class CityPageModel(
    val title: String,
    val currentTemp: String?,
    val minTemp: String?,
    val maxTemp: String?,
    val precipMm: List<Double>?,
    /** Preenchido quando os dados têm mais de 90 min (provavelmente sem rede). */
    val staleSinceEpochSec: Long?,
)

private const val STALE_AFTER_SEC = 90 * 60
/** Mais velho que isso, a "temperatura atual" já não é atual: some da tela. */
private const val CURRENT_TEMP_MAX_AGE_SEC = 3 * 60 * 60

fun buildCityPageModel(
    city: City,
    forecast: Forecast?,
    settings: Settings,
    day: DaySelection,
    now: Instant,
): CityPageModel {
    if (forecast == null) return CityPageModel(city.name, null, null, null, null, null)
    val today = forecast.localToday(now)
    val date = if (day == DaySelection.TODAY) today else today.plusDays(1)
    val view = forecast.dayView(date)
    val fmt = { c: Double? -> c?.let { formatTemp(it, settings.tempUnit) } }
    return CityPageModel(
        title = city.name,
        currentTemp = if (day == DaySelection.TODAY && now.epochSecond - forecast.fetchedAtEpochSec <= CURRENT_TEMP_MAX_AGE_SEC) {
            fmt(forecast.currentTempC)
        } else null,
        minTemp = fmt(view?.minC),
        maxTemp = fmt(view?.maxC),
        precipMm = view?.precipMm,
        staleSinceEpochSec = forecast.fetchedAtEpochSec.takeIf { now.epochSecond - it > STALE_AFTER_SEC },
    )
}
