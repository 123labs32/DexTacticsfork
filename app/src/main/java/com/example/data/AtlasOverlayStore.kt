package com.example.data

import android.content.Context
import com.example.domain.AtlasOverlayCodec
import com.example.domain.AtlasRegionOverlays

/**
 * Room-v14-safe offline SharedPreferences sidecar store for per-region Atlas overlays:
 * custom route lines, territory shading, campsites, quick field notes, and party breadcrumb trails.
 */
object AtlasOverlayStore {
    private const val PREFS_NAME = "dex_tactics_atlas_overlays_v1"
    private const val KEY_PREFIX = "overlays_"
    private val lock = Any()

    fun load(context: Context, regionId: String): AtlasRegionOverlays = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("$KEY_PREFIX$regionId", "").orEmpty()
        AtlasOverlayCodec.decode(raw)
    }

    fun save(context: Context, regionId: String, overlays: AtlasRegionOverlays) = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (overlays.isEmpty) {
            prefs.edit().remove("$KEY_PREFIX$regionId").apply()
        } else {
            prefs.edit().putString("$KEY_PREFIX$regionId", AtlasOverlayCodec.encode(overlays)).apply()
        }
    }

    fun deleteRegionKeys(context: Context, regionId: String) = synchronized(lock) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove("$KEY_PREFIX$regionId").apply()
    }
}
