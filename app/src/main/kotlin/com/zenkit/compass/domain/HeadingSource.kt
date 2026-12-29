package com.zenkit.compass.domain

/**
 * 航向解算来源：优先使用系统旋转矢量（陀螺仪 + 加速度计 + 磁力计融合），
 * 设备不支持或读数无效时回退到加速度计 + 磁力计叉积法。
 */
enum class HeadingSource(val label: String) {
    ROTATION_VECTOR("旋转矢量融合"),
    ACCELEROMETER_MAGNETOMETER("加速度计 + 磁力计"),
}
