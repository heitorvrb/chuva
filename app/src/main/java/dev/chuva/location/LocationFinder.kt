package dev.chuva.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed interface LocationResult {
    data class Found(val latitude: Double, val longitude: Double) : LocationResult
    data object PermissionDenied : LocationResult
    data object Disabled : LocationResult
    data object Unavailable : LocationResult
}

/** Localização aproximada, uma vez, só com o app aberto. Sem Google Play Services. */
class LocationFinder(private val context: Context) {
    private val lm = context.getSystemService(LocationManager::class.java)

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    suspend fun current(timeoutMs: Long = 15_000): LocationResult {
        if (!hasPermission()) return LocationResult.PermissionDenied
        if (lm == null || !LocationManagerCompat.isLocationEnabled(lm)) return LocationResult.Disabled
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        // Antes do Android 12, pedir ao GPS só com permissão aproximada lança SecurityException.
        val gpsAllowed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val active = providers.filter { it != LocationManager.PASSIVE_PROVIDER && (it != LocationManager.GPS_PROVIDER || gpsAllowed) }
        for (p in active) {
            val loc = try {
                withTimeoutOrNull(timeoutMs) { currentFrom(p) }
            } catch (e: SecurityException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
            if (loc != null) return LocationResult.Found(loc.latitude, loc.longitude)
        }
        val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        return last?.let { LocationResult.Found(it.latitude, it.longitude) } ?: LocationResult.Unavailable
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentFrom(provider: String): Location? = suspendCancellableCoroutine { cont ->
        val signal = CancellationSignal()
        cont.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(lm!!, provider, signal, ContextCompat.getMainExecutor(context)) { loc ->
            if (cont.isActive) cont.resume(loc)
        }
    }
}
