package com.zenkit.compass.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener as PlatformLocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import com.zenkit.compass.domain.GeoPoint
import com.zenkit.compass.domain.LocationProviderSelector

/**
 * 基于系统 LocationManager 的本机定位实现：
 * - 优先 GPS（可同时提供经纬度与 altitude），缺失或无精确权限时回退 network / passive 等已授权 provider；
 * - 仅在页面可见时注册监听，onPause 立即注销；
 * - 不申请 INTERNET，不使用第三方定位 SDK，数据只留在本机内存里。
 */
class AndroidLocationSource(context: Context) : LocationSource {
    private val appContext = context.applicationContext
    private val locationManager: LocationManager? =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    override var listener: LocationSource.Listener? = null

    private var started = false
    private var gpsLocation: GeoPoint? = null
    private var fallbackLocation: GeoPoint? = null

    private val platformListener = object : PlatformLocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocation(location)
        }
    }

    override fun hasFinePermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun hasCoarsePermission(): Boolean =
        appContext.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun start() {
        if (started) return
        started = true
        gpsLocation = null
        fallbackLocation = null

        val fine = hasFinePermission()
        val coarse = hasCoarsePermission()
        if (!fine && !coarse) {
            started = false
            listener?.onLocationPermissionMissing()
            return
        }
        val manager = locationManager
        if (manager == null) {
            started = false
            listener?.onLocationUnavailable()
            return
        }
        val available = runCatching { manager.getProviders(true).toSet() }.getOrDefault(emptySet())
        val providers = LocationProviderSelector.selectProviders(available, fine, coarse)
        if (providers.isEmpty()) {
            started = false
            listener?.onLocationUnavailable()
            return
        }

        var registered = 0
        for (provider in providers) {
            val requested = runCatching {
                manager.requestLocationUpdates(
                    provider,
                    UPDATE_INTERVAL_MILLIS,
                    MIN_DISTANCE_METERS,
                    platformListener,
                    Looper.getMainLooper(),
                )
                true
            }.getOrDefault(false)
            if (requested) registered += 1
        }
        if (registered == 0) {
            started = false
            listener?.onLocationUnavailable()
            return
        }

        // 有近期缓存时先展示，避免等首个定位回调；过期数据不使用。
        val now = System.currentTimeMillis()
        for (provider in providers) {
            val last = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (now - last.time > LAST_KNOWN_MAX_AGE_MILLIS) continue
            val point = last.toGeoPoint() ?: continue
            if (provider == LocationProviderSelector.GPS) {
                gpsLocation = point
            } else {
                fallbackLocation = point
            }
        }
        (gpsLocation ?: fallbackLocation)?.let { listener?.onLocation(it) }
    }

    override fun stop() {
        if (!started) return
        started = false
        gpsLocation = null
        fallbackLocation = null
        val manager = locationManager ?: return
        runCatching { manager.removeUpdates(platformListener) }
    }

    private fun handleLocation(location: Location) {
        if (!started) return
        val point = location.toGeoPoint() ?: return
        if (location.provider == LocationProviderSelector.GPS) {
            gpsLocation = point
        } else {
            fallbackLocation = point
        }
        // 优先 GPS（含海拔）；GPS 尚未定位时先用网络等回退 provider 的经纬度。
        val preferred = gpsLocation ?: fallbackLocation ?: return
        listener?.onLocation(preferred)
    }

    private fun Location.toGeoPoint(): GeoPoint? {
        if (!latitude.isFinite() || !longitude.isFinite()) return null
        val altitudeValue = if (hasAltitude() && altitude.isFinite()) altitude else null
        val point = GeoPoint(latitude = latitude, longitude = longitude, altitudeMeters = altitudeValue)
        return point.takeIf { it.isValid }
    }

    private companion object {
        const val UPDATE_INTERVAL_MILLIS = 1_000L
        const val MIN_DISTANCE_METERS = 0f
        const val LAST_KNOWN_MAX_AGE_MILLIS = 10 * 60 * 1_000L
    }
}
