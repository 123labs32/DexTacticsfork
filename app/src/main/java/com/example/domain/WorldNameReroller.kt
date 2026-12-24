package com.example.domain

/**
 * Pure Kotlin safe re-namer for existing saved TTRPG worlds.
 * Replaces AI-ish region, town, port, dungeon, shrine, gym, and leader names
 * with crisp Johto/Sinnoh-inspired syllables and everyday human names while
 * keeping every ID, coordinate, terrain tile, fog mask, note, and custom GM pin intact.
 */
object WorldNameReroller {

    private val freshLeaderNames = listOf(
        "Kenji", "Hana", "Mina", "Sora", "Taro", "Yuki", "Ren", "Aoi",
        "Tessa", "Ben", "Nora", "Sam", "Claire", "Marco", "Kate", "Leo",
        "Maya", "Omar", "Devon", "Cole", "Nadia", "Grant", "Owen", "Lucia"
    )

    fun rerollWorld(
        world: TtrpgWorld,
        nonce: Long = System.currentTimeMillis()
    ): TtrpgWorld {
        var rng = BattleRngState(world.seed xor (nonce * 0x517CC1B727220A95L) xor 0x3A17B9L)
        val usedRegions = mutableSetOf<String>()
        val usedPlaces = mutableSetOf<String>()

        val nextRegions = world.regions.map { region ->
            val (nextName, r1) = WorldNamingEngine.regionName(region.namingCulture, usedRegions, rng)
            rng = r1
            usedRegions += nextName
            region.copy(name = nextName)
        }

        val regionById = nextRegions.associateBy { it.id }

        val nextPins = world.pins.map { pin ->
            val region = regionById[pin.regionId]
            val culture = region?.namingCulture ?: RegionNamingCulture.NATURE_COMPOUND
            val biome = region?.biomeAt(pin.tileX, pin.tileY) ?: TtrpgBiome.GRASSLAND

            val newTitle = when (pin.category) {
                TtrpgPinCategory.TOWN -> {
                    val (t, rNext) = WorldNamingEngine.starterTown(culture, usedPlaces, rng)
                    rng = rNext
                    usedPlaces += t
                    t
                }
                TtrpgPinCategory.CITY -> {
                    val (t, rNext) = WorldNamingEngine.city(culture, usedPlaces, rng)
                    rng = rNext
                    usedPlaces += t
                    t
                }
                TtrpgPinCategory.PORT -> {
                    val (t, rNext) = WorldNamingEngine.port(culture, usedPlaces, rng)
                    rng = rNext
                    usedPlaces += t
                    t
                }
                TtrpgPinCategory.DUNGEON -> {
                    val (t, rNext) = WorldNamingEngine.dungeon(culture, biome, usedPlaces, rng)
                    rng = rNext
                    usedPlaces += t
                    t
                }
                TtrpgPinCategory.SHRINE -> {
                    val (t, rNext) = WorldNamingEngine.shrine(culture, usedPlaces, rng)
                    rng = rNext
                    usedPlaces += t
                    t
                }
                TtrpgPinCategory.GYM -> {
                    val spec = pin.specialtyType ?: PokeType.NORMAL
                    val (t, rNext) = WorldNamingEngine.gymName(culture, spec, rng)
                    rng = rNext
                    t
                }
                // Preserve user-authored GM notes, quests, camps, league, roaming, and danger titles.
                TtrpgPinCategory.LEAGUE,
                TtrpgPinCategory.ROAMING,
                TtrpgPinCategory.CAMP,
                TtrpgPinCategory.QUEST,
                TtrpgPinCategory.DANGER,
                TtrpgPinCategory.GM_NOTE -> pin.title
            }

            val nextDossier = pin.dossier?.let { dos ->
                if (dos.leaderName.isNotBlank()) {
                    val (lIdx, rNext) = rng.nextInt(freshLeaderNames.size)
                    rng = rNext
                    val nextLeader = freshLeaderNames[lIdx]
                    dos.copy(leaderName = nextLeader)
                } else dos
            }

            pin.copy(title = newTitle, dossier = nextDossier)
        }

        return world.copy(
            regions = nextRegions,
            pins = nextPins,
            updatedAt = System.currentTimeMillis()
        )
    }

    /** Refreshes existing faction names and capitals to grounded everyday groups while keeping relation/strength. */
    fun rerollFactionNames(
        factions: List<FactionStateModel>,
        worldSeed: Long,
        regions: List<TtrpgRegion>
    ): List<FactionStateModel> {
        if (factions.isEmpty()) return factions
        val fresh = WorldFrontsAndFactionsEngine.generateDefaultFactions(
            worldId = factions.first().worldId,
            worldSeed = worldSeed,
            regions = regions
        )
        return factions.mapIndexed { idx, old ->
            val template = fresh[idx % fresh.size]
            old.copy(
                name = template.name,
                ethos = template.ethos,
                capitalName = template.capitalName,
                updatedAt = System.currentTimeMillis()
            )
        }
    }
}
