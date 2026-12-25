package com.example.domain

import kotlin.math.floor

/**
 * Linear-time spatial-grid pin clustering engine (pure Kotlin, zero Android imports).
 * Collapses dense pins into crisp cluster badges at wide zoom levels and cleanly splits them
 * apart when zoomed in, avoiding O(n²) distance loops during camera pans.
 */
sealed class AtlasPinClusterItem {
    abstract val screenX: Float
    abstract val screenY: Float

    data class Single(
        val pin: TtrpgPin,
        override val screenX: Float,
        override val screenY: Float
    ) : AtlasPinClusterItem()

    data class Cluster(
        val id: String,
        val members: List<TtrpgPin>,
        val leadPin: TtrpgPin,
        override val screenX: Float,
        override val screenY: Float
    ) : AtlasPinClusterItem() {
        val count: Int get() = members.size
        val centerTileX: Float
            get() = members.sumOf { it.tileX }.toFloat() / members.size.coerceAtLeast(1)
        val centerTileY: Float
            get() = members.sumOf { it.tileY }.toFloat() / members.size.coerceAtLeast(1)
    }
}

object AtlasPinClusterer {

    /**
     * Groups visible pins into grid buckets of [cellPx] screen pixels.
     * When [scale] >= [splitThresholdScale], clustering automatically disables so every pin shows cleanly.
     */
    fun cluster(
        pins: List<TtrpgPin>,
        tileW: Float,
        tileH: Float,
        imgLeft: Float,
        imgTop: Float,
        scale: Float,
        cellPx: Float = 56f,
        splitThresholdScale: Float = 2.05f,
        selectedPinId: String? = null
    ): List<AtlasPinClusterItem> {
        if (pins.isEmpty()) return emptyList()
        if (scale >= splitThresholdScale || cellPx <= 1f || tileW <= 0f || tileH <= 0f) {
            return pins.map { pin ->
                AtlasPinClusterItem.Single(
                    pin = pin,
                    screenX = imgLeft + (pin.tileX + 0.5f) * tileW,
                    screenY = imgTop + (pin.tileY + 0.5f) * tileH
                )
            }
        }

        val buckets = LinkedHashMap<Long, MutableList<TtrpgPin>>(pins.size)
        val result = ArrayList<AtlasPinClusterItem>(pins.size)
        for (i in pins.indices) {
            val pin = pins[i]
            val sx = imgLeft + (pin.tileX + 0.5f) * tileW
            val sy = imgTop + (pin.tileY + 0.5f) * tileH
            // Keep selected pin unclustered so the active inspector target stays visible
            if (pin.id == selectedPinId || pin.category == TtrpgPinCategory.LEAGUE) {
                result.add(AtlasPinClusterItem.Single(pin, sx, sy))
                continue
            }
            val bx = floor(sx / cellPx).toInt()
            val by = floor(sy / cellPx).toInt()
            val key = (bx.toLong() shl 32) or (by.toLong() and 0xFFFFFFFFL)
            val list = buckets[key]
            if (list == null) {
                buckets[key] = mutableListOf(pin)
            } else {
                list.add(pin)
            }
        }

        buckets.forEach { (key, list) ->
            if (list.size == 1) {
                val pin = list[0]
                result.add(
                    AtlasPinClusterItem.Single(
                        pin = pin,
                        screenX = imgLeft + (pin.tileX + 0.5f) * tileW,
                        screenY = imgTop + (pin.tileY + 0.5f) * tileH
                    )
                )
            } else {
                var sumX = 0f
                var sumY = 0f
                var lead = list[0]
                for (m in list) {
                    sumX += imgLeft + (m.tileX + 0.5f) * tileW
                    sumY += imgTop + (m.tileY + 0.5f) * tileH
                    if (categoryPriority(m.category) > categoryPriority(lead.category)) {
                        lead = m
                    }
                }
                result.add(
                    AtlasPinClusterItem.Cluster(
                        id = "cluster_$key",
                        members = list,
                        leadPin = lead,
                        screenX = sumX / list.size,
                        screenY = sumY / list.size
                    )
                )
            }
        }
        return result
    }

    private fun categoryPriority(cat: TtrpgPinCategory): Int = when (cat) {
        TtrpgPinCategory.LEAGUE -> 10
        TtrpgPinCategory.GYM -> 9
        TtrpgPinCategory.CITY -> 8
        TtrpgPinCategory.TOWN -> 7
        TtrpgPinCategory.PORT -> 6
        TtrpgPinCategory.DUNGEON -> 5
        TtrpgPinCategory.SHRINE -> 4
        TtrpgPinCategory.CAMP -> 3
        else -> 1
    }
}
