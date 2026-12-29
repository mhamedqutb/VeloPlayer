package com.veloplayer.app

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.veloplayer.app.data.VeloStore
import com.veloplayer.app.util.FormatUtils

class VeloApp : Application(), ImageLoaderFactory {

    lateinit var store: VeloStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = VeloStore(this)
        FormatUtils.applyLanguage(store.settings.languageCode)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(VideoFrameDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("video_thumbs"))
                    .maxSizeBytes(64L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
