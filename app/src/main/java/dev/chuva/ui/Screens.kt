package dev.chuva.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chuva.R
import dev.chuva.chart.ChartMode
import dev.chuva.chart.RainChart
import dev.chuva.core.PrecipUnit
import dev.chuva.core.TempUnit
import dev.chuva.data.City
import kotlinx.coroutines.launch
import java.time.Instant

private enum class Screen { MAIN, CITIES, SETTINGS }

@Composable
fun ChuvaApp(vm: MainViewModel, requestedCityId: String?, onRequestHandled: () -> Unit) {
    var screen by rememberSaveable { mutableStateOf(Screen.MAIN) }
    val cities by vm.cities.collectAsState()

    LaunchedEffect(requestedCityId) { if (requestedCityId != null) screen = Screen.MAIN }
    BackHandler(enabled = screen != Screen.MAIN) { screen = Screen.MAIN; vm.clearSearch() }

    Box(Modifier.fillMaxSize().background(chuvaColors.background).safeDrawingPadding()) {
        when {
            screen == Screen.SETTINGS -> SettingsScreen(vm) { screen = Screen.MAIN }
            screen == Screen.CITIES || cities.isEmpty() -> CitiesScreen(vm, canGoBack = cities.isNotEmpty()) {
                screen = Screen.MAIN; vm.clearSearch()
            }
            else -> MainScreen(
                vm, cities, requestedCityId, onRequestHandled,
                onCities = { screen = Screen.CITIES },
                onSettings = { screen = Screen.SETTINGS },
            )
        }
    }
}

@Composable
private fun MainScreen(
    vm: MainViewModel,
    cities: List<City>,
    requestedCityId: String?,
    onRequestHandled: () -> Unit,
    onCities: () -> Unit,
    onSettings: () -> Unit,
) {
    val pager = rememberPagerState { cities.size }
    val scope = rememberCoroutineScope()
    LaunchedEffect(requestedCityId, cities) {
        val idx = cities.indexOfFirst { it.id == requestedCityId }
        if (idx >= 0) { pager.scrollToPage(idx); onRequestHandled() }
    }
    var day by rememberSaveable { mutableStateOf(DaySelection.TODAY) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCities) { Icon(Icons.Default.FormatListBulleted, stringResource(R.string.cities)) }
            Spacer(Modifier.weight(1f))
            if (cities.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cities.indices.forEach { i ->
                        Box(
                            Modifier.size(7.dp).clip(CircleShape)
                                .background(if (i == pager.currentPage) chuvaColors.text else chuvaColors.dotInactive)
                                .clickable { scope.launch { pager.animateScrollToPage(i) } }
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, stringResource(R.string.settings)) }
        }
        val refreshing by vm.refreshing.collectAsState()
        PullToRefreshBox(isRefreshing = refreshing, onRefresh = vm::refresh, modifier = Modifier.fillMaxSize()) {
            HorizontalPager(pager, Modifier.fillMaxSize(), key = { cities.getOrNull(it)?.id ?: it }) { page ->
                cities.getOrNull(page)?.let { CityPage(vm, it, day) { d -> day = d } }
            }
        }
    }
}

@Composable
private fun CityPage(vm: MainViewModel, city: City, day: DaySelection, onDay: (DaySelection) -> Unit) {
    val forecasts by vm.forecasts.collectAsState()
    val settings by vm.settings.collectAsState()
    val refreshing by vm.refreshing.collectAsState()
    val context = LocalContext.current
    val model = buildCityPageModel(city, forecasts[city.id], settings, day, Instant.now())

    // Rolável para o gesto de puxar para atualizar funcionar em toda a página.
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(16.dp))
        Text(model.title, style = MaterialTheme.typography.headlineSmall, color = chuvaColors.text)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            if (model.currentTemp != null) {
                Text(model.currentTemp, fontSize = 64.sp, color = chuvaColors.text, lineHeight = 64.sp)
                Spacer(Modifier.width(16.dp))
            }
            Column(Modifier.padding(bottom = 10.dp)) {
                model.minTemp?.let { Text(stringResource(R.string.min_temp, it), color = chuvaColors.textSecondary) }
                model.maxTemp?.let { Text(stringResource(R.string.max_temp, it), color = chuvaColors.textSecondary) }
            }
        }
        Spacer(Modifier.height(20.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            DaySelection.entries.forEachIndexed { i, d ->
                SegmentedButton(
                    selected = day == d,
                    onClick = { onDay(d) },
                    shape = SegmentedButtonDefaults.itemShape(i, DaySelection.entries.size),
                ) { Text(stringResource(if (d == DaySelection.TODAY) R.string.today else R.string.tomorrow)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(16.dp)).background(chuvaColors.card).padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val precip = model.precipMm
            when {
                precip != null -> {
                    val desc = stringResource(R.string.rain_chart_description)
                    RainChart(
                        precip,
                        chartText(context, settings, ChartMode.APP),
                        chuvaColors.chart,
                        Modifier.fillMaxSize().semantics { contentDescription = desc },
                    )
                }
                refreshing -> CircularProgressIndicator()
                else -> Text(stringResource(R.string.no_forecast), color = chuvaColors.textSecondary)
            }
        }
        model.staleSinceEpochSec?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.updated_at, formatClock(context, it)),
                style = MaterialTheme.typography.bodySmall, color = chuvaColors.textTertiary,
            )
        }
    }
}

@Composable
private fun TopBar(title: String, canGoBack: Boolean, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (canGoBack) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        } else {
            Spacer(Modifier.width(16.dp))
        }
        Text(title, style = MaterialTheme.typography.titleLarge, color = chuvaColors.text)
    }
}

@Composable
private fun CitiesScreen(vm: MainViewModel, canGoBack: Boolean, onBack: () -> Unit) {
    val cities by vm.cities.collectAsState()
    val search by vm.search.collectAsState()
    val locating by vm.locating.collectAsState()
    val message by vm.message.collectAsState()
    var renaming by remember { mutableStateOf<City?>(null) }
    var removing by remember { mutableStateOf<City?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.useMyLocation() else vm.onLocationPermissionDenied()
    }
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.cities), canGoBack, onBack)
        Column(Modifier.padding(horizontal = 16.dp)) {
            if (!canGoBack) {
                Text(stringResource(R.string.empty_cities), color = chuvaColors.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
            }
            OutlinedTextField(
                value = search.query,
                onValueChange = vm::onQuery,
                label = { Text(stringResource(R.string.search_city)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    if (context.dev_chuva_hasLocationPermission()) vm.useMyLocation()
                    else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                },
                enabled = !locating,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (locating) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Icon(Icons.Default.MyLocation, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.use_my_location))
            }
            message?.let {
                Text(stringResource(it), color = chuvaColors.error, modifier = Modifier.padding(top = 8.dp))
                LaunchedEffect(it) { kotlinx.coroutines.delay(4000); vm.consumeMessage() }
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.fillMaxSize()) {
            if (search.query.isNotBlank()) {
                if (search.loading) item { CircularProgressIndicator(Modifier.padding(16.dp)) }
                search.errorRes?.let { item { Text(stringResource(it), color = chuvaColors.textSecondary, modifier = Modifier.padding(16.dp)) } }
                items(search.results) { c ->
                    Column(Modifier.fillMaxWidth().clickable { vm.addCity(c) }.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(c.name, color = chuvaColors.text, style = MaterialTheme.typography.bodyLarge)
                        val sub = listOfNotNull(c.admin1, c.country).distinct().joinToString(", ")
                        if (sub.isNotEmpty()) Text(sub, color = chuvaColors.textTertiary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else {
                items(cities, key = { it.id }) { c ->
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (c.isFromLocation) {
                            Icon(Icons.Default.MyLocation, null, Modifier.size(16.dp), tint = chuvaColors.textTertiary)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(c.name, color = chuvaColors.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(onClick = { renaming = c }) { Icon(Icons.Default.Edit, stringResource(R.string.rename)) }
                        IconButton(onClick = { removing = c }) { Icon(Icons.Default.Delete, stringResource(R.string.remove)) }
                    }
                    HorizontalDivider(color = chuvaColors.divider)
                }
            }
        }
    }

    removing?.let { c ->
        AlertDialog(
            onDismissRequest = { removing = null },
            text = { Text(stringResource(R.string.remove_city_confirm, c.name)) },
            confirmButton = {
                TextButton(onClick = { vm.remove(c.id); removing = null }) { Text(stringResource(R.string.remove)) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    renaming?.let { c ->
        var name by remember(c.id) { mutableStateOf(c.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(stringResource(R.string.rename)) },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = { vm.rename(c.id, name); renaming = null }, enabled = name.isNotBlank()) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

private fun android.content.Context.dev_chuva_hasLocationPermission(): Boolean =
    androidx.core.content.ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        android.content.pm.PackageManager.PERMISSION_GRANTED

private const val PRIVACY_POLICY_URL = "https://heitorvrb.github.io/chuva/privacy-policy.html"

@Composable
private fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit) {
    val settings by vm.settings.collectAsState()
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.settings), canGoBack = true, onBack = onBack)
        Column(Modifier.padding(16.dp)) {
            Text(stringResource(R.string.temperature), style = MaterialTheme.typography.titleSmall, color = chuvaColors.accent)
            Choice(stringResource(R.string.celsius), settings.tempUnit == TempUnit.CELSIUS) { vm.setTempUnit(TempUnit.CELSIUS) }
            Choice(stringResource(R.string.fahrenheit), settings.tempUnit == TempUnit.FAHRENHEIT) { vm.setTempUnit(TempUnit.FAHRENHEIT) }
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.rain), style = MaterialTheme.typography.titleSmall, color = chuvaColors.accent)
            Choice(stringResource(R.string.millimeters), settings.precipUnit == PrecipUnit.MM) { vm.setPrecipUnit(PrecipUnit.MM) }
            Choice(stringResource(R.string.inches), settings.precipUnit == PrecipUnit.INCH) { vm.setPrecipUnit(PrecipUnit.INCH) }
            Spacer(Modifier.height(32.dp))
            val uri = LocalUriHandler.current
            Text(
                stringResource(R.string.privacy_policy),
                color = chuvaColors.accent,
                modifier = Modifier.clickable { uri.openUri(PRIVACY_POLICY_URL) }.padding(vertical = 8.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.data_source), style = MaterialTheme.typography.bodySmall, color = chuvaColors.textTertiary)
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, color = chuvaColors.text)
    }
}
