package com.zenkit.compass

import android.app.Application
import android.content.Context
import com.zenkit.compass.data.SettingsStore
import com.zenkit.compass.data.SharedPreferencesSettingsStore
import com.zenkit.compass.domain.GeoidUndulationSource
import com.zenkit.compass.location.AndroidLocationSource
import com.zenkit.compass.location.Egm96GeoidProvider
import com.zenkit.compass.location.LocationSource
import com.zenkit.compass.sensor.AndroidCompassSensorSource
import com.zenkit.compass.sensor.CompassSensorSource

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsStore: SettingsStore = SharedPreferencesSettingsStore(appContext)

    val sensorSource: CompassSensorSource = AndroidCompassSensorSource(appContext)

    val locationSource: LocationSource = AndroidLocationSource(appContext)

    val geoidSource: GeoidUndulationSource = Egm96GeoidProvider(appContext)
}

class CompassApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
