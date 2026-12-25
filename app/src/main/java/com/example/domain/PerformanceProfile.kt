package com.example.domain

/**
 * Pure Kotlin Universal Performance Profile Governor & Atlas Style Models.
 *
 * Optimizes rendering, chunk cache budgets, bitmap pixel format, globe LUT resolution,
 * animation cadence (60/90/120Hz aware), and particle caps across ALL Android phones
 * from Android 6.0 (API 23) through flagship API 36+ devices.
 */
enum class PerfMode(val label: String, val shortLabel: String) {
    AUTO("Auto (Adaptive)", "Auto"),
    FULL("Full Quality", "Full"),
    ECO("Eco Lite", "Eco"),
    ULTRA("Ultra Perf", "Ultra")
}

enum class AtlasArtStyle(val label: String, val shortLabel: String, val code: String) {
    PIXEL_DS("Pixel DS (16×16)", "Pixel DS", "pxds"),
    CLASSIC("Classic Vector", "Classic", "cls");

    fun next(): AtlasArtStyle = if (this == PIXEL_DS) CLASSIC else PIXEL_DS
}

enum class AtlasOverviewMode(val label: String, val shortLabel: String) {
    GLOBE("3D Planet Globe", "Globe"),
    FLAT("Flat Sea Chart", "Flat");

    fun next(): AtlasOverviewMode = if (this == GLOBE) FLAT else GLOBE
}

data class DeviceCapabilities(
    val apiLevel: Int,
    val isLowRamDevice: Boolean,
    val memoryClassMb: Int,
    val isPowerSaveMode: Boolean,
    val displayRefreshHz: Int = 60
)

data class ResolvedPerfProfile(
    val mode: PerfMode,
    val effectiveTierName: String,
    val useRgb565Chunks: Boolean,
    val maxChunkCacheBytes: Int,
    val chunkTileCount: Int,
    val prefetchRing: Int,
    val maxTilePx: Int,
    val fogCellPx: Int,
    val animationIntervalMs: Long,
    val weatherParticleCap: Int,
    val enableAmbientFx: Boolean,
    val enableSpringMotion: Boolean,
    val enableLiveLoop: Boolean = true,
    val enableFoamFrames: Boolean = true,
    val enableCloudShadows: Boolean = true,
    val allowNightWindowGlow: Boolean = true,
    val globeResolutionPx: Int = 128,
    val globeFrameIntervalMs: Long = 33L,
    val displayRefreshHz: Int = 60
)

/**
 * Fixed-capacity primitive ring buffer capturing real on-device frame durations (zero hot-path allocations).
 */
class FrameMetricsSnapshot(
    val sampleCount: Int,
    val avgMs: Float,
    val p50Ms: Float,
    val p90Ms: Float,
    val p95Ms: Float,
    val p99Ms: Float,
    val overBudgetCount: Int // frames > 16.67ms
)

class FrameMetricsRingBuffer(private val capacity: Int = 240) {
    private val samplesNs = LongArray(capacity)
    private var writeIdx = 0
    private var count = 0
    private val lock = Any()

    fun record(elapsedNs: Long) {
        if (elapsedNs <= 0L) return
        synchronized(lock) {
            samplesNs[writeIdx] = elapsedNs
            writeIdx = (writeIdx + 1) % capacity
            if (count < capacity) count++
        }
    }

    fun clear() {
        synchronized(lock) {
            writeIdx = 0
            count = 0
        }
    }

    fun snapshot(budgetNs: Long = 16_666_667L): FrameMetricsSnapshot {
        val copy: LongArray
        val n: Int
        synchronized(lock) {
            n = count
            if (n == 0) return FrameMetricsSnapshot(0, 0f, 0f, 0f, 0f, 0f, 0)
            copy = LongArray(n)
            for (i in 0 until n) copy[i] = samplesNs[i]
        }
        copy.sort()
        var sum = 0.0
        var over = 0
        for (v in copy) {
            sum += v
            if (v > budgetNs) over++
        }
        fun pct(p: Float): Float {
            val idx = ((p * (n - 1)).toInt()).coerceIn(0, n - 1)
            return copy[idx] / 1_000_000f
        }
        return FrameMetricsSnapshot(
            sampleCount = n,
            avgMs = (sum / n / 1_000_000.0).toFloat(),
            p50Ms = pct(0.50f),
            p90Ms = pct(0.90f),
            p95Ms = pct(0.95f),
            p99Ms = pct(0.99f),
            overBudgetCount = over
        )
    }
}

/**
 * Thread-safe zero-allocation telemetry counters surfaced in the Perf & Style sheet.
 */
object AtlasRenderStats {
    val globeMetrics = FrameMetricsRingBuffer(240)
    @Volatile var lastChunkBuildMs: Float = 0f
    @Volatile var totalChunksBuilt: Int = 0
    @Volatile var poolReuses: Int = 0
    @Volatile var isIdleLoopSleeping: Boolean = false
    @Volatile var skippedIdleFrames: Long = 0L
    @Volatile var globeFrameMs: Float = 0f
    @Volatile var globeResolutionPx: Int = 0
    @Volatile var trimEventCount: Int = 0
    @Volatile var displayRefreshHz: Int = 60
    @Volatile var prewarmComplete: Boolean = false
    @Volatile var glRendererName: String = "Software Fallback"
    @Volatile var glVramBytes: Long = 0L
    @Volatile var hdBakeMs: Float = 0f

    fun recordChunkBuild(elapsedNs: Long, reusedFromPool: Boolean) {
        lastChunkBuildMs = elapsedNs / 1_000_000f
        totalChunksBuilt++
        if (reusedFromPool) poolReuses++
    }

    fun recordGlobeFrame(elapsedNs: Long, resolutionPx: Int) {
        globeFrameMs = elapsedNs / 1_000_000f
        globeResolutionPx = resolutionPx
        globeMetrics.record(elapsedNs)
    }

    fun recordTrim() {
        trimEventCount++
    }

    fun reset() {
        lastChunkBuildMs = 0f
        totalChunksBuilt = 0
        poolReuses = 0
        isIdleLoopSleeping = false
        skippedIdleFrames = 0L
        globeFrameMs = 0f
        globeResolutionPx = 0
        trimEventCount = 0
        globeMetrics.clear()
    }
}

object PerformanceGovernor {
    const val CHUNK_TILES = 16
    const val ULTRA_CACHE_BYTES = 3_500_000 // ~3.3 MB strict budget for API 23 / ultra low-RAM

    fun resolve(mode: PerfMode, caps: DeviceCapabilities): ResolvedPerfProfile {
        val hz = caps.displayRefreshHz.coerceIn(60, 120)
        val fullIntervalMs = when {
            hz >= 115 -> 8L
            hz >= 85 -> 11L
            else -> 16L
        }
        val isLegacyApi = caps.apiLevel <= 25 // Android 6.0 - 7.1
        val isTightMemory = caps.isLowRamDevice || caps.memoryClassMb in 1..192
        val forceUltra = mode == PerfMode.ULTRA ||
            (mode == PerfMode.AUTO && caps.isLowRamDevice && caps.apiLevel <= 23 && caps.memoryClassMb in 1..96)
        val forceEco = !forceUltra && (
            mode == PerfMode.ECO ||
                (mode == PerfMode.AUTO && (caps.isLowRamDevice || caps.isPowerSaveMode || caps.memoryClassMb in 1..128))
            )
        val balanced = !forceUltra && !forceEco && mode == PerfMode.AUTO && (isLegacyApi || isTightMemory)

        return when {
            forceUltra -> ResolvedPerfProfile(
                mode = mode,
                effectiveTierName = "Ultra Perf",
                useRgb565Chunks = true,
                maxChunkCacheBytes = ULTRA_CACHE_BYTES,
                chunkTileCount = CHUNK_TILES,
                prefetchRing = 0,
                maxTilePx = 16,
                fogCellPx = 4,
                animationIntervalMs = 0L, // zero idle ticker -> 0% idle CPU
                weatherParticleCap = 0,
                enableAmbientFx = false,
                enableSpringMotion = false,
                enableLiveLoop = false,
                enableFoamFrames = false,
                enableCloudShadows = false,
                allowNightWindowGlow = false,
                globeResolutionPx = 96,
                globeFrameIntervalMs = 0L, // static until user spins/taps
                displayRefreshHz = hz
            )
            forceEco -> ResolvedPerfProfile(
                mode = mode,
                effectiveTierName = "Eco Lite",
                useRgb565Chunks = true,
                maxChunkCacheBytes = 6 * 1024 * 1024,
                chunkTileCount = CHUNK_TILES,
                prefetchRing = 0,
                maxTilePx = 16,
                fogCellPx = 6,
                animationIntervalMs = 150L,
                weatherParticleCap = 8,
                enableAmbientFx = false,
                enableSpringMotion = false,
                enableLiveLoop = true,
                enableFoamFrames = false,
                enableCloudShadows = false,
                allowNightWindowGlow = true,
                globeResolutionPx = 104,
                globeFrameIntervalMs = 110L, // ~9 fps crisp stepped spin
                displayRefreshHz = hz
            )
            balanced -> ResolvedPerfProfile(
                mode = mode,
                effectiveTierName = "Balanced",
                useRgb565Chunks = true,
                maxChunkCacheBytes = 10 * 1024 * 1024,
                chunkTileCount = CHUNK_TILES,
                prefetchRing = 1,
                maxTilePx = 24,
                fogCellPx = 8,
                animationIntervalMs = 66L,
                weatherParticleCap = 14,
                enableAmbientFx = true,
                enableSpringMotion = true,
                enableLiveLoop = true,
                enableFoamFrames = true,
                enableCloudShadows = true,
                allowNightWindowGlow = true,
                globeResolutionPx = 120,
                globeFrameIntervalMs = 45L, // ~22 fps smooth retro spin
                displayRefreshHz = hz
            )
            else -> ResolvedPerfProfile(
                mode = mode,
                effectiveTierName = "Full Quality",
                useRgb565Chunks = false,
                maxChunkCacheBytes = 24 * 1024 * 1024,
                chunkTileCount = CHUNK_TILES,
                prefetchRing = 1,
                maxTilePx = 32,
                fogCellPx = 10,
                animationIntervalMs = fullIntervalMs, // 60/90/120Hz display-matched!
                weatherParticleCap = 30,
                enableAmbientFx = true,
                enableSpringMotion = true,
                enableLiveLoop = true,
                enableFoamFrames = true,
                enableCloudShadows = true,
                allowNightWindowGlow = true,
                globeResolutionPx = 144,
                globeFrameIntervalMs = 24L, // buttery 40+ fps crisp pixel spin
                displayRefreshHz = hz
            )
        }
    }

    /** Formats a byte count concisely for the Eco/Diagnostics badge. */
    fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(java.util.Locale.US, "%.1f MB", mb)
    }
}
