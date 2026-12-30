package com.zenkit.compass.domain

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** 海拔数值的物理基准：GPS 原生输出为椭球高，经 EGM96 换算后为正高（海拔）。 */
enum class AltitudeKind {
    ELLIPSOID,
    ORTHOMETRIC,
}

/** 本机定位得到的地理坐标，海拔可能缺失（例如仅网络定位）。 */
data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val altitudeKind: AltitudeKind = AltitudeKind.ELLIPSOID,
) {
    val hasAltitude: Boolean
        get() = altitudeMeters != null && altitudeMeters.isFinite()

    /** 坐标有限且在合法经纬度范围内。 */
    val isValid: Boolean
        get() = latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0 &&
            (altitudeMeters == null || altitudeMeters.isFinite())
}

/**
 * 经纬度（度分秒）与海拔的纯格式化逻辑，不依赖 Android。
 * 经纬度示例：37.4713889 → 37°28'17"；122.1308333 → 122°7'51"。
 * 海拔示例：25.84 → 25.8米；缺失或非有限值统一显示 "--"。
 */
object GeoFormat {
    const val PLACEHOLDER = "--"

    /** 将十进制度数格式化为度分秒（取绝对值并按秒四舍五入，进位到分、度）。 */
    fun formatDms(degrees: Double): String {
        if (!degrees.isFinite()) return PLACEHOLDER
        val totalSeconds = (abs(degrees) * 3600.0).roundToLong()
        val deg = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return "$deg°$minutes'$seconds\""
    }

    fun formatLatitude(latitude: Double?): String =
        if (latitude == null || !latitude.isFinite() || latitude !in -90.0..90.0) PLACEHOLDER else formatDms(latitude)

    fun formatLongitude(longitude: Double?): String =
        if (longitude == null || !longitude.isFinite() || longitude !in -180.0..180.0) PLACEHOLDER else formatDms(longitude)

    /** 纬度标签：北纬 / 南纬；无有效坐标时按截图默认显示北纬。 */
    fun latitudeLabel(latitude: Double?): String =
        if (latitude != null && latitude.isFinite() && latitude in -90.0..90.0 && latitude < 0) "南纬" else "北纬"

    /** 经度标签：东经 / 西经；无有效坐标时按截图默认显示东经。 */
    fun longitudeLabel(longitude: Double?): String =
        if (longitude != null && longitude.isFinite() && longitude in -180.0..180.0 && longitude < 0) "西经" else "东经"

    /** 海拔文本：保留 1 位小数并带「米」，缺失或非有限值显示 "--"；四舍五入到 0 时不带负号。 */
    fun formatAltitude(altitudeMeters: Double?): String {
        if (altitudeMeters == null || !altitudeMeters.isFinite()) return PLACEHOLDER
        val formatted = String.format(Locale.US, "%.1f", altitudeMeters)
        return (if (formatted == "-0.0") "0.0" else formatted) + "米"
    }
}
