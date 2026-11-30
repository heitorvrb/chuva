package dev.chuva.ui

import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.chuva.ChuvaApp as App
import dev.chuva.graph
import dev.chuva.screenshots.ScreenshotApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = ScreenshotApp::class, sdk = [35])
class PrivacyLinkTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun settingsOpensPrivacyPolicy() {
        val g = ApplicationProvider.getApplicationContext<App>().graph
        runBlocking { g.cities.add("Viçosa", -20.75, -42.88) }
        val vm = MainViewModel(ApplicationProvider.getApplicationContext())
        compose.setContent { ChuvaTheme(dark = true) { ChuvaApp(vm, null) {} } }
        compose.onNodeWithContentDescription("Settings").performClick()
        compose.onNodeWithText("Privacy policy").performClick()
        compose.waitForIdle()
        val intent = shadowOf(compose.activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://heitorvrb.github.io/chuva/privacy-policy.html", intent.dataString)
    }
}
