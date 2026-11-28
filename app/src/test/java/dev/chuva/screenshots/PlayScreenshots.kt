package dev.chuva.screenshots

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import dev.chuva.ChuvaApp
import dev.chuva.R
import dev.chuva.chart.ChartMode
import dev.chuva.chart.RainChartWidgetPreview
import dev.chuva.core.PrecipUnit
import dev.chuva.core.Settings
import dev.chuva.core.TempUnit
import dev.chuva.data.Forecast
import dev.chuva.graph
import dev.chuva.ui.ChuvaApp as ChuvaAppUi
import dev.chuva.ui.ChuvaTheme
import dev.chuva.ui.MainViewModel
import dev.chuva.ui.chartText
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/** App sem trabalho em segundo plano, para renderizar telas no Robolectric. */
class ScreenshotApp : ChuvaApp() {
    override fun startBackgroundWork() = Unit
}

/**
 * Gera os prints da Play Store (1080×1920). Só roda com -PscreenshotsDir=<pasta>.
 * Usa as telas reais do app com dados de exemplo.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = ScreenshotApp::class, qualifiers = "w360dp-h640dp-xxhdpi", sdk = [35])
class PlayScreenshots {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val outDir = System.getProperty("screenshots.dir").orEmpty()
    private val zone = ZoneId.of("America/Sao_Paulo")

    private val today = listOf(0.0, 0.0, 0.0, 0.1, 0.0, 0.0, 0.2, 0.4, 0.6, 0.3, 1.2, 2.1, 1.6, 0.8, 0.3, 0.1, 0.0, 0.0, 0.2, 0.5, 0.3, 0.0, 0.0, 0.0)
    private val tomorrow = listOf(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.3, 0.9, 1.4, 0.7, 0.2, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)

    @Before fun requireDir() = assumeTrue("passe -PscreenshotsDir", outDir.isNotEmpty())

    private fun forecast(): Forecast {
        val d0 = LocalDate.now(zone)
        val days = (0..2).map { d0.plusDays(it.toLong()) }
        val times = days.flatMap { d -> (0 until 24).map { h -> d.atTime(h, 0).toString() } }
        val third = List(24) { 0.0 }
        return Forecast(
            timezone = zone.id,
            fetchedAtEpochSec = System.currentTimeMillis() / 1000,
            currentTempC = 19.2,
            hourlyTimes = times,
            hourlyTempC = List(times.size) { 20.0 },
            hourlyPrecipMm = today + tomorrow + third,
            dailyDates = days.map { it.toString() },
            dailyMinC = listOf(16.8, 15.6, 16.0),
            dailyMaxC = listOf(23.4, 26.1, 25.0),
        )
    }

    private fun seed(lang: String) {
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        RuntimeEnvironment.setQualifiers("+${if (lang == "pt-BR") "pt-rBR" else "en-rUS"}")
        val g = ApplicationProvider.getApplicationContext<ChuvaApp>().graph
        runBlocking {
            g.settings.update { Settings(TempUnit.CELSIUS, PrecipUnit.MM) }
            listOf("Viçosa" to (-20.75 to -42.88), "São Paulo" to (-23.55 to -46.63), "Lisboa" to (38.72 to -9.14))
                .forEach { (name, ll) ->
                    val c = g.cities.add(name, ll.first, ll.second)
                    g.cache.put(c.id, forecast())
                }
        }
    }

    private fun save(name: String) {
        compose.waitForIdle()
        val bmp: Bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(outDir).mkdirs()
        File(outDir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun app(lang: String, dark: Boolean, openCities: Boolean = false) {
        seed(lang)
        val vm = MainViewModel(ApplicationProvider.getApplicationContext())
        compose.setContent { ChuvaTheme(dark = dark) { ChuvaAppUi(vm, null) {} } }
        compose.waitForIdle()
        if (openCities) {
            val label = compose.activity.getString(R.string.cities)
            compose.onNodeWithContentDescription(label).performClick()
        }
    }

    @Test fun mainDarkPt() { app("pt-BR", dark = true); save("pt-BR-1-principal-escuro") }
    @Test fun mainLightPt() { app("pt-BR", dark = false); save("pt-BR-2-principal-claro") }
    @Test fun citiesPt() { app("pt-BR", dark = true, openCities = true); save("pt-BR-3-cidades") }
    @Test fun widgetPt() { widget("pt-BR"); save("pt-BR-4-widget") }

    @Test fun mainDarkEn() { app("en-US", dark = true); save("en-US-1-main-dark") }
    @Test fun mainLightEn() { app("en-US", dark = false); save("en-US-2-main-light") }
    @Test fun citiesEn() { app("en-US", dark = true, openCities = true); save("en-US-3-cities") }
    @Test fun widgetEn() { widget("en-US"); save("en-US-4-widget") }

    /** Widget 2×1 sobre um papel de parede, com o mesmo desenho do widget real. */
    private fun widget(lang: String) {
        seed(lang)
        compose.setContent {
            val ctx = LocalContext.current
            val text = chartText(ctx, Settings(TempUnit.CELSIUS, PrecipUnit.MM), ChartMode.WIDGET)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0xFF3A6073), Color(0xFF16222A)))
                ),
            ) {
                Column(Modifier.padding(top = 120.dp, start = 24.dp)) {
                    Text("08:30", color = Color.White, fontSize = 64.sp)
                    Spacer(Modifier.height(32.dp))
                    Box(
                        Modifier.size(width = 176.dp, height = 72.dp).clip(RoundedCornerShape(16.dp))
                            .background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 6.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        RainChartWidgetPreview(today, text, Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}
