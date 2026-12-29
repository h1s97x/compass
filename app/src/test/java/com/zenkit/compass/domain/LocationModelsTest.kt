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
}
