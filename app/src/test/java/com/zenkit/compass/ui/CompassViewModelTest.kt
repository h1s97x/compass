package com.zenkit.compass.ui

import com.zenkit.compass.data.SettingsStore
import com.zenkit.compass.domain.AltitudeKind
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.GeoPoint
import com.zenkit.compass.domain.GeoidUndulationSource
import com.zenkit.compass.domain.HeadingSmoother
import com.zenkit.compass.domain.HeadingSource
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationStatus
import com.zenkit.compass.domain.MagneticDisturbanceDetector
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.location.LocationSource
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

    private class FakeLocationSource : LocationSource {
        override var listener: LocationSource.Listener? = null
        var startCount = 0
        var stopCount = 0
        var finePermission = false
        var coarsePermission = false

        override fun start() {
            startCount += 1
        }

        override fun stop() {
            stopCount += 1
        }

        override fun hasFinePermission(): Boolean = finePermission

        override fun hasCoarsePermission(): Boolean = coarsePermission

        fun emitLocation(point: GeoPoint) {
            listener?.onLocation(point)
        }

        fun emitUnavailable() {
            listener?.onLocationUnavailable()
        }

        fun emitPermissionMissing() {
            listener?.onLocationPermissionMissing()
        }
    }

    private class FakeObservableGeoidSource : GeoidUndulationSource {
        var undulationMeters: Double? = null
        var addListenerCount = 0
        var removeListenerCount = 0
        private val listeners = mutableListOf<() -> Unit>()

        override fun undulationMeters(latitude: Double, longitude: Double): Double? = undulationMeters

        override fun addOnReadyListener(listener: () -> Unit) {
            addListenerCount += 1
            listeners += listener
        }

        override fun removeOnReadyListener(listener: () -> Unit) {
            removeListenerCount += 1
            listeners -= listener
        }

        fun becomeReady(undulation: Double) {
            undulationMeters = undulation
            listeners.toList().forEach { it() }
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
        val persisted = CompassSettings(themeMode = ThemeMode.DARK, hapticsEnabled = false)
        val vm = CompassViewModel(FakeSensorSource(), FakeSettingsStore(persisted), passThroughSmoother())
        assertEquals(persisted, vm.uiState.value.settings)
        assertEquals(SensorAvailability.CHECKING, vm.uiState.value.availability)
        assertFalse(vm.uiState.value.hasReading)
        assertEquals(0f, vm.uiState.value.displayHeading)
        assertNull(vm.uiState.value.location)
        assertEquals(0f, vm.uiState.value.declinationDegrees)
        assertEquals(LocationPermissionStatus.NOT_GRANTED, vm.uiState.value.locationPermission)
        assertEquals(LocationStatus.IDLE, vm.uiState.value.locationStatus)
        assertFalse(vm.uiState.value.locationGranted)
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
    fun hapticsTogglePersistsAndSkipsRedundantSaves() {
        assertTrue(viewModel.uiState.value.settings.hapticsEnabled)
        viewModel.setHapticsEnabled(false)
        assertFalse(viewModel.uiState.value.settings.hapticsEnabled)
        assertFalse(store.settings.hapticsEnabled)
        val saves = store.saveCount
        viewModel.setHapticsEnabled(false)
        assertEquals(saves, store.saveCount)

        viewModel.setHapticsEnabled(true)
        assertTrue(store.settings.hapticsEnabled)
        assertEquals(ThemeMode.SYSTEM, store.settings.themeMode)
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
    fun accuracyHistoryDedupesAcrossBranchesCapsAndResetsOnRetry() {
        viewModel.onResume()
        source.emitAzimuth(0f, accuracy = AccuracyLevel.HIGH)
        source.emitAzimuth(0f, accuracy = AccuracyLevel.HIGH)
        assertEquals(listOf(AccuracyLevel.HIGH), viewModel.uiState.value.accuracyHistory)

        source.emitAzimuth(0f, accuracy = AccuracyLevel.MEDIUM)
        assertEquals(
            listOf(AccuracyLevel.HIGH, AccuracyLevel.MEDIUM),
            viewModel.uiState.value.accuracyHistory,
        )

        source.emitRotationVector(quaternionAboutZ(-90f))
        source.emitAzimuth(0f, accuracy = AccuracyLevel.LOW)
        source.emitAzimuth(0f, accuracy = AccuracyLevel.LOW)
        assertEquals(
            listOf(AccuracyLevel.HIGH, AccuracyLevel.MEDIUM, AccuracyLevel.LOW),
            viewModel.uiState.value.accuracyHistory,
        )

        repeat(CompassViewModel.ACCURACY_HISTORY_LIMIT + 4) { index ->
            source.emitAzimuth(0f, accuracy = if (index % 2 == 0) AccuracyLevel.MEDIUM else AccuracyLevel.LOW)
        }
        val history = viewModel.uiState.value.accuracyHistory
        assertEquals(CompassViewModel.ACCURACY_HISTORY_LIMIT, history.size)
        assertEquals(AccuracyLevel.LOW, history.last())

        viewModel.retrySensors()
        assertTrue(viewModel.uiState.value.accuracyHistory.isEmpty())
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
    fun uprightAimModeTracksHysteresisAndClearsOnRetryOrSensorError() {
        viewModel.onResume()
        source.emitAzimuth(15f, pitchDegrees = 70f)
        var state = viewModel.uiState.value
        assertTrue(state.aimModeUpright)
        assertEquals(15, state.headingDegrees)

        source.emitAzimuth(15f, pitchDegrees = 55f)
        assertTrue(viewModel.uiState.value.aimModeUpright)

        source.emitAzimuth(15f, pitchDegrees = 45f)
        assertFalse(viewModel.uiState.value.aimModeUpright)

        source.emitRaw(accel = FloatArray(3), mag = simulatedReadings(0f).second)
        assertFalse(viewModel.uiState.value.aimModeUpright)

        source.emitRotationVector(quaternionAboutZ(0f))
        source.emitAzimuth(0f, pitchDegrees = 80f)
        assertTrue(viewModel.uiState.value.aimModeUpright)

        source.listener?.onAvailabilityChanged(SensorAvailability.NO_ACCELEROMETER)
        assertFalse(viewModel.uiState.value.aimModeUpright)

        source.listener?.onAvailabilityChanged(SensorAvailability.READY)
        source.emitAzimuth(0f, pitchDegrees = 80f)
        state = viewModel.uiState.value
        assertTrue(state.aimModeUpright)

        viewModel.retrySensors()
        assertFalse(viewModel.uiState.value.aimModeUpright)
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

    @Test
    fun locationPermissionDrivesListeningLifecycleWithResumeAndPause() {
        val location = FakeLocationSource()
        val vm = CompassViewModel(FakeSensorSource(), FakeSettingsStore(), passThroughSmoother(), locationSource = location)
        assertSame(vm, location.listener)

        // 未授权时不启动定位；界面可见后才开始监听。
        vm.onResume()
        assertEquals(0, location.startCount)
        assertEquals(LocationStatus.IDLE, vm.uiState.value.locationStatus)

        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        assertEquals(1, location.startCount)
        assertEquals(LocationStatus.LOCATING, vm.uiState.value.locationStatus)
        assertTrue(vm.uiState.value.locationGranted)

        vm.onPause()
        assertEquals(1, location.stopCount)
        assertEquals(LocationStatus.IDLE, vm.uiState.value.locationStatus)

        vm.onResume()
        assertEquals(2, location.startCount)
        assertEquals(LocationStatus.LOCATING, vm.uiState.value.locationStatus)
    }

    @Test
    fun coarseToFinePermissionUpgradeRestartsLocationForGps() {
        val location = FakeLocationSource()
        val vm = CompassViewModel(FakeSensorSource(), FakeSettingsStore(), passThroughSmoother(), locationSource = location)
        vm.onResume()
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_COARSE)
        assertEquals(1, location.startCount)
        assertEquals(0, location.stopCount)

        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        assertEquals(1, location.stopCount)
        assertEquals(2, location.startCount)
        assertEquals(LocationPermissionStatus.GRANTED_FINE, vm.uiState.value.locationPermission)
    }

    @Test
    fun fineToCoarsePermissionDowngradeRestartsLocationForFallbackProviders() {
        val location = FakeLocationSource()
        val vm = CompassViewModel(FakeSensorSource(), FakeSettingsStore(), passThroughSmoother(), locationSource = location)
        vm.onResume()
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        assertEquals(1, location.startCount)
        assertEquals(0, location.stopCount)

        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_COARSE)
        assertEquals(1, location.stopCount)
        assertEquals(2, location.startCount)
        assertEquals(LocationPermissionStatus.GRANTED_COARSE, vm.uiState.value.locationPermission)
    }

    @Test
    fun permissionGrantedWhilePausedOnlyStartsAfterResume() {
        val location = FakeLocationSource()
        val vm = CompassViewModel(FakeSensorSource(), FakeSettingsStore(), passThroughSmoother(), locationSource = location)
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_COARSE)
        assertEquals(0, location.startCount)

        vm.onResume()
        assertEquals(1, location.startCount)
        assertEquals(LocationStatus.LOCATING, vm.uiState.value.locationStatus)
    }

    @Test
    fun locationUpdateComputesAutoDeclinationForDisplayHeading() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { point -> if (point.altitudeMeters != null) 10f else 2f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        sensor.emitAzimuth(350f)
        assertEquals(350f, vm.uiState.value.displayHeading)
        assertEquals(350, vm.uiState.value.headingDegrees)

        val point = GeoPoint(latitude = 37.4713889, longitude = 122.1308333, altitudeMeters = 25.8)
        location.emitLocation(point)
        val state = vm.uiState.value
        assertEquals(point, state.location)
        assertEquals(LocationStatus.AVAILABLE, state.locationStatus)
        assertEquals(10f, state.declinationDegrees)
        assertEquals(360f, state.displayHeading)
        assertEquals(0f, state.normalizedHeading)
        assertEquals(0, state.headingDegrees)
        assertEquals("北", state.direction.label)
        assertEquals(350f, state.unwrappedMagneticHeading)
    }

    @Test
    fun coarseLocationWithoutAltitudeIsAvailableAndUsesCalculatorResult() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { -2f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_COARSE)
        vm.onResume()
        sensor.emitAzimuth(10f)
        location.emitLocation(GeoPoint(39.9042, 116.4074, altitudeMeters = null))

        val state = vm.uiState.value
        assertEquals(LocationStatus.AVAILABLE, state.locationStatus)
        assertNull(state.location?.altitudeMeters)
        assertEquals(-2f, state.declinationDegrees)
        assertEquals(8, state.headingDegrees)
    }

    @Test
    fun invalidPointOrFailedDeclinationFallsBackSafely() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        var calls = 0
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = {
                calls += 1
                when (calls) {
                    1 -> null
                    2 -> Float.NaN
                    else -> 5f
                }
            },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        sensor.emitAzimuth(350f)

        location.emitLocation(GeoPoint(100.0, 0.0, 10.0))
        assertNull(vm.uiState.value.location)
        assertEquals(0, calls)

        location.emitLocation(GeoPoint(30.0, 120.0, 10.0))
        assertEquals(0f, vm.uiState.value.declinationDegrees)
        assertEquals(LocationStatus.AVAILABLE, vm.uiState.value.locationStatus)

        location.emitLocation(GeoPoint(30.0, 121.0, 10.0))
        assertEquals(0f, vm.uiState.value.declinationDegrees)
        assertEquals(350, vm.uiState.value.headingDegrees)

        location.emitLocation(GeoPoint(30.0, 122.0, 10.0))
        assertEquals(5f, vm.uiState.value.declinationDegrees)
        assertEquals(355, vm.uiState.value.headingDegrees)
    }

    @Test
    fun revokingPermissionClearsLocationDeclinationAndStopsListening() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { 10f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        sensor.emitAzimuth(350f)
        location.emitLocation(GeoPoint(37.47, 122.13, 25.8))
        assertEquals(0, vm.uiState.value.headingDegrees)
        assertTrue(vm.uiState.value.locationGranted)

        vm.updateLocationPermission(LocationPermissionStatus.NOT_GRANTED)
        val state = vm.uiState.value
        assertEquals(1, location.stopCount)
        assertFalse(state.locationGranted)
        assertNull(state.location)
        assertEquals(0f, state.declinationDegrees)
        assertEquals(LocationStatus.IDLE, state.locationStatus)
        assertEquals(350, state.headingDegrees)
    }

    @Test
    fun unavailableAndMissingPermissionCallbacksUpdateStatus() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(sensor, FakeSettingsStore(), passThroughSmoother(), locationSource = location)
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        location.emitUnavailable()
        assertEquals(LocationStatus.UNAVAILABLE, vm.uiState.value.locationStatus)

        vm.retryLocation()
        assertEquals(1, location.stopCount)
        assertEquals(2, location.startCount)
        assertEquals(LocationStatus.LOCATING, vm.uiState.value.locationStatus)

        location.emitPermissionMissing()
        val state = vm.uiState.value
        assertEquals(LocationPermissionStatus.NOT_GRANTED, state.locationPermission)
        assertEquals(LocationStatus.IDLE, state.locationStatus)
        assertNull(state.location)
        assertEquals(0f, state.declinationDegrees)
    }

    @Test
    fun unavailableCallbackKeepsExistingLocation() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(sensor, FakeSettingsStore(), passThroughSmoother(), locationSource = location)
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        val point = GeoPoint(37.47, 122.13, 25.8)
        location.emitLocation(point)
        location.emitUnavailable()
        assertEquals(LocationStatus.AVAILABLE, vm.uiState.value.locationStatus)
        assertEquals(point, vm.uiState.value.location)
    }

    @Test
    fun retryLocationRequiresResumedAndGranted() {
        val location = FakeLocationSource()
        val vm = CompassViewModel(FakeSensorSource(), FakeSettingsStore(), passThroughSmoother(), locationSource = location)
        vm.retryLocation()
        assertEquals(0, location.startCount)
        assertEquals(0, location.stopCount)

        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.retryLocation()
        assertEquals(0, location.startCount)

        vm.onResume()
        vm.retryLocation()
        assertEquals(1, location.stopCount)
        assertEquals(2, location.startCount)
    }

    @Test
    fun retryLocationFailureWithCachedPointReturnsToAvailable() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { 5f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        val point = GeoPoint(37.47, 122.13, 25.8)
        location.emitLocation(point)
        assertEquals(LocationStatus.AVAILABLE, vm.uiState.value.locationStatus)

        vm.retryLocation()
        assertEquals(LocationStatus.LOCATING, vm.uiState.value.locationStatus)
        assertEquals(point, vm.uiState.value.location)

        location.emitUnavailable()
        val state = vm.uiState.value
        assertEquals(LocationStatus.AVAILABLE, state.locationStatus)
        assertEquals(point, state.location)
        assertEquals(5f, state.declinationDegrees)
    }

    @Test
    fun sustainedInvalidRotationVectorFallsBackToAccelMag() {
        viewModel.onResume()
        source.emitRotationVector(quaternionAboutZ(-90f))
        assertEquals(90, viewModel.uiState.value.headingDegrees)
        assertEquals(HeadingSource.ROTATION_VECTOR, viewModel.uiState.value.headingSource)

        val invalid = floatArrayOf(Float.NaN, 0f, 0f, 1f)
        repeat(CompassViewModel.INVALID_STREAK_LIMIT) { source.emitRotationVector(invalid) }
        assertTrue(viewModel.uiState.value.dataAbnormal)

        // 回退后加速度计 + 磁力计叉积法重新接管航向并清除异常提示。
        source.emitAzimuth(45f)
        val state = viewModel.uiState.value
        assertEquals(HeadingSource.ACCELEROMETER_MAGNETOMETER, state.headingSource)
        assertEquals(45, state.headingDegrees)
        assertFalse(state.dataAbnormal)
        assertTrue(state.hasReading)
    }

    @Test
    fun briefInvalidRotationVectorKeepsFusionActive() {
        viewModel.onResume()
        source.emitRotationVector(quaternionAboutZ(-90f))
        val invalid = floatArrayOf(Float.NaN, 0f, 0f, 1f)
        repeat(CompassViewModel.INVALID_STREAK_LIMIT - 1) { source.emitRotationVector(invalid) }
        assertFalse(viewModel.uiState.value.dataAbnormal)

        // 尚未达到回退阈值，叉积法读数不应覆盖融合航向。
        source.emitAzimuth(45f)
        assertEquals(90, viewModel.uiState.value.headingDegrees)
        assertEquals(HeadingSource.ROTATION_VECTOR, viewModel.uiState.value.headingSource)

        source.emitRotationVector(quaternionAboutZ(-45f))
        assertEquals(45, viewModel.uiState.value.headingDegrees)
        assertEquals(HeadingSource.ROTATION_VECTOR, viewModel.uiState.value.headingSource)
    }

    @Test
    fun resumeAfterPauseResetsTransientStateAndKeepsCachedLocation() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { 5f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        val point = GeoPoint(37.47, 122.13, 25.8)
        location.emitLocation(point)
        sensor.emitAzimuth(350f, pitchDegrees = 12f, accuracy = AccuracyLevel.LOW)
        assertEquals(355, vm.uiState.value.headingDegrees)
        assertTrue(vm.uiState.value.needsCalibration)

        val strongMag = floatArrayOf(0f, 100f, -40f)
        repeat(MagneticDisturbanceDetector.DEFAULT_ENTER_STREAK) {
            sensor.emitRaw(simulatedReadings(0f).first, strongMag)
        }
        assertTrue(vm.uiState.value.magneticDisturbed)

        val zero = FloatArray(3)
        repeat(CompassViewModel.INVALID_STREAK_LIMIT) { sensor.emitRaw(zero, zero) }
        sensor.listener?.onDataTimeout()
        assertTrue(vm.uiState.value.dataAbnormal)
        assertTrue(vm.uiState.value.timedOut)

        vm.onPause()
        vm.onResume()
        val state = vm.uiState.value
        assertEquals(2, sensor.startCount)
        assertEquals(1, sensor.stopCount)
        assertEquals(2, location.startCount)
        assertEquals(1, location.stopCount)
        assertFalse(state.timedOut)
        assertFalse(state.dataAbnormal)
        assertFalse(state.magneticDisturbed)
        assertNull(state.tilt)
        assertEquals(point, state.location)
        assertEquals(LocationStatus.AVAILABLE, state.locationStatus)
        assertEquals(5f, state.declinationDegrees)
        assertEquals(5, state.headingDegrees)
    }

    @Test
    fun availabilityErrorClearsTransientStateAndReadyWaitsForFreshReading() {
        viewModel.onResume()
        source.emitAzimuth(120f, pitchDegrees = 15f, accuracy = AccuracyLevel.LOW)
        assertTrue(viewModel.uiState.value.hasReading)
        val strongMag = floatArrayOf(0f, 100f, -40f)
        repeat(MagneticDisturbanceDetector.DEFAULT_ENTER_STREAK) {
            source.emitRaw(simulatedReadings(0f).first, strongMag)
        }
        source.listener?.onDataTimeout()

        source.listener?.onAvailabilityChanged(SensorAvailability.NO_MAGNETOMETER)
        var state = viewModel.uiState.value
        assertEquals(SensorAvailability.NO_MAGNETOMETER, state.availability)
        assertFalse(state.hasReading)
        assertFalse(state.timedOut)
        assertFalse(state.dataAbnormal)
        assertFalse(state.magneticDisturbed)
        assertNull(state.tilt)
        assertTrue(state.availability.isError)

        source.listener?.onAvailabilityChanged(SensorAvailability.READY)
        state = viewModel.uiState.value
        assertEquals(SensorAvailability.READY, state.availability)
        assertFalse(state.hasReading)

        source.emitAzimuth(60f)
        state = viewModel.uiState.value
        assertTrue(state.hasReading)
        assertEquals(60, state.headingDegrees)
    }

    @Test
    fun revokingPermissionWhilePausedClearsCachedLocationWithoutExtraStop() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { 10f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        location.emitLocation(GeoPoint(37.47, 122.13, 25.8))
        vm.onPause()
        assertEquals(1, location.stopCount)

        vm.updateLocationPermission(LocationPermissionStatus.PERMANENTLY_DENIED)
        val state = vm.uiState.value
        assertEquals(1, location.stopCount)
        assertEquals(LocationPermissionStatus.PERMANENTLY_DENIED, state.locationPermission)
        assertFalse(state.locationGranted)
        assertNull(state.location)
        assertEquals(0f, state.declinationDegrees)
        assertEquals(LocationStatus.IDLE, state.locationStatus)
    }

    @Test
    fun retrySensorsKeepsLocationAndDeclination() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { 5f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        val point = GeoPoint(37.47, 122.13, 25.8)
        location.emitLocation(point)
        sensor.emitAzimuth(350f)

        vm.retrySensors()
        val state = vm.uiState.value
        assertFalse(state.hasReading)
        assertEquals(0f, state.unwrappedMagneticHeading)
        assertEquals(5f, state.displayHeading)
        assertEquals(point, state.location)
        assertEquals(LocationStatus.AVAILABLE, state.locationStatus)
        assertEquals(LocationPermissionStatus.GRANTED_FINE, state.locationPermission)
        assertEquals(5f, state.declinationDegrees)
    }

    @Test
    fun lateLocationCallbacksAfterPermissionRevokedAreIgnored() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { 10f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        location.emitLocation(GeoPoint(37.47, 122.13, 25.8))

        vm.updateLocationPermission(LocationPermissionStatus.NOT_GRANTED)
        location.emitLocation(GeoPoint(30.0, 120.0, 10.0))
        var state = vm.uiState.value
        assertNull(state.location)
        assertEquals(0f, state.declinationDegrees)
        assertEquals(LocationStatus.IDLE, state.locationStatus)
        assertEquals(LocationPermissionStatus.NOT_GRANTED, state.locationPermission)

        location.emitUnavailable()
        state = vm.uiState.value
        assertEquals(LocationStatus.IDLE, state.locationStatus)
        assertNull(state.location)
    }

    @Test
    fun staleRotationVectorFallsBackToCrossProductUntilItRecovers() {
        var now = 1_000L
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            clockMillis = { now },
        )
        vm.onResume()
        sensor.emitRotationVector(quaternionAboutZ(-90f))
        var state = vm.uiState.value
        assertEquals(HeadingSource.ROTATION_VECTOR, state.headingSource)
        assertEquals(90, state.headingDegrees)

        // 未超过超时阈值：仍由旋转矢量驱动，不被叉积法覆盖。
        now += CompassViewModel.ROTATION_VECTOR_TIMEOUT_MILLIS / 2
        sensor.emitAzimuth(200f)
        state = vm.uiState.value
        assertEquals(HeadingSource.ROTATION_VECTOR, state.headingSource)
        assertEquals(90, state.headingDegrees)

        // 旋转矢量静默超时：叉积法重新接管航向。
        now += CompassViewModel.ROTATION_VECTOR_TIMEOUT_MILLIS
        sensor.emitAzimuth(200f)
        state = vm.uiState.value
        assertEquals(HeadingSource.ACCELEROMETER_MAGNETOMETER, state.headingSource)
        assertEquals(200, state.headingDegrees)

        // 旋转矢量恢复后立即重新接管。
        sensor.emitRotationVector(quaternionAboutZ(-270f))
        state = vm.uiState.value
        assertEquals(HeadingSource.ROTATION_VECTOR, state.headingSource)
        assertEquals(270, state.headingDegrees)
    }

    @Test
    fun locationCallbacksAfterPermissionMissingCallbackAreIgnored() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { 10f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        location.emitPermissionMissing()

        location.emitLocation(GeoPoint(37.47, 122.13, 25.8))
        val state = vm.uiState.value
        assertEquals(LocationPermissionStatus.NOT_GRANTED, state.locationPermission)
        assertNull(state.location)
        assertEquals(0f, state.declinationDegrees)
        assertEquals(LocationStatus.IDLE, state.locationStatus)
    }

    @Test
    fun azimuthLockCapturesHeadingAndTracksDeviationWithHysteresis() {
        viewModel.onResume()
        source.emitAzimuth(350f)
        viewModel.toggleAzimuthLock()

        var state = viewModel.uiState.value
        assertNotNull(state.lockState)
        assertEquals(350f, state.lockState.targetDegrees)
        assertTrue(state.lockState.aligned)
        assertEquals(0f, state.lockDeviationDegrees)

        source.emitAzimuth(10f)
        state = viewModel.uiState.value
        assertEquals(-20f, state.lockDeviationDegrees)
        assertFalse(state.lockState!!.aligned)

        // 未对准进入 ±2°，对准后超过 ±4° 才退出。
        source.emitAzimuth(348f)
        assertTrue(viewModel.uiState.value.lockState!!.aligned)
        source.emitAzimuth(346f)
        assertTrue(viewModel.uiState.value.lockState!!.aligned)
        source.emitAzimuth(345f)
        assertFalse(viewModel.uiState.value.lockState!!.aligned)

        viewModel.toggleAzimuthLock()
        assertNull(viewModel.uiState.value.lockState)
        assertNull(viewModel.uiState.value.lockDeviationDegrees)
    }

    @Test
    fun azimuthLockIgnoresMissingReadingAndClearsOnRetryOrSensorError() {
        viewModel.toggleAzimuthLock()
        assertNull(viewModel.uiState.value.lockState)

        viewModel.onResume()
        source.emitAzimuth(45f)
        viewModel.toggleAzimuthLock()
        assertNotNull(viewModel.uiState.value.lockState)

        viewModel.clearAzimuthLock()
        assertNull(viewModel.uiState.value.lockState)
        viewModel.clearAzimuthLock()
        assertNull(viewModel.uiState.value.lockState)

        viewModel.toggleAzimuthLock()
        viewModel.retrySensors()
        assertNull(viewModel.uiState.value.lockState)

        source.emitAzimuth(60f)
        viewModel.toggleAzimuthLock()
        source.listener?.onAvailabilityChanged(SensorAvailability.NO_MAGNETOMETER)
        assertNull(viewModel.uiState.value.lockState)
    }

    @Test
    fun azimuthLockAlignmentUpdatesWhenDeclinationChanges() {
        val location = FakeLocationSource()
        val sensor = FakeSensorSource()
        val vm = CompassViewModel(
            sensor,
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { point -> if (point.longitude > 121.0) 15f else 5f },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        vm.onResume()
        sensor.emitAzimuth(350f)
        location.emitLocation(GeoPoint(30.0, 120.0, 10.0))
        assertEquals(355f, vm.uiState.value.displayHeading)

        vm.toggleAzimuthLock()
        assertEquals(355f, vm.uiState.value.lockState!!.targetDegrees)
        assertTrue(vm.uiState.value.lockState!!.aligned)

        // 磁偏角变化后显示航向连续展开为 365°（归一化 5°），相对锁定目标偏离 -10°。
        location.emitLocation(GeoPoint(30.0, 122.0, 10.0))
        val state = vm.uiState.value
        assertEquals(365f, state.displayHeading)
        assertEquals(5f, state.normalizedHeading)
        assertEquals(-10f, state.lockDeviationDegrees!!, 0.01f)
        assertFalse(state.lockState!!.aligned)

        // 权限撤销导致磁偏角清零后，显示航向回到 350°，相对目标偏离 +5°。
        vm.updateLocationPermission(LocationPermissionStatus.NOT_GRANTED)
        val revoked = vm.uiState.value
        assertEquals(350f, revoked.displayHeading)
        assertEquals(5f, revoked.lockDeviationDegrees!!, 0.01f)
        assertFalse(revoked.lockState!!.aligned)
    }

    @Test
    fun locationAltitudeConvertsEllipsoidHeightWithGeoidModel() {
        val location = FakeLocationSource()
        val geoid = GeoidUndulationSource { latitude, longitude ->
            if (latitude == 30.0 && longitude == 120.0) 30.0 else null
        }
        val vm = CompassViewModel(
            FakeSensorSource(),
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            geoidSource = geoid,
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)

        location.emitLocation(GeoPoint(30.0, 120.0, altitudeMeters = 100.0))
        var point = vm.uiState.value.location!!
        assertEquals(70.0, point.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ORTHOMETRIC, point.altitudeKind)

        // 模型无该点数据时降级保留椭球高。
        location.emitLocation(GeoPoint(31.0, 121.0, altitudeMeters = 100.0))
        point = vm.uiState.value.location!!
        assertEquals(100.0, point.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ELLIPSOID, point.altitudeKind)

        // 没有海拔时不变；已经是正高的点不会再次换算。
        location.emitLocation(GeoPoint(30.0, 120.0, altitudeMeters = null))
        assertNull(vm.uiState.value.location!!.altitudeMeters)
        location.emitLocation(
            GeoPoint(30.0, 120.0, altitudeMeters = 88.0, altitudeKind = AltitudeKind.ORTHOMETRIC),
        )
        point = vm.uiState.value.location!!
        assertEquals(88.0, point.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ORTHOMETRIC, point.altitudeKind)
    }

    @Test
    fun geoidFailureFallsBackToEllipsoidHeight() {
        val location = FakeLocationSource()
        val vm = CompassViewModel(
            FakeSensorSource(),
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            geoidSource = { _, _ -> throw IllegalStateException("boom") },
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        location.emitLocation(GeoPoint(30.0, 120.0, altitudeMeters = 100.0))
        val point = vm.uiState.value.location!!
        assertEquals(100.0, point.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ELLIPSOID, point.altitudeKind)
    }

    @Test
    fun geoidReadyRecomputesCachedLocationAltitudeAndDeclination() {
        val location = FakeLocationSource()
        val geoid = FakeObservableGeoidSource()
        val vm = CompassViewModel(
            FakeSensorSource(),
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            declinationCalculator = { point -> (point.altitudeMeters ?: 0.0).toFloat() },
            geoidSource = geoid,
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        location.emitLocation(GeoPoint(30.0, 120.0, altitudeMeters = 100.0))

        assertEquals(1, geoid.addListenerCount)
        var point = vm.uiState.value.location!!
        assertEquals(100.0, point.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ELLIPSOID, point.altitudeKind)
        assertEquals(100f, vm.uiState.value.declinationDegrees)

        geoid.becomeReady(30.0)

        point = vm.uiState.value.location!!
        assertEquals(30.0, point.latitude)
        assertEquals(120.0, point.longitude)
        assertEquals(70.0, point.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ORTHOMETRIC, point.altitudeKind)
        assertEquals(70f, vm.uiState.value.declinationDegrees)
        assertEquals(LocationStatus.AVAILABLE, vm.uiState.value.locationStatus)
    }

    @Test
    fun geoidReadyRecomputesOnlyLatestRawLocation() {
        val location = FakeLocationSource()
        val geoid = FakeObservableGeoidSource()
        val vm = CompassViewModel(
            FakeSensorSource(),
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            geoidSource = geoid,
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        location.emitLocation(GeoPoint(30.0, 120.0, altitudeMeters = 100.0))
        location.emitLocation(GeoPoint(31.0, 121.0, altitudeMeters = 200.0))

        geoid.becomeReady(20.0)

        val point = vm.uiState.value.location!!
        assertEquals(31.0, point.latitude)
        assertEquals(121.0, point.longitude)
        assertEquals(180.0, point.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ORTHOMETRIC, point.altitudeKind)
    }

    @Test
    fun geoidReadyIgnoredAfterPermissionRevoked() {
        val location = FakeLocationSource()
        val geoid = FakeObservableGeoidSource()
        val vm = CompassViewModel(
            FakeSensorSource(),
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            geoidSource = geoid,
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        location.emitLocation(GeoPoint(30.0, 120.0, altitudeMeters = 100.0))
        vm.updateLocationPermission(LocationPermissionStatus.NOT_GRANTED)

        geoid.becomeReady(30.0)

        assertNull(vm.uiState.value.location)
        assertEquals(0f, vm.uiState.value.declinationDegrees)
        assertEquals(LocationStatus.IDLE, vm.uiState.value.locationStatus)
    }

    @Test
    fun geoidReadyIgnoredAfterPermissionMissingCallback() {
        val location = FakeLocationSource()
        val geoid = FakeObservableGeoidSource()
        val vm = CompassViewModel(
            FakeSensorSource(),
            FakeSettingsStore(),
            passThroughSmoother(),
            locationSource = location,
            geoidSource = geoid,
        )
        vm.updateLocationPermission(LocationPermissionStatus.GRANTED_FINE)
        location.emitLocation(GeoPoint(30.0, 120.0, altitudeMeters = 100.0))
        location.emitPermissionMissing()

        geoid.becomeReady(30.0)

        assertNull(vm.uiState.value.location)
        assertEquals(LocationStatus.IDLE, vm.uiState.value.locationStatus)
    }
}
