package com.zenkit.compass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.zenkit.compass.ui.CompassScreen
import com.zenkit.compass.ui.CompassViewModel
import com.zenkit.compass.ui.theme.CompassTheme
import com.zenkit.compass.ui.theme.resolveDarkTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CompassViewModel by lazy {
        val container = (application as CompassApplication).container
        ViewModelProvider(
            this,
            CompassViewModel.factory(container.sensorSource, container.settingsStore),
        )[CompassViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val state by viewModel.uiState.collectAsState()
            val darkTheme = resolveDarkTheme(state.settings.themeMode)
            CompassTheme(darkTheme = darkTheme) {
                SystemBarStyleEffect(darkTheme)
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    CompassScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onResume()
    }

    override fun onPause() {
        viewModel.onPause()
        super.onPause()
    }

    /** 主题被用户手动切换（浅色 / 深色）时同步系统状态栏与导航栏图标明暗。 */
    @Composable
    private fun SystemBarStyleEffect(darkTheme: Boolean) {
        SideEffect {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
}
