package com.zenkit.compass.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class Egm96GeoidTest {

    private fun filledGrid(centimeters: Short): ShortArray =
        ShortArray(Egm96Geoid.CELL_COUNT) { centimeters }

    @Test
    fun undulationInterpolatesLatitudeAndLongitude() {
        val grid = filledGrid(3000) // 30.00 米
        grid[0] = 1000 // 北极、-180°：10.00 米
        grid[1] = 2000 // 北极、-179.75°：20.00 米
        assertEquals(10.0, Egm96Geoid.undulationMeters(90.0, -180.0, grid)!!, 1e-6)
        assertEquals(20.0, Egm96Geoid.undulationMeters(90.0, -179.75, grid)!!, 1e-6)
        assertEquals(15.0, Egm96Geoid.undulationMeters(90.0, -179.875, grid)!!, 1e-6)

        // 179.875° 位于 179.75°（该格默认 30 米）与 -180°（10 米）之间，跨接缝插值。
        assertEquals(20.0, Egm96Geoid.undulationMeters(90.0, 180.0 - 0.125, grid)!!, 1e-6)
        // 180° 归一化为 -180°，取 col0。
        assertEquals(10.0, Egm96Geoid.undulationMeters(90.0, 180.0, grid)!!, 1e-6)
        // 正常区域为常量 30 米。
        assertEquals(30.0, Egm96Geoid.undulationMeters(39.9042, 116.4074, grid)!!, 1e-6)
    }

    @Test
    fun longitudeWrapsAcrossDatelineAndNormalizesInput() {
        val grid = filledGrid(1000)
        val equatorRow = 360 * Egm96Geoid.COLUMNS
        grid[equatorRow + 1439] = 4000 // 179.75°：40.00 米
        grid[equatorRow] = 2000 // -180°（即 180°）：20.00 米
        // 179.875° 位于 179.75° 与 180° 之间，跨接缝取平均。
        assertEquals(30.0, Egm96Geoid.undulationMeters(0.0, 179.875, grid)!!, 1e-6)
        // 经度 540° 归一化后等价于 180°，与 -180° 结果一致。
        assertEquals(
            Egm96Geoid.undulationMeters(0.0, -180.0, grid)!!,
            Egm96Geoid.undulationMeters(0.0, 540.0, grid)!!,
            1e-6,
        )
    }

    @Test
    fun latitudeInterpolationAndPoles() {
        val grid = filledGrid(1000)
        grid[0] = 0
        grid[Egm96Geoid.COLUMNS] = 4000 // 89.75°：40.00 米
        assertEquals(20.0, Egm96Geoid.undulationMeters(89.875, -180.0, grid)!!, 1e-6)
        assertEquals(40.0, Egm96Geoid.undulationMeters(89.75, -180.0, grid)!!, 1e-6)
        assertEquals(40.0, Egm96Geoid.undulationMeters(90.0, -180.0, filledGrid(4000))!!, 1e-6)
        assertEquals(40.0, Egm96Geoid.undulationMeters(-90.0, -180.0, filledGrid(4000))!!, 1e-6)
    }

    @Test
    fun invalidCoordinatesGridAndMissingValuesReturnNull() {
        val grid = filledGrid(1000)
        assertNull(Egm96Geoid.undulationMeters(91.0, 0.0, grid))
        assertNull(Egm96Geoid.undulationMeters(-90.1, 0.0, grid))
        assertNull(Egm96Geoid.undulationMeters(Double.NaN, 0.0, grid))
        assertNull(Egm96Geoid.undulationMeters(0.0, Double.POSITIVE_INFINITY, grid))
        assertNull(Egm96Geoid.undulationMeters(0.0, 0.0, ShortArray(10)))

        grid[360 * Egm96Geoid.COLUMNS + 400] = Egm96Geoid.MISSING_VALUE
        assertNull(Egm96Geoid.undulationMeters(0.0, -80.0, grid))
    }

    @Test
    fun decodeReadsLittleEndianGzipGridAndRejectsInvalidStreams() {
        val grid = ShortArray(Egm96Geoid.CELL_COUNT) { index ->
            when {
                index == 0 -> (-10699).toShort()
                index == Egm96Geoid.CELL_COUNT - 1 -> 8539
                else -> (index % 20000 - 10000).toShort()
            }
        }
        val raw = ByteArray(Egm96Geoid.EXPECTED_BYTES)
        for (index in grid.indices) {
            val value = grid[index].toInt()
            raw[index * 2] = (value and 0xFF).toByte()
            raw[index * 2 + 1] = (value shr 8).toByte()
        }
        val compressed = ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use { it.write(raw) }
        }.toByteArray()

        val decoded = assertNotNull(Egm96Geoid.decode(ByteArrayInputStream(compressed)))
        assertEquals(grid[0], decoded[0])
        assertEquals(grid[grid.lastIndex], decoded[decoded.lastIndex])
        assertEquals(grid[12345], decoded[12345])

        // 长度不符或不是 gzip 时返回 null，不抛异常。
        val tooShort = ByteArrayOutputStream().also { out ->
            GZIPOutputStream(out).use { it.write(ByteArray(10)) }
        }.toByteArray()
        assertNull(Egm96Geoid.decode(ByteArrayInputStream(tooShort)))
        assertNull(Egm96Geoid.decode(ByteArrayInputStream(byteArrayOf(1, 2, 3))))
    }

    @Test
    fun sourceDelegatesToGrid() {
        val source = Egm96Geoid.source(filledGrid(1234))
        assertEquals(12.34, source.undulationMeters(0.0, 0.0)!!, 1e-6)
        assertNull(source.undulationMeters(100.0, 0.0))
    }

    @Test
    fun altitudeConverterSubtractsUndulationForEllipsoidHeightOnly() {
        val point = GeoPoint(30.0, 120.0, altitudeMeters = 100.0)
        val orthometric = AltitudeConverter.toOrthometric(point, 30.5)
        assertEquals(69.5, orthometric.altitudeMeters!!, 1e-6)
        assertEquals(AltitudeKind.ORTHOMETRIC, orthometric.altitudeKind)

        // 缺少大地水准面差距 / 差距非法 / 缺少海拔时保持椭球高。
        assertEquals(point, AltitudeConverter.toOrthometric(point, null))
        assertEquals(point, AltitudeConverter.toOrthometric(point, Double.NaN))
        assertEquals(point, AltitudeConverter.toOrthometric(point, Double.POSITIVE_INFINITY))
        val noAltitude = GeoPoint(30.0, 120.0, altitudeMeters = null)
        assertEquals(noAltitude, AltitudeConverter.toOrthometric(noAltitude, 30.0))

        // 已经是正高时不重复扣减。
        assertEquals(orthometric, AltitudeConverter.toOrthometric(orthometric, 30.5))
    }
}
