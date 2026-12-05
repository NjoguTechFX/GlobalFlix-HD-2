package com.example.tv

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import coil.Coil
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache

class GlobalFlixTvApplication : Application(), ImageLoaderFactory {

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    // Keep poster memory strictly bounded (~10% of heap) for 2 GB RAM Smart TVs
                    .maxSizePercent(0.10)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_tv_poster_cache"))
                    // Tight 20 MB disk cache for 8 GB ROM TVs
                    .maxSizeBytes(20L * 1024L * 1024L)
                    .build()
            }
            .allowRgb565(true)
            .crossfade(false)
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
