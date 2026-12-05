package com.example.util

import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build

data class DeviceProfile(
    val isTv: Boolean,
    val isLowRam: Boolean,
    val totalRamMb: Long,
) {
    val isLowSpecTv: Boolean
        get() = isTv || isLowRam
}

object DeviceProfileDetector {
    @Volatile
    private var cached: DeviceProfile? = null

    fun detect(context: Context): DeviceProfile {
        cached?.let { return it }

        val appContext = context.applicationContext
        val uiModeManager = appContext.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val uiModeTelevision = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            (appContext.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION

        val pm = appContext.packageManager
        val hasLeanback = pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                pm.hasSystemFeature("android.software.leanback_only"))
        val lacksTouchscreen = !pm.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)

        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager?.getMemoryInfo(memoryInfo)
        val totalRamMb = memoryInfo.totalMem / (1024L * 1024L)
        val memoryClass = activityManager?.memoryClass ?: 256
        val isLowRam = activityManager?.isLowRamDevice == true ||
            (totalRamMb in 1L..2450L) ||
            memoryClass <= 192

        val isTv = uiModeTelevision || hasLeanback || lacksTouchscreen

        return DeviceProfile(
            isTv = isTv,
            isLowRam = isLowRam,
            totalRamMb = totalRamMb,
        ).also { cached = it }
    }
}
