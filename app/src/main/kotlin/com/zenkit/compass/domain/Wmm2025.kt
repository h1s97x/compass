package com.zenkit.compass.domain

import java.time.LocalDate
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 离线 World Magnetic Model 2025（WMM2025，有效期 2025.0–2030.0）磁偏角计算。
 *
 * 系数来自 NOAA WMM2025 官方系数表（WMM_2025.COF），算法移植自 NOAA 遗留 C 实现，
 * 纯 Kotlin 计算、无网络与第三方依赖。输入为 WGS84 大地纬度 / 经度（度）、
 * 海拔（米，内部转换为千米）与十进制年份；返回磁偏角（东偏为正，度）。
 * 输入非法或年份超出模型有效期时返回 null，由调用方回退为 0°。
 */
object Wmm2025 {
    const val EPOCH = 2025.0
    const val VALID_UNTIL = 2030.0

    private const val MAX_ORDER = 12
    private const val SIZE = MAX_ORDER + 1

    private const val A = 6378.137
    private const val B = 6356.7523142
    private const val RE = 6371.2

    private data class GaussCoefficient(
        val n: Int,
        val m: Int,
        val g: Double,
        val h: Double,
        val dg: Double,
        val dh: Double,
    )

    private val coefficientTable: List<GaussCoefficient> = """
        1 0 -29351.8 0.0 12.0 0.0
        1 1 -1410.8 4545.4 9.7 -21.5
        2 0 -2556.6 0.0 -11.6 0.0
        2 1 2951.1 -3133.6 -5.2 -27.7
        2 2 1649.3 -815.1 -8.0 -12.1
        3 0 1361.0 0.0 -1.3 0.0
        3 1 -2404.1 -56.6 -4.2 4.0
        3 2 1243.8 237.5 0.4 -0.3
        3 3 453.6 -549.5 -15.6 -4.1
        4 0 895.0 0.0 -1.6 0.0
        4 1 799.5 278.6 -2.4 -1.1
        4 2 55.7 -133.9 -6.0 4.1
        4 3 -281.1 212.0 5.6 1.6
        4 4 12.1 -375.6 -7.0 -4.4
        5 0 -233.2 0.0 0.6 0.0
        5 1 368.9 45.4 1.4 -0.5
        5 2 187.2 220.2 0.0 2.2
        5 3 -138.7 -122.9 0.6 0.4
        5 4 -142.0 43.0 2.2 1.7
        5 5 20.9 106.1 0.9 1.9
        6 0 64.4 0.0 -0.2 0.0
        6 1 63.8 -18.4 -0.4 0.3
        6 2 76.9 16.8 0.9 -1.6
        6 3 -115.7 48.8 1.2 -0.4
        6 4 -40.9 -59.8 -0.9 0.9
        6 5 14.9 10.9 0.3 0.7
        6 6 -60.7 72.7 0.9 0.9
        7 0 79.5 0.0 0.0 0.0
        7 1 -77.0 -48.9 -0.1 0.6
        7 2 -8.8 -14.4 -0.1 0.5
        7 3 59.3 -1.0 0.5 -0.8
        7 4 15.8 23.4 -0.1 0.0
        7 5 2.5 -7.4 -0.8 -1.0
        7 6 -11.1 -25.1 -0.8 0.6
        7 7 14.2 -2.3 0.8 -0.2
        8 0 23.2 0.0 -0.1 0.0
        8 1 10.8 7.1 0.2 -0.2
        8 2 -17.5 -12.6 0.0 0.5
        8 3 2.0 11.4 0.5 -0.4
        8 4 -21.7 -9.7 -0.1 0.4
        8 5 16.9 12.7 0.3 -0.5
        8 6 15.0 0.7 0.2 -0.6
        8 7 -16.8 -5.2 0.0 0.3
        8 8 0.9 3.9 0.2 0.2
        9 0 4.6 0.0 0.0 0.0
        9 1 7.8 -24.8 -0.1 -0.3
        9 2 3.0 12.2 0.1 0.3
        9 3 -0.2 8.3 0.3 -0.3
        9 4 -2.5 -3.3 -0.3 0.3
        9 5 -13.1 -5.2 0.0 0.2
        9 6 2.4 7.2 0.3 -0.1
        9 7 8.6 -0.6 -0.1 -0.2
        9 8 -8.7 0.8 0.1 0.4
        9 9 -12.9 10.0 -0.1 0.1
        10 0 -1.3 0.0 0.1 0.0
        10 1 -6.4 3.3 0.0 0.0
        10 2 0.2 0.0 0.1 0.0
        10 3 2.0 2.4 0.1 -0.2
        10 4 -1.0 5.3 0.0 0.1
        10 5 -0.6 -9.1 -0.3 -0.1
        10 6 -0.9 0.4 0.0 0.1
        10 7 1.5 -4.2 -0.1 0.0
        10 8 0.9 -3.8 -0.1 -0.1
        10 9 -2.7 0.5 0.0 0.2
        10 10 -3.9 -9.1 0.0 0.0
        11 0 2.9 0.0 0.0 0.0
        11 1 -1.5 0.0 0.0 0.0
        11 2 -2.5 2.9 0.0 0.1
        11 3 2.4 -0.6 0.0 0.0
        11 4 -0.6 0.2 0.0 0.1
        11 5 -0.1 0.5 -0.1 0.0
        11 6 -0.6 -0.3 0.0 0.0
        11 7 -0.1 -1.2 0.0 0.1
        11 8 1.1 -1.7 -0.1 0.0
        11 9 -1.0 -2.9 -0.1 0.0
        11 10 -0.2 -1.8 -0.1 0.0
        11 11 2.6 -2.3 -0.1 0.0
        12 0 -2.0 0.0 0.0 0.0
        12 1 -0.2 -1.3 0.0 0.0
        12 2 0.3 0.7 0.0 0.0
        12 3 1.2 1.0 0.0 -0.1
        12 4 -1.3 -1.4 0.0 0.1
        12 5 0.6 0.0 0.0 0.0
        12 6 0.6 0.6 0.1 0.0
        12 7 0.5 -0.1 0.0 0.0
        12 8 -0.1 0.8 0.0 0.0
        12 9 -0.4 0.1 0.0 0.0
        12 10 -0.2 -1.0 -0.1 0.0
        12 11 -1.3 0.1 0.0 0.0
        12 12 -0.7 0.2 -0.1 -0.1
    """.trimIndent().lineSequence()
        .map { line ->
            val parts = line.trim().split(Regex("\\s+"))
            GaussCoefficient(
                n = parts[0].toInt(),
                m = parts[1].toInt(),
                g = parts[2].toDouble(),
                h = parts[3].toDouble(),
                dg = parts[4].toDouble(),
                dh = parts[5].toDouble(),
            )
        }
        .toList()

    /** 施密特归一化系数展开为非归一化系数，供勒让德递推使用。 */
    private val c = Array(SIZE) { DoubleArray(SIZE) }
    private val cd = Array(SIZE) { DoubleArray(SIZE) }
    private val snorm = DoubleArray(SIZE * SIZE)
    private val fn = DoubleArray(SIZE)
    private val fm = DoubleArray(SIZE)
    private val k = Array(SIZE) { DoubleArray(SIZE) }

    init {
        for (coef in coefficientTable) {
            if (coef.m > MAX_ORDER) break
            c[coef.m][coef.n] = coef.g
            cd[coef.m][coef.n] = coef.dg
            if (coef.m != 0) {
                c[coef.n][coef.m - 1] = coef.h
                cd[coef.n][coef.m - 1] = coef.dh
            }
        }
        snorm[0] = 1.0
        for (n in 1..MAX_ORDER) {
            snorm[n] = snorm[n - 1] * (2.0 * n - 1.0) / n.toDouble()
            var j = 2.0
            var m = 0
            val d1 = 1
            var d2 = (n - m + d1) / d1
            while (d2 > 0) {
                k[m][n] = ((n - 1) * (n - 1) - m * m).toDouble() / ((2 * n - 1) * (2 * n - 3)).toDouble()
                if (m > 0) {
                    val flnmj = ((n - m + 1) * j) / (n + m).toDouble()
                    snorm[n + m * SIZE] = snorm[n + (m - 1) * SIZE] * sqrt(flnmj)
                    j = 1.0
                    c[n][m - 1] *= snorm[n + m * SIZE]
                    cd[n][m - 1] *= snorm[n + m * SIZE]
                }
                c[m][n] *= snorm[n + m * SIZE]
                cd[m][n] *= snorm[n + m * SIZE]
                d2 -= 1
                m += d1
            }
            fn[n] = (n + 1).toDouble()
            fm[n] = n.toDouble()
        }
        k[1][1] = 0.0
    }

    /**
     * 计算指定位置与时间的磁偏角（度，东偏为正）。任何输入非法或年份超出
     * 2025.0–2030.0 有效期时返回 null。
     */
    fun declinationDegrees(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double? = null,
        decimalYear: Double = currentDecimalYear(),
    ): Double? {
        if (!latitude.isFinite() || !longitude.isFinite() || !decimalYear.isFinite()) return null
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
        if (decimalYear < EPOCH || decimalYear > VALID_UNTIL) return null
        val rawAltitude = altitudeMeters ?: 0.0
        if (!rawAltitude.isFinite()) return null
        // WMM 以千米为单位， altitudes 超出 -1km ~ 850km 时收敛到模型范围。
        val altKm = (rawAltitude / 1000.0).coerceIn(-1.0, 850.0)
        val result = calculate(latitude, longitude, altKm, decimalYear)
        return result?.takeIf { it.isFinite() }
    }

    /** 按日期计算十进制年份（年初为整数，按当年实际天数等分）。 */
    fun currentDecimalYear(date: LocalDate = LocalDate.now()): Double {
        val year = date.year
        val daysInYear = if (date.isLeapYear) 366.0 else 365.0
        return year + (date.dayOfYear - 1) / daysInYear
    }

    /** 无状态核心计算：方便单测与后续替换模型系数，不依赖当前系统时间。 */
    private fun calculate(latitude: Double, longitude: Double, altKm: Double, decimalYear: Double): Double? {
        val dt = decimalYear - EPOCH
        val rlon = Math.toRadians(longitude)
        val rlat = Math.toRadians(latitude)
        val srlon = sin(rlon)
        val srlat = sin(rlat)
        val crlon = cos(rlon)
        val crlat = cos(rlat)
        val srlat2 = srlat * srlat
        val crlat2 = crlat * crlat

        val a2 = A * A
        val b2 = B * B
        val c2 = a2 - b2
        val a4 = a2 * a2
        val b4 = b2 * b2
        val c4 = a4 - b4

        val sp = DoubleArray(SIZE)
        val cp = DoubleArray(SIZE)
        val pp = DoubleArray(SIZE)
        sp[0] = 0.0
        cp[0] = 1.0
        pp[0] = 1.0
        sp[1] = srlon
        cp[1] = crlon
        for (m in 2..MAX_ORDER) {
            sp[m] = sp[1] * cp[m - 1] + cp[1] * sp[m - 1]
            cp[m] = cp[1] * cp[m - 1] - sp[1] * sp[m - 1]
        }

        // 大地坐标 → 球坐标
        val q = sqrt(a2 - c2 * srlat2)
        val q1 = altKm * q
        val qRatio = (q1 + a2) / (q1 + b2)
        val q2 = qRatio * qRatio
        val ct = srlat / sqrt(q2 * crlat2 + srlat2)
        val st = sqrt((1.0 - ct * ct).coerceAtLeast(0.0))
        val r2 = altKm * altKm + 2.0 * q1 + (a4 - c4 * srlat2) / (q * q)
        val r = sqrt(r2)
        val d = sqrt(a2 * crlat2 + b2 * srlat2)
        val ca = (altKm + d) / r
        val sa = c2 * crlat * srlat / (r * d)

        // p 初值来自 snorm，计算过程中会被勒让德递推覆盖；保留副本避免跨调用污染。
        val p = snorm.copyOf()
        val dp = Array(SIZE) { DoubleArray(SIZE) }

        val aor = RE / r
        var ar = aor * aor
        var br = 0.0
        var bt = 0.0
        var bp = 0.0
        var bpp = 0.0

        for (n in 1..MAX_ORDER) {
            ar *= aor
            var m = 0
            var d4 = n + m + 1
            while (d4 > 0) {
                when {
                    n == m -> {
                        p[n + m * SIZE] = st * p[n - 1 + (m - 1) * SIZE]
                        dp[m][n] = st * dp[m - 1][n - 1] + ct * p[n - 1 + (m - 1) * SIZE]
                    }
                    n == 1 && m == 0 -> {
                        p[n + m * SIZE] = ct * p[n - 1 + m * SIZE]
                        dp[m][n] = ct * dp[m][n - 1] - st * p[n - 1 + m * SIZE]
                    }
                    n > 1 && n != m -> {
                        if (m > n - 2) {
                            p[n - 2 + m * SIZE] = 0.0
                            dp[m][n - 2] = 0.0
                        }
                        p[n + m * SIZE] = ct * p[n - 1 + m * SIZE] - k[m][n] * p[n - 2 + m * SIZE]
                        dp[m][n] = ct * dp[m][n - 1] - st * p[n - 1 + m * SIZE] - k[m][n] * dp[m][n - 2]
                    }
                }

                val tcMn = c[m][n] + dt * cd[m][n]
                val tcNm1 = if (m != 0) c[n][m - 1] + dt * cd[n][m - 1] else 0.0
                val temp1 = if (m == 0) tcMn * cp[m] else tcMn * cp[m] + tcNm1 * sp[m]
                val temp2 = if (m == 0) tcMn * sp[m] else tcMn * sp[m] - tcNm1 * cp[m]

                val par = ar * p[n + m * SIZE]
                bt -= ar * temp1 * dp[m][n]
                bp += fm[m] * temp2 * par
                br += fn[n] * temp1 * par

                if (st == 0.0 && m == 1) {
                    pp[n] = if (n == 1) pp[n - 1] else ct * pp[n - 1] - k[m][n] * pp[n - 2]
                    val parp = ar * pp[n]
                    bpp += fm[m] * temp2 * parp
                }

                d4 -= 1
                m += 1
            }
        }

        bp = if (st == 0.0) bpp else bp / st
        val bx = -bt * ca - br * sa
        val by = bp
        return Math.toDegrees(atan2(by, bx))
    }
}
