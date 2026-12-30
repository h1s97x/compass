package com.zenkit.compass.location

import android.content.Context
import com.zenkit.compass.domain.Egm96Geoid
import com.zenkit.compass.domain.GeoidUndulationSource
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 从应用 assets 读取离线 EGM96 网格并在后台线程解码：
 * 加载完成前 [undulationMeters] 返回 null，由上层降级显示 GPS 椭球高；
 * 网格解码成功后会通知已注册的就绪监听，便于上层自动重算已缓存的定位海拔；
 * 加载过程只读取本地资源，不申请任何权限。
 */
class Egm96GeoidProvider(context: Context) : GeoidUndulationSource {
    private val appContext = context.applicationContext
    private val loadStarted = AtomicBoolean(false)
    private val readyListeners = CopyOnWriteArrayList<() -> Unit>()
    private val readyLock = Any()

    @Volatile
    private var grid: ShortArray? = null

    init {
        startLoading()
    }

    override fun undulationMeters(latitude: Double, longitude: Double): Double? {
        val loaded = grid ?: return null
        return Egm96Geoid.undulationMeters(latitude, longitude, loaded)
    }

    override fun addOnReadyListener(listener: () -> Unit) {
        val alreadyReady = synchronized(readyLock) {
            if (grid != null) {
                true
            } else {
                readyListeners.addIfAbsent(listener)
                false
            }
        }
        if (alreadyReady) notifyListener(listener)
    }

    override fun removeOnReadyListener(listener: () -> Unit) {
        readyListeners.remove(listener)
    }

    private fun startLoading() {
        if (!loadStarted.compareAndSet(false, true)) return
        Thread(
            {
                val decoded = runCatching {
                    appContext.assets.open(ASSET_NAME).use { stream -> Egm96Geoid.decode(stream) }
                }.getOrNull()
                if (decoded != null && decoded.size == Egm96Geoid.CELL_COUNT) {
                    val pending = synchronized(readyLock) {
                        grid = decoded
                        readyListeners.toList().also { readyListeners.clear() }
                    }
                    pending.forEach(::notifyListener)
                }
            },
            "egm96-geoid-loader",
        ).apply {
            isDaemon = true
            start()
        }
    }

    private fun notifyListener(listener: () -> Unit) {
        runCatching { listener() }
    }

    private companion object {
        const val ASSET_NAME = "egm96_15.bin.gz"
    }
}
