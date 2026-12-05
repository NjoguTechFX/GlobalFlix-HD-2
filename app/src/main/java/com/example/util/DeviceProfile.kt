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
    private const val PREFS_NAME = "globalflix_device_mode"
    private const val KEY_TV_OVERRIDE = "tv_mode_override" // "auto", "tv", "phone"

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

        val autoIsTv = uiModeTelevision || hasLeanback || lacksTouchscreen
        val resolvedIsTv = when (getSavedOverride(appContext)) {
            "tv" -> true
            "phone" -> false
            else -> autoIsTv
        }

        return DeviceProfile(
            isTv = resolvedIsTv,
            isLowRam = isLowRam,
            totalRamMb = totalRamMb,
        ).also { cached = it }
    }

    fun getSavedOverride(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_TV_OVERRIDE, "auto") ?: "auto"
    }

    fun setTvModeEnabled(context: Context, enabled: Boolean): DeviceProfile {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TV_OVERRIDE, if (enabled) "tv" else "phone")
            .apply()
        cached = null
        return detect(appContext)
    }
}
