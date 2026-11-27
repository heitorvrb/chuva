package dev.chuva.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.chuva.core.zone
import dev.chuva.graph
import dev.chuva.widget.RainWidget
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

fun delayUntilNextMidnight(zone: ZoneId, now: Instant): Duration {
    val next = now.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toInstant()
    return Duration.between(now, next)
}

object Scheduling {
    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedulePeriodic(context: Context) {
        val req = PeriodicWorkRequestBuilder<RefreshWorker>(60, TimeUnit.MINUTES).setConstraints(network).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("refresh", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    fun refreshNow(context: Context) {
        val req = OneTimeWorkRequestBuilder<RefreshWorker>().setConstraints(network).build()
        WorkManager.getInstance(context).enqueueUniqueWork("refresh-now", ExistingWorkPolicy.REPLACE, req)
    }

    /** Uma atualização de widget à meia-noite de cada fuso das cidades salvas. */
    suspend fun scheduleMidnights(context: Context) {
        val g = context.graph
        g.cache.load()
        val zones = g.cities.cities.value.mapNotNull { g.cache.all.value[it.id]?.zone() }.toSet()
        val now = Instant.now()
        val wm = WorkManager.getInstance(context)
        zones.forEach { z ->
            val delay = delayUntilNextMidnight(z, now).plusMinutes(1)
            val req = OneTimeWorkRequestBuilder<MidnightWorker>().setInitialDelay(delay.toMillis(), TimeUnit.MILLISECONDS).build()
            wm.enqueueUniqueWork("midnight-${z.id}", ExistingWorkPolicy.REPLACE, req)
        }
    }
}

class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        applicationContext.graph.refreshAll()
        RainWidget().updateAll(applicationContext)
        Scheduling.scheduleMidnights(applicationContext)
        return Result.success()
    }
}

class MidnightWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // O cache já tem o dia seguinte (forecast_days=3): redesenha já, depois busca dados novos.
        RainWidget().updateAll(applicationContext)
        Scheduling.scheduleMidnights(applicationContext)
        Scheduling.refreshNow(applicationContext)
        return Result.success()
    }
}
