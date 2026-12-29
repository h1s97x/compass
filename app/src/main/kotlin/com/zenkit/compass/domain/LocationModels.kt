package com.zenkit.compass.domain

/**
 * 定位权限状态（综合运行时授权结果与「不再询问」判定）：
 * - [GRANTED_FINE]：精确位置已授权（GPS 可用，可拿到海拔）
 * - [GRANTED_COARSE]：仅大致位置已授权（网络定位可用，海拔通常缺失）
 * - [NOT_GRANTED]：未授权，可再次弹出系统授权对话框
 * - [PERMANENTLY_DENIED]：用户选择不再询问，需要引导到系统设置手动开启
 */
enum class LocationPermissionStatus {
    GRANTED_FINE,
    GRANTED_COARSE,
    NOT_GRANTED,
    PERMANENTLY_DENIED,
    ;

    val canLocate: Boolean
        get() = this == GRANTED_FINE || this == GRANTED_COARSE

    val canRequest: Boolean
        get() = this == NOT_GRANTED

    val needsSettings: Boolean
        get() = this == PERMANENTLY_DENIED
}

/** 定位权限纯判定逻辑，不依赖 Android。 */
object LocationPermissions {
    /**
     * 解析当前权限状态：
     * 已授权精确 / 大致位置直接返回对应状态；从未请求或系统仍允许展示说明时返回可再次请求，
     * 已请求且系统不再允许展示说明视为永久拒绝（引导到系统设置）。
     */
    fun resolve(
        fineGranted: Boolean,
        coarseGranted: Boolean,
        hasRequested: Boolean,
        shouldShowRationale: Boolean,
    ): LocationPermissionStatus = when {
        fineGranted -> LocationPermissionStatus.GRANTED_FINE
        coarseGranted -> LocationPermissionStatus.GRANTED_COARSE
        !hasRequested || shouldShowRationale -> LocationPermissionStatus.NOT_GRANTED
        else -> LocationPermissionStatus.PERMANENTLY_DENIED
    }
}

/** 本机定位的生命周期状态，用于界面显示「定位中 / 已获取 / 无法获取」。 */
enum class LocationStatus {
    IDLE,
    LOCATING,
    AVAILABLE,
    UNAVAILABLE,
}

/** 带时间戳与来源的一次定位结果，用于在 GPS 与回退 provider 之间挑选最新定位。 */
data class LocationFix(
    val point: GeoPoint,
    val timestampMillis: Long,
    val fromGps: Boolean,
)

/**
 * 定位结果新旧选择规则：
 * 1. 只有一路时直接采用；
 * 2. 两路都有时取时间更新的一路，时间相同时优先 GPS（更精确且可带海拔）。
 * 这样 GPS 失去信号后不会让旧坐标长期覆盖持续更新的网络定位。
 */
object LocationFixSelector {
    fun select(gps: LocationFix?, fallback: LocationFix?): LocationFix? = when {
        gps == null -> fallback
        fallback == null -> gps
        fallback.timestampMillis > gps.timestampMillis -> fallback
        else -> gps
    }
}

/**
 * 定位 provider 选择与回退规则（provider id 与 Android LocationManager 同名）：
 * 1. 优先 GPS（仅精确位置权限可用，且能提供海拔）；
 * 2. GPS 不可用或未授权精确位置时回退 network / passive（大致位置权限即可）；
 * 3. 其余系统已授权 provider 按名称排序追加；未知 provider 视为需要精确位置权限。
 */
object LocationProviderSelector {
    const val GPS = "gps"
    const val NETWORK = "network"
    const val PASSIVE = "passive"

    private val fallbackOrder = listOf(NETWORK, PASSIVE)

    fun requiresFinePermission(providerId: String): Boolean =
        providerId != NETWORK && providerId != PASSIVE

    /** 返回按优先级排序、当前权限下可用的 provider 列表；无权限或无可用户 provider 时为空。 */
    fun selectProviders(
        availableProviders: Set<String>,
        fineGranted: Boolean,
        coarseGranted: Boolean,
    ): List<String> {
        if (!fineGranted && !coarseGranted) return emptyList()
        val selected = mutableListOf<String>()
        if (fineGranted && GPS in availableProviders) selected += GPS
        for (provider in fallbackOrder) {
            if (provider in availableProviders) selected += provider
        }
        val others = availableProviders
            .filter { it.isNotBlank() && it !in selected && it != GPS }
            .filter { fineGranted || !requiresFinePermission(it) }
            .sorted()
        selected += others
        return selected
    }
}
