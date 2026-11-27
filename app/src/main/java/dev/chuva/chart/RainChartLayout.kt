package dev.chuva.chart

import kotlin.math.max

enum class ChartMode { APP, WIDGET }

data class BarGeom(val hour: Int, val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val centerX: Float get() = (left + right) / 2
}

/** [x] é o centro do texto, [y] a linha de base. */
data class TextGeom(val text: String, val x: Float, val y: Float)

data class ChartLayout(
    val bars: List<BarGeom>,
    val valueLabels: List<TextGeom>,
    val hourLabels: List<TextGeom>,
    val ticks: List<Float>,
    val baselineY: Float,
    val plotTop: Float,
)

const val MIN_SCALE_MM = 2.0
private const val BAR_FRACTION = 0.55f
private val APP_HOURS = listOf(1, 4, 7, 10, 13, 16, 19, 22)
private val WIDGET_HOUR_SETS = listOf(listOf(0, 6, 12, 18), listOf(6, 12, 18), listOf(12))

/**
 * Geometria pura do gráfico de chuva (sem Android), compartilhada por app e widget.
 * APP: valor em toda barra com chuva, horas 1,4,…,22, tiques em toda hora.
 * WIDGET: só o valor máximo do dia e o mínimo de horas que couber.
 */
fun layoutRainChart(
    precipMm: List<Double>,
    width: Float,
    height: Float,
    mode: ChartMode,
    textSize: Float,
    density: Float,
    measure: (String) -> Float,
    formatValue: (Double) -> String,
    formatHour: (Int) -> String,
): ChartLayout {
    val values = List(24) { precipMm.getOrNull(it)?.coerceAtLeast(0.0) ?: 0.0 }
    val slot = width / 24f
    val center = { h: Int -> slot * (h + 0.5f) }
    val gap = 2f * density

    val hours = when (mode) {
        ChartMode.APP -> APP_HOURS
        ChartMode.WIDGET -> WIDGET_HOUR_SETS.firstOrNull { fitsHours(it, width, center, measure, formatHour, 4f * density) }
            ?: emptyList()
    }
    val tickLen = if (mode == ChartMode.APP) 5f * density else 0f
    val hourArea = if (hours.isEmpty()) 0f else textSize + gap + tickLen
    val baselineY = height - hourArea - (if (hours.isEmpty()) 0f else gap)
    val maxMm = values.max()
    val hasValues = maxMm > 0.0
    val plotTop = if (hasValues || mode == ChartMode.APP) textSize + 2 * gap else gap
    val scale = max(maxMm, MIN_SCALE_MM)
    val plotHeight = (baselineY - plotTop).coerceAtLeast(0f)

    val barWidth = slot * BAR_FRACTION
    val bars = values.mapIndexed { h, mm ->
        val bh = (mm / scale * plotHeight).toFloat()
        BarGeom(h, center(h) - barWidth / 2, baselineY - bh, center(h) + barWidth / 2, baselineY)
    }

    val valueLabels = when (mode) {
        ChartMode.APP -> values.indices.filter { values[it] > 0.0 }
            .map { TextGeom(formatValue(values[it]), center(it), bars[it].top - gap) }
        ChartMode.WIDGET -> if (!hasValues) emptyList() else {
            val h = values.indexOfFirst { it == maxMm }
            val text = formatValue(maxMm)
            val half = measure(text) / 2
            val x = center(h).coerceIn(half, max(half, width - half))
            listOf(TextGeom(text, x, bars[h].top - gap))
        }
    }

    val hourLabels = hours.map { TextGeom(formatHour(it), center(it), height - gap) }
    val ticks = if (mode == ChartMode.APP) (0 until 24).map(center) else emptyList()
    return ChartLayout(bars, valueLabels, hourLabels, ticks, baselineY, plotTop)
}

private fun fitsHours(
    hours: List<Int>, width: Float, center: (Int) -> Float,
    measure: (String) -> Float, formatHour: (Int) -> String, minGap: Float,
): Boolean {
    val spans = hours.map { h -> val w = measure(formatHour(h)); center(h) - w / 2 to center(h) + w / 2 }
    if (spans.first().first < 0f || spans.last().second > width) return false
    return spans.zipWithNext().all { (a, b) -> b.first - a.second >= minGap }
}
