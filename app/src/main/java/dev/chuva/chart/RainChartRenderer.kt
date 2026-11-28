package dev.chuva.chart

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.core.graphics.createBitmap

const val RAIN_BLUE = 0xFF2EA3F2.toInt()

/** Cores do gráfico (ARGB). O widget usa sempre DARK, porque o fundo dele é preto. */
data class ChartColors(val bar: Int, val valueText: Int, val axis: Int, val hourText: Int) {
    companion object {
        val DARK = ChartColors(RAIN_BLUE, RAIN_BLUE, 0xFF9E9E9E.toInt(), 0xFFD0D0D0.toInt())
        val LIGHT = ChartColors(RAIN_BLUE, 0xFF1A7FC4.toInt(), 0xFF9E9E9E.toInt(), 0xFF555555.toInt())
    }
}

/** Textos que o gráfico precisa: valor em mm/in e rótulo de hora. */
class ChartText(val formatValue: (Double) -> String, val formatHour: (Int) -> String)

/** Desenha o gráfico num Canvas Android. Mesma rotina para o app (Compose) e o widget (Bitmap). */
fun drawRainChart(
    canvas: Canvas,
    precipMm: List<Double>,
    width: Float,
    height: Float,
    mode: ChartMode,
    density: Float,
    textSizePx: Float,
    text: ChartText,
    colors: ChartColors = ChartColors.DARK,
) {
    val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.valueText; textSize = textSizePx; textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colors.hourText; textSize = textSizePx; textAlign = Paint.Align.CENTER
    }
    val layout = layoutRainChart(
        precipMm, width, height, mode, textSizePx, density,
        measure = { valuePaint.measureText(it) }, formatValue = text.formatValue, formatHour = text.formatHour,
    )
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.bar }
    val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.axis; strokeWidth = density }

    canvas.drawLine(0f, layout.baselineY, width, layout.baselineY, axisPaint)
    layout.ticks.forEach { x -> canvas.drawLine(x, layout.baselineY, x, layout.baselineY + 5f * density, axisPaint) }
    val radius = 1.5f * density
    layout.bars.forEach { b ->
        if (b.bottom - b.top > 0f) canvas.drawRoundRect(RectF(b.left, b.top, b.right, b.bottom), radius, radius, barPaint)
    }
    layout.valueLabels.forEach { canvas.drawText(it.text, it.x, it.y, valuePaint) }
    layout.hourLabels.forEach { canvas.drawText(it.text, it.x, it.y, hourPaint) }
}

/** Bitmap transparente com o gráfico, para o widget. */
fun renderRainChartBitmap(
    precipMm: List<Double>,
    widthPx: Int,
    heightPx: Int,
    mode: ChartMode,
    density: Float,
    textSizePx: Float,
    text: ChartText,
): Bitmap {
    val bmp = createBitmap(widthPx.coerceAtLeast(1), heightPx.coerceAtLeast(1))
    bmp.eraseColor(Color.TRANSPARENT)
    drawRainChart(Canvas(bmp), precipMm, widthPx.toFloat(), heightPx.toFloat(), mode, density, textSizePx, text)
    return bmp
}

@Composable
fun RainChart(precipMm: List<Double>, text: ChartText, colors: ChartColors, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val textPx = with(density) { 11f * fontScale * this.density }
    ComposeCanvas(modifier) {
        drawIntoCanvas { c ->
            drawRainChart(c.nativeCanvas, precipMm, size.width, size.height, ChartMode.APP, density.density, textPx, text, colors)
        }
    }
}

/** Mesmo desenho do widget, para a prévia na tela de configuração. */
@Composable
fun RainChartWidgetPreview(precipMm: List<Double>, text: ChartText, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    ComposeCanvas(modifier) {
        drawIntoCanvas { c ->
            drawRainChart(c.nativeCanvas, precipMm, size.width, size.height, ChartMode.WIDGET, density.density, 10f * density.density, text)
        }
    }
}
