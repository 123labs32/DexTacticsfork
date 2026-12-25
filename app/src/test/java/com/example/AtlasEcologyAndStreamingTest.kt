package com.example

import com.example.domain.ChunkGridMath
import com.example.domain.HabitatZoneEngine
import com.example.domain.PokemonEcologyEngine
import com.example.domain.RegionSizePreset
import com.example.domain.RegionWeather
import com.example.domain.RoamerDomain
import com.example.domain.TimeOfDay
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtlasEcologyAndStreamingTest {

    private fun sampleWorld() = WorldAtlasGenerator.generateWorld(
        config = TtrpgWorldConfig(
            worldName = "EcologyTest",
            regionCount = 1,
            sizePreset = RegionSizePreset.LARGE,
            seed = 424242L
        ),
        allPokemon = emptyList()
    )

    @Test
    fun wildEncounterTablesNeverContainLegendariesOrMythicals() {
        val allowedGens = (1..9).toSet()
        for (biome in TtrpgBiome.entries) {
            for (tod in listOf(TimeOfDay.DAWN, TimeOfDay.DAY, TimeOfDay.DUSK, TimeOfDay.NIGHT)) {
                for (weather in listOf(RegionWeather.CLEAR, RegionWeather.RAIN, RegionWeather.STORM, RegionWeather.SNOW, RegionWeather.SUN)) {
                    val table = PokemonEcologyEngine.buildEncounterTable(
                        allPokemon = emptyList(),
                        biome = biome,
                        regionMinLevel = 5,
                        regionMaxLevel = 70,
                        tileDifficulty = 0.85f,
                        allowedGens = allowedGens,
                        seed = biome.ordinal * 97L + tod.ordinal * 31L + weather.ordinal,
                        timeOfDay = tod,
                        weather = weather
                    )
                    assertTrue("Encounter table should not be empty for $biome", table.isNotEmpty())
                    val bad = table.filter { it.pokemonId in PokemonEcologyEngine.legendaryAndMythicalIds }
                    assertTrue("Wild table for $biome leaked legendary/mythical: $bad", bad.isEmpty())
                    assertTrue("No 'Secret' legendary slot allowed on wild tile", table.none { it.rarityLabel == "Secret" })
                }
            }
        }
    }

    @Test
    fun habitatZonesShareCoreSpeciesAndExcludeLegendaries() {
        val world = sampleWorld()
        val region = world.regions.first()
        val ecology = HabitatZoneEngine.build(region, emptyList(), world.allowedGenerations)

        assertTrue("Expected multiple named zones", ecology.zones.size >= 6)
        assertTrue("Boundary segments should be packed in groups of 4", ecology.boundarySegments.isNotEmpty() && ecology.boundarySegments.size % 4 == 0)

        // Verify zero legendaries inside any zone roster
        ecology.zones.forEach { z ->
            val leaked = z.allSpeciesIds.intersect(PokemonEcologyEngine.legendaryAndMythicalIds)
            assertTrue("Zone ${z.name} leaked legendaries: $leaked", leaked.isEmpty())
            assertTrue("Zone ${z.name} should have common species", z.commonRoster.isNotEmpty())
        }

        // Verify two interior tiles in the same zone share identical core species IDs
        val bigZone = ecology.zones.first { it.tileCount >= 6 }
        val members = mutableListOf<Pair<Int, Int>>()
        for (y in 0 until region.height) {
            for (x in 0 until region.width) {
                if (ecology.zoneIdAt(x, y) == bigZone.id) members.add(x to y)
            }
        }
        val (x1, y1) = members.first()
        val (x2, y2) = members.last()
        val t1 = PokemonEcologyEngine.buildZoneEncounterTable(
            zone = bigZone,
            borderNeighbor = null,
            regionMinLevel = region.minLevel,
            regionMaxLevel = region.maxLevel,
            tileDifficulty = 0.25f
        )
        val t2 = PokemonEcologyEngine.buildZoneEncounterTable(
            zone = bigZone,
            borderNeighbor = null,
            regionMinLevel = region.minLevel,
            regionMaxLevel = region.maxLevel,
            tileDifficulty = 0.65f
        )
        val tHigh = PokemonEcologyEngine.buildZoneEncounterTable(
            zone = bigZone,
            borderNeighbor = null,
            regionMinLevel = region.minLevel,
            regionMaxLevel = region.maxLevel,
            tileDifficulty = 0.75f
        )
        val coreIds = t1.map { it.pokemonId }.toSet()
        assertEquals(coreIds, t2.map { it.pokemonId }.toSet())
        assertTrue("High-difficulty tiles keep all core zone species", tHigh.map { it.pokemonId }.toSet().containsAll(coreIds))
        assertTrue("Zone coordinates verified", ecology.zoneAt(x1, y1)?.id == ecology.zoneAt(x2, y2)?.id)
    }

    @Test
    fun roamingLegendariesRespectDomainsWeatherAffinitiesAndAlerts() {
        val world = sampleWorld()
        val region = world.regions.first()
        val ecology = HabitatZoneEngine.build(region, emptyList(), world.allowedGenerations)

        val roamers = WorldSimulationEngine.computeRoamers(
            world = world,
            region = region,
            clockHour = 10,
            animPhase = 0.25f,
            allPokemon = emptyList(),
            activeWeather = RegionWeather.STORM,
            ecologyMap = ecology
        )
        assertTrue("Expected at least 1 roamer", roamers.isNotEmpty())
        assertEquals("Roamers must be unique species", roamers.size, roamers.map { it.speciesId }.toSet().size)
        roamers.forEach { r ->
            assertTrue("Roamer ${r.displayName} should have >= 2 waypoints", r.pathWaypoints.size >= 2)
            assertTrue("Roamer should stay within region bounds", r.curX in 0f..region.width.toFloat() && r.curY in 0f..region.height.toFloat())
            assertTrue("Roamer should have non-blank zone name", r.zoneName.isNotBlank())
        }

        // Verify authentic profiles have distinct domains/speeds/affinities
        val raikou = WorldSimulationEngine.profileForRoamer(243, emptyList())
        val suicune = WorldSimulationEngine.profileForRoamer(245, emptyList())
        val articuno = WorldSimulationEngine.profileForRoamer(144, emptyList())
        assertEquals(RoamerDomain.LAND, raikou.domain)
        assertEquals(RoamerDomain.WATER, suicune.domain)
        assertEquals(RoamerDomain.HIGHLAND, articuno.domain)
        assertTrue(raikou.speedMultiplier > articuno.speedMultiplier)
        assertTrue(RegionWeather.STORM in raikou.preferredWeathers)
        assertTrue(RegionWeather.SNOW in articuno.preferredWeathers)

        // Alert triggers when party is near a roamer
        val target = roamers.first()
        val alerts = WorldSimulationEngine.computeRoamerAlerts(roamers, target.tileX, target.tileY)
        assertNotNull(alerts.firstOrNull { it.roamerId == target.id })
        assertTrue(alerts.first { it.roamerId == target.id }.reason.contains("Nearby"))
    }

    @Test
    fun chunkGridCoversFullRegionWithoutGapsOnAllSizes() {
        val presets = listOf(36 to 24, 56 to 36, 84 to 60)
        for ((w, h) in presets) {
            val chunks = ChunkGridMath.visibleChunks(
                regionWidth = w,
                regionHeight = h,
                chunkTiles = 16,
                normLeft = 0f,
                normTop = 0f,
                normRight = 1f,
                normBottom = 1f,
                prefetchRing = 0
            )
            val covered = BooleanArray(w * h)
            chunks.forEach { cc ->
                val b = ChunkGridMath.chunkBounds(cc, w, h, 16)
                for (y in b.startY until b.endY) {
                    for (x in b.startX until b.endX) {
                        assertFalse("Tile ($x,$y) covered twice in ${w}x$h", covered[y * w + x])
                        covered[y * w + x] = true
                    }
                }
            }
            val missing = covered.count { !it }
            assertEquals("Expected zero missing tiles on ${w}x$h", 0, missing)
        }
    }
}
