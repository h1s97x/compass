package com.zenkit.compass.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zenkit.compass.data.SettingsStore
import com.zenkit.compass.domain.AimModeMath
import com.zenkit.compass.domain.AltitudeConverter
import com.zenkit.compass.domain.AzimuthLockMath
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.GeoPoint
import com.zenkit.compass.domain.GeoidUndulationSource
import com.zenkit.compass.domain.HeadingSmoother
import com.zenkit.compass.domain.HeadingSource
import com.zenkit.compass.domain.LocationPermissionStatus
import com.zenkit.compass.domain.LocationStatus
import com.zenkit.compass.domain.MagneticDisturbanceDetector
import com.zenkit.compass.domain.MagneticFieldMath
import com.zenkit.compass.domain.RotationVectorMath
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.domain.TiltMath
import com.zenkit.compass.domain.TiltReading
import com.zenkit.compass.domain.Wmm2025
import com.zenkit.compass.location.LocationSource
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.CompassSensorSource
import com.zenkit.compass.sensor.SensorAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 指南针状态管理：接收传感器原始读数，完成融合、平滑与异常判定；
 * 同时接入本机定位，按离线 WMM2025 自动计算磁偏角并输出经纬度 / 海拔。
 * 不直接引用 Android 类，便于 JVM 单测。
 */
class CompassViewModel(
    private val sensorSource: CompassSensorSource,
    private val settingsStore: SettingsStore,
    private val smoother: HeadingSmoother = HeadingSmoother(),
    private val disturbanceDetector: MagneticDisturbanceDetector = MagneticDisturbanceDetector(),
    private val locationSource: LocationSource? = null,
    private val declinationCalculator: (GeoPoint) -> Float? = { point ->
        Wmm2025.declinationDegrees(
            latitude = point.latitude,
            longitude = point.longitude,
            altitudeMeters = point.altitudeMeters,
            decimalYear = Wmm2025.currentDecimalYear(),
        )?.toFloat()
    },
    private val geoidSource: GeoidUndulationSource? = null,
    private val clockMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) : ViewModel(), CompassSensorSource.Listener, LocationSource.Listener {

    private val _uiState = MutableStateFlow(CompassUiState(settings = settingsStore.load()))
    val uiState: StateFlow<CompassUiState> = _uiState.asStateFlow()

    private var invalidStreak = 0
    private var resumed = false
    private var rotationVectorActive = false
    private var lastRotationVectorAtMillis = 0L
    private var lastRawLocation: GeoPoint? = null
    private val geoidReadyListener: () -> Unit = { recomputeCachedLocation() }

    init {
        sensorSource.listener = this
        locationSource?.listener = this
        geoidSource?.addOnReadyListener(geoidReadyListener)
    }

    /** 界面可见时调用：重置平滑器并启动传感器监听；已授权定位时同时开始定位。 */
    fun onResume() {
        if (resumed) return
        resumed = true
        smoother.reset()
        invalidStreak = 0
        rotationVectorActive = false
        lastRotationVectorAtMillis = 0L
        disturbanceDetector.reset()
        _uiState.update { state ->
            state.copy(
                timedOut = false,
                dataAbnormal = false,
                magneticDisturbed = false,
                tilt = null,
                aimModeUpright = false,
                locationStatus = when {
                    !state.locationPermission.canLocate -> LocationStatus.IDLE
                    state.location != null -> LocationStatus.AVAILABLE
                    else -> LocationStatus.LOCATING
                },
            )
        }
        sensorSource.start()
        if (_uiState.value.locationPermission.canLocate) {
            locationSource?.start()
        }
    }

    /** 界面不可见时调用：注销传感器与定位监听以省电。 */
    fun onPause() {
        if (!resumed) return
        resumed = false
        sensorSource.stop()
        locationSource?.stop()
        _uiState.update { state ->
            if (state.location == null) state.copy(locationStatus = LocationStatus.IDLE) else state
        }
    }

    /** Activity 根据系统授权状态与是否已请求 / 是否展示说明解析后同步给 ViewModel。 */
    fun updateLocationPermission(status: LocationPermissionStatus) {
        val previous = _uiState.value.locationPermission
        if (!status.canLocate) lastRawLocation = null
        _uiState.update { state ->
            state.copy(
                locationPermission = status,
                location = if (status.canLocate) state.location else null,
                declinationDegrees = if (status.canLocate) state.declinationDegrees else 0f,
                locationStatus = when {
                    !status.canLocate -> LocationStatus.IDLE
                    state.location != null -> LocationStatus.AVAILABLE
                    state.locationStatus == LocationStatus.AVAILABLE -> LocationStatus.LOCATING
                    else -> state.locationStatus
                },
            ).withLockAlignment()
        }
        if (!resumed) return
        if (status.canLocate) {
            if (!previous.canLocate) {
                _uiState.update { state ->
                    if (state.location == null) state.copy(locationStatus = LocationStatus.LOCATING) else state
                }
            }
            if (previous == LocationPermissionStatus.GRANTED_COARSE &&
                status == LocationPermissionStatus.GRANTED_FINE
            ) {
                // 从大致位置升级到精确位置：重启监听以重新注册 GPS provider。
                locationSource?.stop()
            }
            locationSource?.start()
        } else {
            locationSource?.stop()
        }
    }

    /** 定位失败提示上的「重试定位」：重新注册定位监听（仅界面可见且已授权时）。 */
    fun retryLocation() {
        if (!resumed || !_uiState.value.locationPermission.canLocate) return
        _uiState.update { it.copy(locationStatus = LocationStatus.LOCATING) }
        locationSource?.stop()
        locationSource?.start()
    }

    /** 异常提示卡片上的「重试 / 重新检测」：清空读数并重新检测与注册传感器。 */
    fun retrySensors() {
        smoother.reset()
        invalidStreak = 0
        rotationVectorActive = false
        lastRotationVectorAtMillis = 0L
        disturbanceDetector.reset()
        _uiState.update {
            it.copy(
                availability = SensorAvailability.CHECKING,
                hasReading = false,
                timedOut = false,
                dataAbnormal = false,
                unwrappedMagneticHeading = 0f,
                accuracy = AccuracyLevel.UNKNOWN,
                accuracyHistory = emptyList(),
                headingSource = HeadingSource.ACCELEROMETER_MAGNETOMETER,
                fieldStrengthMicroTesla = null,
                magneticDisturbed = false,
                tilt = null,
                aimModeUpright = false,
                lockState = null,
            )
        }
        if (resumed) {
            sensorSource.retry()
        }
    }

    override fun onAvailabilityChanged(availability: SensorAvailability) {
        _uiState.update { state ->
            val usable = availability == SensorAvailability.READY
            if (!usable) disturbanceDetector.reset()
            state.copy(
                availability = availability,
                hasReading = if (usable) state.hasReading else false,
                timedOut = if (usable) state.timedOut else false,
                dataAbnormal = if (usable) state.dataAbnormal else false,
                magneticDisturbed = if (usable) state.magneticDisturbed else false,
                tilt = if (usable) state.tilt else null,
                aimModeUpright = if (usable) state.aimModeUpright else false,
                lockState = if (usable) state.lockState else null,
            )
        }
    }

    override fun onSensorData(
        accelerometer: FloatArray,
        magnetometer: FloatArray,
        accuracy: AccuracyLevel,
    ) {
        val magnitude = MagneticFieldMath.magnitudeMicroTesla(magnetometer)
        val disturbed = disturbanceDetector.update(magnitude)
        val tilt = TiltMath.fromAccelerometer(accelerometer)
        if (rotationVectorActive &&
            clockMillis() - lastRotationVectorAtMillis > ROTATION_VECTOR_TIMEOUT_MILLIS
        ) {
            // 旋转矢量长时间不再回调时退出融合模式，避免航向停在最后一次读数不再更新。
            rotationVectorActive = false
        }
        if (rotationVectorActive) {
            // 航向由旋转矢量驱动，这里只同步磁力计精度、磁场强度与倾角，避免叉积法覆盖融合结果。
            _uiState.update { state ->
                state.copy(
                    fieldStrengthMicroTesla = magnitude ?: state.fieldStrengthMicroTesla,
                    magneticDisturbed = disturbed,
                ).withAccuracy(accuracy).withTilt(tilt)
            }
            return
        }
        val azimuth = AzimuthMath.computeAzimuth(accelerometer, magnetometer)
        if (azimuth == null) {
            invalidStreak += 1
            _uiState.update { state ->
                state.copy(
                    fieldStrengthMicroTesla = magnitude ?: state.fieldStrengthMicroTesla,
                    magneticDisturbed = disturbed,
                    dataAbnormal = state.dataAbnormal || invalidStreak >= INVALID_STREAK_LIMIT,
                ).withAccuracy(accuracy).withTilt(tilt)
            }
            return
        }
        invalidStreak = 0
        val smoothed = smoother.update(azimuth)
        _uiState.update { state ->
            state.copy(
                availability = SensorAvailability.READY,
                hasReading = true,
                timedOut = false,
                dataAbnormal = false,
                unwrappedMagneticHeading = smoothed,
                headingSource = HeadingSource.ACCELEROMETER_MAGNETOMETER,
                fieldStrengthMicroTesla = magnitude ?: state.fieldStrengthMicroTesla,
                magneticDisturbed = disturbed,
            ).withAccuracy(accuracy).withTilt(tilt).withLockAlignment()
        }
    }

    override fun onRotationVector(rotationVector: FloatArray) {
        val azimuth = RotationVectorMath.azimuthDegrees(rotationVector)
        if (azimuth == null) {
            invalidStreak += 1
            if (rotationVectorActive && invalidStreak >= INVALID_STREAK_LIMIT) {
                // 旋转矢量持续无效时退出融合模式，让加速度计 + 磁力计叉积法重新接管航向。
                rotationVectorActive = false
            }
            _uiState.update { state ->
                state.copy(
                    dataAbnormal = state.dataAbnormal || invalidStreak >= INVALID_STREAK_LIMIT,
                )
            }
            return
        }
        rotationVectorActive = true
        lastRotationVectorAtMillis = clockMillis()
        invalidStreak = 0
        val smoothed = smoother.update(azimuth)
        _uiState.update { state ->
            state.copy(
                availability = SensorAvailability.READY,
                hasReading = true,
                timedOut = false,
                dataAbnormal = false,
                unwrappedMagneticHeading = smoothed,
                headingSource = HeadingSource.ROTATION_VECTOR,
            ).withLockAlignment()
        }
    }

    override fun onDataTimeout() {
        _uiState.update { it.copy(timedOut = true) }
    }

    override fun onLocation(point: GeoPoint) {
        if (!_uiState.value.locationPermission.canLocate) return
        if (!point.isValid) return
        lastRawLocation = point
        resolveLocation(point)
    }

    /** EGM96 网格在后台加载完成后重算最近一次原始定位，使椭球高自动升级为正高。 */
    private fun recomputeCachedLocation() {
        val raw = lastRawLocation ?: return
        if (!_uiState.value.locationPermission.canLocate) return
        resolveLocation(raw)
    }

    private fun resolveLocation(point: GeoPoint) {
        val undulation = if (point.hasAltitude) {
            geoidSource?.let { source ->
                runCatching { source.undulationMeters(point.latitude, point.longitude) }.getOrNull()
            }
        } else {
            null
        }
        val resolvedPoint = AltitudeConverter.toOrthometric(point, undulation)
        val declination = declinationCalculator(resolvedPoint)?.takeIf { it.isFinite() } ?: 0f
        _uiState.update { state ->
            state.copy(
                location = resolvedPoint,
                locationStatus = LocationStatus.AVAILABLE,
                declinationDegrees = declination,
            ).withLockAlignment()
        }
    }

    override fun onLocationUnavailable() {
        if (!_uiState.value.locationPermission.canLocate) return
        _uiState.update { state ->
            if (state.location != null) {
                // 重试定位失败时仍保留上次有效坐标，状态回到「已获取」，避免一直停在「定位中」。
                state.copy(locationStatus = LocationStatus.AVAILABLE)
            } else {
                state.copy(locationStatus = LocationStatus.UNAVAILABLE)
            }
        }
    }

    override fun onLocationPermissionMissing() {
        lastRawLocation = null
        _uiState.update { state ->
            state.copy(
                locationPermission = LocationPermissionStatus.NOT_GRANTED,
                location = null,
                declinationDegrees = 0f,
                locationStatus = LocationStatus.IDLE,
            ).withLockAlignment()
        }
    }

    /** 点击表盘：已有锁定则解除；否则在有有效读数时锁定当前显示航向。 */
    fun toggleAzimuthLock() {
        _uiState.update { state ->
            when {
                state.lockState != null -> state.copy(lockState = null)
                !state.hasReading -> state
                else -> {
                    val locked = AzimuthLockMath.lock(state.displayHeading)
                    state.copy(lockState = AzimuthLockMath.updateAlignment(locked, state.displayHeading))
                }
            }
        }
    }

    /** 解锁按钮：清除方向锁定；未锁定时不做任何事。 */
    fun clearAzimuthLock() {
        _uiState.update { state ->
            if (state.lockState == null) state else state.copy(lockState = null)
        }
    }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.withTheme(mode) }

    fun setHapticsEnabled(enabled: Boolean) = updateSettings { it.withHaptics(enabled) }

    /** 航向或磁偏角变化后同步方向锁定的对准状态（带进入 / 退出回差）。 */
    private fun CompassUiState.withLockAlignment(): CompassUiState {
        val lock = lockState ?: return this
        val updated = AzimuthLockMath.updateAlignment(lock, displayHeading)
        return if (updated == lock) this else copy(lockState = updated)
    }

    private fun CompassUiState.withTilt(reading: TiltReading?): CompassUiState {
        val updated = reading ?: tilt
        if (updated == tilt) return this
        return copy(
            tilt = updated,
            aimModeUpright = AimModeMath.updateUpright(aimModeUpright, updated),
        )
    }

    private fun CompassUiState.withAccuracy(level: AccuracyLevel): CompassUiState {
        val nextHistory = if (accuracyHistory.lastOrNull() == level) {
            accuracyHistory
        } else {
            (accuracyHistory + level).takeLast(ACCURACY_HISTORY_LIMIT)
        }
        if (accuracy == level && nextHistory == accuracyHistory) return this
        return copy(accuracy = level, accuracyHistory = nextHistory)
    }

    private fun updateSettings(transform: (CompassSettings) -> CompassSettings) {
        val current = _uiState.value.settings
        val next = transform(current)
        if (next == current) return
        settingsStore.save(next)
        _uiState.update { it.copy(settings = next) }
    }

    override fun onCleared() {
        geoidSource?.removeOnReadyListener(geoidReadyListener)
        sensorSource.stop()
        sensorSource.listener = null
        locationSource?.stop()
        locationSource?.listener = null
        super.onCleared()
    }

    companion object {
        /** 连续无效读数达到该次数后判定为「传感器数据异常」。 */
        const val INVALID_STREAK_LIMIT = 20

        /** 旋转矢量持续无回调超过该时长后回退叉积法，避免航向冻结。 */
        const val ROTATION_VECTOR_TIMEOUT_MILLIS = 1_000L

        /** 精度历史最多保留的最近变化条数。 */
        const val ACCURACY_HISTORY_LIMIT = 12

        fun factory(
            source: CompassSensorSource,
            store: SettingsStore,
            locationSource: LocationSource? = null,
            geoidSource: GeoidUndulationSource? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CompassViewModel(
                    source,
                    store,
                    locationSource = locationSource,
                    geoidSource = geoidSource,
                )
            }
        }
    }
}
