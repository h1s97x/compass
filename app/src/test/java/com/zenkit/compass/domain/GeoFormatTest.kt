package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeoFormatTest {

    @Test
    fun formatsLatitudeAsDegreeMinuteSecond() {
        assertEquals("37°28'17\"", GeoFormat.formatLatitude(37.0 + 28.0 / 60.0 + 17.0 / 3600.0))
        assertEquals("37°28'17\"", GeoFormat.formatDms(37.4713888889))
        assertEquals("0°0'0\"", GeoFormat.formatDms(0.0))
        assertEquals("28°17'12\"", GeoFormat.formatDms(-28.2866666667))
    }

    @Test
    fun formatsLongitudeAsDegreeMinuteSecond() {
        assertEquals("122°7'51\"", GeoFormat.formatLongitude(122.0 + 7.0 / 60.0 + 51.0 / 3600.0))
        assertEquals("122°7'51\"", GeoFormat.formatDms(122.1308333333))
        assertEquals("180°0'0\"", GeoFormat.formatLongitude(-180.0))
    }

    @Test
    fun secondsRoundingCarriesIntoMinutesAndDegrees() {
        assertEquals("13°0'0\"", GeoFormat.formatDms(12.9999999))
        assertEquals("37°29'0\"", GeoFormat.formatDms(37.0 + 28.0 / 60.0 + 59.9 / 3600.0))
        assertEquals("0°1'0\"", GeoFormat.formatDms(59.999 / 3600.0))
        assertEquals("0°59'59\"", GeoFormat.formatDms((59.0 * 60.0 + 59.4) / 3600.0))
    }

    @Test
    fun invalidCoordinatesShowPlaceholder() {
        assertEquals("--", GeoFormat.formatLatitude(null))
        assertEquals("--", GeoFormat.formatLatitude(Double.NaN))
        assertEquals("--", GeoFormat.formatLatitude(91.0))
        assertEquals("--", GeoFormat.formatLongitude(Double.POSITIVE_INFINITY))
        assertEquals("--", GeoFormat.formatLongitude(-181.0))
        assertEquals("--", GeoFormat.formatDms(Double.NaN))
    }

    @Test
    fun labelsReflectHemisphere() {
        assertEquals("北纬", GeoFormat.latitudeLabel(37.47))
        assertEquals("南纬", GeoFormat.latitudeLabel(-33.86))
        assertEquals("东经", GeoFormat.longitudeLabel(122.13))
        assertEquals("西经", GeoFormat.longitudeLabel(-122.33))
        assertEquals("北纬", GeoFormat.latitudeLabel(null))
        assertEquals("东经", GeoFormat.longitudeLabel(null))
    }

    @Test
    fun formatsAltitudeWithOneDecimalAndPlaceholder() {
        assertEquals("25.8米", GeoFormat.formatAltitude(25.84))
        assertEquals("25.8米", GeoFormat.formatAltitude(25.8))
        assertEquals("-12.3米", GeoFormat.formatAltitude(-12.34))
        assertEquals("0.0米", GeoFormat.formatAltitude(0.0))
        assertEquals("--", GeoFormat.formatAltitude(null))
        assertEquals("--", GeoFormat.formatAltitude(Double.NaN))
        assertEquals("--", GeoFormat.formatAltitude(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun geoPointValidatesRangesAndAltitude() {
        assertTrue(GeoPoint(37.47, 122.13, 25.8).isValid)
        assertTrue(GeoPoint(37.47, 122.13).isValid)
        assertTrue(GeoPoint(37.47, 122.13, 25.8).hasAltitude)
        assertFalse(GeoPoint(37.47, 122.13, Double.NaN).isValid)
        assertFalse(GeoPoint(91.0, 122.13).isValid)
        assertFalse(GeoPoint(37.47, -181.0).isValid)
        assertFalse(GeoPoint(Double.NaN, 122.13).isValid)
    }
}
