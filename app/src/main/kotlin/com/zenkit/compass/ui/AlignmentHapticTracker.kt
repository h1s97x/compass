package com.zenkit.compass.ui

/**
 * 对齐触感去重器：只在「未对准 → 对准」的上升沿触发一次提示，
 * 持续对准或持续偏离时不重复振动；供方向锁定与水平仪气泡对齐共用。
 */
class AlignmentHapticTracker {
    private var wasAligned = false

    /** 传入当前是否对准，返回本次是否应触发一次对齐触感。 */
    fun onAligned(aligned: Boolean): Boolean {
        val trigger = aligned && !wasAligned
        wasAligned = aligned
        return trigger
    }

    /** 重置为未对准状态（例如重新锁定方向或重试传感器）。 */
    fun reset() {
        wasAligned = false
    }
}
