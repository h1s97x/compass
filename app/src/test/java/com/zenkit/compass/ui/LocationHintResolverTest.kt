package com.zenkit.compass.ui

import com.zenkit.compass.domain.AltitudeKind
import com.zenkit.compass.domain.GeoPoint
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocationHintResolverTest {

    private fun state(
        permission: LocationPermissionStatus = LocationPermissionStatus.GRANTED_FINE,
        location: GeoPoint? = null,
        status: LocationStatus = LocationStatus.IDLE,
    ) = CompassUiState(
        locationPermission = permission,
        location = location,
        locationStatus = status,
    )

    @Test
    fun permissionStatesMapBeforeLocationStatus() {
        val point = GeoPoint(39.9, 116.4, 50.0, AltitudeKind.ORTHOMETRIC)
        assertEquals(
            LocationHintKind.PERMISSION_REQUIRED,
            LocationHintResolver.resolve(
                state(permission = LocationPermissionStatus.NOT_GRANTED, location = point),
            ),
        )
        assertEquals(
            LocationHintKind.PERMISSION_DENIED,
            LocationHintResolver.resolve(
                state(
                    permission = LocationPermissionStatus.PERMANENTLY_DENIED,
                    location = point,
                    status = LocationStatus.AVAILABLE,
                ),
            ),
        )
    }

    @Test
    fun missingAltitudeWinsForGrantedLocation() {
        val point = GeoPoint(39.9, 116.4, altitudeMeters = null)
        assertEquals(
            LocationHintKind.ALTITUDE_MISSING,
            LocationHintResolver.resolve(state(location = point, status = LocationStatus.AVAILABLE)),
        )
        assertEquals(
            LocationHintKind.ALTITUDE_MISSING,
            LocationHintResolver.resolve(
                state(
                    permission = LocationPermissionStatus.GRANTED_COARSE,
                    location = point,
                ),
            ),
        )
    }

    @Test
    fun ellipsoidAndOrthometricAltitudesPickDistinctHints() {
        val ellipsoid = GeoPoint(39.9, 116.4, 50.0, AltitudeKind.ELLIPSOID)
        val orthometric = GeoPoint(39.9, 116.4, 50.0, AltitudeKind.ORTHOMETRIC)
        assertEquals(
            LocationHintKind.ALTITUDE_ELLIPSOID,
            LocationHintResolver.resolve(state(location = ellipsoid)),
        )
        assertEquals(
            LocationHintKind.ALTITUDE_ORTHOMETRIC,
            LocationHintResolver.resolve(state(location = orthometric)),
        )
    }

    @Test
    fun grantedWithoutLocationShowsLocatingUnavailableOrNothing() {
        assertEquals(
            LocationHintKind.LOCATING,
            LocationHintResolver.resolve(state(status = LocationStatus.LOCATING)),
        )
        assertEquals(
            LocationHintKind.UNAVAILABLE,
            LocationHintResolver.resolve(state(status = LocationStatus.UNAVAILABLE)),
        )
        assertEquals(
            LocationHintKind.NONE,
            LocationHintResolver.resolve(state(status = LocationStatus.IDLE)),
        )
        assertEquals(
            LocationHintKind.NONE,
            LocationHintResolver.resolve(
                state(
                    permission = LocationPermissionStatus.GRANTED_COARSE,
                    status = LocationStatus.AVAILABLE,
                ),
            ),
        )
    }

    @Test
    fun ellipsoidLabelOnlyForAltitudeWithEllipsoidKind() {
        val ellipsoid = GeoPoint(39.9, 116.4, 50.0, AltitudeKind.ELLIPSOID)
        val orthometric = GeoPoint(39.9, 116.4, 50.0, AltitudeKind.ORTHOMETRIC)
        val noAltitude = GeoPoint(39.9, 116.4, altitudeMeters = null)

        assertTrue(LocationHintResolver.usesEllipsoidAltitudeLabel(state(location = ellipsoid)))
        assertFalse(LocationHintResolver.usesEllipsoidAltitudeLabel(state(location = orthometric)))
        assertFalse(LocationHintResolver.usesEllipsoidAltitudeLabel(state(location = noAltitude)))
        assertFalse(LocationHintResolver.usesEllipsoidAltitudeLabel(state(location = null)))
    }
}
