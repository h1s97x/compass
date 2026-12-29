package com.zenkit.compass.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zenkit.compass.data.SettingsStore
import com.zenkit.compass.domain.AzimuthMath
import com.zenkit.compass.domain.CompassSettings
import com.zenkit.compass.domain.HeadingSmoother
import com.zenkit.compass.domain.HeadingSource
import com.zenkit.compass.domain.MagneticDisturbanceDetector
import com.zenkit.compass.domain.MagneticFieldMath
import com.zenkit.compass.domain.RotationVectorMath
import com.zenkit.compass.domain.ThemeMode
import com.zenkit.compass.domain.TiltMath
import com.zenkit.compass.sensor.AccuracyLevel
import com.zenkit.compass.sensor.CompassSensorSource
import com.zenkit.compass.sensor.SensorAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 指南针状态管理：接收传感器原始读数，完成融合、平滑、真北修正与异常判定，
 * 并持久化真北 / 磁偏角 / 主题设置。不直接引用 Android 类，便于 JVM 单测。
 */
class CompassViewModel(
    private val sensorSource: CompassSensorSource,
    private val settingsStore: SettingsStore,
    private val smoother: HeadingSmoother = HeadingSmoother(),
    private val disturbanceDetector: MagneticDisturbanceDetector = MagneticDisturbanceDetector(),
) : ViewModel(), CompassSensorSource.Listener {

    private val _uiState = MutableStateFlow(CompassUiState(settings = settingsStore.load()))
    val uiState: StateFlow<CompassUiState> = _uiState.asStateFlow()

    private var invalidStreak = 0
    private var resumed = false
    private var rotationVectorActive = false

    init {
        sensorSource.listener = this
    }

    /** 界面可见时调用：重置平滑器并启动传感器监听。 */
    fun onResume() {
        if (resumed) return
        resumed = true
        smoother.reset()
        invalidStreak = 0
        rotationVectorActive = false
        disturbanceDetector.reset()
        _uiState.update {
            it.copy(timedOut = false, dataAbnormal = false, magneticDisturbed = false, tilt = null)
        }
        sensorSource.start()
    }

    /** 界面不可见时调用：注销监听以省电。 */
    fun onPause() {
        if (!resumed) return
        resumed = false
        sensorSource.stop()
    }

    /** 异常提示卡片上的「重试 / 重新检测」：清空读数并重新检测与注册传感器。 */
    fun retrySensors() {
        smoother.reset()
        invalidStreak = 0
        rotationVectorActive = false
        disturbanceDetector.reset()
        _uiState.update {
            it.copy(
                availability = SensorAvailability.CHECKING,
                hasReading = false,
                timedOut = false,
                dataAbnormal = false,
                unwrappedMagneticHeading = 0f,
                accuracy = AccuracyLevel.UNKNOWN,
                headingSource = HeadingSource.ACCELEROMETER_MAGNETOMETER,
                fieldStrengthMicroTesla = null,
                magneticDisturbed = false,
                tilt = null,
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
        if (rotationVectorActive) {
            // 航向由旋转矢量驱动，这里只同步磁力计精度、磁场强度与倾角，避免叉积法覆盖融合结果。
            _uiState.update { state ->
                state.copy(
                    accuracy = accuracy,
                    fieldStrengthMicroTesla = magnitude ?: state.fieldStrengthMicroTesla,
                    magneticDisturbed = disturbed,
                    tilt = tilt ?: state.tilt,
                )
            }
            return
        }
        val azimuth = AzimuthMath.computeAzimuth(accelerometer, magnetometer)
        if (azimuth == null) {
            invalidStreak += 1
            _uiState.update { state ->
                state.copy(
                    accuracy = accuracy,
                    fieldStrengthMicroTesla = magnitude ?: state.fieldStrengthMicroTesla,
                    magneticDisturbed = disturbed,
                    tilt = tilt ?: state.tilt,
                    dataAbnormal = state.dataAbnormal || invalidStreak >= INVALID_STREAK_LIMIT,
                )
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
                accuracy = accuracy,
                headingSource = HeadingSource.ACCELEROMETER_MAGNETOMETER,
                fieldStrengthMicroTesla = magnitude ?: state.fieldStrengthMicroTesla,
                magneticDisturbed = disturbed,
                tilt = tilt ?: state.tilt,
            )
        }
    }

    override fun onRotationVector(rotationVector: FloatArray) {
        val azimuth = RotationVectorMath.azimuthDegrees(rotationVector)
        if (azimuth == null) {
            invalidStreak += 1
            _uiState.update { state ->
                state.copy(
                    dataAbnormal = state.dataAbnormal || invalidStreak >= INVALID_STREAK_LIMIT,
                )
            }
            return
        }
        rotationVectorActive = true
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
            )
        }
    }

    override fun onDataTimeout() {
        _uiState.update { it.copy(timedOut = true) }
    }

    fun setTrueNorth(enabled: Boolean) = updateSettings { it.withTrueNorth(enabled) }

    fun setDeclination(degrees: Float) = updateSettings { it.withDeclination(degrees) }

    fun adjustDeclination(deltaDegrees: Float) = updateSettings { it.adjustDeclination(deltaDegrees) }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.withTheme(mode) }

    private fun updateSettings(transform: (CompassSettings) -> CompassSettings) {
        val current = _uiState.value.settings
        val next = transform(current)
        if (next == current) return
        settingsStore.save(next)
        _uiState.update { it.copy(settings = next) }
    }

    override fun onCleared() {
        sensorSource.stop()
        sensorSource.listener = null
        super.onCleared()
    }

    companion object {
        /** 连续无效读数达到该次数后判定为「传感器数据异常」。 */
        const val INVALID_STREAK_LIMIT = 20

        fun factory(
            source: CompassSensorSource,
            store: SettingsStore,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CompassViewModel(source, store) }
        }
    }
}
