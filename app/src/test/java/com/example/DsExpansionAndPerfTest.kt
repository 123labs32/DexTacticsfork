package com.example

import com.example.domain.BattleAnimSpeed
import com.example.domain.BattleFxEngine
import com.example.domain.BattleTurfKind
import com.example.domain.DexLocatorEngine
import com.example.domain.GlobeLayerMode
import com.example.domain.HdPlanetTextureBaker
import com.example.domain.LivingDexAggregator
import com.example.domain.LivingDexStatus
import com.example.domain.PcBoxEntry
import com.example.domain.PlanetCoord
import com.example.domain.PlanetarySettings
import com.example.domain.PokeType
import com.example.domain.PokemonSummary
import com.example.domain.RegionSizePreset
import com.example.domain.Terrain
import com.example.domain.TrainerProfile
import com.example.domain.TtrpgWorldConfig
import com.example.domain.Weather
import com.example.domain.WorldAtlasGenerator
import com.example.domain.WorldSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class DsExpansionAndPerfTest {

    private fun sampleRoster(): List<PokemonSummary> = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(129, "magikarp", "Magikarp", listOf(PokeType.WATER), bst = 200),
        PokemonSummary(152, "chikorita", "Chikorita", listOf(PokeType.GRASS), bst = 318),
        PokemonSummary(252, "treecko", "Treecko", listOf(PokeType.GRASS), bst = 310),
        PokemonSummary(443, "gible", "Gible", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 300),
        PokemonSummary(150, "mewtwo", "Mewtwo", listOf(PokeType.PSYCHIC), bst = 680)
    )

    private fun sampleWorld(seed: Long = 777L) = WorldAtlasGenerator.generateWorld(
        TtrpgWorldConfig(
            worldName = "Aether Atlas",
            regionCount = 3,
            seed = seed,
            sizePreset = RegionSizePreset.COMPACT,
            allowedGenerations = setOf(1, 2, 3, 4)
        ),
        sampleRoster()
    )

    @Test
    fun greatCircleWaypoints_connectEndpointsSmoothly() {
        val from = PlanetCoord(12f, -40f)
        val to = PlanetCoord(-18f, 35f)
        val pts = DexLocatorEngine.buildGreatCircleWaypoints(from, to, segments = 10)
        assertEquals(11, pts.size)
        assertEquals(from.latDeg, pts.first().latDeg, 0.25f)
        assertEquals(from.lonDeg, pts.first().lonDeg, 0.25f)
        assertEquals(to.latDeg, pts.last().latDeg, 0.25f)
        assertEquals(to.lonDeg, pts.last().lonDeg, 0.25f)
        assertTrue(pts.all { it.latDeg in -90f..90f && it.lonDeg in -180f..180f })
    }

    @Test
    fun dexLocatorIndex_buildsHitsMigrationsAndExcludesUnwild() {
        val world = sampleWorld(777L)
        val index = DexLocatorEngine.buildIndex(world, sampleRoster(), WorldSeason.SPRING)

        assertEquals(world.id, index.worldId)
        assertEquals(WorldSeason.SPRING, index.season)
        assertTrue("Expected at least one habitat hit indexed", index.hitsBySpecies.isNotEmpty())
        assertTrue("Mewtwo legendary should not spawn in wild tables", index.locate(150).none { it.ratePercent > 0 && !it.isEndemic })

        val snapshot = index.migrationSnapshot
        assertEquals(WorldSeason.SPRING, snapshot.season)
        assertTrue("Expected endemic pins for world", snapshot.endemicPins.isNotEmpty())
        snapshot.arcs.forEach { arc ->
            assertTrue("Migration arc needs waypoints", arc.waypoints.size >= 5)
            assertTrue(arc.fromRegionId != arc.toRegionId)
        }
    }

    @Test
    fun livingDexAggregator_syncsPcBoxEntriesAndGenProgress() {
        val roster = sampleRoster()
        val stored = mapOf(
            1 to LivingDexStatus.SEEN,
            4 to LivingDexStatus.CAUGHT
        )
        val box = listOf(
            PcBoxEntry(id = 1, pokemonId = 25, speciesName = "Pikachu", isShiny = true),
            PcBoxEntry(id = 2, pokemonId = 7, speciesName = "Squirtle", isShiny = false)
        )
        val summary = LivingDexAggregator.summarize(roster, stored, box)
        assertEquals(roster.size, summary.total)
        assertEquals(LivingDexStatus.SEEN, summary.statusById[1])
        assertEquals(LivingDexStatus.CAUGHT, summary.statusById[4])
        assertEquals(LivingDexStatus.CAUGHT, summary.statusById[7])
        assertEquals(LivingDexStatus.SHINY_CAUGHT, summary.statusById[25])
        assertEquals(4, summary.seen)
        assertEquals(3, summary.caught)
        assertEquals(1, summary.shiny)
        assertTrue(summary.byGen.isNotEmpty())
        assertTrue(summary.inBoxIds.containsAll(listOf(7, 25)))
    }

    @Test
    fun battleFxEngine_resolvesTurfHitStopAndHpScaledDrain() {
        assertEquals(BattleTurfKind.ELECTRIC, BattleFxEngine.resolveTurf(Terrain.ELECTRIC, Weather.NONE))
        assertEquals(BattleTurfKind.SAND, BattleFxEngine.resolveTurf(Terrain.NONE, Weather.SAND))
        assertEquals(BattleTurfKind.WATER, BattleFxEngine.resolveTurf(Terrain.NONE, Weather.RAIN))
        assertEquals(BattleTurfKind.SNOW, BattleFxEngine.resolveTurf(Terrain.NONE, Weather.SNOW))

        val light = BattleFxEngine.resolveFx(PokeType.NORMAL, 1.0, isCrit = false, damageFraction = 0.10f)
        val heavy = BattleFxEngine.resolveFx(PokeType.FIRE, 2.0, isCrit = true, damageFraction = 0.85f)
        assertTrue("Heavy crit should have >= hit-stop than light hit", heavy.hitStopMs > light.hitStopMs)
        assertTrue("Gen 5 HP drain should scale up with fraction lost", heavy.hpDrainDurationMs > light.hpDrainDurationMs)
        assertTrue(heavy.shakeAmplitudeDp > 0f)

        val reduced = BattleFxEngine.resolveFx(PokeType.FIRE, 2.0, isCrit = true, damageFraction = 0.85f, reducedMotion = true)
        assertEquals(0L, reduced.hitStopMs)
        assertEquals(0f, reduced.shakeAmplitudeDp, 0.001f)
        assertEquals(0, reduced.blinkCount)

        val maxSpeed = BattleFxEngine.resolveFx(PokeType.WATER, 2.0, isCrit = false, damageFraction = 0.6f, speed = BattleAnimSpeed.MAX)
        assertTrue(maxSpeed.fxDurationMs < heavy.fxDurationMs)
        assertTrue(maxSpeed.hpDrainDurationMs < heavy.hpDrainDurationMs)
    }

    @Test
    fun hdPlanetTextureBaker_reusesCachedNormalAndCloudPassesAcrossLayers() {
        HdPlanetTextureBaker.trimCaches()
        val settings = PlanetarySettings(seed = 1234L)
        val world = sampleWorld(1234L)
        val otherLayer = GlobeLayerMode.entries.first { it != GlobeLayerMode.BIOMES }

        val b1 = HdPlanetTextureBaker.bakeSync(
            world = world,
            darkTheme = true,
            layerMode = GlobeLayerMode.BIOMES,
            settingsOverride = settings,
            width = 128,
            height = 64
        )
        val b2 = HdPlanetTextureBaker.bakeSync(
            world = world,
            darkTheme = false,
            layerMode = otherLayer,
            settingsOverride = settings,
            width = 128,
            height = 64
        )
        assertSame("Normal pass should be reused when only layer/theme changes", b1.normalWaterLightArgb, b2.normalWaterLightArgb)
        assertSame("Cloud pass should be reused when only layer/theme changes", b1.cloudAlpha, b2.cloudAlpha)
        assertFalse("Albedo should re-bake when layer changes", b1.albedoHeightArgb.contentEquals(b2.albedoHeightArgb))

        val b3 = HdPlanetTextureBaker.bakeSync(
            world = world,
            darkTheme = false,
            layerMode = otherLayer,
            settingsOverride = settings,
            width = 128,
            height = 64
        )
        assertSame("Normal pass stays cached across identical inputs", b2.normalWaterLightArgb, b3.normalWaterLightArgb)

        val otherWorld = sampleWorld(5678L)
        val b4 = HdPlanetTextureBaker.bakeSync(
            world = otherWorld,
            darkTheme = false,
            layerMode = otherLayer,
            settingsOverride = PlanetarySettings(seed = 5678L),
            width = 128,
            height = 64
        )
        assertNotSame("Different world seed must invalidate normal cache", b2.normalWaterLightArgb, b4.normalWaterLightArgb)
    }

    @Test
    fun trainerProfile_formatsIdAndRoundTripsPolishLevels() {
        assertEquals("00042", TrainerProfile.formatTrainerId(42))
        assertEquals("40712", TrainerProfile.formatTrainerId(40712))
        val map = mapOf("b_1" to 3, "b_2" to 1, "b_3" to 0)
        val encoded = TrainerProfile.encodePolishMap(map)
        val decoded = TrainerProfile.decodePolishMap(encoded)
        assertEquals(3, decoded["b_1"])
        assertEquals(1, decoded["b_2"])
        assertEquals(0, decoded["b_3"] ?: 0)
    }
}
