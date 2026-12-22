package com.example.domain

/**
 * Pure Kotlin Adaptive Performance Profile Governor.
 *
 * Resolves rendering quality, chunk cache byte budgets, bitmap pixel format,
 * animation cadence, and particle caps from device capabilities (Android API 23+,
 * low-RAM flag, memory class, and battery saver state) plus user preference.
 */
enum class PerfMode(val label: String, val shortLabel: String) {
    AUTO("Auto (Adaptive)", "Auto"),
    FULL("Full Quality", "Full"),
    ECO("Eco Lite", "Eco")
}

data class DeviceCapabilities(
    val apiLevel: Int,
    val isLowRamDevice: Boolean,
    val memoryClassMb: Int,
    val isPowerSaveMode: Boolean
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
    val enableSpringMotion: Boolean
)

object PerformanceGovernor {
    const val CHUNK_TILES = 16

    fun resolve(mode: PerfMode, caps: DeviceCapabilities): ResolvedPerfProfile {
        val isLegacyApi = caps.apiLevel <= 25 // Android 6.0 - 7.1
        val isTightMemory = caps.isLowRamDevice || caps.memoryClassMb in 1..192
        val forceEco = mode == PerfMode.ECO ||
            (mode == PerfMode.AUTO && (caps.isLowRamDevice || caps.isPowerSaveMode || caps.memoryClassMb in 1..128))
        val balanced = !forceEco && mode == PerfMode.AUTO && (isLegacyApi || isTightMemory)

        return when {
            forceEco -> ResolvedPerfProfile(
                mode = mode,
                effectiveTierName = "Eco Lite",
                useRgb565Chunks = true,
                maxChunkCacheBytes = 6 * 1024 * 1024, // 6 MB cap — fits full visible map in RGB_565
                chunkTileCount = CHUNK_TILES,
                prefetchRing = 0, // strictly visible viewport chunks
                maxTilePx = 22,
                fogCellPx = 6,
                animationIntervalMs = 140L, // ~7 fps gentle pulse
                weatherParticleCap = 8,
                enableAmbientFx = false,
                enableSpringMotion = false
            )
            balanced -> ResolvedPerfProfile(
                mode = mode,
                effectiveTierName = "Balanced",
                useRgb565Chunks = true,
                maxChunkCacheBytes = 10 * 1024 * 1024, // 10 MB cap
                chunkTileCount = CHUNK_TILES,
                prefetchRing = 1,
                maxTilePx = 28,
                fogCellPx = 8,
                animationIntervalMs = 66L, // ~15 fps smooth stepped
                weatherParticleCap = 14,
                enableAmbientFx = true,
                enableSpringMotion = true
            )
            else -> ResolvedPerfProfile(
                mode = mode,
                effectiveTierName = "Full Quality",
                useRgb565Chunks = false,
                maxChunkCacheBytes = 24 * 1024 * 1024, // 24 MB cap — prevents visible chunk eviction on Huge maps
                chunkTileCount = CHUNK_TILES,
                prefetchRing = 1,
                maxTilePx = 34,
                fogCellPx = 10,
                animationIntervalMs = 16L, // 60 fps fluid
                weatherParticleCap = 30,
                enableAmbientFx = true,
                enableSpringMotion = true
            )
        }
    }

    /** Formats a byte count concisely for the Eco/Diagnostics badge. */
    fun formatMb(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return String.format("%.1f MB", mb)
    }
}
