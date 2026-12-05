package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.util.DeviceProfileDetector

class GlobalFlixApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        val profile = DeviceProfileDetector.detect(this)
        val memoryPercent = if (profile.isLowSpecTv) 0.12 else 0.24
        val diskBytes = if (profile.isLowSpecTv) 40L * 1024L * 1024L else 80L * 1024L * 1024L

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
            .allowRgb565(profile.isLowSpecTv)
            .crossfade(!profile.isLowSpecTv)
            .respectCacheHeaders(false)
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            runCatching {
                coil.Coil.imageLoader(this).memoryCache?.trimMemory(level)
            }
        }
    }
}
