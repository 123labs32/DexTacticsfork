package com.example

import com.example.domain.HabitatThinker
import com.example.domain.HabitatZoneEngine
import com.example.domain.LegendaryPantheonEngine
import com.example.domain.PokeType
import com.example.domain.PokemonEcologyEngine
import com.example.domain.PokemonSummary
import com.example.domain.PokemonTaxonomy
import com.example.domain.QuestStatus
import com.example.domain.RegionClimateBias
import com.example.domain.RegionSizePreset
import com.example.domain.RegionalQuestEngine
import com.example.domain.TimeOfDay
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import com.example.domain.TtrpgWorld
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import com.example.domain.WorldSimulationEngine
import com.example.domain.RegionWeather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class HabitatThinkerAndPantheonTest {

    private val sampleDex: List<PokemonSummary> = listOf(
        PokemonSummary(10, "caterpie", "Caterpie", listOf(PokeType.BUG)),
        PokemonSummary(16, "pidgey", "Pidgey", listOf(PokeType.NORMAL, PokeType.FLYING)),
        PokemonSummary(19, "rattata", "Rattata", listOf(PokeType.NORMAL)),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC)),
        PokemonSummary(37, "vulpix", "Vulpix", listOf(PokeType.FIRE)),
        PokemonSummary(54, "psyduck", "Psyduck", listOf(PokeType.WATER)),
        PokemonSummary(58, "growlithe", "Growlithe", listOf(PokeType.FIRE)),
        PokemonSummary(59, "arcanine", "Arcanine", listOf(PokeType.FIRE)),
        PokemonSummary(60, "poliwag", "Poliwag", listOf(PokeType.WATER)),
        PokemonSummary(74, "geodude", "Geodude", listOf(PokeType.ROCK, PokeType.GROUND)),
        PokemonSummary(92, "gastly", "Gastly", listOf(PokeType.GHOST, PokeType.POISON)),
        PokemonSummary(95, "onix", "Onix", listOf(PokeType.ROCK, PokeType.GROUND)),
        PokemonSummary(129, "magikarp", "Magikarp", listOf(PokeType.WATER)),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE)),
        PokemonSummary(144, "articuno", "Articuno", listOf(PokeType.ICE, PokeType.FLYING)),
        PokemonSummary(145, "zapdos", "Zapdos", listOf(PokeType.ELECTRIC, PokeType.FLYING)),
        PokemonSummary(146, "moltres", "Moltres", listOf(PokeType.FIRE, PokeType.FLYING)),
        PokemonSummary(147, "dratini", "Dratini", listOf(PokeType.DRAGON)),
        PokemonSummary(149, "dragonite", "Dragonite", listOf(PokeType.DRAGON, PokeType.FLYING)),
        PokemonSummary(150, "mewtwo", "Mewtwo", listOf(PokeType.PSYCHIC)),
        PokemonSummary(151, "mew", "Mew", listOf(PokeType.PSYCHIC)),
        PokemonSummary(197, "umbreon", "Umbreon", listOf(PokeType.DARK)),
        PokemonSummary(215, "sneasel", "Sneasel", listOf(PokeType.DARK, PokeType.ICE)),
        PokemonSummary(243, "raikou", "Raikou", listOf(PokeType.ELECTRIC)),
        PokemonSummary(244, "entei", "Entei", listOf(PokeType.FIRE)),
        PokemonSummary(245, "suicune", "Suicune", listOf(PokeType.WATER)),
        PokemonSummary(248, "tyranitar", "Tyranitar", listOf(PokeType.ROCK, PokeType.DARK)),
        PokemonSummary(249, "lugia", "Lugia", listOf(PokeType.PSYCHIC, PokeType.FLYING)),
        PokemonSummary(250, "ho-oh", "Ho-Oh", listOf(PokeType.FIRE, PokeType.FLYING)),
        PokemonSummary(361, "snorunt", "Snorunt", listOf(PokeType.ICE)),
        PokemonSummary(373, "salamence", "Salamence", listOf(PokeType.DRAGON, PokeType.FLYING)),
        PokemonSummary(445, "garchomp", "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND)),
        PokemonSummary(480, "uxie", "Uxie", listOf(PokeType.PSYCHIC)),
        PokemonSummary(481, "mesprit", "Mesprit", listOf(PokeType.PSYCHIC)),
        PokemonSummary(482, "azelf", "Azelf", listOf(PokeType.PSYCHIC)),
        PokemonSummary(493, "arceus", "Arceus", listOf(PokeType.NORMAL))
    )

    @Before
    fun clearCaches() {
        HabitatZoneEngine.clearCache()
    }

    @Test
    fun pantheonSetsAreAlwaysCompleteAcrossMultipleSeeds() {
        for (seed in listOf(101L, 2026L, 99999L, 424242L)) {
            val world = WorldAtlasGenerator.generateWorld(
                TtrpgWorldConfig(
                    worldName = "PantheonTest_$seed",
                    regionCount = 3,
                    sizePreset = RegionSizePreset.STANDARD,
                    shrineDensity = 2,
                    seed = seed,
                    allowedGenerations = (1..9).toSet()
                ),
                allPokemon = sampleDex
            )
            val summaries = LegendaryPantheonEngine.buildPantheonSummaries(world)
            assertTrue("Expected at least one Pantheon set placed for seed=$seed", summaries.isNotEmpty())
            for (summary in summaries) {
                assertTrue(
                    "Set ${summary.def.displayName} must be placed completely (zero split sets) for seed=$seed",
                    summary.isCompleteSetPlaced
                )
                assertEquals(summary.def.members.size, summary.totalSubordinates)
                val placedIds = summary.placedMembers.map { it.speciesId }.toSet()
                val expectedIds = summary.def.members.map { it.speciesId }.toSet()
                assertTrue(
                    "Expected all members $expectedIds in $placedIds",
                    placedIds.containsAll(expectedIds)
                )
            }
        }
    }

    @Test
    fun trioMasterStartsSealedAndUnlocksViaDiscoveryOrTag() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "SealTest",
                regionCount = 2,
                sizePreset = RegionSizePreset.COMPACT,
                shrineDensity = 2,
                seed = 7777L,
                allowedGenerations = setOf(1, 2)
            ),
            allPokemon = sampleDex
        )
        val summaries = LegendaryPantheonEngine.buildPantheonSummaries(world)
        val withMaster = summaries.firstOrNull { it.placedMaster != null }
        assertNotNull("Expected a set with a Trio/Duo Master placed", withMaster)
        val target = withMaster!!

        // Master starts sealed before subordinates are discovered
        assertFalse(target.isMasterUnlocked)
        assertTrue(target.placedMaster!!.isSealed)

        // Unlock via gmNotes tag
        val taggedNotes = LegendaryPantheonEngine.encodeUnlockedSetIds(world.gmNotes, setOf(target.def.id))
        assertTrue(LegendaryPantheonEngine.decodeUnlockedSetIds(taggedNotes).contains(target.def.id))
        val unlockedByTag = LegendaryPantheonEngine.buildPantheonSummaries(world.copy(gmNotes = taggedNotes))
            .first { it.def.id == target.def.id }
        assertTrue(unlockedByTag.isMasterUnlocked)
        assertFalse(unlockedByTag.placedMaster!!.isSealed)

        // Unlock via discovering all subordinate members
        val memberPinIds = target.placedMembers.map { it.pinId }.toSet()
        val discoveredPins = world.pins.map { pin ->
            if (pin.id in memberPinIds) pin.copy(discovered = true) else pin
        }
        val unlockedByDiscovery = LegendaryPantheonEngine.buildPantheonSummaries(world.copy(pins = discoveredPins))
            .first { it.def.id == target.def.id }
        assertTrue(unlockedByDiscovery.isMasterUnlocked)
        assertEquals(target.totalSubordinates, unlockedByDiscovery.discoveredCount)

        // Verify Seal Quest appears in Quest Board
        val masterRegion = world.regions.first { it.id == target.placedMaster.regionId }
        val quests = RegionalQuestEngine.generateQuests(
            world = world,
            region = masterRegion,
            pins = world.pins.filter { it.regionId == masterRegion.id },
            allPokemon = sampleDex,
            statusMap = emptyMap()
        )
        val sealQuest = quests.firstOrNull { it.id.startsWith("q_seal_") }
        assertNotNull("Expected a Pantheon Seal Quest on Quest Board", sealQuest)
        assertTrue(sealQuest!!.status == QuestStatus.AVAILABLE || sealQuest.status == QuestStatus.COMPLETED)
    }

    @Test
    fun kantoBirdsAndLakeGuardiansMatchDomainBiomes() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "BiomeMatch",
                regionCount = 3,
                sizePreset = RegionSizePreset.LARGE,
                shrineDensity = 3,
                seed = 314159L,
                allowedGenerations = setOf(1, 4)
            ),
            allPokemon = sampleDex
        )
        val byId = world.regions.associateBy { it.id }
        val summaries = LegendaryPantheonEngine.buildPantheonSummaries(world)
        val birds = summaries.firstOrNull { it.def.id == "kanto_birds" }
        assertNotNull("Kanto Birds should be placed when Gen 1 is enabled", birds)
        assertTrue("Articuno, Zapdos, Moltres must all be placed", birds!!.isCompleteSetPlaced)

        // Verify each placed bird resolves to a valid in-bounds coordinate in its assigned region
        for (m in birds.placedMembers) {
            val r = byId[m.regionId]
            assertNotNull(r)
            assertTrue(r!!.inBounds(m.tileX, m.tileY))
        }
    }

    @Test
    fun rebuildWorldEcologyPreservesCustomPinsAndGmNotes() {
        val baseWorld = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "RebuildSafe",
                regionCount = 2,
                sizePreset = RegionSizePreset.COMPACT,
                shrineDensity = 1,
                seed = 8080L,
                allowedGenerations = setOf(1, 2)
            ),
            allPokemon = sampleDex
        )
        val homeRegion = baseWorld.regions.first()
        val customNotePin = TtrpgPin(
            id = "custom_camp_01",
            regionId = homeRegion.id,
            tileX = 10,
            tileY = 10,
            category = TtrpgPinCategory.GM_NOTE,
            title = "Party Base Camp",
            note = "Keep our tents safe!"
        )
        val gmNoteText = "Campaign session #7 notes stay intact."
        val withCustom = baseWorld.copy(
            pins = baseWorld.pins + customNotePin,
            gmNotes = gmNoteText
        )
        val townCountBefore = withCustom.pins.count {
            it.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.GYM, TtrpgPinCategory.DUNGEON)
        }

        val result = LegendaryPantheonEngine.rebuildWorldEcologyAndSets(withCustom, sampleDex, shrineDensity = 2)
        assertTrue(result.world.pins.any { it.id == "custom_camp_01" && it.title == "Party Base Camp" })
        assertEquals(gmNoteText, result.world.gmNotes)
        val townCountAfter = result.world.pins.count {
            it.category in setOf(TtrpgPinCategory.TOWN, TtrpgPinCategory.CITY, TtrpgPinCategory.PORT, TtrpgPinCategory.GYM, TtrpgPinCategory.DUNGEON)
        }
        assertEquals(townCountBefore, townCountAfter)
        assertTrue(result.setsPlaced >= 1)
        assertTrue(result.pinsPlaced >= 2)
        assertTrue(result.preservedPinsCount > 0)

        // All rebuilt sets must be complete
        LegendaryPantheonEngine.buildPantheonSummaries(result.world).forEach { summary ->
            assertTrue("Rebuilt set ${summary.def.displayName} must be complete", summary.isCompleteSetPlaced)
        }
    }

    @Test
    fun habitatThinkerComputesSpatialFieldsReasonsWarningsAndMigrations() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "EcologyEpic",
                regionCount = 2,
                sizePreset = RegionSizePreset.EPIC,
                shrineDensity = 2,
                seed = 55555L,
                allowedGenerations = (1..9).toSet()
            ),
            allPokemon = sampleDex
        )
        val region = world.regions.first()
        val fields = HabitatThinker.computeSpatialFields(region)
        assertEquals(region.width * region.height, fields.coastDist.size)
        assertEquals(region.width * region.height, fields.freshWaterDist.size)
        assertTrue(fields.coastDist.any { it == 0 })

        // Latitude responds to north-south gradient and climate bias
        val northLat = HabitatThinker.localLatitudeDeg(RegionClimateBias.ALPINE, 0.0f)
        val southLat = HabitatThinker.localLatitudeDeg(RegionClimateBias.TROPICAL, 1.0f)
        assertTrue("Alpine north should be higher latitude than tropical south", northLat > southLat)

        // Evolution stage progression discourages final evolutions next to starter town
        val earlyClimate = com.example.domain.ZoneMicroClimate(35f, 20, 2, true, 0.1f)
        val deepClimate = com.example.domain.ZoneMicroClimate(40f, 80, 7, false, 0.9f)
        val apexProf = PokemonTaxonomy.classify(sampleDex.first { it.id == 149 }) // Dragonite
        val basicProf = PokemonTaxonomy.classify(sampleDex.first { it.id == 16 }) // Pidgey
        assertTrue(
            HabitatThinker.microClimateBonus(listOf(PokeType.DRAGON, PokeType.FLYING), apexProf, deepClimate, TtrpgBiome.MOUNTAIN_PEAK) >
                HabitatThinker.microClimateBonus(listOf(PokeType.DRAGON, PokeType.FLYING), apexProf, earlyClimate, TtrpgBiome.GRASSLAND)
        )
        assertTrue(
            HabitatThinker.microClimateBonus(listOf(PokeType.NORMAL, PokeType.FLYING), basicProf, earlyClimate, TtrpgBiome.GRASSLAND) >
                HabitatThinker.microClimateBonus(listOf(PokeType.NORMAL, PokeType.FLYING), basicProf, deepClimate, TtrpgBiome.MOUNTAIN_PEAK)
        )

        // Build full ecology map on EPIC 140x96 region
        val ecoMap = HabitatZoneEngine.getOrBuild(region, sampleDex, (1..9).toSet())
        assertTrue(ecoMap.zones.isNotEmpty())
        assertTrue(ecoMap.zones.all { it.microClimate != null && it.foodChain != null })
        assertEquals(0, ecoMap.migrationSegments.size % 4)
        assertTrue(ecoMap.migrationCorridors.size * 4 == ecoMap.migrationSegments.size)

        // Encounter slots include plain-English reasons, niche tags, and trophic role
        val landZone = ecoMap.zones.first { !it.biome.isWater }
        val table = PokemonEcologyEngine.buildZoneEncounterTable(
            zone = landZone,
            borderNeighbor = null,
            regionMinLevel = region.minLevel,
            regionMaxLevel = region.maxLevel,
            tileDifficulty = 0.65f,
            timeOfDay = TimeOfDay.NIGHT,
            weather = RegionWeather.STORM,
            season = WorldSeason.WINTER
        )
        assertTrue(table.isNotEmpty())
        assertTrue(table.all { it.ecologyReason.isNotBlank() && it.trophicRole.isNotBlank() })

        // Food chain warnings detect apex predators stalking prey
        val (chain, warnings) = HabitatThinker.analyzeFoodChainAndWarnings(
            listOf(
                sampleDex.first { it.id == 16 },
                sampleDex.first { it.id == 19 },
                sampleDex.first { it.id == 149 }
            ),
            deepClimate
        )
        assertTrue(chain.apexCount >= 1)
        assertTrue(warnings.isNotEmpty())
    }

    @Test
    fun liveRoamersAlignWithPlacedPantheonRoamingPins() {
        val world = WorldAtlasGenerator.generateWorld(
            TtrpgWorldConfig(
                worldName = "RoamerSync",
                regionCount = 2,
                sizePreset = RegionSizePreset.STANDARD,
                shrineDensity = 3,
                seed = 12345L,
                allowedGenerations = setOf(1, 2)
            ),
            allPokemon = sampleDex
        )
        val regionWithRoamer = world.regions.firstOrNull { r ->
            world.pins.any { it.regionId == r.id && it.category == TtrpgPinCategory.ROAMING && it.linkedPokemonIds.isNotEmpty() }
        }
        assertNotNull("Expected at least one region with placed ROAMING Pantheon pins", regionWithRoamer)
        val r = regionWithRoamer!!
        val expectedIds = world.pins
            .filter { it.regionId == r.id && it.category == TtrpgPinCategory.ROAMING && it.linkedPokemonIds.isNotEmpty() }
            .map { it.linkedPokemonIds.first() }
            .toSet()

        val roamers = WorldSimulationEngine.computeRoamers(
            world = world,
            region = r,
            clockHour = 12,
            animPhase = 0f,
            allPokemon = sampleDex,
            activeWeather = RegionWeather.STORM
        )
        assertTrue(roamers.isNotEmpty())
        assertTrue(
            "Live roamers ${roamers.map { it.speciesId }} should match placed Pantheon roamer pins $expectedIds",
            roamers.any { it.speciesId in expectedIds }
        )
    }
}
