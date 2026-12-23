package com.example

import com.example.domain.BattleSideId
import com.example.domain.BattleUnit
import com.example.domain.DayWindow
import com.example.domain.EncounterMethod
import com.example.domain.EndemicStampPin
import com.example.domain.GlobeOverlayHit
import com.example.domain.GlobeOverlayHitTester
import com.example.domain.MatchOutcomeTracker
import com.example.domain.MigrationArc
import com.example.domain.MigrationRouteSnapshot
import com.example.domain.MigrationSightingTracker
import com.example.domain.Nature
import com.example.domain.PendingGymBadge
import com.example.domain.PendingHabitatFocus
import com.example.domain.PlanetAtlasEngine
import com.example.domain.PlanetCoord
import com.example.domain.PokeType
import com.example.domain.StatsBlock
import com.example.domain.WorldSeason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class LiveLoopsAndHitTest {

    private fun testUnit(id: Int, name: String, hp: Int): BattleUnit = BattleUnit(
        pokemonId = id,
        name = name,
        types = listOf(PokeType.NORMAL),
        level = 50,
        nature = Nature.HARDY,
        ability = "Run Away",
        baseStats = StatsBlock(60, 60, 60, 60, 60, 60),
        ivs = StatsBlock(31, 31, 31, 31, 31, 31),
        evs = StatsBlock(0, 0, 0, 0, 0, 0),
        moves = emptyList(),
        currentHp = hp
    )

    @Test
    fun matchOutcomeTracker_commitsOncePerMatch_andUnlocksBadgeOnWinOnly() {
        val tracker = MatchOutcomeTracker()
        val badge = PendingGymBadge(
            badgeId = "gym_stone",
            title = "Stone Badge",
            type = PokeType.ROCK,
            leaderName = "Roxanne",
            regionName = "Kanto"
        )
        val roster = listOf(testUnit(74, "Geodude", 0), testUnit(299, "Nosepass", 0))

        tracker.onMatchStarted()
        tracker.armGymBadge(badge)

        // Loss should commit W/L & KOs once, without unlocking badge
        val loss = tracker.recordIfFirstCompletion(BattleSideId.SIDE_B, listOf(testUnit(74, "Geodude", 0), testUnit(299, "Nosepass", 40)))
        assertNotNull(loss)
        assertFalse(loss!!.won)
        assertEquals(1, loss.opponentKos)
        assertNull(loss.unlockedBadge)
        assertEquals(badge, tracker.activeGymBadge)

        // Duplicate call in same match returns null
        assertNull(tracker.recordIfFirstCompletion(BattleSideId.SIDE_B, roster))

        // Rematch resets guard and unlocks badge on victory
        tracker.onMatchStarted()
        val win = tracker.recordIfFirstCompletion(BattleSideId.SIDE_A, roster)
        assertNotNull(win)
        assertTrue(win!!.won)
        assertEquals(2, win.opponentKos)
        assertEquals(badge, win.unlockedBadge)
        assertNull(tracker.activeGymBadge)
        assertNull(tracker.recordIfFirstCompletion(BattleSideId.SIDE_A, roster))
    }

    @Test
    fun matchOutcomeTracker_ignoresUnfinishedBattle_andClearsBadgeOnExit() {
        val tracker = MatchOutcomeTracker()
        tracker.armGymBadge(PendingGymBadge("b1", "Bolt", PokeType.ELECTRIC, "Surge", "Kanto"))
        assertNull(tracker.recordIfFirstCompletion(null, emptyList()))
        tracker.clearGymBadge()
        assertNull(tracker.activeGymBadge)
    }

    @Test
    fun migrationSightingTracker_deduplicatesAndIgnoresBlank() {
        val tracker = MigrationSightingTracker()
        assertFalse(tracker.markSeen(""))
        assertFalse(tracker.markSeen("   "))
        assertTrue(tracker.markSeen("arc_01"))
        assertFalse(tracker.markSeen("arc_01"))
        assertTrue(tracker.markSeen("arc_02"))
        assertEquals(2, tracker.count())
    }

    @Test
    fun globeOverlayHitTester_detectsEndemicPin_migrationArc_andMiss() {
        val centerX = 200f
        val centerY = 200f
        val radius = 140f
        val endemicCoord = PlanetCoord(latDeg = 0f, lonDeg = 0f)
        val arcStart = PlanetCoord(latDeg = 18f, lonDeg = -22f)
        val arcMid = PlanetCoord(latDeg = 18f, lonDeg = 0f)
        val arcEnd = PlanetCoord(latDeg = 18f, lonDeg = 22f)

        val pin = EndemicStampPin(
            regionId = "r1",
            regionName = "Aether",
            coord = endemicCoord,
            leadSpeciesId = 25,
            leadSpeciesName = "Pikachu",
            leadTypes = listOf(PokeType.ELECTRIC),
            endemicSpecies = emptyList()
        )
        val arc = MigrationArc(
            id = "mig_1",
            fromRegionId = "r1",
            fromRegionName = "Aether",
            toRegionId = "r2",
            toRegionName = "Boreal",
            fromCoord = arcStart,
            toCoord = arcEnd,
            waypoints = listOf(arcStart, arcMid, arcEnd),
            speciesId = 144,
            speciesName = "Articuno",
            speciesTypes = listOf(PokeType.ICE, PokeType.FLYING),
            season = WorldSeason.SPRING,
            isAirshipLane = false,
            travelDays = 4
        )
        val snapshot = MigrationRouteSnapshot(
            worldId = "w1",
            season = WorldSeason.SPRING,
            arcs = listOf(arc),
            endemicPins = listOf(pin)
        )

        // Endemic hit matches the +11px, -2px rendered pin offset
        val pinProj = PlanetAtlasEngine.projectPoint(endemicCoord.latDeg, endemicCoord.lonDeg, 0f, 0f, radius, centerX, centerY)
        val endemicHit = GlobeOverlayHitTester.findHit(
            tapX = pinProj.x + 11f,
            tapY = pinProj.y - 2f,
            snapshot = snapshot,
            yawRad = 0f,
            pitchRad = 0f,
            radiusPx = radius,
            centerX = centerX,
            centerY = centerY,
            arcPhase = 0f,
            reducedMotion = true
        )
        assertTrue(endemicHit is GlobeOverlayHit.EndemicHit)
        assertEquals("r1", (endemicHit as GlobeOverlayHit.EndemicHit).pin.regionId)

        // Migration hit matches the midpoint when reducedMotion = true (altitude scale matches sin(0.5 * PI))
        val alt = 1.0f + sin(0.5 * Math.PI).toFloat() * 0.10f
        val midProj = PlanetAtlasEngine.projectPoint(arcMid.latDeg, arcMid.lonDeg, 0f, 0f, radius, centerX, centerY, altitudeScale = alt)
        val arcHit = GlobeOverlayHitTester.findHit(
            tapX = midProj.x,
            tapY = midProj.y,
            snapshot = snapshot,
            yawRad = 0f,
            pitchRad = 0f,
            radiusPx = radius,
            centerX = centerX,
            centerY = centerY,
            arcPhase = 0.2f,
            reducedMotion = true
        )
        assertTrue(arcHit is GlobeOverlayHit.MigrationHit)
        assertEquals("mig_1", (arcHit as GlobeOverlayHit.MigrationHit).arc.id)

        // Far corner miss
        val miss = GlobeOverlayHitTester.findHit(
            tapX = 0f,
            tapY = 0f,
            snapshot = snapshot,
            yawRad = 0f,
            pitchRad = 0f,
            radiusPx = radius,
            centerX = centerX,
            centerY = centerY,
            arcPhase = 0f,
            reducedMotion = false
        )
        assertNull(miss)
    }

    @Test
    fun pendingHabitatFocus_retainsCoordinatesAndSerial() {
        val focus = PendingHabitatFocus(
            regionId = "region_03",
            tileX = 14,
            tileY = 27,
            method = EncounterMethod.SURF,
            window = DayWindow.NIGHT,
            serial = 7L
        )
        assertEquals("region_03", focus.regionId)
        assertEquals(14, focus.tileX)
        assertEquals(27, focus.tileY)
        assertEquals(EncounterMethod.SURF, focus.method)
        assertEquals(DayWindow.NIGHT, focus.window)
        assertEquals(7L, focus.serial)
    }
}
