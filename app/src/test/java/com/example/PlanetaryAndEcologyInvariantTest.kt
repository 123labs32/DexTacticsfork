package com.example

import com.example.domain.EcologicalTier
import com.example.domain.EtymologyStyle
import com.example.domain.HabitatZoneEngine
import com.example.domain.PlanetBlobCodec
import com.example.domain.PlanetaryAtlas
import com.example.domain.PlanetarySettings
import com.example.domain.PlanetaryWorldEngine
import com.example.domain.PokeType
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSummary
import com.example.domain.PokemonTaxonomy
import com.example.domain.RegenerationRemapEngine
import com.example.domain.RemapUserPin
import com.example.domain.TtrpgBiome
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.ArrayDeque

class PlanetaryAndEcologyInvariantTest {

    private fun sampleBalancedDex(): List<PokemonSummary> = listOf(
        PokemonSummary(10, "caterpie", "Caterpie", listOf(PokeType.BUG), bst = 195),
        PokemonSummary(16, "pidgey", "Pidgey", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 251),
        PokemonSummary(17, "pidgeotto", "Pidgeotto", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 349),
        PokemonSummary(18, "pidgeot", "Pidgeot", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 479),
        PokemonSummary(19, "rattata", "Rattata", listOf(PokeType.NORMAL), bst = 253),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(37, "vulpix", "Vulpix", listOf(PokeType.FIRE), bst = 299),
        PokemonSummary(43, "oddish", "Oddish", listOf(PokeType.GRASS, PokeType.POISON), bst = 320),
        PokemonSummary(58, "growlithe", "Growlithe", listOf(PokeType.FIRE), bst = 350),
        PokemonSummary(60, "poliwag", "Poliwag", listOf(PokeType.WATER), bst = 300),
        PokemonSummary(63, "abra", "Abra", listOf(PokeType.PSYCHIC), bst = 310),
        PokemonSummary(72, "tentacool", "Tentacool", listOf(PokeType.WATER, PokeType.POISON), bst = 335),
        PokemonSummary(74, "geodude", "Geodude", listOf(PokeType.ROCK, PokeType.GROUND), bst = 300),
        PokemonSummary(81, "magnemite", "Magnemite", listOf(PokeType.ELECTRIC, PokeType.STEEL), bst = 325),
        PokemonSummary(92, "gastly", "Gastly", listOf(PokeType.GHOST, PokeType.POISON), bst = 310),
        PokemonSummary(129, "magikarp", "Magikarp", listOf(PokeType.WATER), bst = 200),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535),
        PokemonSummary(133, "eevee", "Eevee", listOf(PokeType.NORMAL), bst = 325),
        PokemonSummary(144, "articuno", "Articuno", listOf(PokeType.ICE, PokeType.FLYING), bst = 580),
        PokemonSummary(147, "dratini", "Dratini", listOf(PokeType.DRAGON), bst = 300),
        PokemonSummary(150, "mewtwo", "Mewtwo", listOf(PokeType.PSYCHIC), bst = 680),
        PokemonSummary(172, "pichu", "Pichu", listOf(PokeType.ELECTRIC), bst = 205),
        PokemonSummary(179, "mareep", "Mareep", listOf(PokeType.ELECTRIC), bst = 280),
        PokemonSummary(197, "umbreon", "Umbreon", listOf(PokeType.DARK), bst = 525),
        PokemonSummary(220, "swinub", "Swinub", listOf(PokeType.ICE, PokeType.GROUND), bst = 250),
        PokemonSummary(248, "tyranitar", "Tyranitar", listOf(PokeType.ROCK, PokeType.DARK), bst = 600),
        PokemonSummary(280, "ralts", "Ralts", listOf(PokeType.PSYCHIC, PokeType.FAIRY), bst = 198),
        PokemonSummary(304, "aron", "Aron", listOf(PokeType.STEEL, PokeType.ROCK), bst = 330),
        PokemonSummary(328, "trapinch", "Trapinch", listOf(PokeType.GROUND), bst = 290),
        PokemonSummary(359, "absol", "Absol", listOf(PokeType.DARK), bst = 465),
        PokemonSummary(443, "gible", "Gible", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 300),
        PokemonSummary(444, "gabite", "Gabite", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 410),
        PokemonSummary(445, "garchomp", "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 600),
        PokemonSummary(447, "riolu", "Riolu", listOf(PokeType.FIGHTING), bst = 285),
        PokemonSummary(448, "lucario", "Lucario", listOf(PokeType.FIGHTING, PokeType.STEEL), bst = 525),
        PokemonSummary(551, "sandile", "Sandile", listOf(PokeType.GROUND, PokeType.DARK), bst = 292),
        PokemonSummary(607, "litwick", "Litwick", listOf(PokeType.GHOST, PokeType.FIRE), bst = 275),
        PokemonSummary(679, "honedge", "Honedge", listOf(PokeType.STEEL, PokeType.GHOST), bst = 325),
        PokemonSummary(742, "cutiefly", "Cutiefly", listOf(PokeType.BUG, PokeType.FAIRY), bst = 304),
        PokemonSummary(793, "nihilego", "Nihilego", listOf(PokeType.ROCK, PokeType.POISON), bst = 570),
        PokemonSummary(821, "rookidee", "Rookidee", listOf(PokeType.FLYING), bst = 245),
        PokemonSummary(957, "tinkatink", "Tinkatink", listOf(PokeType.FAIRY, PokeType.STEEL), bst = 297),
        PokemonSummary(987, "flutter-mane", "Flutter Mane", listOf(PokeType.GHOST, PokeType.FAIRY), bst = 570),
        PokemonSummary(1002, "chien-pao", "Chien-Pao", listOf(PokeType.DARK, PokeType.ICE), bst = 570),
        PokemonSummary(1007, "koraidon", "Koraidon", listOf(PokeType.FIGHTING, PokeType.DRAGON), bst = 670)
    )

    private fun assertAllRegionsReachable(atlas: PlanetaryAtlas) {
        if (atlas.regions.size <= 1) return
        val adj = HashMap<Short, MutableList<Short>>()
        atlas.regions.forEach { adj[it.regionId] = mutableListOf() }
        atlas.links.forEach { link ->
            adj[link.fromRegionId]?.add(link.toRegionId)
            adj[link.toRegionId]?.add(link.fromRegionId)
        }
        val visited = HashSet<Short>()
        val queue = ArrayDeque<Short>()
        val start = atlas.regions.first().regionId
        visited.add(start)
        queue.add(start)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            adj[cur]?.forEach { nxt ->
                if (visited.add(nxt)) queue.add(nxt)
            }
        }
        assertEquals(
            "BFS over atlas.links must reach every region (visited=${visited.size}, total=${atlas.regions.size})",
            atlas.regions.size,
            visited.size
        )
    }

    // -------------------------------------------------------------------------
    // 1. ZERO UNCLAIMED LAND CELLS across 50 seeds x sea levels (10%, 50%, 85%) + polar ice
    // -------------------------------------------------------------------------
    @Test
    fun zeroUnclaimedLandCellsAcross50SeedsAndSeaLevelsAndPolarIce() {
        val seaLevels = floatArrayOf(0.10f, 0.50f, 0.85f)
        for (seedIdx in 0 until 50) {
            val seed = 10_000L + seedIdx * 7919L
            for (sea in seaLevels) {
                val atlas = PlanetaryWorldEngine.generate(
                    PlanetarySettings(
                        seed = seed,
                        width = 64,
                        height = 32,
                        seaLevel = sea,
                        polarIceWorld = (seedIdx % 5 == 0)
                    )
                )
                assertEquals(
                    "unclaimedLandCells must be 0 for seed=$seed sea=$sea",
                    0,
                    atlas.unclaimedLandCells
                )
                for (i in atlas.elevation.indices) {
                    val isLand = atlas.elevation[i] >= sea
                    if (isLand) {
                        assertTrue(
                            "Every land cell must have regionId > 0 (seed=$seed sea=$sea idx=$i)",
                            atlas.regionIdMap[i] > 0
                        )
                    } else {
                        assertEquals(
                            "Ocean cell must have regionId == 0 (seed=$seed sea=$sea idx=$i)",
                            0.toShort(),
                            atlas.regionIdMap[i]
                        )
                    }
                }
                assertAllRegionsReachable(atlas)
            }
        }
    }

    // -------------------------------------------------------------------------
    // 2. ANTIMERIDIAN-SPANNING LANDMASS connects into ONE region
    // -------------------------------------------------------------------------
    @Test
    fun antimeridianSpanningLandmassConnectsIntoSingleRegion() {
        val w = 64
        val h = 32
        val sea = 0.50f
        val elev = FloatArray(w * h) { 0.2f }
        // Paint a single compact landmass wrapping across x=60..63 and x=0..3
        for (y in 12..18) {
            for (dx in -4..3) {
                val x = ((dx % w) + w) % w
                elev[y * w + x] = 0.78f
            }
        }
        val atlas = PlanetaryWorldEngine.generate(
            PlanetarySettings(seed = 42L, width = w, height = h, seaLevel = sea, splitSuperContinents = false),
            customElevOverride = elev
        )
        assertEquals(0, atlas.unclaimedLandCells)
        val leftId = atlas.regionIdAt(1, 15)
        val rightId = atlas.regionIdAt(w - 2, 15)
        assertTrue("Expected land on both sides of antimeridian", leftId > 0 && rightId > 0)
        assertEquals("Antimeridian-spanning landmass must share one regionId", leftId, rightId)
        assertEquals(1, atlas.regions.size)
    }

    // -------------------------------------------------------------------------
    // 3. ANCHOR POINT strictly inside its own region (including C-shape & ring!)
    // -------------------------------------------------------------------------
    @Test
    fun labelAnchorAlwaysInsideOwnRegionForCShapeAndRing() {
        val w = 64
        val h = 32
        val sea = 0.50f

        // Test C-shaped continent where naive centroid falls inside the interior bay ocean
        val cElev = FloatArray(w * h) { 0.2f }
        for (y in 6..24) {
            for (x in 18..24) cElev[y * w + x] = 0.8f // left spine
        }
        for (y in 6..10) {
            for (x in 18..40) cElev[y * w + x] = 0.8f // top arm
        }
        for (y in 20..24) {
            for (x in 18..40) cElev[y * w + x] = 0.8f // bottom arm
        }
        val cAtlas = PlanetaryWorldEngine.generate(
            PlanetarySettings(seed = 77L, width = w, height = h, seaLevel = sea, splitSuperContinents = false),
            customElevOverride = cElev
        )
        assertTrue(cAtlas.regions.isNotEmpty())
        cAtlas.regions.forEach { region ->
            assertEquals(
                "C-shape anchor cell (${region.anchorX},${region.anchorY}) must belong to region ${region.regionId}",
                region.regionId,
                cAtlas.regionIdAt(region.anchorX, region.anchorY)
            )
            assertEquals(
                "C-shape anchorCoord must resolve to region ${region.regionId}",
                region.regionId,
                cAtlas.regionIdAtCoord(region.anchorCoord.latDeg, region.anchorCoord.lonDeg)
            )
        }

        // Test hollow Ring / Atoll where centroid is dead center in the lagoon
        val ringElev = FloatArray(w * h) { 0.2f }
        for (y in 4 until h - 4) {
            for (x in 14..48) {
                val dx = (x - 31).toDouble()
                val dy = (y - 16).toDouble()
                val dist = Math.hypot(dx, dy)
                if (dist in 6.5..10.5) ringElev[y * w + x] = 0.8f
            }
        }
        val ringAtlas = PlanetaryWorldEngine.generate(
            PlanetarySettings(seed = 88L, width = w, height = h, seaLevel = sea, splitSuperContinents = false),
            customElevOverride = ringElev
        )
        assertTrue(ringAtlas.regions.isNotEmpty())
        ringAtlas.regions.forEach { region ->
            assertEquals(
                "Ring anchor cell must belong to region ${region.regionId}",
                region.regionId,
                ringAtlas.regionIdAt(region.anchorX, region.anchorY)
            )
        }
    }

    // -------------------------------------------------------------------------
    // 4. DETERMINISM: same seed + settings => identical regions, borders, ports
    // -------------------------------------------------------------------------
    @Test
    fun generationIsStrictlyDeterministic() {
        val settings = PlanetarySettings(
            seed = 90210L,
            width = 64,
            height = 32,
            seaLevel = 0.48f,
            continentCount = 4,
            etymologyStyle = EtymologyStyle.MARITIME
        )
        val a = PlanetaryWorldEngine.generate(settings)
        val b = PlanetaryWorldEngine.generate(settings)
        assertArrayEquals(a.regionIdMap, b.regionIdMap)
        assertEquals(a.regions.size, b.regions.size)
        assertEquals(a.regions.map { it.name }, b.regions.map { it.name })
        assertEquals(a.regions.map { it.port }, b.regions.map { it.port })
        assertEquals(a.links.size, b.links.size)
    }

    // -------------------------------------------------------------------------
    // 5. SCATTERED ISLETS cluster into archipelagos instead of 1-to-1 explosion
    // -------------------------------------------------------------------------
    @Test
    fun scatteredSmallIsletsClusterWithoutExplodingRegionCount() {
        val w = 64
        val h = 32
        val elev = FloatArray(w * h) { 0.15f }
        // Place 18 tiny 1-cell islets across the ocean in a couple of neighborhoods
        var placed = 0
        for (ry in 0 until 3) {
            for (rx in 0 until 6) {
                val x = 10 + rx * 4 + (if (rx >= 3) 14 else 0)
                val y = 10 + ry * 3
                elev[y * w + x] = 0.72f
                placed++
            }
        }
        assertEquals(18, placed)
        val atlas = PlanetaryWorldEngine.generate(
            PlanetarySettings(seed = 555L, width = w, height = h, seaLevel = 0.50f, splitSuperContinents = false),
            customElevOverride = elev
        )
        assertEquals(0, atlas.unclaimedLandCells)
        assertTrue(
            "18 scattered 1-cell islets must cluster far below 18 regions (actual=${atlas.regions.size})",
            atlas.regions.size in 1..6
        )
        assertAllRegionsReachable(atlas)
    }

    // -------------------------------------------------------------------------
    // 6. LOSSLESS RLE ShortArray & BitSet fog codecs
    // -------------------------------------------------------------------------
    @Test
    fun planetBlobCodecsRoundTripLosslessly() {
        val atlas = PlanetaryWorldEngine.generate(PlanetarySettings(seed = 1337L, width = 64, height = 32))
        val encodedMap = PlanetBlobCodec.encodeRegionMapRle(atlas.regionIdMap)
        val decodedMap = PlanetBlobCodec.decodeRegionMapRle(encodedMap)
        assertArrayEquals(atlas.regionIdMap, decodedMap)
        assertTrue("RLE BLOB should compress significantly vs raw ShortArray", encodedMap.size < atlas.regionIdMap.size * 2)

        val fog = ByteArray(64 * 32) { idx -> if (idx % 7 == 0 || idx in 400..480) 1 else 0 }
        val encodedFog = PlanetBlobCodec.encodeFogBitset(fog)
        val decodedFog = PlanetBlobCodec.decodeFogBitset(encodedFog)
        assertArrayEquals(fog, decodedFog)
        assertTrue("BitSet fog BLOB should be ~8x smaller", encodedFog.size <= (fog.size + 7) / 8 + 4)
    }

    // -------------------------------------------------------------------------
    // 7. SAFE REGENERATION REMAP flags unmappable pins & maps overlapping pins
    // -------------------------------------------------------------------------
    @Test
    fun regenerationRemapMapsOverlappingPinsAndFlagsUnmappable() {
        val w = 32
        val h = 16
        val oldMap = ShortArray(w * h)
        val newMap = ShortArray(w * h)
        // Region 1 stays on left half; Region 2 vanishes completely into ocean
        for (y in 4..10) {
            for (x in 4..10) {
                oldMap[y * w + x] = 1
                newMap[y * w + x] = 7
            }
            for (x in 22..26) {
                oldMap[y * w + x] = 2
            }
        }
        val overlappingPin = RemapUserPin(
            id = "p1",
            title = "Home Gym",
            latDeg = PlanetaryWorldEngine.cellLatDeg(7, h),
            lonDeg = PlanetaryWorldEngine.cellLonDeg(7, w),
            oldRegionId = 1
        )
        val lostPin = RemapUserPin(
            id = "p2",
            title = "Sunken Tower",
            latDeg = PlanetaryWorldEngine.cellLatDeg(7, h),
            lonDeg = PlanetaryWorldEngine.cellLonDeg(24, w),
            oldRegionId = 2
        )
        val preview = RegenerationRemapEngine.previewRemap(oldMap, newMap, w, h, listOf(overlappingPin, lostPin))
        assertEquals(7.toShort(), preview.regionIdMapping[1])
        assertEquals(1, preview.remappedPins.size)
        assertEquals(7.toShort(), preview.remappedPins.first().second)
        assertEquals(1, preview.unmappablePins.size)
        assertEquals("p2", preview.unmappablePins.first().id)
        assertTrue(preview.requiresUserConfirmation)
    }

    // -------------------------------------------------------------------------
    // 8. AAA POKÉMON PLACEMENT & ECOLOGY INVARIANTS
    // -------------------------------------------------------------------------
    @Test
    fun aaaEcologyBlocksRestrictedSpeciesAndEarlyPseudosAndDedupesFamilies() {
        val dex = sampleBalancedDex()
        val forbiddenIds = setOf(144, 150, 793, 987, 1002, 1007) // Sub-Legend, Box, UB, Paradox
        val earlyPseudos = setOf(248, 445)

        val table = PokemonEcologyEngine.buildEncounterTable(
            allPokemon = dex,
            biome = TtrpgBiome.GRASSLAND,
            regionMinLevel = 3,
            regionMaxLevel = 12,
            tileDifficulty = 0.05f,
            allowedGens = (1..9).toSet(),
            seed = 2026L
        )
        assertTrue("Starter route encounter table must not be empty", table.isNotEmpty())
        val ids = table.map { it.pokemonId }.toSet()
        forbiddenIds.forEach { badId ->
            assertFalse("Restricted ID $badId must NEVER spawn on wild route", badId in ids)
        }
        earlyPseudos.forEach { pId ->
            assertFalse("Final pseudo $pId must NEVER spawn on starter route", pId in ids)
        }

        // Verify zero duplicate evolution families in the same table
        val familyRoots = table.map { slot ->
            PokemonTaxonomy.classify(
                PokemonSummary(slot.pokemonId, slot.displayName.lowercase(), slot.displayName, slot.types)
            ).familyRoot
        }
        assertEquals(
            "Encounter table must contain at most 1 species per evolution family",
            familyRoots.size,
            familyRoots.toSet().size
        )

        // Verify uncached bst == 0 species get safe non-zero estimated BST
        val uncachedGarchomp = PokemonSummary(445, "garchomp", "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 0)
        assertEquals(600, PokemonTaxonomy.estimateBst(uncachedGarchomp))
        assertEquals(EcologicalTier.PSEUDO_APEX, PokemonTaxonomy.classify(uncachedGarchomp).tier)

        // Verify safe display names (never "Roaming #...")
        assertEquals("Chien-Pao", PokemonTaxonomy.curatedName(1002, "Roaming #1002"))
        assertNotEquals("Roaming #150", PokemonTaxonomy.curatedName(150, null))

        // Verify pack encounter scaling returns 1..3 coherent encounters
        val pack = PokemonEcologyEngine.rollPackEncounter(table, "Grassland", tileDifficulty = 0.25f, seed = 99L)
        assertTrue("Pack encounter must contain 1..3 members", pack.size in 1..3)

        // Verify HabitatZoneEngine builds deduplicated zone rosters across biomes
        val world = com.example.domain.WorldAtlasGenerator.generateWorld(
            com.example.domain.TtrpgWorldConfig(
                worldName = "Invariant World",
                seed = 404L,
                allowedGenerations = (1..9).toSet()
            ),
            dex
        )
        val region = world.regions.first()
        val zones = HabitatZoneEngine.build(
            region = region,
            allPokemon = dex,
            allowedGens = (1..9).toSet()
        )
        assertTrue(zones.zones.isNotEmpty())
        zones.zones.forEach { z ->
            val allZ = z.commonRoster + z.uncommonRoster + z.rareRoster
            allZ.forEach { p ->
                assertFalse("HabitatZone must exclude restricted ID ${p.id}", p.id in forbiddenIds)
            }
            val zFams = allZ.map { PokemonTaxonomy.classify(it).familyRoot }
            assertEquals("HabitatZone ${z.id} must dedupe evolution families", zFams.size, zFams.toSet().size)
        }
    }
}
