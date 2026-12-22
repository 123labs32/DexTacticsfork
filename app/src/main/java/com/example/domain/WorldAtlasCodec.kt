package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * Portable JSON export/import codec for saved TTRPG World Atlases (`dextactics-atlas-v1`).
 * Uses [GridLayerCodec] so full multi-region maps remain compact and fast to share or back up.
 */
object WorldAtlasCodec {
    private const val FORMAT_VERSION = "dextactics-atlas-v1"

    fun exportWorld(world: TtrpgWorld): String {
        val root = JSONObject()
        root.put("format", FORMAT_VERSION)
        root.put("id", world.id)
        root.put("name", world.name)
        root.put("seed", world.seed)
        root.put("sizePreset", world.sizePreset.name)
        root.put("allowedGenerations", JSONArray(world.allowedGenerations.sorted()))
        root.put("gmNotes", world.gmNotes)
        root.put("createdAt", world.createdAt)
        root.put("updatedAt", world.updatedAt)

        val regionsArr = JSONArray()
        world.regions.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("worldId", r.worldId)
            obj.put("orderIndex", r.orderIndex)
            obj.put("name", r.name)
            obj.put("seed", r.seed)
            obj.put("width", r.width)
            obj.put("height", r.height)
            obj.put("climate", r.climate.name)
            obj.put("minLevel", r.minLevel)
            obj.put("maxLevel", r.maxLevel)
            obj.put("atlasX", r.atlasX.toDouble())
            obj.put("atlasY", r.atlasY.toDouble())
            obj.put("biomes", GridLayerCodec.encode(r.biomes))
            obj.put("elevations", GridLayerCodec.encode(r.elevations))
            obj.put("rivers", GridLayerCodec.encode(r.rivers))
            obj.put("roads", GridLayerCodec.encode(r.roads))
            regionsArr.put(obj)
        }
        root.put("regions", regionsArr)

        val linksArr = JSONArray()
        world.links.forEach { l ->
            linksArr.put(JSONObject().apply {
                put("fromRegionId", l.fromRegionId)
                put("toRegionId", l.toRegionId)
                put("linkType", l.linkType)
            })
        }
        root.put("links", linksArr)

        val pinsArr = JSONArray()
        world.pins.forEach { p ->
            pinsArr.put(JSONObject().apply {
                put("id", p.id)
                put("regionId", p.regionId)
                put("tileX", p.tileX)
                put("tileY", p.tileY)
                put("category", p.category.name)
                put("title", p.title)
                put("specialtyType", p.specialtyType?.apiName ?: "")
                put("recommendedLevel", p.recommendedLevel)
                put("linkedPokemonIds", JSONArray(p.linkedPokemonIds))
                put("note", p.note)
                put("discovered", p.discovered)
            })
        }
        root.put("pins", pinsArr)
        return root.toString(2)
    }

    fun importWorld(jsonText: String): Result<TtrpgWorld> = runCatching {
        val root = JSONObject(jsonText)
        val format = root.optString("format")
        require(format == FORMAT_VERSION) { "Unsupported atlas format: $format" }

        val worldId = root.getString("id")
        val preset = runCatching { RegionSizePreset.valueOf(root.optString("sizePreset", "STANDARD")) }
            .getOrDefault(RegionSizePreset.STANDARD)

        val gensArr = root.optJSONArray("allowedGenerations")
        val gens = buildSet {
            if (gensArr != null) {
                for (i in 0 until gensArr.length()) add(gensArr.getInt(i))
            }
        }.ifEmpty { (1..9).toSet() }

        val regions = mutableListOf<TtrpgRegion>()
        val regionsArr = root.getJSONArray("regions")
        for (i in 0 until regionsArr.length()) {
            val o = regionsArr.getJSONObject(i)
            val w = o.getInt("width")
            val h = o.getInt("height")
            val size = w * h
            regions += TtrpgRegion(
                id = o.getString("id"),
                worldId = o.optString("worldId", worldId),
                orderIndex = o.optInt("orderIndex", i),
                name = o.getString("name"),
                seed = o.getLong("seed"),
                width = w,
                height = h,
                climate = runCatching { RegionClimateBias.valueOf(o.optString("climate", "TEMPERATE")) }
                    .getOrDefault(RegionClimateBias.TEMPERATE),
                minLevel = o.optInt("minLevel", 3),
                maxLevel = o.optInt("maxLevel", 50),
                atlasX = o.optDouble("atlasX", 0.5).toFloat(),
                atlasY = o.optDouble("atlasY", 0.5).toFloat(),
                biomes = GridLayerCodec.decode(o.getString("biomes"), size),
                elevations = GridLayerCodec.decode(o.getString("elevations"), size),
                rivers = GridLayerCodec.decode(o.optString("rivers"), size),
                roads = GridLayerCodec.decode(o.optString("roads"), size)
            )
        }

        val links = mutableListOf<TtrpgRegionLink>()
        val linksArr = root.optJSONArray("links")
        if (linksArr != null) {
            for (i in 0 until linksArr.length()) {
                val o = linksArr.getJSONObject(i)
                links += TtrpgRegionLink(
                    fromRegionId = o.getString("fromRegionId"),
                    toRegionId = o.getString("toRegionId"),
                    linkType = o.optString("linkType", "Sea Lane")
                )
            }
        }

        val pins = mutableListOf<TtrpgPin>()
        val pinsArr = root.optJSONArray("pins")
        if (pinsArr != null) {
            for (i in 0 until pinsArr.length()) {
                val o = pinsArr.getJSONObject(i)
                val pokeArr = o.optJSONArray("linkedPokemonIds")
                val linkedIds = buildList {
                    if (pokeArr != null) {
                        for (j in 0 until pokeArr.length()) add(pokeArr.getInt(j))
                    }
                }
                val category = runCatching { TtrpgPinCategory.valueOf(o.optString("category", "GM_NOTE")) }
                    .getOrDefault(TtrpgPinCategory.GM_NOTE)
                pins += TtrpgPin(
                    id = o.getString("id"),
                    regionId = o.getString("regionId"),
                    tileX = o.getInt("tileX"),
                    tileY = o.getInt("tileY"),
                    category = category,
                    title = o.getString("title"),
                    specialtyType = PokeType.fromApi(o.optString("specialtyType", "")),
                    recommendedLevel = o.optInt("recommendedLevel", 10),
                    linkedPokemonIds = linkedIds,
                    note = o.optString("note", ""),
                    discovered = o.optBoolean("discovered", !category.secretByDefault)
                )
            }
        }

        TtrpgWorld(
            id = worldId,
            name = root.getString("name"),
            seed = root.getLong("seed"),
            sizePreset = preset,
            allowedGenerations = gens,
            gmNotes = root.optString("gmNotes", ""),
            createdAt = root.optLong("createdAt", System.currentTimeMillis()),
            updatedAt = root.optLong("updatedAt", System.currentTimeMillis()),
            regions = regions,
            links = links,
            pins = pins
        )
    }
}
