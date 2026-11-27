package dev.chuva.core

import kotlinx.serialization.Serializable
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToLong

enum class TempUnit { CELSIUS, FAHRENHEIT }
enum class PrecipUnit { MM, INCH }

@Serializable
data class Settings(val tempUnit: TempUnit, val precipUnit: PrecipUnit)

private val fahrenheitCountries = setOf("US", "LR", "MM", "BS", "BZ", "KY", "PW")

fun defaultSettings(locale: Locale): Settings = Settings(
    tempUnit = if (locale.country in fahrenheitCountries) TempUnit.FAHRENHEIT else TempUnit.CELSIUS,
    precipUnit = if (locale.country == "US") PrecipUnit.INCH else PrecipUnit.MM,
)

fun formatTemp(celsius: Double, unit: TempUnit): String {
    val v = if (unit == TempUnit.FAHRENHEIT) celsius * 9 / 5 + 32 else celsius
    val rounded = v.roundToLong()
    return "${if (rounded == 0L) 0L else rounded}°"
}

const val MM_PER_INCH = 25.4

fun formatPrecip(mm: Double, unit: PrecipUnit, locale: Locale, withUnit: Boolean): String {
    val symbols = DecimalFormatSymbols.getInstance(locale)
    val (value, pattern, suffix) = when (unit) {
        PrecipUnit.MM -> Triple(mm, "0.#", "mm")
        PrecipUnit.INCH -> Triple(mm / MM_PER_INCH, "0.0##", "in")
    }
    val text = DecimalFormat(pattern, symbols).format(value)
    return if (withUnit) "$text $suffix" else text
}
