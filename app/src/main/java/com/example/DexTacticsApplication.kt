package com.example

import android.app.ActivityManager
import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.domain.AtlasRenderStats
import com.example.domain.DsPixelSpriteAtlas
import com.example.domain.PlanetAtlasEngine
import com.example.ui.map.ChunkedAtlasRenderer
import com.example.ui.map.DevicePerfDetector
import com.example.ui.map.RegionBitmapRenderer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class DexTacticsApplication : Application(), ImageLoaderFactory {

    private val prewarmScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        // Non-blocking background startup prewarm: zero main-thread hitch when opening the Atlas!
        prewarmScope.launch {
            runCatching {
                val caps = DevicePerfDetector.detect(this@DexTacticsApplication)
                val profile = com.example.domain.PerformanceGovernor.resolve(
                    DevicePerfDetector.loadPerfMode(this@DexTacticsApplication),
                    caps
                )
                // Warm sphere LUT + sprite atlas resolution table off the UI thread
                PlanetAtlasEngine.getOrBuildLut(profile.globeResolutionPx)
                DsPixelSpriteAtlas.rasterizeLandmark(com.example.domain.TtrpgPinCategory.TOWN)
                AtlasRenderStats.prewarmComplete = true
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE ||
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
        ) {
            AtlasRenderStats.recordTrim()
            ChunkedAtlasRenderer.trimMemory()
            RegionBitmapRenderer.trimMemory()
            PlanetAtlasEngine.trimCaches()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        AtlasRenderStats.recordTrim()
        ChunkedAtlasRenderer.clearAll()
        RegionBitmapRenderer.trimMemory()
        PlanetAtlasEngine.trimCaches()
    }

    override fun newImageLoader(): ImageLoader {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = runCatching { am?.isLowRamDevice ?: false }.getOrDefault(false)
        val imageOkHttp = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .connectionPool(okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES))
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(imageOkHttp)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(if (isLowRam) 0.14 else 0.24)
                    .strongReferencesEnabled(!isLowRam)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "sprite_disk_cache"))
                    .maxSizeBytes(if (isLowRam) 80L * 1024L * 1024L else 150L * 1024L * 1024L)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false) // PokéAPI sprite URLs are effectively immutable
            .crossfade(if (isLowRam) 0 else 120)
            .allowHardware(true)
            .build()
    }
}
