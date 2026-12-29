package com.zenkit.compass.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper

/**
 * 基于系统 SensorManager 的加速度计 + 磁力计数据源，并在设备支持时附加旋转矢量。
 *
 * - 两个传感器任一缺失都会立即上报对应的不可用状态，界面给出中文提示。
 * - 同时缓存两路最新读数，凑齐一对后回调，避免只凭磁力计在倾斜时算出错误航向。
 * - 旋转矢量（`TYPE_ROTATION_VECTOR`）为可选增强：存在则注册并逐次回调，
 *   缺失或注册失败不影响加速度计 + 磁力计主链路。
 * - 启动后 [DATA_TIMEOUT_MILLIS] 内没有收到任何有效读数时回调超时，用于无响应异常提示。
 */
class AndroidCompassSensorSource(context: Context) : CompassSensorSource, SensorEventListener {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val rotationVector: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val handler = Handler(Looper.getMainLooper())

    override var listener: CompassSensorSource.Listener? = null

    private var running = false
    private var emittedAny = false
    private var latestAccelerometer: FloatArray? = null
    private var latestMagnetometer: FloatArray? = null
    private var accuracy = AccuracyLevel.UNKNOWN

    private val timeoutRunnable = Runnable {
        if (running && !emittedAny) {
            listener?.onDataTimeout()
        }
    }

    override fun start() {
        if (running) return
        val manager = sensorManager
        val accel = accelerometer
        val mag = magnetometer
        val availability = when {
            manager == null || (accel == null && mag == null) -> SensorAvailability.NO_SENSORS
            accel == null -> SensorAvailability.NO_ACCELEROMETER
            mag == null -> SensorAvailability.NO_MAGNETOMETER
            else -> SensorAvailability.READY
        }
        listener?.onAvailabilityChanged(availability)
        if (availability != SensorAvailability.READY || manager == null || accel == null || mag == null) {
            return
        }

        running = true
        emittedAny = false
        latestAccelerometer = null
        latestMagnetometer = null
        accuracy = AccuracyLevel.UNKNOWN

        val accelRegistered = manager.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME)
        if (!accelRegistered) {
            running = false
            listener?.onAvailabilityChanged(SensorAvailability.NO_ACCELEROMETER)
            return
        }
        val magRegistered = manager.registerListener(this, mag, SensorManager.SENSOR_DELAY_GAME)
        if (!magRegistered) {
            manager.unregisterListener(this)
            running = false
            listener?.onAvailabilityChanged(SensorAvailability.NO_MAGNETOMETER)
            return
        }

        // 旋转矢量为可选传感器，注册失败静默忽略，ViewModel 会自动停留在叉积法。
        rotationVector?.let { manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }

        handler.removeCallbacks(timeoutRunnable)
        handler.postDelayed(timeoutRunnable, DATA_TIMEOUT_MILLIS)
    }

    override fun stop() {
        running = false
        handler.removeCallbacks(timeoutRunnable)
        sensorManager?.unregisterListener(this)
        latestAccelerometer = null
        latestMagnetometer = null
    }

    override fun retry() {
        stop()
        start()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (!running || event == null) return
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                if (event.values.size < 3) return
                val count = if (event.values.size >= 4) 4 else 3
                emittedAny = true
                listener?.onRotationVector(event.values.copyOf(count))
                return
            }
            Sensor.TYPE_ACCELEROMETER -> latestAccelerometer = event.values.copyOf(3)
            Sensor.TYPE_MAGNETIC_FIELD -> latestMagnetometer = event.values.copyOf(3)
            else -> return
        }
        val accel = latestAccelerometer ?: return
        val mag = latestMagnetometer ?: return
        emittedAny = true
        listener?.onSensorData(accel.copyOf(), mag.copyOf(), accuracy)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD) {
            this.accuracy = AccuracyLevel.fromSensorStatus(accuracy)
        }
    }

    companion object {
        const val DATA_TIMEOUT_MILLIS = 3_000L
    }
}
