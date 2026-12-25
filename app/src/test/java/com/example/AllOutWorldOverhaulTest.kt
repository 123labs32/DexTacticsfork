package com.example

import com.example.domain.AtlasMapLayer
import com.example.domain.DungeonGenerator
import com.example.domain.DungeonTheme
import com.example.domain.LayerTileKind
import com.example.domain.MultiLayerMapEngine
import com.example.domain.NaturalWonderEngine
import com.example.domain.RegionClimateBias
import com.example.domain.RegionSizePreset
import com.example.domain.RegionTerrainEnhancer
import com.example.domain.RegionWeather
import com.example.domain.TownDistrictEngine
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldEventsAndBordersEngine
import com.example.domain.WorldSeason
import com.example.domain.WorldTravelPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AllOutWorldOverhaulTest {

    @Test
    fun fjordsVolcanicChainsAndRainShadowProduceRealisticReliefAndMoisture() {
        val w = 64
        val h = 44
        val sea = 0.34f
        val elev = FloatArray(w * h) { i ->
            val x = (i % w) / (w - 1f)
            val y = (i / w) / (h - 1f)
            val ridge = if (x in 0.42f..0.58f) 0.78f else 0.46f
            val edgeDrop = if (x < 0.14f || x > 0.86f || y < 0.14f || y > 0.86f) 0.20f else ridge
            edgeDrop
        }
        val beforeMax = elev.maxOrNull() ?: 0f
        RegionTerrainEnhancer.applyFjordsAndVolcanicChains(
            elev = elev,
            w = w,
            h = h,
            seaLevel = sea,
            climate = RegionClimateBias.VOLCANIC,
            seed = 9001L
        ) { _, _, _, _ -> 0.5f }
        assertTrue(elev.all { it in 0f..1f })
        assertTrue("Volcanic caldera rim should boost peak height", (elev.maxOrNull() ?: 0f) >= beforeMax)

        // Prevailing westerly rain-shadow: west (windward) slope wetter than east (leeward) rain shadow
        val moist = RegionTerrainEnhancer.computeRainShadowMoisture(
            elevSmooth = elev,
            w = w,
            h = h,
            seaLevel = sea,
            climate = RegionClimateBias.TEMPERATE,
            seed = 0L // even bit -> west-to-east prevailing wind
        ) { _, _, _, _ -> 0.5f }
        val windwardAvg = (12..20).map { moist[(h / 2) * w + it] }.average()
        val leewardAvg = (40..48).map { moist[(h / 2) * w + it] }.average()
        assertTrue(
            "Windward side ($windwardAvg) should be wetter than leeward rain shadow ($leewardAvg)",
            windwardAvg > leewardAvg
        )
    }

    @Test
    fun naturalWondersDiscoverValidInBoundsLandmarksPerRegion() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "WonderAtlas",
                regionCount = 3,
                sizePreset = RegionSizePreset.LARGE,
                seed = 202607L
            ),
            allPokemon = emptyList()
        )
        for (r in world.regions) {
            val wonders = NaturalWonderEngine.discoverWonders(r)
            assertTrue("Expected at least 2 natural wonders in ${r.name}", wonders.size >= 2)
            assertTrue("No duplicate wonder kinds in ${r.name}", wonders.map { it.kind }.toSet().size == wonders.size)
            for (wonder in wonders) {
                assertTrue(r.inBounds(wonder.tileX, wonder.tileY))
                assertTrue(wonder.name.isNotBlank() && wonder.lore.isNotBlank())
                assertNotNull(NaturalWonderEngine.wonderAt(wonders, wonder.tileX, wonder.tileY))
            }
        }
    }

    @Test
    fun skyAndUndergroundLayersCoupleToSurfacePeaksLakesAndVolcanoes() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "LayerCouple",
                regionCount = 2,
                sizePreset = RegionSizePreset.STANDARD,
                seed = 42421L
            ),
            allPokemon = emptyList()
        )
        val region = world.regions.first()
        val pins = world.pins.filter { it.regionId == region.id }
        val sky = MultiLayerMapEngine.buildLayer(region, pins, AtlasMapLayer.SKY)
        val und = MultiLayerMapEngine.buildLayer(region, pins, AtlasMapLayer.UNDERGROUND)

        assertTrue(sky.tiles.any { it == LayerTileKind.FLOATING_ISLAND.id })
        assertTrue(sky.tiles.any { it == LayerTileKind.WIND_CURRENT.id })
        assertTrue(und.tiles.any { it == LayerTileKind.CAVERN_FLOOR.id })
        assertTrue(und.tiles.any { it == LayerTileKind.CRYSTAL_VEIN.id })
        assertTrue(sky.portals.size >= 2)
        assertTrue(und.portals.size >= 2)
    }

    @Test
    fun worldEventsFactionBordersAndTravelPlannerWorkEndToEnd() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "LivingWorld",
                regionCount = 2,
                sizePreset = RegionSizePreset.STANDARD,
                seed = 77742L
            ),
            allPokemon = emptyList()
        )
        val region = world.regions.first()
        val pins = world.pins.filter { it.regionId == region.id }

        val events = WorldEventsAndBordersEngine.activeEventsForRegion(
            worldSeed = world.seed,
            region = region,
            pins = pins,
            season = WorldSeason.SPRING,
            dayCount = 4,
            clockHour = 10,
            weather = RegionWeather.STORM
        )
        assertTrue(events.isNotEmpty())
        assertTrue(WorldEventsAndBordersEngine.formatEventCountdown(events.first()).isNotBlank())

        val borders = WorldEventsAndBordersEngine.computeFactionBorders(region, pins, emptyList(), dayCount = 5)
        assertEquals(0, borders.borderSegments.size % 4)
        assertEquals(borders.borderSegments.size / 4, borders.segmentColorArgb.size)

        val clearPlan = WorldTravelPlanner.planRoute(region, region.partyX, region.partyY, region.width / 2, region.height / 2, weather = RegionWeather.CLEAR)
        val stormPlan = WorldTravelPlanner.planRoute(region, region.partyX, region.partyY, region.width / 2, region.height / 2, weather = RegionWeather.STORM)
        if (clearPlan != null && stormPlan != null && clearPlan.tileCount > 0) {
            assertTrue("Storm weather should raise total move cost", stormPlan.totalMoveCost >= clearPlan.totalMoveCost)
            assertTrue("Route should compute positive rations", stormPlan.rationsRequired >= 1)
        }
    }

    @Test
    fun dungeonPuzzleFloorsAlwaysVerifyKeyReachabilityBeforeDoors() {
        for (seed in listOf(1L, 42L, 1234L, 98765L, 555555L)) {
            val floor = DungeonGenerator.generateFloor(
                seed = seed,
                floorNumber = 2,
                isLastFloor = false,
                theme = DungeonTheme.SHRINE,
                bossSpeciesId = 144,
                bossName = "Articuno",
                bossLevel = 60
            )
            assertTrue("Floor for seed=$seed must be connected", DungeonGenerator.isConnected(floor))
            assertTrue(
                "Key pedestal for seed=$seed must be reachable without crossing locked doors",
                DungeonGenerator.verifyKeyReachableBeforeDoor(floor)
            )
        }
    }

    @Test
    fun townPersonalityBargainAndScalingRivalBlueprintsWork() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(worldName = "TownTest", regionCount = 2, seed = 10101L),
            allPokemon = emptyList()
        )
        val region = world.regions.first()
        val pin = world.pins.first { it.regionId == region.id }
        assertTrue(TownDistrictEngine.districtPersonality(pin, world.seed).isNotBlank())

        val normalBargain = TownDistrictEngine.seasonalBargain(WorldSeason.SPRING, isFestival = false)
        val festBargain = TownDistrictEngine.seasonalBargain(WorldSeason.SPRING, isFestival = true)
        assertTrue("Festival discount should beat normal seasonal sale", festBargain.salePrice < normalBargain.salePrice)

        val earlyRival = TownDistrictEngine.buildRivalEncounter(world.seed, region, badgesEarned = 0, allPokemon = emptyList())
        val lateRival = TownDistrictEngine.buildRivalEncounter(world.seed, region, badgesEarned = 6, allPokemon = emptyList())
        assertTrue(lateRival.roster.maxOf { it.level } > earlyRival.roster.maxOf { it.level })
    }
}
