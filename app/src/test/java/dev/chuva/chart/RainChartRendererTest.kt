package dev.chuva.chart

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = android.app.Application::class)
class RainChartRendererTest {
    private val text = ChartText({ "%.1f".format(it) }, { it.toString() })

    private fun bluePixels(p: List<Double>): Int {
        val bmp = renderRainChartBitmap(p, 240, 100, ChartMode.WIDGET, 1f, 10f, text)
        var n = 0
        for (x in 0 until bmp.width) for (y in 0 until bmp.height) if (bmp.getPixel(x, y) == RAIN_BLUE) n++
        return n
    }

    @Test fun rainyDayDrawsBlueBars() = assertTrue(bluePixels(List(24) { if (it == 6) 3.0 else 0.0 }) > 50)
    @Test fun dryDayDrawsNoBars() = assertFalse(bluePixels(List(24) { 0.0 }) > 0)
}
