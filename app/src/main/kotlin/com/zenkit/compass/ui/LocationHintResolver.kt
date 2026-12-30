package com.zenkit.compass.ui

import com.zenkit.compass.domain.AltitudeKind
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationStatus

/** 经纬度 / 海拔区域底部提示类型，按 [LocationHintResolver] 规则映射到对应文案与操作。 */
enum class LocationHintKind {
    PERMISSION_REQUIRED,
    PERMISSION_DENIED,
    ALTITUDE_MISSING,
    ALTITUDE_ELLIPSOID,
    ALTITUDE_ORTHOMETRIC,
    LOCATING,
    UNAVAILABLE,
    NONE,
}

/** 定位面板的纯逻辑解析：决定海拔标签口径与底部提示，不依赖 Android / Compose。 */
object LocationHintResolver {

    /** 当前海拔标签是否应显示「椭球高」（有海拔且尚未完成 EGM96 正高换算）。 */
    fun usesEllipsoidAltitudeLabel(state: CompassUiState): Boolean {
        val location = state.location ?: return false
        return location.hasAltitude && location.altitudeKind == AltitudeKind.ELLIPSOID
    }

    fun resolve(state: CompassUiState): LocationHintKind = when (state.locationPermission) {
        LocationPermissionStatus.NOT_GRANTED -> LocationHintKind.PERMISSION_REQUIRED
        LocationPermissionStatus.PERMANENTLY_DENIED -> LocationHintKind.PERMISSION_DENIED
        LocationPermissionStatus.GRANTED_FINE,
        LocationPermissionStatus.GRANTED_COARSE,
        -> resolveGranted(state)
    }

    private fun resolveGranted(state: CompassUiState): LocationHintKind {
        val location = state.location
        return when {
            location != null && !location.hasAltitude -> LocationHintKind.ALTITUDE_MISSING
            location != null && location.altitudeKind == AltitudeKind.ELLIPSOID -> LocationHintKind.ALTITUDE_ELLIPSOID
            location != null -> LocationHintKind.ALTITUDE_ORTHOMETRIC
            state.locationStatus == LocationStatus.LOCATING -> LocationHintKind.LOCATING
            state.locationStatus == LocationStatus.UNAVAILABLE -> LocationHintKind.UNAVAILABLE
            else -> LocationHintKind.NONE
        }
    }
}
