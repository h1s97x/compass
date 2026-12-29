package com.zenkit.compass.domain

/**
 * 八方位中文标签。每个方位覆盖 45° 扇区，以正方向为中心（如「北」为 337.5°–22.5°）。
 */
enum class CompassDirection(val label: String, val isCardinal: Boolean) {
    NORTH("北", true),
    NORTHEAST("东北", false),
    EAST("东", true),
    SOUTHEAST("东南", false),
    SOUTH("南", true),
    SOUTHWEST("西南", false),
    WEST("西", true),
    NORTHWEST("西北", false),
    ;

    companion object {
        private const val SECTOR_DEGREES = 45f

        fun fromAzimuth(azimuthDegrees: Float): CompassDirection {
            val normalized = AzimuthMath.normalize360(azimuthDegrees)
            val index = ((normalized + SECTOR_DEGREES / 2f) / SECTOR_DEGREES).toInt() % entries.size
            return entries[index]
        }
    }
}
