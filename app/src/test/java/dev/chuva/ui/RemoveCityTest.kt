package dev.chuva.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import dev.chuva.ChuvaApp
import dev.chuva.graph
import dev.chuva.screenshots.ScreenshotApp
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = ScreenshotApp::class, sdk = [35])
class RemoveCityTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun removeAsksForConfirmation() {
        val g = ApplicationProvider.getApplicationContext<ChuvaApp>().graph
        runBlocking { g.cities.add("Viçosa", -20.75, -42.88); g.cities.add("Lisboa", 38.72, -9.14) }
        val vm = MainViewModel(ApplicationProvider.getApplicationContext())
        compose.setContent { ChuvaTheme(dark = true) { ChuvaApp(vm, null) {} } }
        compose.onNodeWithContentDescription("Cities").performClick()

        compose.onAllNodesWithContentDescription("Remove")[0].performClick()
        compose.onNodeWithText("Remove Viçosa?").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        assertEquals(2, g.cities.cities.value.size)

        compose.onAllNodesWithContentDescription("Remove")[0].performClick()
        compose.onNodeWithText("Remove Viçosa?").assertExists()
        compose.onNodeWithText("Remove").performClick()
        compose.onNodeWithText("Remove Viçosa?").assertDoesNotExist()
        compose.waitUntil(5000) { g.cities.cities.value.size == 1 }
        assertEquals("Lisboa", g.cities.cities.value.single().name)
    }
}
