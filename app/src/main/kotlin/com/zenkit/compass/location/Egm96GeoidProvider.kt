package com.zenkit.compass.location

import android.content.Context
import com.zenkit.compass.domain.Egm96Geoid
import com.zenkit.compass.domain.GeoidUndulationSource
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 从应用 assets 读取离线 EGM96 网格并在后台线程解码：
 * 加载完成前 [undulationMeters] 返回 null，由上层降级显示 GPS 椭球高；
 * 加载过程只读取本地资源，不申请任何权限。
 */
class Egm96GeoidProvider(context: Context) : GeoidUndulationSource {
    private val appContext = context.applicationContext
    private val loadStarted = AtomicBoolean(false)

    @Volatile
    private var grid: ShortArray? = null

    init {
        startLoading()
    }

    override fun undulationMeters(latitude: Double, longitude: Double): Double? {
        val loaded = grid ?: return null
        return Egm96Geoid.undulationMeters(latitude, longitude, loaded)
    }

    private fun startLoading() {
        if (!loadStarted.compareAndSet(false, true)) return
        Thread(
            {
                val decoded = runCatching {
                    appContext.assets.open(ASSET_NAME).use { stream -> Egm96Geoid.decode(stream) }
                }.getOrNull()
                if (decoded != null && decoded.size == Egm96Geoid.CELL_COUNT) {
                    grid = decoded
                }
            },
            "egm96-geoid-loader",
        ).apply {
            isDaemon = true
            start()
        }
    }

    private companion object {
        const val ASSET_NAME = "egm96_15.bin.gz"
    }
}
