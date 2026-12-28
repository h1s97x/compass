package com.zenkit.compass.domain

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HeadingSmootherTest {

    @Test
    fun firstReadingIsReturnedNormalizedImmediately() {
        val smoother = HeadingSmoother()
        assertNull(smoother.unwrappedDegrees)
        assertEquals(0f, smoother.update(360f))
        assertEquals(0f, HeadingSmoother().update(720f))
        assertEquals(10f, HeadingSmoother().update(370f))
        assertEquals(270f, HeadingSmoother().update(-90f))
        // 后续读数按平滑系数跟随：0° -> 10° 的 20% = 2°。
        assertEquals(2f, smoother.update(370f))
    }

    @Test
    fun crossesNorthWithoutSpinningBackwards() {
        val smoother = HeadingSmoother(alpha = 0.5f, snapThresholdDegrees = 60f)
        assertEquals(350f, smoother.update(350f))
        // 350° -> 6° 的最短弧是 +16°，应继续向上越过 360°，而不是从 350 掉到 6。
        val crossed = smoother.update(6f)
        assertEquals(358f, crossed)
        val next = smoother.update(6f)
        // 358° -> 6° 最短弧 +8°，再走一半 = 362°，归一化显示 2°。
        assertEquals(362f, next)
        assertEquals(2f, AzimuthMath.normalize360(next))
    }

    @Test
    fun convergesSmoothlyForSmallTurns() {
        val smoother = HeadingSmoother(alpha = 0.2f, snapThresholdDegrees = 60f)
        smoother.update(0f)
        var last = 0f
        repeat(80) { last = smoother.update(40f) }
        assertTrue(abs(last - 40f) < 0.5f, "last=$last")
        // 单步不会直接跳到目标。
        val fresh = HeadingSmoother(alpha = 0.2f)
        fresh.update(0f)
        assertEquals(4f, fresh.update(20f))
    }

    @Test
    fun largeTurnsFollowFaster() {
        val smoother = HeadingSmoother(
            alpha = 0.2f,
            snapThresholdDegrees = 60f,
            snapAlpha = 0.6f,
        )
        smoother.update(0f)
        assertEquals(60f, smoother.update(100f), 0.001f)
    }

    @Test
    fun resetClearsContinuityState() {
        val smoother = HeadingSmoother()
        smoother.update(300f)
        smoother.update(20f)
        smoother.reset()
        assertNull(smoother.unwrappedDegrees)
        assertEquals(200f, smoother.update(200f))
    }

    @Test
    fun nonFiniteReadingNormalizesToZero() {
        val smoother = HeadingSmoother()
        assertEquals(0f, smoother.update(Float.NaN))
    }
}
