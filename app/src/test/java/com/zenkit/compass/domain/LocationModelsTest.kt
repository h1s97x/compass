package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LocationModelsTest {

    @Test
    fun permissionResolveHandlesGrantedStates() {
        assertEquals(
            LocationPermissionStatus.GRANTED_FINE,
            LocationPermissions.resolve(fineGranted = true, coarseGranted = true, hasRequested = true, shouldShowRationale = false),
        )
        assertEquals(
            LocationPermissionStatus.GRANTED_COARSE,
            LocationPermissions.resolve(fineGranted = false, coarseGranted = true, hasRequested = true, shouldShowRationale = false),
        )
        assertTrue(LocationPermissionStatus.GRANTED_FINE.canLocate)
        assertTrue(LocationPermissionStatus.GRANTED_COARSE.canLocate)
        assertFalse(LocationPermissionStatus.GRANTED_COARSE.canRequest)
    }

    @Test
    fun firstLaunchAndRationaleAreRequestable() {
        assertEquals(
            LocationPermissionStatus.NOT_GRANTED,
            LocationPermissions.resolve(false, false, hasRequested = false, shouldShowRationale = false),
        )
        assertEquals(
            LocationPermissionStatus.NOT_GRANTED,
            LocationPermissions.resolve(false, false, hasRequested = true, shouldShowRationale = true),
        )
        assertTrue(LocationPermissionStatus.NOT_GRANTED.canRequest)
        assertFalse(LocationPermissionStatus.NOT_GRANTED.canLocate)
        assertFalse(LocationPermissionStatus.NOT_GRANTED.needsSettings)
    }

    @Test
    fun deniedWithoutRationaleRequiresSettings() {
        assertEquals(
            LocationPermissionStatus.PERMANENTLY_DENIED,
            LocationPermissions.resolve(false, false, hasRequested = true, shouldShowRationale = false),
        )
        val state = LocationPermissionStatus.PERMANENTLY_DENIED
        assertTrue(state.needsSettings)
        assertFalse(state.canRequest)
        assertFalse(state.canLocate)
    }

    @Test
    fun selectorPrefersGpsThenFallsBackToOtherGrantedProviders() {
        val all = setOf("gps", "network", "passive")
        assertEquals(listOf("gps", "network", "passive"), LocationProviderSelector.selectProviders(all, fineGranted = true, coarseGranted = true))
        // 精确权限缺失（或 GPS 不可用）时回退系统已授权的大致位置 provider。
        assertEquals(listOf("network", "passive"), LocationProviderSelector.selectProviders(all, fineGranted = false, coarseGranted = true))
        assertEquals(listOf("network"), LocationProviderSelector.selectProviders(setOf("network"), fineGranted = true, coarseGranted = false))
        assertEquals(listOf("gps", "network"), LocationProviderSelector.selectProviders(setOf("gps", "network"), fineGranted = true, coarseGranted = false))
    }

    @Test
    fun selectorReturnsEmptyWithoutPermissionOrProviders() {
        assertEquals(emptyList(), LocationProviderSelector.selectProviders(setOf("gps", "network"), fineGranted = false, coarseGranted = false))
        assertEquals(emptyList(), LocationProviderSelector.selectProviders(emptySet(), fineGranted = true, coarseGranted = true))
        assertEquals(emptyList(), LocationProviderSelector.selectProviders(setOf("passive"), fineGranted = false, coarseGranted = false))
    }

    @Test
    fun unknownProvidersRequireFinePermissionAndAreSorted() {
        assertEquals(
            listOf("gps", "network", "passive", "fused", "indoor"),
            LocationProviderSelector.selectProviders(
                setOf("indoor", "fused", "passive", "network", "gps", " "),
                fineGranted = true,
                coarseGranted = true,
            ),
        )
        assertEquals(
            listOf("network", "passive"),
            LocationProviderSelector.selectProviders(setOf("fused", "network", "passive"), fineGranted = false, coarseGranted = true),
        )
        assertTrue(LocationProviderSelector.requiresFinePermission("gps"))
        assertTrue(LocationProviderSelector.requiresFinePermission("fused"))
        assertFalse(LocationProviderSelector.requiresFinePermission("network"))
        assertFalse(LocationProviderSelector.requiresFinePermission("passive"))
    }

    @Test
    fun selectorWithoutCoarsePermissionStillAllowsFallbackProviders() {
        // 仅有精确权限（系统实际会同时授予大致权限，这里按纯逻辑校验）时仍包含网络定位。
        assertEquals(
            listOf("gps", "network"),
            LocationProviderSelector.selectProviders(setOf("gps", "network"), fineGranted = true, coarseGranted = false),
        )
        assertEquals(
            listOf("gps", "network"),
            LocationProviderSelector.selectProviders(setOf("gps", "network", " "), fineGranted = true, coarseGranted = false),
        )
        // GPS 不可用时不凭空生成 gps；仅有 GPS 且无精确权限时返回空列表。
        assertEquals(
            listOf("network"),
            LocationProviderSelector.selectProviders(setOf("network"), fineGranted = true, coarseGranted = true),
        )
        assertEquals(
            emptyList(),
            LocationProviderSelector.selectProviders(setOf("gps"), fineGranted = false, coarseGranted = true),
        )
    }

    @Test
    fun permissionStatusFlagsMatchStates() {
        val expected = mapOf(
            LocationPermissionStatus.GRANTED_FINE to Triple(true, false, false),
            LocationPermissionStatus.GRANTED_COARSE to Triple(true, false, false),
            LocationPermissionStatus.NOT_GRANTED to Triple(false, true, false),
            LocationPermissionStatus.PERMANENTLY_DENIED to Triple(false, false, true),
        )
        for ((status, flags) in expected) {
            assertEquals(flags.first, status.canLocate, "canLocate for $status")
            assertEquals(flags.second, status.canRequest, "canRequest for $status")
            assertEquals(flags.third, status.needsSettings, "needsSettings for $status")
        }
        // 已授权时无论是否曾请求 / 是否可展示说明，都直接返回已授权状态。
        assertEquals(
            LocationPermissionStatus.GRANTED_FINE,
            LocationPermissions.resolve(true, false, hasRequested = false, shouldShowRationale = true),
        )
        assertEquals(
            LocationPermissionStatus.GRANTED_COARSE,
            LocationPermissions.resolve(false, true, hasRequested = false, shouldShowRationale = false),
        )
    }

    @Test
    fun locationFixSelectorPrefersNewestAndGpsOnTimestampTie() {
        val olderGps = LocationFix(GeoPoint(30.0, 120.0, 10.0), timestampMillis = 1_000L, fromGps = true)
        val newerFallback = LocationFix(GeoPoint(31.0, 121.0), timestampMillis = 2_000L, fromGps = false)
        val newerGps = LocationFix(GeoPoint(32.0, 122.0, 20.0), timestampMillis = 3_000L, fromGps = true)
        val tieFallback = LocationFix(GeoPoint(33.0, 123.0), timestampMillis = 3_000L, fromGps = false)

        assertEquals(newerFallback, LocationFixSelector.select(olderGps, newerFallback))
        assertEquals(newerGps, LocationFixSelector.select(newerGps, newerFallback))
        assertEquals(newerGps, LocationFixSelector.select(newerGps, tieFallback))
        assertEquals(olderGps, LocationFixSelector.select(olderGps, null))
        assertEquals(newerFallback, LocationFixSelector.select(null, newerFallback))
        kotlin.test.assertNull(LocationFixSelector.select(null, null))
    }
}
