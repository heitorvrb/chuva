package dev.chuva

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import dev.chuva.core.defaultSettings
import dev.chuva.data.CityRepository
import dev.chuva.data.ForecastCache
import dev.chuva.data.ForecastRepository
import dev.chuva.data.OpenMeteo
import dev.chuva.data.SettingsRepository
import dev.chuva.location.LocationFinder
import dev.chuva.widget.RainWidget
import dev.chuva.work.Scheduling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

class AppGraph(private val context: Context) {
    private val dir = File(context.filesDir, "data")
    val api = OpenMeteo()
    val cities = CityRepository(dir)
    val settings = SettingsRepository(dir) { defaultSettings(Locale.getDefault()) }
    val cache = ForecastCache(File(dir, "forecasts"))
    val forecasts = ForecastRepository(api, cache)
    val location = LocationFinder(context)

    /** Atualiza todas as cidades; retorna quantas falharam. */
    suspend fun refreshAll(): Int = coroutineScope {
        cities.cities.value.map { async { forecasts.refresh(it).isFailure } }.awaitAll().count { it }
    }

    suspend fun removeCity(id: String) {
        cities.remove(id)
        cache.delete(id)
        RainWidget().updateAll(context)
    }
}

open class ChuvaApp : Application() {
    lateinit var graph: AppGraph
        private set
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
        startBackgroundWork()
    }

    /** Agenda a atualização horária e a virada do dia. Os testes de tela desligam isto. */
    protected open fun startBackgroundWork() {
        Scheduling.schedulePeriodic(this)
        scope.launch { runCatching { Scheduling.scheduleMidnights(this@ChuvaApp) } }
    }
}

val Context.graph: AppGraph get() = (applicationContext as ChuvaApp).graph
