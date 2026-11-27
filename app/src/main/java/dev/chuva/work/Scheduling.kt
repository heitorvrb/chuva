package dev.chuva.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.chuva.ChuvaApp
import kotlinx.coroutines.launch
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

    /**
     * Alarme inexato (dispara mesmo em Doze, sem permissão de alarme exato) na próxima
     * meia-noite entre os fusos das cidades salvas e o do aparelho.
     */
    suspend fun scheduleMidnights(context: Context) {
        val g = context.graph
        g.cache.load()
        val zones = g.cities.cities.value.mapNotNull { g.cache.all.value[it.id]?.zone() }.toSet() + ZoneId.systemDefault()
        val now = Instant.now()
        val next = zones.minOf { delayUntilNextMidnight(it, now) }
        val at = now.plus(next).plusSeconds(60).toEpochMilli()
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = PendingIntent.getBroadcast(
            context, 0, Intent(context, MidnightReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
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

class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as ChuvaApp
        app.scope.launch {
            try {
                // O cache já tem o dia seguinte (forecast_days=3): redesenha já, depois busca dados novos.
                RainWidget().updateAll(app)
                Scheduling.scheduleMidnights(app)
                Scheduling.refreshNow(app)
            } finally {
                pending.finish()
            }
        }
    }
}
