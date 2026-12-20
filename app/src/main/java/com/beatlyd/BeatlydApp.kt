package com.beatlyd

import android.app.Application
import androidx.media3.cast.Cast
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.beatlyd.data.local.BeatlydDatabase
import com.beatlyd.presentation.library.AudioArtworkFetcher

class BeatlydApp : Application(), ImageLoaderFactory {
    val database: BeatlydDatabase by lazy { BeatlydDatabase.create(this) }

    override fun onCreate() {
        super.onCreate()
        runCatching { Cast.getSingletonInstance(this).initialize() }
        com.beatlyd.diagnostics.CrashReportStore.install(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components {
            add(AudioArtworkFetcher.Factory(this@BeatlydApp))
        }
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("image_cache"))
                .maxSizeBytes(64L * 1024L * 1024L)
                .build()
        }
        .respectCacheHeaders(false)
        .build()
}
