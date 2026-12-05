package com.example.util

import android.app.ActivityManager
import android.content.Context

data class DeviceProfile(
    val isLowRam: Boolean,
    val totalRamMb: Long,
) {
    val isLowSpecTv: Boolean
        get() = isLowRam
}

object DeviceProfileDetector {
    @Volatile
    private var cached: DeviceProfile? = null

    fun detect(context: Context): DeviceProfile {
        cached?.let { return it }

        val appContext = context.applicationContext
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)
        val totalRamMb = memoryInfo.totalMem / (1024L * 1024L)
        val memoryClass = activityManager?.memoryClass ?: 256
        val isLowRam = activityManager?.isLowRamDevice == true ||
            (totalRamMb in 1L..2450L) ||
            memoryClass <= 192

        return DeviceProfile(
            isLowRam = isLowRam,
            totalRamMb = totalRamMb,
        ).also { cached = it }
    }
}
