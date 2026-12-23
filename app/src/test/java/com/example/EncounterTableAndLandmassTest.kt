package com.example

import com.example.domain.DayWindow
import com.example.domain.EncounterMethod
import com.example.domain.EncounterTableEngine
import com.example.domain.PlanetarySettings
import com.example.domain.PlanetaryWorldEngine
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.PokemonTaxonomy
import com.example.domain.RegionSizePreset
import com.example.domain.RegionWeather
import com.example.domain.TtrpgBiome
import com.example.domain.TtrpgRegionLink
import com.example.domain.TtrpgWorldConfig
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EncounterTableAndLandmassTest {

    private fun richRoster(): List<PokemonSummary> = listOf(
        PokemonSummary(10, "caterpie", "Caterpie", listOf(PokeType.BUG), bst = 195),
        PokemonSummary(13, "weedle", "Weedle", listOf(PokeType.BUG, PokeType.POISON), bst = 195),
        PokemonSummary(16, "pidgey", "Pidgey", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 251),
        PokemonSummary(17, "pidgeotto", "Pidgeotto", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 349),
        PokemonSummary(19, "rattata", "Rattata", listOf(PokeType.NORMAL), bst = 253),
        PokemonSummary(21, "spearow", "Spearow", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 262),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(29, "nidoran-f", "Nidoran F", listOf(PokeType.POISON), bst = 275),
        PokemonSummary(32, "nidoran-m", "Nidoran M", listOf(PokeType.POISON), bst = 273),
        PokemonSummary(35, "clefairy", "Clefairy", listOf(PokeType.FAIRY), bst = 323),
        PokemonSummary(41, "zubat", "Zubat", listOf(PokeType.POISON, PokeType.FLYING), bst = 245),
        PokemonSummary(43, "oddish", "Oddish", listOf(PokeType.GRASS, PokeType.POISON), bst = 320),
        PokemonSummary(46, "paras", "Paras", listOf(PokeType.BUG, PokeType.GRASS), bst = 285),
        PokemonSummary(48, "venonat", "Venonat", listOf(PokeType.BUG, PokeType.POISON), bst = 305),
        PokemonSummary(52, "meowth", "Meowth", listOf(PokeType.NORMAL), bst = 290),
        PokemonSummary(54, "psyduck", "Psyduck", listOf(PokeType.WATER), bst = 320),
        PokemonSummary(60, "poliwag", "Poliwag", listOf(PokeType.WATER), bst = 300),
        PokemonSummary(69, "bellsprout", "Bellsprout", listOf(PokeType.GRASS, PokeType.POISON), bst = 300),
        PokemonSummary(72, "tentacool", "Tentacool", listOf(PokeType.WATER, PokeType.POISON), bst = 335),
        PokemonSummary(79, "slowpoke", "Slowpoke", listOf(PokeType.WATER, PokeType.PSYCHIC), bst = 315),
        PokemonSummary(86, "seel", "Seel", listOf(PokeType.WATER), bst = 325),
        PokemonSummary(90, "shellder", "Shellder", listOf(PokeType.WATER), bst = 305),
        PokemonSummary(92, "gastly", "Gastly", listOf(PokeType.GHOST, PokeType.POISON), bst = 310),
        PokemonSummary(98, "krabby", "Krabby", listOf(PokeType.WATER), bst = 325),
        PokemonSummary(116, "horsea", "Horsea", listOf(PokeType.WATER), bst = 295),
        PokemonSummary(118, "goldeen", "Goldeen", listOf(PokeType.WATER), bst = 320),
        PokemonSummary(120, "staryu", "Staryu", listOf(PokeType.WATER), bst = 340),
        PokemonSummary(129, "magikarp", "Magikarp", listOf(PokeType.WATER), bst = 200),
        PokemonSummary(130, "gyarados", "Gyarados", listOf(PokeType.WATER, PokeType.FLYING), bst = 540),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535),
        PokemonSummary(133, "eevee", "Eevee", listOf(PokeType.NORMAL), bst = 325),
        PokemonSummary(144, "articuno", "Articuno", listOf(PokeType.ICE, PokeType.FLYING), bst = 580),
        PokemonSummary(147, "dratini", "Dratini", listOf(PokeType.DRAGON), bst = 300),
        PokemonSummary(149, "dragonite", "Dragonite", listOf(PokeType.DRAGON, PokeType.FLYING), bst = 600),
        PokemonSummary(150, "mewtwo", "Mewtwo", listOf(PokeType.PSYCHIC), bst = 680),
        PokemonSummary(163, "hoothoot", "Hoothoot", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 262),
        PokemonSummary(165, "ledyba", "Ledyba", listOf(PokeType.BUG, PokeType.FLYING), bst = 265),
        PokemonSummary(167, "spinarak", "Spinarak", listOf(PokeType.BUG, PokeType.POISON), bst = 250),
        PokemonSummary(170, "chinchou", "Chinchou", listOf(PokeType.WATER, PokeType.ELECTRIC), bst = 330),
        PokemonSummary(177, "natu", "Natu", listOf(PokeType.PSYCHIC, PokeType.FLYING), bst = 320),
        PokemonSummary(179, "mareep", "Mareep", listOf(PokeType.ELECTRIC), bst = 280),
        PokemonSummary(194, "wooper", "Wooper", listOf(PokeType.WATER, PokeType.GROUND), bst = 210),
        PokemonSummary(198, "murkrow", "Murkrow", listOf(PokeType.DARK, PokeType.FLYING), bst = 405),
        PokemonSummary(200, "misdreavus", "Misdreavus", listOf(PokeType.GHOST), bst = 435),
        PokemonSummary(248, "tyranitar", "Tyranitar", listOf(PokeType.ROCK, PokeType.DARK), bst = 600),
        PokemonSummary(249, "lugia", "Lugia", listOf(PokeType.PSYCHIC, PokeType.FLYING), bst = 680),
        PokemonSummary(987, "flutter-mane", "Flutter Mane", listOf(PokeType.GHOST, PokeType.FAIRY), bst = 570)
    )

    @Test
    fun gen45SlotRatesSumTo100() {
        for (method in EncounterMethod.entries) {
            assertEquals("${method.name} rates must sum to 100", 100, method.slotRates.sum())
        }
        assertEquals(12, EncounterMethod.GRASS_CAVE.slotRates.size)
        assertEquals(5, EncounterMethod.SURF.slotRates.size)
        assertEquals(2, EncounterMethod.OLD_ROD.slotRates.size)
        assertEquals(3, EncounterMethod.GOOD_ROD.slotRates.size)
        assertEquals(4, EncounterMethod.SUPER_ROD.slotRates.size)
    }

    @Test
    fun starterRouteProtectsAgainstHighBstEvolvedAndLegendaries() {
        val roster = richRoster()
        val table = EncounterTableEngine.buildMethodTable(
            biome = TtrpgBiome.GRASSLAND,
            method = EncounterMethod.GRASS_CAVE,
            regionMinLevel = 2,
            regionMaxLevel = 60,
            tileDifficulty = 0.05f,
            dayWindow = DayWindow.DAY,
            weather = RegionWeather.CLEAR,
            allPokemon = roster,
            allowedGens = (1..9).toSet(),
            seed = 42L
        )
        assertEquals(12, table.size)
        assertEquals(100, table.sumOf { it.ratePercent })
        val byId = roster.associateBy { it.id }
        for (slot in table) {
            assertFalse("Restricted species leaked: ${slot.pokemonId}", slot.pokemonId in PokemonTaxonomy.nonWildRestrictedIds)
            val p = byId[slot.pokemonId]!!
            assertTrue("Starter route BST too high: ${p.displayName} (${p.bst})", p.bst <= 350)
            assertTrue("Starter route evolved mon leaked: ${p.displayName}", PokemonTaxonomy.classify(p).stage == 1)
        }
    }

    @Test
    fun surfAndRodMethodsProduceValidWaterTables() {
        val roster = richRoster()
        for (m in listOf(EncounterMethod.SURF, EncounterMethod.OLD_ROD, EncounterMethod.GOOD_ROD, EncounterMethod.SUPER_ROD)) {
            val table = EncounterTableEngine.buildMethodTable(
                biome = TtrpgBiome.COASTAL_SEA,
                method = m,
                regionMinLevel = 10,
                regionMaxLevel = 55,
                tileDifficulty = 0.55f,
                dayWindow = DayWindow.NIGHT,
                weather = RegionWeather.RAIN,
                allPokemon = roster,
                allowedGens = (1..9).toSet(),
                seed = 99L
            )
            assertTrue("${m.name} should emit slots", table.isNotEmpty())
            assertEquals(m.slotRates.size, table.size)
            assertEquals(100, table.sumOf { it.ratePercent })
            table.forEach { slot ->
                assertFalse("No legendaries in water tables", slot.pokemonId in PokemonTaxonomy.nonWildRestrictedIds)
            }
        }
    }

    @Test
    fun disjointEndemicPoolsAndSeasonalMigrationWork() {
        val roster = richRoster()
        val regionIds = listOf("r0", "r1", "r2")
        val endemics = EncounterTableEngine.buildRegionalEndemicPools(
            worldSeed = 777L,
            regionIds = regionIds,
            allPokemon = roster,
            allowedGens = (1..9).toSet(),
            perRegionCount = 4
        )
        assertEquals(3, endemics.size)
        val allSeen = HashSet<Int>()
        for (rid in regionIds) {
            val pool = endemics[rid]!!
            assertTrue("Region $rid should get endemics", pool.isNotEmpty())
            for (id in pool) {
                assertTrue("Endemic $id duplicated across regions!", allSeen.add(id))
            }
        }
        val links = listOf(TtrpgRegionLink("r0", "r1", "Sea Lane"))
        val migr = EncounterTableEngine.resolveMigratingSpecies("r0", links, endemics, WorldSeason.SUMMER)
        assertTrue("Migration from r1 should enter r0", migr.isNotEmpty())
        assertTrue(migr.all { it in endemics["r1"]!! })
    }

    @Test
    fun everyPlanetLandmassBecomesPlayableRegionWithZeroUnclaimedAndDistinctNeighborColors() {
        val settings = PlanetarySettings(
            generatorVersion = PlanetaryWorldEngine.GENERATOR_VERSION,
            seed = 123456789L,
            width = 160,
            height = 80,
            seaLevel = 0.50f,
            continentCount = 4,
            connectivity = 4,
            bridgeThinStraits = true,
            splitSuperContinents = true
        )
        val atlas = PlanetaryWorldEngine.generate(settings)
        assertEquals(0, atlas.unclaimedLandCells)
        assertTrue("Planet should have regions", atlas.regions.isNotEmpty())

        // Adjacent regions must never share the same color tint
        val byId = atlas.regions.associateBy { it.regionId }
        for (reg in atlas.regions) {
            for (nb in reg.neighborIds) {
                val other = byId[nb] ?: continue
                assertTrue(
                    "Adjacent regions ${reg.name} and ${other.name} share color!",
                    reg.lightTintArgb != other.lightTintArgb
                )
            }
        }

        // Strict 1:1 mapping from every PlanetaryRegion landmass to a playable TtrpgRegion
        val cfg = TtrpgWorldConfig(
            worldName = "Test Planet",
            seed = settings.seed,
            regionCount = 4,
            sizePreset = RegionSizePreset.COMPACT
        )
        val world = WorldAtlasGenerator.generateWorldFromPlanet(atlas, cfg, richRoster())
        assertEquals(atlas.regions.size, world.regions.size)
        world.regions.forEach { r ->
            assertEquals(r.width * r.height, r.biomes.size)
            assertTrue("Region ${r.name} should have pins", world.pins.any { it.regionId == r.id })
        }
    }

    @Test
    fun ecologicalDensityScoreStaysInUnitBounds() {
        for (b in TtrpgBiome.entries) {
            val score = EncounterTableEngine.ecologicalDensityScore(
                biome = b,
                tileDifficulty = 0.5f,
                weather = RegionWeather.RAIN,
                dayWindow = DayWindow.NIGHT,
                hasActiveOutbreak = false
            )
            assertTrue("Density out of bounds for $b: $score", score in 0.08f..1f)
        }
    }
}
