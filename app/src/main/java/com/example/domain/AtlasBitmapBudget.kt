package com.example.domain

/**
 * Pure Kotlin coordinated RAM budget calculator for chunk, mipmap, preview, and bitmap pools.
 * Tightens total bitmap footprint on 2–3 GB devices while keeping sharp caching on flagships.
 */
data class AtlasMemoryBudget(
    val chunkCacheBytes: Int,
    val mipCacheBytes: Int,
    val maxPreviewEntries: Int,
    val maxBaseEntries: Int,
    val maxPooledBitmaps: Int
)

object AtlasBitmapBudget {
    private const val MB = 1024 * 1024

    fun compute(profile: ResolvedPerfProfile): AtlasMemoryBudget = when (profile.effectiveTierName) {
        "Ultra Perf" -> AtlasMemoryBudget(
            chunkCacheBytes = 3 * MB,
            mipCacheBytes = 4 * MB,
            maxPreviewEntries = 6,
            maxBaseEntries = 4,
            maxPooledBitmaps = 6
        )
        "Eco Lite" -> AtlasMemoryBudget(
            chunkCacheBytes = 5 * MB,
            mipCacheBytes = 8 * MB,
            maxPreviewEntries = 10,
            maxBaseEntries = 6,
            maxPooledBitmaps = 8
        )
        "Balanced" -> AtlasMemoryBudget(
            chunkCacheBytes = 9 * MB,
            mipCacheBytes = 12 * MB,
            maxPreviewEntries = 14,
            maxBaseEntries = 8,
            maxPooledBitmaps = 12
        )
        else -> AtlasMemoryBudget(
            chunkCacheBytes = profile.maxChunkCacheBytes.coerceIn(8 * MB, 20 * MB),
            mipCacheBytes = 16 * MB,
            maxPreviewEntries = 18,
            maxBaseEntries = 10,
            maxPooledBitmaps = 16
        )
    }
}
