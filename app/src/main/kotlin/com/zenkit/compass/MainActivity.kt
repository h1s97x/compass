package com.zenkit.compass

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModelProvider
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationPermissions
import com.zenkit.compass.domain.LocationStatus
import com.zenkit.compass.ui.CompassScreen
import com.zenkit.compass.ui.CompassViewModel
import com.zenkit.compass.ui.LocalCompassHapticsEnabled
import com.zenkit.compass.ui.theme.CompassTheme
import com.zenkit.compass.ui.theme.resolveDarkTheme

class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as CompassApplication).container

    private val viewModel: CompassViewModel by lazy {
        ViewModelProvider(
            this,
            CompassViewModel.factory(
                source = container.sensorSource,
                store = container.settingsStore,
                locationSource = container.locationSource,
                geoidSource = container.geoidSource,
            ),
        )[CompassViewModel::class.java]
    }

    private val permissionPrefs: SharedPreferences by lazy {
        getSharedPreferences(PERMISSION_PREFS, MODE_PRIVATE)
    }

    private var hasRequestedLocationPermission = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        refreshLocationPermission()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        hasRequestedLocationPermission = permissionPrefs.getBoolean(KEY_LOCATION_REQUESTED, false)
        setContent {
            val state by viewModel.uiState.collectAsState()
            val darkTheme = resolveDarkTheme(state.settings.themeMode)
            CompassTheme(darkTheme = darkTheme) {
                SystemBarStyleEffect(darkTheme)
                CompositionLocalProvider(LocalCompassHapticsEnabled provides state.settings.hapticsEnabled) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        CompassScreen(
                            viewModel = viewModel,
                            onLocationPermissionAction = ::handleLocationPermissionAction,
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshLocationPermission()
        viewModel.onResume()
    }

    override fun onPause() {
        viewModel.onPause()
        super.onPause()
    }

    /** 把系统真实权限状态（精确 / 大致 / 是否不再询问）解析后同步给 ViewModel。 */
    private fun refreshLocationPermission() {
        val source = container.locationSource
        val fine = source.hasFinePermission()
        val coarse = source.hasCoarsePermission()
        val shouldShowRationale = !fine && !coarse && (
            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ||
                shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        val status = LocationPermissions.resolve(
            fineGranted = fine,
            coarseGranted = coarse,
            hasRequested = hasRequestedLocationPermission,
            shouldShowRationale = shouldShowRationale,
        )
        viewModel.updateLocationPermission(status)
    }

    /** 页面 / 设置里的「开启定位权限」统一入口：按当前状态请求权限、跳系统设置或重试定位。 */
    private fun handleLocationPermissionAction() {
        when (viewModel.uiState.value.locationPermission) {
            LocationPermissionStatus.NOT_GRANTED -> {
                hasRequestedLocationPermission = true
                permissionPrefs.edit().putBoolean(KEY_LOCATION_REQUESTED, true).apply()
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                    ),
                )
            }
            LocationPermissionStatus.PERMANENTLY_DENIED -> openAppSettings()
            LocationPermissionStatus.GRANTED_FINE,
            LocationPermissionStatus.GRANTED_COARSE,
            -> if (viewModel.uiState.value.locationStatus != LocationStatus.AVAILABLE) {
                viewModel.retryLocation()
            }
        }
    }

    private fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        )
        runCatching { startActivity(intent) }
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

    private companion object {
        const val PERMISSION_PREFS = "zenkit_compass_permission"
        const val KEY_LOCATION_REQUESTED = "location_requested"
    }
}
