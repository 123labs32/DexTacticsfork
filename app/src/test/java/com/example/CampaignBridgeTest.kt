package com.example

import com.example.domain.AtlasLeagueSyncEngine
import com.example.domain.BackupCodec
import com.example.domain.BackupLivingDexEntry
import com.example.domain.BackupWalletSnapshot
import com.example.domain.CatchDestination
import com.example.domain.DsChiptuneWaveform
import com.example.domain.DsSfxType
import com.example.domain.GmEncounterSlot
import com.example.domain.GymLeagueNodeModel
import com.example.domain.LeagueTier
import com.example.domain.LivingDexStatus
import com.example.domain.Nature
import com.example.domain.NuzlockeEncounterModel
import com.example.domain.NuzlockeEncounterStatus
import com.example.domain.NuzlockeRunModel
import com.example.domain.NuzlockeRunStatus
import com.example.domain.PcBoxEntry
import com.example.domain.PokeType
import com.example.domain.StatsBlock
import com.example.domain.TeamMemberModel
import com.example.domain.TeamWithMembers
import com.example.domain.TtrpgPin
import com.example.domain.TtrpgPinCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampaignBridgeTest {

    private fun sampleMember(slot: Int, pokemonId: Int = 25): TeamMemberModel = TeamMemberModel(
        id = slot.toLong() + 1L,
        teamId = 1L,
        pokemonId = pokemonId,
        apiName = "pikachu",
        speciesName = "Pikachu",
        nickname = "",
        level = 20,
        nature = Nature.HARDY,
        ability = "static",
        heldItem = "",
        types = listOf(PokeType.ELECTRIC),
        baseStats = StatsBlock(35, 55, 40, 50, 50, 90),
        ivs = StatsBlock.MAX_IVS,
        evs = StatsBlock.ZERO_EVS,
        moveApiNames = listOf("thunderbolt"),
        currentHp = 50,
        slotOrder = slot
    )

    private fun sampleTeam(size: Int): TeamWithMembers = TeamWithMembers(
        id = 1L,
        name = "Main Squad",
        notes = "",
        updatedAt = 1000L,
        members = List(size) { idx -> sampleMember(idx) }
    )

    @Test
    fun chooseCatchDestinationPrefersActiveTeamThenBoxOverflow() {
        assertEquals(CatchDestination.PC_BOX, AtlasLeagueSyncEngine.chooseCatchDestination(null))
        assertEquals(CatchDestination.ACTIVE_TEAM, AtlasLeagueSyncEngine.chooseCatchDestination(sampleTeam(0)))
        assertEquals(CatchDestination.ACTIVE_TEAM, AtlasLeagueSyncEngine.chooseCatchDestination(sampleTeam(5)))
        assertEquals(CatchDestination.PC_BOX, AtlasLeagueSyncEngine.chooseCatchDestination(sampleTeam(6)))
    }

    @Test
    fun atlasLeagueTwoWayMatchingAndClearedMarkerPreserveNotes() {
        val rockPin = TtrpgPin(
            id = "p_rock", regionId = "r1", tileX = 4, tileY = 5,
            category = TtrpgPinCategory.GYM, title = "Pewter Gym",
            specialtyType = PokeType.ROCK, recommendedLevel = 14, note = "Bring Water moves"
        )
        val firePin = TtrpgPin(
            id = "p_fire", regionId = "r1", tileX = 12, tileY = 9,
            category = TtrpgPinCategory.GYM, title = "Ember Arena",
            specialtyType = PokeType.FIRE, recommendedLevel = 28
        )
        val champPin = TtrpgPin(
            id = "p_champ", regionId = "r1", tileX = 20, tileY = 3,
            category = TtrpgPinCategory.LEAGUE, title = "Indigo Summit",
            recommendedLevel = 62
        )
        val pins = listOf(rockPin, firePin, champPin)

        val nodes = listOf(
            GymLeagueNodeModel(
                id = "n1", regionKey = "r1", orderIndex = 0, tier = LeagueTier.GYM,
                title = "Boulder Badge", leaderName = "Brock", specialtyType = PokeType.ROCK, levelCap = 14,
                slots = emptyList()
            ),
            GymLeagueNodeModel(
                id = "n2", regionKey = "r1", orderIndex = 1, tier = LeagueTier.GYM,
                title = "Volcano Badge", leaderName = "Blaine", specialtyType = PokeType.FIRE, levelCap = 28,
                slots = emptyList()
            ),
            GymLeagueNodeModel(
                id = "n_champ", regionKey = "r1", orderIndex = 8, tier = LeagueTier.CHAMPION,
                title = "Champion Hall", leaderName = "Cynthia", specialtyType = PokeType.DRAGON, levelCap = 62,
                slots = emptyList()
            )
        )

        assertEquals("n1", AtlasLeagueSyncEngine.findMatchingNodeForPin(rockPin, pins, nodes)?.id)
        assertEquals("n2", AtlasLeagueSyncEngine.findMatchingNodeForPin(firePin, pins, nodes)?.id)
        assertEquals("n_champ", AtlasLeagueSyncEngine.findMatchingNodeForPin(champPin, pins, nodes)?.id)

        assertEquals("p_rock", AtlasLeagueSyncEngine.findMatchingPinForNode(nodes[0], pins)?.id)
        assertEquals("p_fire", AtlasLeagueSyncEngine.findMatchingPinForNode(nodes[1], pins)?.id)
        assertEquals("p_champ", AtlasLeagueSyncEngine.findMatchingPinForNode(nodes[2], pins)?.id)

        val clearedNote = AtlasLeagueSyncEngine.withClearedMarker(rockPin.note, true)
        assertTrue(AtlasLeagueSyncEngine.isPinCleared(clearedNote))
        assertTrue(clearedNote.contains("Bring Water moves"))
        val reopenedNote = AtlasLeagueSyncEngine.withClearedMarker(clearedNote, false)
        assertFalse(AtlasLeagueSyncEngine.isPinCleared(reopenedNote))
        assertEquals("Bring Water moves", reopenedNote)
    }

    @Test
    fun backupCodecRoundTripsAllExtendedCampaignSections() {
        val json = BackupCodec.exportBackup(
            teams = listOf(sampleTeam(2)),
            replays = emptyList(),
            exportedAt = 123456L,
            wallet = BackupWalletSnapshot(pokeDollars = 4200, bag = mapOf("poke_ball" to 12)),
            livingDex = listOf(
                BackupLivingDexEntry(25, LivingDexStatus.CAUGHT),
                BackupLivingDexEntry(150, LivingDexStatus.SHINY_CAUGHT)
            ),
            leagueNodes = listOf(
                GymLeagueNodeModel(
                    id = "gym_1", regionKey = "kanto", orderIndex = 0, tier = LeagueTier.GYM,
                    title = "Boulder Gym", leaderName = "Brock", specialtyType = PokeType.ROCK,
                    levelCap = 14, slots = listOf(GmEncounterSlot(95, "Onix", 14, "Ace")),
                    wins = 1, losses = 0, cleared = true, clearedAt = 999L
                )
            ),
            pcBox = listOf(
                PcBoxEntry(
                    pokemonId = 133, speciesName = "Eevee", nickname = "Vee",
                    level = 18, isShiny = true, ballName = "Ultra Ball", caughtLocation = "Route 7"
                )
            ),
            nuzlockeRuns = listOf(
                NuzlockeRunModel(
                    id = "run_1", name = "Ironman", regionId = "r1", regionName = "Kanto",
                    levelCap = 21, status = NuzlockeRunStatus.ACTIVE
                )
            ),
            nuzlockeEncounters = listOf(
                NuzlockeEncounterModel(
                    runId = "run_1", routeKey = "route_1", routeLabel = "Route 1",
                    pokemonId = 16, speciesName = "Pidgey", nickname = "Jet",
                    status = NuzlockeEncounterStatus.CAUGHT, caughtLevel = 4
                )
            )
        )

        val restored = BackupCodec.importBackup(json).getOrThrow()
        assertEquals(1, restored.teams.size)
        assertEquals(2, restored.livingDex.size)
        assertEquals(LivingDexStatus.SHINY_CAUGHT, restored.livingDex[1].status)
        assertEquals(1, restored.leagueNodes.size)
        assertTrue(restored.leagueNodes[0].cleared)
        assertEquals(1, restored.leagueNodes[0].slots.size)
        assertEquals(1, restored.pcBox.size)
        assertEquals("Vee", restored.pcBox[0].nickname)
        assertTrue(restored.pcBox[0].isShiny)
        assertEquals(1, restored.nuzlockeRuns.size)
        assertEquals(21, restored.nuzlockeRuns[0].levelCap)
        assertEquals(1, restored.nuzlockeEncounters.size)
        assertEquals("Jet", restored.nuzlockeEncounters[0].nickname)
    }

    @Test
    fun backupCodecRemainsBackwardCompatibleWithLegacyV1Json() {
        val legacyJson = """
            {
              "schema": "dextactics-backup-v1",
              "exportedAt": 100,
              "teams": [],
              "replays": [],
              "wallet": { "pokeDollars": 900, "bag": { "poke_ball": 5 } }
            }
        """.trimIndent()
        val restored = BackupCodec.importBackup(legacyJson).getOrThrow()
        assertNotNull(restored.wallet)
        assertEquals(900, restored.wallet?.pokeDollars)
        assertTrue(restored.livingDex.isEmpty())
        assertTrue(restored.leagueNodes.isEmpty())
        assertTrue(restored.pcBox.isEmpty())
        assertTrue(restored.nuzlockeRuns.isEmpty())
    }

    @Test
    fun newDsChiptuneCuesSynthesizeValidClampedPcm() {
        listOf(DsSfxType.BALL_THROW, DsSfxType.BALL_BREAK_FREE, DsSfxType.SEAL_UNLOCK).forEach { sfx ->
            val pcm = DsChiptuneWaveform.synthesize(sfx)
            assertTrue("Expected non-empty PCM for $sfx", pcm.isNotEmpty())
            assertTrue("Expected audible energy for $sfx", pcm.any { it.toInt() != 0 })
        }
    }
}
