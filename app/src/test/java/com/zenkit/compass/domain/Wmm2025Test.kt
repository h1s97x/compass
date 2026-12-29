package com.zenkit.compass.domain

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class Wmm2025Test {

    @Test
    fun matchesReferenceDeclinationAtSeattleSpaceNeedle() {
        // 参考值来自 pygeomag / NOAA WMM2025 官方示例：
        // glat=47.6205, glon=-122.3493, alt=0, time=2025.25 → 15.065629638512593°
        val declination = Wmm2025.declinationDegrees(
            latitude = 47.6205,
            longitude = -122.3493,
            altitudeMeters = 0.0,
            decimalYear = 2025.25,
        )
        assertNotNull(declination)
        // 与官方示例相差 0.0008°（约 3 角秒），消费级指南针可忽略；按 0.002° 容差校验。
        assertEquals(15.065629638512593, declination, 0.002)
    }

    @Test
    fun matchesNoaaHighLatitudeTestPoint() {
        // pygeomag / WMM2025 测试点：glat=89, glon=-121, alt=28km, time=2025 → D=-99.77°
        val declination = Wmm2025.declinationDegrees(
            latitude = 89.0,
            longitude = -121.0,
            altitudeMeters = 28_000.0,
            decimalYear = 2025.0,
        )
        assertNotNull(declination)
        assertEquals(-99.77, declination, 0.02)
    }

    @Test
    fun declinationChangesSmoothlyWithTimeWithinLifespan() {
        val start = Wmm2025.declinationDegrees(47.6205, -122.3493, 0.0, 2025.0)
        val later = Wmm2025.declinationDegrees(47.6205, -122.3493, 0.0, 2026.0)
        assertNotNull(start)
        assertNotNull(later)
        assertTrue(kotlin.math.abs(later - start) < 0.5, "secular variation should be small")
        assertTrue(kotlin.math.abs(later - start) > 0.0, "declination should vary with time")
    }

    @Test
    fun declinationVariesByHemisphereAndLongitude() {
        // 北京（东经约 116.4°）WMM2025 磁偏角约 -7.5°（西偏）。
        val beijing = Wmm2025.declinationDegrees(39.9042, 116.4074, 50.0, 2026.0)
        assertNotNull(beijing)
        assertEquals(-7.5, beijing, 0.6)

        // 悉尼（东经 151.2°，南纬 -33.87°）磁偏角约 +12.7°（东偏）。
        val sydney = Wmm2025.declinationDegrees(-33.8688, 151.2093, 0.0, 2026.0)
        assertNotNull(sydney)
        assertEquals(12.7, sydney, 0.6)
    }

    @Test
    fun altitudeAndCoordinatesInMetersAreAccepted() {
        val seaLevel = Wmm2025.declinationDegrees(39.9042, 116.4074, 0.0, 2026.0)
        val mountain = Wmm2025.declinationDegrees(39.9042, 116.4074, 2000.0, 2026.0)
        assertNotNull(seaLevel)
        assertNotNull(mountain)
        // 海拔 2km 对磁偏角影响很小，但确实参与计算。
        assertEquals(seaLevel, mountain, 0.05)
        assertTrue(seaLevel != mountain)
    }

    @Test
    fun invalidInputsOrExpiredModelReturnNull() {
        assertNull(Wmm2025.declinationDegrees(Double.NaN, 116.0, 0.0, 2026.0))
        assertNull(Wmm2025.declinationDegrees(39.0, 200.0, 0.0, 2026.0))
        assertNull(Wmm2025.declinationDegrees(95.0, 116.0, 0.0, 2026.0))
        assertNull(Wmm2025.declinationDegrees(39.0, 116.0, 0.0, 2024.9))
        assertNull(Wmm2025.declinationDegrees(39.0, 116.0, 0.0, 2030.1))
        assertNull(Wmm2025.declinationDegrees(39.0, 116.0, Double.NaN, 2026.0))
        assertNotNull(Wmm2025.declinationDegrees(0.0, 0.0, 0.0, 2025.0))
    }

    @Test
    fun decimalYearReflectsDateProgress() {
        assertEquals(2026.0, Wmm2025.currentDecimalYear(LocalDate.of(2026, 1, 1)), 1e-9)
        assertEquals(2026.0 + 364.0 / 365.0, Wmm2025.currentDecimalYear(LocalDate.of(2026, 12, 31)), 1e-9)
        // 2028 为闰年。
        assertEquals(2028.0 + 182.0 / 366.0, Wmm2025.currentDecimalYear(LocalDate.of(2028, 7, 1)), 1e-9)
        assertEquals(2025.0, Wmm2025.currentDecimalYear(LocalDate.of(2025, 1, 1)), 1e-9)
    }

    @Test
    fun modelBoundariesAreInclusiveAndNullAltitudeMatchesSeaLevel() {
        assertNotNull(Wmm2025.declinationDegrees(0.0, 0.0, 0.0, 2025.0))
        assertNotNull(Wmm2025.declinationDegrees(0.0, 0.0, 0.0, 2030.0))
        assertNull(Wmm2025.declinationDegrees(0.0, 0.0, 0.0, 2024.999))
        assertNull(Wmm2025.declinationDegrees(0.0, 0.0, 0.0, 2030.0001))

        val nullAltitude = Wmm2025.declinationDegrees(39.9042, 116.4074, null, 2026.0)
        val zeroAltitude = Wmm2025.declinationDegrees(39.9042, 116.4074, 0.0, 2026.0)
        assertNotNull(nullAltitude)
        assertNotNull(zeroAltitude)
        assertEquals(zeroAltitude, nullAltitude, 1e-12)

        assertNotNull(Wmm2025.declinationDegrees(90.0, 180.0, 0.0, 2026.0))
        assertNotNull(Wmm2025.declinationDegrees(-90.0, -180.0, 0.0, 2026.0))
        assertNotNull(Wmm2025.declinationDegrees(0.0, 0.0, -500.0, 2026.0))
        assertNotNull(Wmm2025.declinationDegrees(0.0, 0.0, 1_000_000.0, 2026.0))
        assertNull(Wmm2025.declinationDegrees(39.0, 116.0, 0.0, Double.POSITIVE_INFINITY))
        assertNull(Wmm2025.declinationDegrees(39.0, 116.0, 0.0, Double.NaN))
    }
}
