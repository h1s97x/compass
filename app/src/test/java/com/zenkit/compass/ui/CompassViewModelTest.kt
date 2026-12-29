package com.zenkit.compass.ui

import com.zenkit.compass.data.SettingsStore
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.HeadingSmoother
import com.zenkit.compass.domain.HeadingSource
import com.zenkit.compass.domain.MagneticDisturbanceDetector
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.CompassSensorSource
import com.zenkit.compass.sensor.SensorAvailability
import com.zenkit.compass.simulatedReadings
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CompassViewModelTest {

    private class FakeSensorSource : CompassSensorSource {
        override var listener: CompassSensorSource.Listener? = null
        var startCount = 0
        var stopCount = 0
        var retryCount = 0

        override fun start() {
            startCount += 1
        }

        override fun stop() {
            stopCount += 1
        }

        override fun retry() {
            retryCount += 1
        }

        fun emitAzimuth(
            headingDegrees: Float,
            pitchDegrees: Float = 0f,
            accuracy: AccuracyLevel = AccuracyLevel.HIGH,
        ) {
            val (accel, mag) = simulatedReadings(headingDegrees, pitchDegrees)
            listener?.onSensorData(accel, mag, accuracy)
        }

        fun emitRaw(
            accel: FloatArray = simulatedReadings(0f).first,
            mag: FloatArray = simulatedReadings(0f).second,
            accuracy: AccuracyLevel = AccuracyLevel.HIGH,
        ) {
            listener?.onSensorData(accel, mag, accuracy)
        }

        fun emitRotationVector(values: FloatArray) {
            listener?.onRotationVector(values)
        }
    }

    /** 平放设备绕 Z 轴旋转的四元数；传入 -heading 即朝向该磁方位。 */
    private fun quaternionAboutZ(degrees: Float): FloatArray {
        val half = Math.toRadians(degrees.toDouble()) / 2.0
        return floatArrayOf(0f, 0f, sin(half).toFloat(), cos(half).toFloat())
    }

    private class FakeSettingsStore(var settings: CompassSettings = CompassSettings()) : SettingsStore {
        var saveCount = 0
        override fun load(): CompassSettings = settings
        override fun save(settings: CompassSettings) {
            this.settings = settings
            saveCount += 1
        }
    }

    private lateinit var source: FakeSensorSource
    private lateinit var store: FakeSettingsStore
    private lateinit var viewModel: CompassViewModel

    private fun passThroughSmoother() = HeadingSmoother(alpha = 1f, snapThresholdDegrees = 0f, snapAlpha = 1f)

    @BeforeTest
    fun setUp() {
        source = FakeSensorSource()
        store = FakeSettingsStore()
        viewModel = CompassViewModel(source, store, passThroughSmoother())
    }

    @Test
    fun initialStateLoadsPersistedSettingsAndRegistersListener() {
        val persisted = CompassSettings(
            trueNorthEnabled = true,
            declinationDegrees = 5f,
            themeMode = ThemeMode.DARK,
        )
        val vm = CompassViewModel(FakeSensorSource(), FakeSettingsStore(persisted), passThroughSmoother())
        assertEquals(persisted, vm.uiState.value.settings)
        assertEquals(SensorAvailability.CHECKING, vm.uiState.value.availability)
        assertFalse(vm.uiState.value.hasReading)
        assertEquals(5f, vm.uiState.value.displayHeading)
    }

    @Test
    fun resumeAndPauseDriveSensorLifecycleOnlyOncePerTransition() {
        assertSame(viewModel, source.listener)
        viewModel.onResume()
        viewModel.onResume()
        assertEquals(1, source.startCount)

        viewModel.onPause()
        viewModel.onPause()
        assertEquals(1, source.stopCount)

        viewModel.onResume()
        assertEquals(2, source.startCount)
    }

    @Test
    fun reportsMissingSensorsFromSource() {
        viewModel.onResume()
        source.listener?.onAvailabilityChanged(SensorAvailability.NO_MAGNETOMETER)
        assertEquals(SensorAvailability.NO_MAGNETOMETER, viewModel.uiState.value.availability)
        assertTrue(viewModel.uiState.value.availability.isError)
        assertFalse(viewModel.uiState.value.hasReading)

        source.listener?.onAvailabilityChanged(SensorAvailability.NO_ACCELEROMETER)
        assertEquals(SensorAvailability.NO_ACCELEROMETER, viewModel.uiState.value.availability)

        source.listener?.onAvailabilityChanged(SensorAvailability.NO_SENSORS)
        assertEquals(SensorAvailability.NO_SENSORS, viewModel.uiState.value.availability)
    }

    @Test
    fun computesHeadingDirectionAndAccuracyFromSensorData() {
        viewModel.onResume()
        source.listener?.onAvailabilityChanged(SensorAvailability.READY)
        source.emitAzimuth(90f)

        val state = viewModel.uiState.value
        assertTrue(state.hasReading)
        assertEquals(90, state.headingDegrees)
        assertEquals("东", state.direction.label)
        assertEquals(AccuracyLevel.HIGH, state.accuracy)
        assertFalse(state.needsCalibration)
        assertFalse(state.timedOut)
        assertFalse(state.dataAbnormal)
    }

    @Test
    fun tiltedReadingsStillProduceCorrectHeading() {
        viewModel.onResume()
        source.emitAzimuth(225f, pitchDegrees = 35f)
        val state = viewModel.uiState.value
        assertEquals(225, state.headingDegrees)
        assertEquals("西南", state.direction.label)
    }

    @Test
    fun smoothingKeepsContinuousHeadingAcrossNorth() {
        val smoothSource = FakeSensorSource()
        val vm = CompassViewModel(
            smoothSource,
            FakeSettingsStore(),
            HeadingSmoother(alpha = 0.5f, snapThresholdDegrees = 60f),
        )
        vm.onResume()
        smoothSource.emitAzimuth(350f)
        assertEquals(350, vm.uiState.value.headingDegrees)

        smoothSource.emitAzimuth(10f)
        // 350 -> 10 最短弧 +20，平滑一半后为 360（展开角），显示 0° 北。
        assertEquals(360f, vm.uiState.value.unwrappedMagneticHeading)
        assertEquals(0f, vm.uiState.value.normalizedHeading)
        assertEquals(0, vm.uiState.value.headingDegrees)
        assertEquals("北", vm.uiState.value.direction.label)

        smoothSource.emitAzimuth(6f)
        // 360 -> 366 平滑一半 = 363，显示 3°。
        assertEquals(363f, vm.uiState.value.unwrappedMagneticHeading)
        assertEquals(3, vm.uiState.value.headingDegrees)
        assertEquals("北", vm.uiState.value.direction.label)
    }

    @Test
    fun trueNorthAddsDeclinationToDisplayedHeading() {
        viewModel.onResume()
        source.emitAzimuth(350f)
        assertEquals(350, viewModel.uiState.value.headingDegrees)

        viewModel.setDeclination(10f)
        assertEquals(10f, viewModel.uiState.value.settings.declinationDegrees)
        // 未开启真北时不修正
        assertEquals(350, viewModel.uiState.value.headingDegrees)
        assertEquals(0f, viewModel.uiState.value.settings.headingOffsetDegrees)

        viewModel.setTrueNorth(true)
        val state = viewModel.uiState.value
        assertTrue(state.settings.trueNorthEnabled)
        assertEquals(360f, state.displayHeading)
        assertEquals(0f, state.normalizedHeading)
        assertEquals(0, state.headingDegrees)
        assertEquals("北", state.direction.label)
        // 磁航向本身不变，仅显示角度叠加磁偏角。
        assertEquals(350f, state.unwrappedMagneticHeading)
        assertTrue(store.settings.trueNorthEnabled)
        assertEquals(10f, store.settings.declinationDegrees)

        viewModel.setTrueNorth(false)
        assertEquals(350, viewModel.uiState.value.headingDegrees)
    }

    @Test
    fun declinationAdjustmentIsClampedSteppedAndPersisted() {
        repeat(100) { viewModel.adjustDeclination(0.5f) }
        assertEquals(30f, viewModel.uiState.value.settings.declinationDegrees)
        assertEquals(30f, store.settings.declinationDegrees)

        val savesAtLimit = store.saveCount
        viewModel.adjustDeclination(0.5f)
        assertEquals(savesAtLimit, store.saveCount, "no-op adjustment should not write again")

        viewModel.adjustDeclination(-0.5f)
        assertEquals(29.5f, viewModel.uiState.value.settings.declinationDegrees)
        assertEquals(29.5f, store.settings.declinationDegrees)

        repeat(200) { viewModel.adjustDeclination(-0.5f) }
        assertEquals(-30f, viewModel.uiState.value.settings.declinationDegrees)
        assertEquals(-30f, store.settings.declinationDegrees)
    }

    @Test
    fun themeModeChangePersists() {
        viewModel.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.settings.themeMode)
        assertEquals(ThemeMode.DARK, store.settings.themeMode)
        val saves = store.saveCount
        viewModel.setThemeMode(ThemeMode.DARK)
        assertEquals(saves, store.saveCount)

        viewModel.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, store.settings.themeMode)
    }

    @Test
    fun consecutiveInvalidReadingsFlagAbnormalAndValidReadingRecovers() {
        viewModel.onResume()
        val zero = FloatArray(3)
        repeat(CompassViewModel.INVALID_STREAK_LIMIT - 1) { source.emitRaw(zero, zero) }
        assertFalse(viewModel.uiState.value.dataAbnormal)

        source.emitRaw(zero, zero)
        assertTrue(viewModel.uiState.value.dataAbnormal)

        source.emitAzimuth(45f)
        val state = viewModel.uiState.value
        assertFalse(state.dataAbnormal)
        assertTrue(state.hasReading)
        assertEquals(45, state.headingDegrees)
    }

    @Test
    fun timeoutFlagIsClearedByFirstValidReading() {
        viewModel.onResume()
        source.listener?.onDataTimeout()
        assertTrue(viewModel.uiState.value.timedOut)

        source.emitAzimuth(0f)
        val state = viewModel.uiState.value
        assertFalse(state.timedOut)
        assertTrue(state.hasReading)
        assertEquals("北", state.direction.label)
    }

    @Test
    fun lowAccuracyRequestsCalibrationAndHighAccuracyClearsIt() {
        viewModel.onResume()
        source.emitAzimuth(10f, accuracy = AccuracyLevel.LOW)
        assertTrue(viewModel.uiState.value.needsCalibration)
        assertEquals(AccuracyLevel.LOW, viewModel.uiState.value.accuracy)

        source.emitAzimuth(10f, accuracy = AccuracyLevel.UNRELIABLE)
        assertTrue(viewModel.uiState.value.needsCalibration)

        source.emitAzimuth(10f, accuracy = AccuracyLevel.MEDIUM)
        assertFalse(viewModel.uiState.value.needsCalibration)
        source.emitAzimuth(10f, accuracy = AccuracyLevel.HIGH)
        assertFalse(viewModel.uiState.value.needsCalibration)
    }

    @Test
    fun retryResetsReadingAndAsksSourceToRestart() {
        viewModel.onResume()
        source.emitAzimuth(120f)
        source.listener?.onAvailabilityChanged(SensorAvailability.NO_MAGNETOMETER)
        assertFalse(viewModel.uiState.value.hasReading)

        viewModel.retrySensors()
        assertEquals(1, source.retryCount)
        val state = viewModel.uiState.value
        assertEquals(SensorAvailability.CHECKING, state.availability)
        assertFalse(state.hasReading)
        assertFalse(state.timedOut)
        assertFalse(state.dataAbnormal)
        assertEquals(0f, state.unwrappedMagneticHeading)
        assertEquals(AccuracyLevel.UNKNOWN, state.accuracy)
    }

    @Test
    fun retryWhenPausedOnlyResetsStateWithoutStartingSensors() {
        viewModel.retrySensors()
        assertEquals(0, source.retryCount)
        assertEquals(SensorAvailability.CHECKING, viewModel.uiState.value.availability)
    }

    @Test
    fun rotationVectorDrivesHeadingAndAccelMagOnlySyncsAccuracy() {
        viewModel.onResume()
        source.emitAzimuth(0f)
        assertEquals(HeadingSource.ACCELEROMETER_MAGNETOMETER, viewModel.uiState.value.headingSource)
        assertEquals(0, viewModel.uiState.value.headingDegrees)

        source.emitRotationVector(quaternionAboutZ(-90f))
        assertEquals(90, viewModel.uiState.value.headingDegrees)
        assertEquals(HeadingSource.ROTATION_VECTOR, viewModel.uiState.value.headingSource)
        assertTrue(viewModel.uiState.value.hasReading)

        // 激活融合航向后，叉积法读数不再覆盖航向，只同步精度。
        source.emitAzimuth(0f, accuracy = AccuracyLevel.MEDIUM)
        val state = viewModel.uiState.value
        assertEquals(90, state.headingDegrees)
        assertEquals(AccuracyLevel.MEDIUM, state.accuracy)
        assertEquals(HeadingSource.ROTATION_VECTOR, state.headingSource)
    }

    @Test
    fun invalidRotationVectorFlagsAbnormalAndValidOneRecovers() {
        viewModel.onResume()
        val invalid = floatArrayOf(Float.NaN, 0f, 0f, 1f)
        repeat(CompassViewModel.INVALID_STREAK_LIMIT - 1) { source.emitRotationVector(invalid) }
        assertFalse(viewModel.uiState.value.dataAbnormal)

        source.emitRotationVector(invalid)
        assertTrue(viewModel.uiState.value.dataAbnormal)

        source.emitRotationVector(quaternionAboutZ(-90f))
        val state = viewModel.uiState.value
        assertFalse(state.dataAbnormal)
        assertEquals(90, state.headingDegrees)
        assertEquals(HeadingSource.ROTATION_VECTOR, state.headingSource)
    }

    @Test
    fun retryResetsHeadingSourceToAccelMag() {
        viewModel.onResume()
        source.emitRotationVector(quaternionAboutZ(-90f))
        assertEquals(HeadingSource.ROTATION_VECTOR, viewModel.uiState.value.headingSource)

        viewModel.retrySensors()
        assertEquals(HeadingSource.ACCELEROMETER_MAGNETOMETER, viewModel.uiState.value.headingSource)
    }

    @Test
    fun reportsFieldStrengthAndFlagsSustainedDisturbance() {
        viewModel.onResume()
        val normalAccel = simulatedReadings(0f).first
        val normalMag = simulatedReadings(0f).second
        source.emitRaw(normalAccel, normalMag)
        assertEquals(44.7f, viewModel.uiState.value.fieldStrengthMicroTesla!!, 0.1f)
        assertFalse(viewModel.uiState.value.magneticDisturbed)

        val strongMag = floatArrayOf(0f, 100f, -40f) // 约 107.7 µT
        repeat(MagneticDisturbanceDetector.DEFAULT_ENTER_STREAK - 1) {
            source.emitRaw(normalAccel, strongMag)
        }
        assertFalse(viewModel.uiState.value.magneticDisturbed)
        source.emitRaw(normalAccel, strongMag)
        assertTrue(viewModel.uiState.value.magneticDisturbed)
        assertEquals(107.7f, viewModel.uiState.value.fieldStrengthMicroTesla!!, 0.1f)

        repeat(MagneticDisturbanceDetector.DEFAULT_EXIT_STREAK - 1) {
            source.emitRaw(normalAccel, normalMag)
        }
        assertTrue(viewModel.uiState.value.magneticDisturbed)
        source.emitRaw(normalAccel, normalMag)
        assertFalse(viewModel.uiState.value.magneticDisturbed)
        assertEquals(44.7f, viewModel.uiState.value.fieldStrengthMicroTesla!!, 0.1f)
        assertTrue(viewModel.uiState.value.hasReading)
    }

    @Test
    fun fieldStrengthStillUpdatesWhileRotationVectorActiveAndResetsOnRetry() {
        viewModel.onResume()
        source.emitRotationVector(quaternionAboutZ(-90f))
        source.emitRaw(
            accel = simulatedReadings(0f).first,
            mag = floatArrayOf(0f, 100f, -40f),
            accuracy = AccuracyLevel.MEDIUM,
        )
        var state = viewModel.uiState.value
        assertEquals(107.7f, state.fieldStrengthMicroTesla!!, 0.1f)
        assertEquals(AccuracyLevel.MEDIUM, state.accuracy)
        assertEquals(90, state.headingDegrees)
        assertEquals(HeadingSource.ROTATION_VECTOR, state.headingSource)

        viewModel.retrySensors()
        state = viewModel.uiState.value
        assertNull(state.fieldStrengthMicroTesla)
        assertFalse(state.magneticDisturbed)
    }

    @Test
    fun sensorUnavailableClearsDisturbanceFlag() {
        viewModel.onResume()
        val strongMag = floatArrayOf(0f, 100f, -40f)
        repeat(MagneticDisturbanceDetector.DEFAULT_ENTER_STREAK) {
            source.emitRaw(simulatedReadings(0f).first, strongMag)
        }
        assertTrue(viewModel.uiState.value.magneticDisturbed)

        source.listener?.onAvailabilityChanged(SensorAvailability.NO_MAGNETOMETER)
        assertFalse(viewModel.uiState.value.magneticDisturbed)
    }

    @Test
    fun reportsTiltFromAccelerometerAndKeepsLastOnInvalidInput() {
        viewModel.onResume()
        source.emitAzimuth(45f, pitchDegrees = 30f)
        var tilt = viewModel.uiState.value.tilt
        assertNotNull(tilt)
        assertEquals(30f, tilt.pitchDegrees, 0.1f)
        assertEquals(0f, tilt.rollDegrees, 0.1f)
        assertFalse(tilt.isLevel)

        source.emitRaw(accel = FloatArray(3), mag = simulatedReadings(0f).second)
        tilt = viewModel.uiState.value.tilt
        assertNotNull(tilt)
        assertEquals(30f, tilt.pitchDegrees, 0.1f)

        source.emitAzimuth(45f, pitchDegrees = 0f)
        tilt = viewModel.uiState.value.tilt
        assertNotNull(tilt)
        assertTrue(tilt.isLevel)
    }

    @Test
    fun tiltUpdatesWhileRotationVectorActiveAndClearsOnRetryOrUnavailable() {
        viewModel.onResume()
        source.emitRotationVector(quaternionAboutZ(-90f))
        source.emitAzimuth(0f, pitchDegrees = 12f, accuracy = AccuracyLevel.MEDIUM)
        val state = viewModel.uiState.value
        assertEquals(90, state.headingDegrees)
        assertEquals(12f, state.tilt!!.pitchDegrees, 0.1f)

        source.listener?.onAvailabilityChanged(SensorAvailability.NO_ACCELEROMETER)
        assertNull(viewModel.uiState.value.tilt)

        source.listener?.onAvailabilityChanged(SensorAvailability.READY)
        source.emitAzimuth(0f, pitchDegrees = 20f)
        assertEquals(20f, viewModel.uiState.value.tilt!!.pitchDegrees, 0.1f)

        viewModel.retrySensors()
        assertNull(viewModel.uiState.value.tilt)
    }
}
