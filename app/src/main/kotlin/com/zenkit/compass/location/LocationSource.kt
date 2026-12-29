package com.zenkit.compass.location

import com.zenkit.compass.domain.GeoPoint

/**
 * 本机定位来源抽象：只负责在界面可见时上报位置，退到后台立即停止监听。
 * 不申请网络权限、不调用任何第三方 SDK，也不上传数据。
 */
interface LocationSource {
    interface Listener {
        fun onLocation(point: GeoPoint)
        fun onLocationUnavailable()
        fun onLocationPermissionMissing()
    }

    var listener: Listener?

    /** 请求定位更新（仅在已有定位权限时有效）。 */
    fun start()

    /** 停止定位更新以省电。 */
    fun stop()

    fun hasFinePermission(): Boolean

    fun hasCoarsePermission(): Boolean
}
