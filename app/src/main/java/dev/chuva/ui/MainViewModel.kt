package dev.chuva.ui

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.chuva.R
import dev.chuva.core.PrecipUnit
import dev.chuva.core.TempUnit
import dev.chuva.data.CityCandidate
import dev.chuva.graph
import dev.chuva.location.LocationResult
import dev.chuva.widget.RainWidget
import dev.chuva.work.Scheduling
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class SearchState(
    val query: String = "",
    val loading: Boolean = false,
    val results: List<CityCandidate> = emptyList(),
    val errorRes: Int? = null,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val g = app.graph
    val cities = g.cities.cities
    val forecasts = g.cache.all
    val settings = g.settings.settings

    private val _refreshing = MutableStateFlow(false)
    val refreshing = _refreshing.asStateFlow()
    private val _search = MutableStateFlow(SearchState())
    val search = _search.asStateFlow()
    private val _message = MutableStateFlow<Int?>(null)
    val message = _message.asStateFlow()
    private val _locating = MutableStateFlow(false)
    val locating = _locating.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch { g.cache.load() }
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            try {
                g.refreshAll()
                afterDataChange()
            } finally {
                _refreshing.value = false
            }
        }
    }

    private suspend fun afterDataChange() {
        val ctx = getApplication<Application>()
        RainWidget().updateAll(ctx)
        Scheduling.scheduleMidnights(ctx)
    }

    fun onQuery(q: String) {
        _search.value = _search.value.copy(query = q, errorRes = null)
        searchJob?.cancel()
        if (q.isBlank()) { _search.value = SearchState(); return }
        searchJob = viewModelScope.launch {
            delay(350)
            _search.value = _search.value.copy(loading = true)
            val r = try {
                Result.success(g.api.search(q, apiLanguage(Locale.getDefault())))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
            _search.value = _search.value.copy(
                loading = false,
                results = r.getOrDefault(emptyList()),
                errorRes = when {
                    r.isFailure -> R.string.search_failed
                    r.getOrThrow().isEmpty() -> R.string.no_results
                    else -> null
                },
            )
        }
    }

    fun clearSearch() { searchJob?.cancel(); _search.value = SearchState() }

    private var adding = false

    fun addCity(c: CityCandidate) {
        if (adding) return
        adding = true
        viewModelScope.launch {
            try {
                addCityNow(c)
            } finally {
                adding = false
            }
        }
    }

    private suspend fun addCityNow(c: CityCandidate) {
        run {
            val city = g.cities.add(c.name, c.latitude, c.longitude)
            clearSearch()
            g.forecasts.refresh(city)
            afterDataChange()
        }
    }

    fun useMyLocation() {
        if (_locating.value) return
        viewModelScope.launch {
            _locating.value = true
            try {
                when (val r = g.location.current()) {
                    is LocationResult.Found -> {
                        val name = getApplication<Application>().getString(R.string.my_location)
                        val city = g.cities.upsertLocation(name, r.latitude, r.longitude)
                        g.forecasts.refresh(city)
                        afterDataChange()
                    }
                    LocationResult.PermissionDenied -> _message.value = R.string.location_denied
                    LocationResult.Disabled -> _message.value = R.string.location_disabled
                    LocationResult.Unavailable -> _message.value = R.string.location_unavailable
                }
            } finally {
                _locating.value = false
            }
        }
    }

    fun onLocationPermissionDenied() { _message.value = R.string.location_denied }
    fun consumeMessage() { _message.value = null }

    fun rename(id: String, name: String) = viewModelScope.launch {
        g.cities.rename(id, name)
        RainWidget().updateAll(getApplication())
    }

    fun remove(id: String) = viewModelScope.launch { g.removeCity(id) }

    fun setTempUnit(u: TempUnit) = viewModelScope.launch {
        g.settings.update { it.copy(tempUnit = u) }
    }

    fun setPrecipUnit(u: PrecipUnit) = viewModelScope.launch {
        g.settings.update { it.copy(precipUnit = u) }
        RainWidget().updateAll(getApplication())
    }
}
