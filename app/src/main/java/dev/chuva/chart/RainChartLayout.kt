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
    val scale = max(maxMm, MIN_SCALE_MM)
    val barWidth = slot * BAR_FRACTION
    fun barsFor(plotTop: Float): List<BarGeom> {
        val plotHeight = (baselineY - plotTop).coerceAtLeast(0f)
        return values.mapIndexed { h, mm ->
            val bh = (mm / scale * plotHeight).toFloat()
            BarGeom(h, center(h) - barWidth / 2, baselineY - bh, center(h) + barWidth / 2, baselineY)
        }
    }

    var plotTop = if (hasValues || mode == ChartMode.APP) textSize + 2 * gap else gap
    var bars = barsFor(plotTop)
    val valueLabels: List<TextGeom>
    when (mode) {
        ChartMode.APP -> {
            // Rótulos escalonados podem pedir mais de uma linha: encolhe as barras até caberem.
            var labels = placeAppLabels(values, bars, width, textSize, gap, measure, formatValue)
            repeat(6) {
                val overflow = -(labels.minOfOrNull { it.y - textSize } ?: 0f)
                if (overflow <= 0f) return@repeat
                plotTop = (plotTop + overflow + gap / 2).coerceAtMost(baselineY)
                bars = barsFor(plotTop)
                labels = placeAppLabels(values, bars, width, textSize, gap, measure, formatValue)
            }
            valueLabels = labels
        }
        ChartMode.WIDGET -> valueLabels = if (!hasValues) emptyList() else {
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

/**
 * Um rótulo por barra com chuva, acima dela e dentro da largura. Se encostar num rótulo
 * vizinho já posto, sobe uma linha (escalonado), como fica legível em barras coladas.
 */
private fun placeAppLabels(
    values: List<Double>, bars: List<BarGeom>, width: Float, textSize: Float, gap: Float,
    measure: (String) -> Float, formatValue: (Double) -> String,
): List<TextGeom> {
    val placed = mutableListOf<Pair<TextGeom, Float>>() // rótulo e largura
    for (h in values.indices) {
        if (values[h] <= 0.0) continue
        val text = formatValue(values[h])
        val w = measure(text)
        val x = bars[h].centerX.coerceIn(w / 2, max(w / 2, width - w / 2))
        var y = bars[h].top - gap
        fun collides() = placed.any { (o, ow) ->
            x - w / 2 < o.x + ow / 2 + gap && o.x - ow / 2 < x + w / 2 + gap && y - textSize < o.y && o.y - textSize < y
        } || bars.any { b ->
            b.hour != h && b.bottom > b.top && x - w / 2 < b.right && b.left < x + w / 2 && y > b.top - gap / 2
        }
        while (collides()) y -= textSize + gap / 2
        placed += TextGeom(text, x, y) to w
    }
    return placed.map { it.first }
}

private fun fitsHours(
    hours: List<Int>, width: Float, center: (Int) -> Float,
    measure: (String) -> Float, formatHour: (Int) -> String, minGap: Float,
): Boolean {
    val spans = hours.map { h -> val w = measure(formatHour(h)); center(h) - w / 2 to center(h) + w / 2 }
    if (spans.first().first < 0f || spans.last().second > width) return false
    return spans.zipWithNext().all { (a, b) -> b.first - a.second >= minGap }
}
