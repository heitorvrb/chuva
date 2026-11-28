package dev.chuva.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import dev.chuva.MainActivity
import dev.chuva.R
import dev.chuva.chart.ChartMode
import dev.chuva.chart.RainChartWidgetPreview
import dev.chuva.core.dayView
import dev.chuva.core.localToday
import dev.chuva.graph
import dev.chuva.ui.ChuvaTheme
import dev.chuva.ui.chartText
import kotlinx.coroutines.launch
import java.time.Instant
import androidx.datastore.preferences.core.Preferences

class RainWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, result)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }

        lifecycleScope.launch {
            val manager = GlanceAppWidgetManager(this@RainWidgetConfigActivity)
            val glanceId = runCatching { manager.getGlanceIdBy(appWidgetId) }.getOrElse { finish(); return@launch }
            val prefs: Preferences = getAppWidgetState(this@RainWidgetConfigActivity, PreferencesGlanceStateDefinition, glanceId)
            graph.cache.load()
            setContent {
                ChuvaTheme {
                    ConfigScreen(
                        initialCityId = prefs[WidgetKeys.CITY_ID],
                        initialOpacity = prefs[WidgetKeys.OPACITY] ?: WidgetKeys.DEFAULT_OPACITY,
                        onSave = { cityId, opacity ->
                            lifecycleScope.launch {
                                updateAppWidgetState(this@RainWidgetConfigActivity, glanceId) {
                                    it[WidgetKeys.CITY_ID] = cityId
                                    it[WidgetKeys.OPACITY] = opacity
                                }
                                RainWidget().update(this@RainWidgetConfigActivity, glanceId)
                                setResult(RESULT_OK, result)
                                finish()
                            }
                        },
                        onOpenApp = {
                            startActivity(Intent(this@RainWidgetConfigActivity, MainActivity::class.java))
                            finish()
                        },
                    )
                }
            }
        }
    }

    @Composable
    private fun ConfigScreen(
        initialCityId: String?,
        initialOpacity: Float,
        onSave: (String, Float) -> Unit,
        onOpenApp: () -> Unit,
    ) {
        val cities by graph.cities.cities.collectAsState()
        val forecasts by graph.cache.all.collectAsState()
        val settings by graph.settings.settings.collectAsState()
        var selected by remember { mutableStateOf(initialCityId?.takeIf { id -> cities.any { it.id == id } } ?: cities.firstOrNull()?.id) }
        var opacity by remember { mutableFloatStateOf(initialOpacity) }

        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().padding(16.dp),
        ) {
            if (cities.isEmpty()) {
                Text(stringResource(R.string.widget_no_cities), style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onOpenApp) { Text(stringResource(R.string.open_app)) }
                return@Column
            }
            // Prévia no tamanho 2×1
            val forecast = selected?.let { forecasts[it] }
            val day = forecast?.dayView(forecast.localToday(Instant.now()))
            Box(
                Modifier.align(Alignment.CenterHorizontally).width(180.dp).height(64.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF6B7F99))
            ) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = opacity)).padding(horizontal = 6.dp, vertical = 4.dp)) {
                    if (day != null) {
                        RainChartWidgetPreview(day.precipMm, chartText(this@RainWidgetConfigActivity, settings, ChartMode.WIDGET), Modifier.fillMaxSize())
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.widget_opacity), style = MaterialTheme.typography.titleSmall)
            Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0f..1f)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.widget_city), style = MaterialTheme.typography.titleSmall)
            LazyColumn(Modifier.weight(1f)) {
                items(cities, key = { it.id }) { c ->
                    Row(
                        Modifier.fillMaxWidth().clickable { selected = c.id }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == c.id, onClick = { selected = c.id })
                        Text(c.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Button(onClick = { selected?.let { onSave(it, opacity) } }, enabled = selected != null, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.save))
            }
        }
    }
}
