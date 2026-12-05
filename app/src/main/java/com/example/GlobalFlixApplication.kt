package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.util.DeviceProfileDetector

class GlobalFlixApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        val profile = DeviceProfileDetector.detect(this)
        val memoryPercent = if (profile.isLowRam) 0.10 else 0.20
        val diskBytes = if (profile.isLowRam) 20L * 1024L * 1024L else 60L * 1024L * 1024L

        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(memoryPercent)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_poster_cache"))
                    .maxSizeBytes(diskBytes)
                    .build()
            }
            .allowRgb565(profile.isLowRam)
            .crossfade(!profile.isLowRam)
            .respectCacheHeaders(false)
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching {
                Coil.imageLoader(this).memoryCache?.trimMemory(level)
            }
        }
    }

    companion object {
        fun clearImageMemoryForPlayback(context: Context) {
            runCatching {
                Coil.imageLoader(context).memoryCache?.clear()
            }
        }
    }
}
