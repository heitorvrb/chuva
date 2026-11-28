package dev.chuva

import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dev.chuva.ui.ChuvaApp as ChuvaAppUi
import dev.chuva.ui.ChuvaTheme
import dev.chuva.ui.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val requestedCity = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Ícones das barras do sistema seguem o modo claro/escuro do sistema, como o app.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        if (savedInstanceState == null) requestedCity.value = intent?.getStringExtra(EXTRA_CITY_ID)
        setContent {
            ChuvaTheme {
                ChuvaAppUi(vm, requestedCity.value, onRequestHandled = { requestedCity.value = null })
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { vm.refresh() }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedCity.value = intent.getStringExtra(EXTRA_CITY_ID)
    }

    companion object {
        const val EXTRA_CITY_ID = "city_id"
    }
}
