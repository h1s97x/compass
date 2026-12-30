package com.zenkit.compass.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AimModeMathTest {

    @Test
    fun uprightRequiresTopRaisedPastEnterThreshold() {
        assertFalse(AimModeMath.isUpright(null))
        assertFalse(AimModeMath.isUpright(TiltReading(pitchDegrees = 0f, rollDegrees = 0f)))
        assertFalse(AimModeMath.isUpright(TiltReading(pitchDegrees = 59.9f, rollDegrees = 0f)))
        assertTrue(AimModeMath.isUpright(TiltReading(pitchDegrees = 60f, rollDegrees = 0f)))
        assertTrue(AimModeMath.isUpright(TiltReading(pitchDegrees = 90f, rollDegrees = 0f)))
        assertFalse(AimModeMath.isUpright(TiltReading(pitchDegrees = -75f, rollDegrees = 0f)))
    }

    @Test
    fun updateUsesHysteresisBetweenEnterAndExit() {
        assertTrue(AimModeMath.updateUpright(currentlyUpright = false, TiltReading(61f, 0f)))

        // 进入后俯仰降到 50° 仍保持，低于 50° 才退出。
        assertTrue(AimModeMath.updateUpright(currentlyUpright = true, TiltReading(50f, 0f)))
        assertTrue(AimModeMath.updateUpright(currentlyUpright = true, TiltReading(55f, 0f)))
        assertFalse(AimModeMath.updateUpright(currentlyUpright = true, TiltReading(49.9f, 0f)))

        // 未进入时即使高于退出阈值也不能提前进入。
        assertFalse(AimModeMath.updateUpright(currentlyUpright = false, TiltReading(55f, 0f)))
        assertFalse(AimModeMath.updateUpright(currentlyUpright = false, TiltReading(50f, 0f)))
    }

    @Test
    fun invalidOrMissingTiltExitsAimMode() {
        assertFalse(AimModeMath.updateUpright(currentlyUpright = true, tilt = null))
        assertFalse(AimModeMath.updateUpright(currentlyUpright = true, TiltReading(Float.NaN, 0f)))
        assertFalse(AimModeMath.updateUpright(currentlyUpright = true, TiltReading(Float.POSITIVE_INFINITY, 0f)))
        assertFalse(AimModeMath.isUpright(TiltReading(Float.NaN, 0f)))
    }

    @Test
    fun sideRollWhileUprightDoesNotBreakAimMode() {
        // 竖持时绕屏幕法线旋转（横握）时 roll 读数不稳定，不应影响竖持判定。
        assertTrue(AimModeMath.isUpright(TiltReading(pitchDegrees = 88f, rollDegrees = -70f)))
        assertTrue(AimModeMath.updateUpright(currentlyUpright = true, TiltReading(52f, 120f)))
    }

    @Test
    fun tiltMathFeedsTypicalPostures() {
        val upright = TiltMath.fromAccelerometer(floatArrayOf(0f, 9.81f, 0f))
        assertEquals(90f, upright!!.pitchDegrees, 0.1f)
        assertTrue(AimModeMath.isUpright(upright))

        val flat = TiltMath.fromAccelerometer(floatArrayOf(0f, 0f, 9.81f))
        assertFalse(AimModeMath.isUpright(flat))

        val upsideDown = TiltMath.fromAccelerometer(floatArrayOf(0f, -9.81f, 0f))
        assertFalse(AimModeMath.isUpright(upsideDown))
    }
}
