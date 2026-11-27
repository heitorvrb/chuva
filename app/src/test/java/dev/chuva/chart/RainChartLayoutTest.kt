package dev.chuva.chart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RainChartLayoutTest {
    private val measure: (String) -> Float = { it.length * 6f }
    private val fmt: (Double) -> String = { "v$it" }

    private fun layout(
        p: List<Double>, mode: ChartMode, width: Float = 240f, height: Float = 100f,
        hour: (Int) -> String = { it.toString() },
    ) = layoutRainChart(p, width, height, mode, textSize = 10f, density = 1f, measure = measure, formatValue = fmt, formatHour = hour)

    private fun h(b: BarGeom) = b.bottom - b.top
    private fun rain(vararg pairs: Pair<Int, Double>) = List(24) { i -> pairs.firstOrNull { it.first == i }?.second ?: 0.0 }

    @Test fun alwaysTwentyFourBars() {
        for (mode in ChartMode.entries) {
            val l = layout(List(24) { 0.0 }, mode)
            assertEquals(24, l.bars.size)
            assertTrue(l.bars.all { h(it) == 0f })
            assertEquals((0 until 24).toList(), l.bars.map { it.hour })
        }
    }

    @Test fun barsAreOrderedAndInsideWidth() {
        val l = layout(rain(0 to 1.0, 23 to 1.0), ChartMode.APP)
        assertTrue(l.bars.zipWithNext().all { (a, b) -> a.right < b.left })
        assertTrue(l.bars.first().left >= 0f && l.bars.last().right <= 240f)
    }

    @Test fun minimumScaleIsTwoMm() {
        val l = layout(rain(3 to 1.0), ChartMode.APP)
        val full = l.baselineY - l.plotTop
        assertEquals(full / 2, h(l.bars[3]), 0.01f)
    }

    @Test fun scalesToMaxAboveTwoMm() {
        val l = layout(rain(3 to 4.0, 5 to 2.0), ChartMode.APP)
        val full = l.baselineY - l.plotTop
        assertEquals(full, h(l.bars[3]), 0.01f)
        assertEquals(full / 2, h(l.bars[5]), 0.01f)
    }

    @Test fun appLabelsEveryRainyHour() {
        val l = layout(rain(5 to 0.5, 6 to 0.7, 17 to 0.3), ChartMode.APP)
        assertEquals(listOf("v0.5", "v0.7", "v0.3"), l.valueLabels.map { it.text })
        assertEquals(l.bars[6].centerX, l.valueLabels[1].x, 0.01f)
        assertTrue(l.valueLabels[1].y < l.bars[6].top)
    }

    @Test fun appHourLabelsEveryThreeHoursFromOne() {
        val l = layout(List(24) { 0.0 }, ChartMode.APP)
        assertEquals(listOf("1", "4", "7", "10", "13", "16", "19", "22"), l.hourLabels.map { it.text })
        assertEquals(24, l.ticks.size)
    }

    @Test fun widgetShowsOnlyMax() {
        val l = layout(rain(5 to 0.5, 6 to 4.0, 17 to 0.3), ChartMode.WIDGET)
        assertEquals(listOf("v4.0"), l.valueLabels.map { it.text })
        assertTrue(l.valueLabels[0].y < l.bars[6].top)
        assertTrue(l.ticks.isEmpty())
    }

    @Test fun widgetTieUsesFirstHour() {
        val l = layout(rain(4 to 2.0, 9 to 2.0), ChartMode.WIDGET)
        assertEquals(1, l.valueLabels.size)
        assertEquals(l.bars[4].centerX, l.valueLabels[0].x, 0.01f)
    }

    @Test fun widgetDryDayHasNoValue() {
        assertTrue(layout(List(24) { 0.0 }, ChartMode.WIDGET).valueLabels.isEmpty())
    }

    @Test fun widgetMaxLabelStaysInsideWidth() {
        val l = layout(rain(23 to 3.0), ChartMode.WIDGET)
        val w = measure(l.valueLabels[0].text)
        assertTrue(l.valueLabels[0].x + w / 2 <= 240f)
    }

    @Test fun widgetHourLabelsWide() {
        assertEquals(listOf("0", "6", "12", "18"), layout(List(24) { 0.0 }, ChartMode.WIDGET).hourLabels.map { it.text })
    }

    @Test fun widgetHourLabelsDropZeroWhenItDoesNotFit() {
        val l = layout(List(24) { 0.0 }, ChartMode.WIDGET, hour = { "$it:00" })
        assertEquals(listOf("6:00", "12:00", "18:00"), l.hourLabels.map { it.text })
    }

    @Test fun widgetHourLabelsOnlyNoonWhenNarrow() {
        val l = layout(List(24) { 0.0 }, ChartMode.WIDGET, width = 60f, hour = { "$it:00" })
        assertEquals(listOf("12:00"), l.hourLabels.map { it.text })
    }

    @Test fun widgetHourLabelsNoneWhenTiny() {
        assertTrue(layout(List(24) { 0.0 }, ChartMode.WIDGET, width = 20f, hour = { "$it:00" }).hourLabels.isEmpty())
    }

    @Test fun appLabelsDoNotOverlap() {
        // rótulos "v0.2"/"v0.3" têm 24 px e as barras ficam a 10 px: precisam escalonar
        val l = layout(rain(19 to 0.2, 20 to 0.3, 21 to 0.1), ChartMode.APP)
        val boxes = l.valueLabels.map { val w = measure(it.text); floatArrayOf(it.x - w / 2, it.y - 10f, it.x + w / 2, it.y) }
        for (i in boxes.indices) for (j in i + 1 until boxes.size) {
            val a = boxes[i]; val b = boxes[j]
            val overlap = a[0] < b[2] && b[0] < a[2] && a[1] < b[3] && b[1] < a[3]
            assertTrue("labels $i and $j overlap", !overlap)
        }
    }

    @Test fun appLabelsStayInsideWidth() {
        val l = layout(rain(0 to 0.3, 23 to 0.3), ChartMode.APP)
        l.valueLabels.forEach {
            val w = measure(it.text)
            assertTrue(it.x - w / 2 >= 0f && it.x + w / 2 <= 240f)
        }
    }

    @Test fun appLabelsNeverLeaveTheTopOrCoverBars() {
        // barras coladas no máximo do dia: rótulos escalonados não podem sair do topo nem cobrir barras
        val l = layout(rain(10 to 4.0, 11 to 4.0, 12 to 3.9, 13 to 4.0), ChartMode.APP)
        l.valueLabels.forEach { t ->
            assertTrue("label top ${t.y - 10f} above canvas", t.y - 10f >= 0f)
            val w = measure(t.text)
            l.bars.forEach { b ->
                val overlap = t.x - w / 2 < b.right && b.left < t.x + w / 2 && t.y - 10f < b.bottom && b.top < t.y
                assertTrue("label ${t.text} covers bar ${b.hour}", !overlap || b.bottom == b.top)
            }
        }
    }
}
