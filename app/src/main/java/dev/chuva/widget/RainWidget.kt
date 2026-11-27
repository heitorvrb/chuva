package dev.chuva.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity as startActivityAction
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import dev.chuva.MainActivity
import dev.chuva.R
import dev.chuva.chart.ChartMode
import dev.chuva.chart.renderRainChartBitmap
import dev.chuva.core.dayView
import dev.chuva.core.localToday
import dev.chuva.graph
import dev.chuva.ui.chartText
import java.time.Instant

object WidgetKeys {
    val CITY_ID = stringPreferencesKey("city_id")
    val OPACITY = floatPreferencesKey("opacity")
    const val DEFAULT_OPACITY = 0.5f
}

val CityIdParam = ActionParameters.Key<String>(MainActivity.EXTRA_CITY_ID)

class RainWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact
    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        context.graph.cache.load()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent { Content(appWidgetId) }
    }

    @Composable
    private fun Content(appWidgetId: Int) {
        val context = LocalContext.current
        val prefs = currentState<Preferences>()
        val opacity = prefs[WidgetKeys.OPACITY] ?: WidgetKeys.DEFAULT_OPACITY
        val g = context.graph
        val cities by g.cities.cities.collectAsState()
        val forecasts by g.cache.all.collectAsState()
        val settings by g.settings.settings.collectAsState()
        val city = prefs[WidgetKeys.CITY_ID]?.let { id -> cities.firstOrNull { it.id == id } }
        val forecast = city?.let { forecasts[it.id] }
        val day = forecast?.dayView(forecast.localToday(Instant.now()))

        val configure = Intent(context, RainWidgetConfigActivity::class.java)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val click = if (city == null) actionStartActivity(configure)
        else startActivityAction<MainActivity>(actionParametersOf(CityIdParam to city.id))

        Box(
            modifier = GlanceModifier.fillMaxSize()
                .background(ColorProvider(Color.Black.copy(alpha = opacity)))
                .cornerRadius(16.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .clickable(click),
            contentAlignment = Alignment.Center,
        ) {
            when {
                city == null -> Message(context.getString(R.string.widget_pick_city))
                day == null -> Message(context.getString(R.string.widget_no_data))
                else -> {
                    val size = LocalSize.current
                    val density = context.resources.displayMetrics.density
                    val w = ((size.width.value - 12) * density).toInt()
                    val h = ((size.height.value - 8) * density).toInt()
                    val bmp = renderRainChartBitmap(
                        day.precipMm, w, h, ChartMode.WIDGET, density,
                        textSizePx = 10f * density * context.resources.configuration.fontScale.coerceAtMost(1.3f),
                        text = chartText(context, settings, ChartMode.WIDGET),
                    )
                    Image(
                        provider = ImageProvider(bmp),
                        contentDescription = context.getString(R.string.rain_chart_description),
                        modifier = GlanceModifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    @Composable
    private fun Message(text: String) {
        Text(text, style = TextStyle(color = ColorProvider(Color.White), fontSize = 12.sp))
    }
}

class RainWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RainWidget()
}
