package com.punctum.gallery

import android.app.Application
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.intercept.Interceptor
import coil.memory.MemoryCache
import coil.request.SuccessResult
import com.punctum.gallery.data.PhotoStill
import com.punctum.gallery.data.PhotoStillFetcher
import java.io.File

class PunctumApplication : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .components {
                add(PhotoStillFetcher.Factory())
                // The list and film table can be visible underneath an HDR photo.
                // Their Coil requests have separate keys, including old on-disk thumbnails.
                if (Build.VERSION.SDK_INT >= 34) add(Interceptor { chain ->
                    val result = chain.proceed(chain.request)
                    val data = chain.request.data
                    if (result is SuccessResult && (data is File || data is PhotoStill && !data.keepGainmap)) {
                        val thumbnail = (result.drawable as? BitmapDrawable)?.bitmap
                        if (thumbnail != null && thumbnail.hasGainmap()) thumbnail.gainmap = null
                    }
                    result
                })
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.35)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_gallery_cache"))
                    .maxSizePercent(0.06)
                    .build()
            }
            .crossfade(false)
            .respectCacheHeaders(false)
            .build()
}
