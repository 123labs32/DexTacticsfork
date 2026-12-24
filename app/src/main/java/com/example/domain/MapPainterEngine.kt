package com.example.domain

/**
 * Pure Kotlin (zero Android imports) In-App GM Map Painter Engine.
 *
 * Supports:
 * - Raise / Lower land elevation
 * - Biome brush
 * - River, Road, Bridge carving
 * - Fog reveal / conceal brush
 * - Full Undo / Redo command stack
 * - Dirty 16×16 chunk coordinate tracking for instant re-rasterization
 * - Compact RLE persistence into Room v14 `region_painter_overrides`
 */
enum class MapPaintTool(val label: String, val code: String) {
    RAISE_LAND("Raise", "ELV+"),
    LOWER_LAND("Lower", "ELV-"),
    BIOME("Biome", "BIO"),
    RIVER("River", "RIV"),
    ROAD("Road", "RD"),
    BRIDGE("Bridge", "BRG"),
    FOG_CLEAR("Clear Fog", "FOG-"),
    FOG_HIDE("Hide Fog", "FOG+")
}

data class PaintDeltaTile(
    val index: Int,
    val prevElev: Int,
    val nextElev: Int,
    val prevBiome: Byte,
    val nextBiome: Byte,
    val prevRiver: Byte,
    val nextRiver: Byte,
    val prevRoad: Byte,
    val nextRoad: Byte,
    val prevExplored: Boolean,
    val nextExplored: Boolean
)

data class PaintStroke(
    val tool: MapPaintTool,
    val tiles: List<PaintDeltaTile>,
    val dirtyChunks: Set<Long>
)

class MapPainterSession(
    val width: Int,
    val height: Int,
    val maxHistory: Int = 40
) {
    private val undoStack = ArrayDeque<PaintStroke>()
    private val redoStack = ArrayDeque<PaintStroke>()

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
    val undoCount: Int get() = undoStack.size
    val redoCount: Int get() = redoStack.size

    /**
     * Applies a circular brush stroke directly to the given mutable region arrays.
     * Returns the dirty 16×16 chunk keys (packed as (chunkX shl 32) or chunkY).
     */
    fun applyStroke(
        region: TtrpgRegion,
        centerX: Int,
        centerY: Int,
        radius: Int,
        tool: MapPaintTool,
        paintBiome: TtrpgBiome = TtrpgBiome.GRASSLAND
    ): Set<Long> {
        val deltas = mutableListOf<PaintDeltaTile>()
        val dirty = mutableSetOf<Long>()
        val r = radius.coerceIn(0, 3)

        for (dy in -r..r) {
            for (dx in -r..r) {
                if (dx * dx + dy * dy > r * r + 1) continue
                val tx = centerX + dx
                val ty = centerY + dy
                if (!region.inBounds(tx, ty)) continue
                val idx = ty * region.width + tx
                val prevElev = region.elevations[idx].toInt() and 0xFF
                val prevBiome = region.biomes[idx]
                val prevRiver = region.rivers[idx]
                val prevRoad = region.roads[idx]
                val prevExp = region.fogOfWar[idx].toInt() != 0

                var nextElev = prevElev
                var nextBiome = prevBiome
                var nextRiver = prevRiver
                var nextRoad = prevRoad
                var nextExp = prevExp

                when (tool) {
                    MapPaintTool.RAISE_LAND -> {
                        nextElev = (prevElev + 18).coerceAtMost(255)
                        if (nextElev >= 96 && TtrpgBiome.fromId(prevBiome).isWater) {
                            nextBiome = TtrpgBiome.BEACH_COAST.id
                        }
                    }
                    MapPaintTool.LOWER_LAND -> {
                        nextElev = (prevElev - 18).coerceAtLeast(0)
                        if (nextElev < 80) {
                            nextBiome = TtrpgBiome.DEEP_OCEAN.id
                            nextRiver = 0
                        }
                    }
                    MapPaintTool.BIOME -> {
                        nextBiome = paintBiome.id
                        if (!paintBiome.isWater && prevElev < 90) nextElev = 104
                    }
                    MapPaintTool.RIVER -> {
                        nextRiver = if ((prevRiver.toInt() and 0xFF) >= 2) 2 else 1
                    }
                    MapPaintTool.ROAD -> {
                        nextRoad = if (TtrpgBiome.fromId(prevBiome).isWater || prevRiver.toInt() > 0) 2 else 1
                    }
                    MapPaintTool.BRIDGE -> {
                        nextRoad = 2
                    }
                    MapPaintTool.FOG_CLEAR -> {
                        nextExp = true
                    }
                    MapPaintTool.FOG_HIDE -> {
                        nextExp = false
                    }
                }

                if (nextElev != prevElev || nextBiome != prevBiome || nextRiver != prevRiver ||
                    nextRoad != prevRoad || nextExp != prevExp
                ) {
                    region.elevations[idx] = nextElev.coerceIn(0, 255).toByte()
                    region.biomes[idx] = nextBiome
                    region.rivers[idx] = nextRiver
                    region.roads[idx] = nextRoad
                    region.fogOfWar[idx] = if (nextExp) 1 else 0
                    deltas.add(
                        PaintDeltaTile(
                            index = idx,
                            prevElev = prevElev, nextElev = nextElev,
                            prevBiome = prevBiome, nextBiome = nextBiome,
                            prevRiver = prevRiver, nextRiver = nextRiver,
                            prevRoad = prevRoad, nextRoad = nextRoad,
                            prevExplored = prevExp, nextExplored = nextExp
                        )
                    )
                    val cx = tx / 16
                    val cy = ty / 16
                    dirty.add(packChunk(cx, cy))
                }
            }
        }

        if (deltas.isNotEmpty()) {
            undoStack.addLast(PaintStroke(tool, deltas, dirty))
            while (undoStack.size > maxHistory) undoStack.removeFirst()
            redoStack.clear()
        }
        return dirty
    }

    fun undo(region: TtrpgRegion): Set<Long> {
        val stroke = undoStack.removeLastOrNull() ?: return emptySet()
        for (i in stroke.tiles.indices.reversed()) {
            val d = stroke.tiles[i]
            region.elevations[d.index] = d.prevElev.coerceIn(0, 255).toByte()
            region.biomes[d.index] = d.prevBiome
            region.rivers[d.index] = d.prevRiver
            region.roads[d.index] = d.prevRoad
            region.fogOfWar[d.index] = if (d.prevExplored) 1 else 0
        }
        redoStack.addLast(stroke)
        return stroke.dirtyChunks
    }

    fun redo(region: TtrpgRegion): Set<Long> {
        val stroke = redoStack.removeLastOrNull() ?: return emptySet()
        for (d in stroke.tiles) {
            region.elevations[d.index] = d.nextElev.coerceIn(0, 255).toByte()
            region.biomes[d.index] = d.nextBiome
            region.rivers[d.index] = d.nextRiver
            region.roads[d.index] = d.nextRoad
            region.fogOfWar[d.index] = if (d.nextExplored) 1 else 0
        }
        undoStack.addLast(stroke)
        return stroke.dirtyChunks
    }

    companion object {
        fun packChunk(cx: Int, cy: Int): Long = (cx.toLong() shl 32) or (cy.toLong() and 0xFFFFFFFFL)

        /** Encodes a ByteArray with lightweight run-length encoding ("val:count,..."). */
        fun encodeRle(data: ByteArray): String {
            if (data.isEmpty()) return ""
            val sb = StringBuilder()
            var cur = data[0]
            var count = 1
            for (i in 1 until data.size) {
                if (data[i] == cur) {
                    count++
                } else {
                    if (sb.isNotEmpty()) sb.append(',')
                    sb.append(cur.toInt()).append(':').append(count)
                    cur = data[i]
                    count = 1
                }
            }
            if (sb.isNotEmpty()) sb.append(',')
            sb.append(cur.toInt()).append(':').append(count)
            return sb.toString()
        }

        /** Decodes RLE string produced by [encodeRle]. */
        fun decodeRle(encoded: String, expectedSize: Int): ByteArray? {
            if (encoded.isBlank()) return null
            val out = ByteArray(expectedSize)
            var pos = 0
            val parts = encoded.split(',')
            for (part in parts) {
                val colon = part.indexOf(':')
                if (colon <= 0) return null
                val v = part.substring(0, colon).toIntOrNull() ?: return null
                val count = part.substring(colon + 1).toIntOrNull() ?: return null
                val b = v.toByte()
                val end = (pos + count).coerceAtMost(expectedSize)
                while (pos < end) {
                    out[pos++] = b
                }
            }
            return out
        }

        fun exportOverride(region: TtrpgRegion, revision: Int): RegionPainterOverrideModel {
            return RegionPainterOverrideModel(
                regionId = region.id,
                elevDeltaRle = encodeRle(region.elevations),
                biomeOverrideRle = encodeRle(region.biomes),
                roadMaskRle = encodeRle(region.roads),
                riverMaskRle = encodeRle(region.rivers),
                revision = revision
            )
        }

        fun applyOverride(region: TtrpgRegion, override: RegionPainterOverrideModel): Boolean {
            val total = region.width * region.height
            var applied = false
            decodeRle(override.elevDeltaRle, total)?.let { elevB ->
                elevB.copyInto(region.elevations)
                applied = true
            }
            decodeRle(override.biomeOverrideRle, total)?.let { bioB ->
                bioB.copyInto(region.biomes)
                applied = true
            }
            decodeRle(override.roadMaskRle, total)?.let { rdB ->
                rdB.copyInto(region.roads)
                applied = true
            }
            decodeRle(override.riverMaskRle, total)?.let { rivB ->
                rivB.copyInto(region.rivers)
                applied = true
            }
            return applied
        }
    }
}
