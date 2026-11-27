package dev.chuva.ui

import android.content.Context
import android.text.format.DateFormat
import dev.chuva.chart.ChartMode
import dev.chuva.chart.ChartText
import dev.chuva.core.Settings
import dev.chuva.core.formatPrecip
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Textos do gráfico: app mostra valores sem unidade e horas "01"; widget mostra "4 mm" e horas "6". */
fun chartText(context: Context, settings: Settings, mode: ChartMode): ChartText {
    val locale = Locale.getDefault()
    val is24h = DateFormat.is24HourFormat(context)
    val ampm = DateTimeFormatter.ofPattern("h a", locale)
    val formatHour: (Int) -> String = { h ->
        when {
            !is24h -> LocalTime.of(h, 0).format(ampm)
            mode == ChartMode.APP -> "%02d".format(locale, h)
            else -> h.toString()
        }
    }
    val formatValue: (Double) -> String = { mm ->
        formatPrecip(mm, settings.precipUnit, locale, withUnit = mode == ChartMode.WIDGET)
    }
    return ChartText(formatValue, formatHour)
}

/** "14:00" se foi hoje; "25/11 14:00" (formato do sistema) se foi outro dia. */
fun formatClock(context: Context, epochSec: Long): String {
    val date = java.util.Date(epochSec * 1000)
    val time = DateFormat.getTimeFormat(context).format(date)
    val sameDay = android.text.format.DateUtils.isToday(epochSec * 1000)
    return if (sameDay) time else "${DateFormat.getMediumDateFormat(context).format(date)} $time"
}

/** Código de idioma que a Open-Meteo entende (o Android ainda usa códigos antigos). */
fun apiLanguage(locale: java.util.Locale): String = when (locale.language) {
    "in" -> "id"
    "iw" -> "he"
    "ji" -> "yi"
    else -> locale.language
}
