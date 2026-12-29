package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CompassDirectionTest {

    @Test
    fun mapsEightSectorsWithChineseLabels() {
        val expected = listOf(
            0f to "北",
            45f to "东北",
            90f to "东",
            135f to "东南",
            180f to "南",
            225f to "西南",
            270f to "西",
            315f to "西北",
        )
        for ((azimuth, label) in expected) {
            assertEquals(label, CompassDirection.fromAzimuth(azimuth).label, "azimuth=$azimuth")
        }
    }

    @Test
    fun sectorBoundariesAreCenteredOnCardinalDirections() {
        assertEquals("北", CompassDirection.fromAzimuth(337.5f).label)
        assertEquals("北", CompassDirection.fromAzimuth(359.9f).label)
        assertEquals("北", CompassDirection.fromAzimuth(22.49f).label)
        assertEquals("东北", CompassDirection.fromAzimuth(22.5f).label)
        assertEquals("东北", CompassDirection.fromAzimuth(67.49f).label)
        assertEquals("东", CompassDirection.fromAzimuth(67.5f).label)
        assertEquals("东", CompassDirection.fromAzimuth(112.49f).label)
        assertEquals("东南", CompassDirection.fromAzimuth(112.5f).label)
        assertEquals("南", CompassDirection.fromAzimuth(180f).label)
        assertEquals("西", CompassDirection.fromAzimuth(270f).label)
    }

    @Test
    fun normalizesOutOfRangeAndNegativeAzimuths() {
        assertEquals("北", CompassDirection.fromAzimuth(-1f).label)
        assertEquals("东", CompassDirection.fromAzimuth(450f).label)
        assertEquals("西", CompassDirection.fromAzimuth(-90f).label)
        assertEquals("北", CompassDirection.fromAzimuth(Float.NaN).label)
        assertEquals("北", CompassDirection.fromAzimuth(720f).label)
        assertEquals("北", CompassDirection.fromAzimuth(-720f).label)
        assertEquals("北", CompassDirection.fromAzimuth(Float.POSITIVE_INFINITY).label)
    }

    @Test
    fun allSectorBoundariesMapToCenteredDirections() {
        val cases = listOf(
            22.5f to "东北",
            67.5f to "东",
            112.5f to "东南",
            157.5f to "南",
            202.5f to "西南",
            247.5f to "西",
            292.5f to "西北",
            337.5f to "北",
            337.49f to "西北",
        )
        for ((azimuth, label) in cases) {
            assertEquals(label, CompassDirection.fromAzimuth(azimuth).label, "azimuth=$azimuth")
        }
    }

    @Test
    fun onlyFourDirectionsAreCardinal() {
        assertTrue(CompassDirection.NORTH.isCardinal)
        assertTrue(CompassDirection.EAST.isCardinal)
        assertTrue(CompassDirection.SOUTH.isCardinal)
        assertTrue(CompassDirection.WEST.isCardinal)
        assertFalse(CompassDirection.NORTHEAST.isCardinal)
        assertFalse(CompassDirection.SOUTHEAST.isCardinal)
        assertFalse(CompassDirection.SOUTHWEST.isCardinal)
        assertFalse(CompassDirection.NORTHWEST.isCardinal)
    }
}
