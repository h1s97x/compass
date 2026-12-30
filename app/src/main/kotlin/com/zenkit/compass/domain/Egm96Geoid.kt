package com.zenkit.compass.domain

import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlin.math.floor

/**
 * 提供指定经纬度处大地水准面差距 N（米，大地水准面高出椭球面的高度）。
 * 默认无操作的就绪监听方法兼容同步静态实现；异步加载实现应在网格就绪后回调，已就绪时立即回调。
 */
fun interface GeoidUndulationSource {
    fun undulationMeters(latitude: Double, longitude: Double): Double?

    fun addOnReadyListener(listener: () -> Unit) {}

    fun removeOnReadyListener(listener: () -> Unit) {}
}

/**
 * 离线 EGM96 15 角分全球大地水准面差距模型（NGA 公有领域数据，经 PROJ-data 转换）。
 *
 * 网格规模 721 行 × 1440 列：纬度从 +90° 到 -90°（步长 0.25°，含两极），
 * 经度从 -180° 到 179.75°（步长 0.25°，跨 ±180° 按环形插值）；
 * 数据以 int16 厘米量化并 gzip 压缩，解码后为 721×1440 的大地水准面差距（厘米），
 * [Short.MIN_VALUE] 表示缺测。
 *
 * 正高换算关系：H（正高）= h（GPS 椭球高）− N（大地水准面差距）。
 */
object Egm96Geoid {
    const val ROWS = 721
    const val COLUMNS = 1440
    const val STEP_DEGREES = 0.25
    const val CELL_COUNT = ROWS * COLUMNS
    const val EXPECTED_BYTES = CELL_COUNT * 2
    const val MISSING_VALUE = Short.MIN_VALUE

    /** 从 gzip 压缩的 int16 小端网格流解码；长度不符或流不可读时返回 null。 */
    fun decode(compressed: InputStream): ShortArray? {
        val bytes = runCatching {
            GZIPInputStream(compressed).use { it.readBytes() }
        }.getOrNull() ?: return null
        if (bytes.size != EXPECTED_BYTES) return null
        val grid = ShortArray(CELL_COUNT)
        for (index in grid.indices) {
            val low = bytes[index * 2].toInt() and 0xFF
            val high = bytes[index * 2 + 1].toInt()
            grid[index] = ((high shl 8) or low).toShort()
        }
        return grid
    }

    /** 双线性插值求大地水准面差距（米）；坐标非法、网格尺寸不符或插值点缺测时返回 null。 */
    fun undulationMeters(latitude: Double, longitude: Double, grid: ShortArray): Double? {
        if (grid.size != CELL_COUNT) return null
        if (!latitude.isFinite() || !longitude.isFinite()) return null
        if (latitude !in -90.0..90.0) return null
        val normalizedLongitude = ((longitude + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        val rowPosition = (90.0 - latitude) / STEP_DEGREES
        val columnPosition = (normalizedLongitude + 180.0) / STEP_DEGREES
        val row0 = floor(rowPosition).toInt().coerceIn(0, ROWS - 1)
        val row1 = (row0 + 1).coerceAtMost(ROWS - 1)
        val column0 = floor(columnPosition).toInt().coerceIn(0, COLUMNS - 1)
        val column1 = (column0 + 1) % COLUMNS
        val rowFraction = (rowPosition - row0).coerceIn(0.0, 1.0)
        val columnFraction = (columnPosition - column0).coerceIn(0.0, 1.0)

        val topLeft = valueMeters(grid[row0 * COLUMNS + column0]) ?: return null
        val topRight = valueMeters(grid[row0 * COLUMNS + column1]) ?: return null
        val bottomLeft = valueMeters(grid[row1 * COLUMNS + column0]) ?: return null
        val bottomRight = valueMeters(grid[row1 * COLUMNS + column1]) ?: return null
        val top = topLeft * (1.0 - columnFraction) + topRight * columnFraction
        val bottom = bottomLeft * (1.0 - columnFraction) + bottomRight * columnFraction
        return top * (1.0 - rowFraction) + bottom * rowFraction
    }

    /** 把已解码网格包装为 [GeoidUndulationSource]。 */
    fun source(grid: ShortArray): GeoidUndulationSource = GeoidUndulationSource { latitude, longitude ->
        undulationMeters(latitude, longitude, grid)
    }

    private fun valueMeters(raw: Short): Double? {
        if (raw == MISSING_VALUE) return null
        return raw / 100.0
    }
}

/** GPS 椭球高与正高（海拔）之间的换算。 */
object AltitudeConverter {
    /**
     * 把椭球高按大地水准面差距换算为正高；缺少海拔、已为正高、差距缺失或结果非有限时原样返回。
     */
    fun toOrthometric(point: GeoPoint, geoidUndulationMeters: Double?): GeoPoint {
        if (point.altitudeKind != AltitudeKind.ELLIPSOID || !point.hasAltitude) return point
        val undulation = geoidUndulationMeters ?: return point
        if (!undulation.isFinite()) return point
        val ellipsoidHeight = point.altitudeMeters ?: return point
        val orthometric = ellipsoidHeight - undulation
        if (!orthometric.isFinite()) return point
        return point.copy(
            altitudeMeters = orthometric,
            altitudeKind = AltitudeKind.ORTHOMETRIC,
        )
    }
}
