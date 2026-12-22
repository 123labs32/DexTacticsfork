package com.example.domain

/**
 * Pure Kotlin deterministic Gym Leader, Pokémon League Champion, Badge,
 * and Town Service generator for the DexTactics World Atlas.
 *
 * Uses regional naming cultures and Pokémon-style titles with balanced
 * type-matched battle rosters so any Gym or League can be launched
 * directly into the Battle Arena with one tap.
 */
object LocationLoreEngine {

    private val firstNamesByCulture: Map<RegionNamingCulture, List<String>> = mapOf(
        RegionNamingCulture.PIGMENT_HUE to listOf("Milo", "Sienna", "Tessa", "Bram", "Kira", "Devon", "Nora", "Gideon", "Vera", "Caleb"),
        RegionNamingCulture.BOTANY_WOOD to listOf("Koji", "Ren", "Hana", "Sora", "Yuki", "Takumi", "Mei", "Haru", "Aoi", "Kenji"),
        RegionNamingCulture.NATURE_COMPOUND to listOf("Flint", "Rowan", "Brooke", "Heath", "Cliff", "Robin", "Coral", "Reed", "Dale", "June"),
        RegionNamingCulture.WEATHER_SKY to listOf("Skyla", "Gale", "Cirrus", "Stratos", "Sunny", "Raine", "Breeze", "Storm", "Dawn", "Lark"),
        RegionNamingCulture.AROMATIC_FLORA to listOf("Celine", "Henri", "Camille", "Léo", "Amélie", "Julian", "Margot", "Nico", "Elise", "Luc"),
        RegionNamingCulture.PASTORAL_IBERIAN to listOf("Mateo", "Inez", "Arthur", "Clara", "Rafa", "Owen", "Lucia", "Toby", "Sofia", "Gavin")
    )

    private val leaderTitlesByType: Map<PokeType, List<String>> = mapOf(
        PokeType.GRASS to listOf("Botanist", "Orchard Keeper", "Greenhouse Ace"),
        PokeType.FIRE to listOf("Kiln Master", "Hearth Captain", "Cinder Striker"),
        PokeType.WATER to listOf("Harbor Skipper", "Tide Watcher", "Lagoon Diver"),
        PokeType.ELECTRIC to listOf("Grid Engineer", "Beacon Chief", "Circuit Spark"),
        PokeType.ICE to listOf("Glacier Scout", "Frost Artisan", "Alpine Guide"),
        PokeType.GROUND to listOf("Quarry Foreman", "Dune Tracker", "Canyon Warden"),
        PokeType.ROCK to listOf("Fossil Curator", "Ridge Climber", "Mason Leader"),
        PokeType.BUG to listOf("Apiary Keeper", "Canopy Ranger", "Amber Collector"),
        PokeType.POISON to listOf("Herb Chemist", "Bog Herbalist", "Bramble Tactician"),
        PokeType.GHOST to listOf("Bellringer", "Lantern Keeper", "Dusk Medium"),
        PokeType.PSYCHIC to listOf("Observatory Savant", "Optic Scholar", "Mind Weaver"),
        PokeType.DARK to listOf("Night Courier", "Alley Strategist", "Dusk Enforcer"),
        PokeType.STEEL to listOf("Foundry Smith", "Bridge Architect", "Iron Machinist"),
        PokeType.FAIRY to listOf("Ribbon Designer", "Patissier", "Stage Luminary"),
        PokeType.DRAGON to listOf("Peak Guardian", "Scale Historian", "Sky Tamer"),
        PokeType.FIGHTING to listOf("Dojo Master", "Ring Boxer", "Sparring Coach"),
        PokeType.FLYING to listOf("Wind Glider", "Cloud Courier", "Cliff Aviator"),
        PokeType.NORMAL to listOf("Town Mayor", "Guild Steward", "Veteran Ace")
    )

    private val badgeNamesByType: Map<PokeType, List<String>> = mapOf(
        PokeType.GRASS to listOf("Clover Badge", "Sprout Badge", "Petal Badge"),
        PokeType.FIRE to listOf("Hearth Badge", "Cinder Badge", "Kiln Badge"),
        PokeType.WATER to listOf("Tide Badge", "Harbor Badge", "Ripple Badge"),
        PokeType.ELECTRIC to listOf("Dynamo Badge", "Circuit Badge", "Spark Badge"),
        PokeType.ICE to listOf("Rime Badge", "Glacier Badge", "Frost Badge"),
        PokeType.GROUND to listOf("Loam Badge", "Mesa Badge", "Clay Badge"),
        PokeType.ROCK to listOf("Cobble Badge", "Basalt Badge", "Pebble Badge"),
        PokeType.BUG to listOf("Hive Badge", "Amber Badge", "Silk Badge"),
        PokeType.POISON to listOf("Bramble Badge", "Thistle Badge", "Vial Badge"),
        PokeType.GHOST to listOf("Lantern Badge", "Belfry Badge", "Dusk Badge"),
        PokeType.PSYCHIC to listOf("Prism Badge", "Lens Badge", "Chime Badge"),
        PokeType.DARK to listOf("Crescent Badge", "Night Badge", "Sable Badge"),
        PokeType.STEEL to listOf("Anvil Badge", "Girder Badge", "Rivet Badge"),
        PokeType.FAIRY to listOf("Ribbon Badge", "Bloom Badge", "Velvet Badge"),
        PokeType.DRAGON to listOf("Crest Badge", "Ridge Badge", "Fang Badge"),
        PokeType.FIGHTING to listOf("Knuckle Badge", "Spar Badge", "Belt Badge"),
        PokeType.FLYING to listOf("Updraft Badge", "Plume Badge", "Kite Badge"),
        PokeType.NORMAL to listOf("Guild Badge", "Compass Badge", "Hearthstone Badge")
    )

    private val quoteTemplates: Map<PokeType, String> = mapOf(
        PokeType.GRASS to "Steady roots weather every storm—let's see how your team grows!",
        PokeType.FIRE to "Turn up the heat! My forged squad never backs down from a clash.",
        PokeType.WATER to "Read the current or get swept off the deck. Show me your flow!",
        PokeType.ELECTRIC to "Stay sharp—one slip and my team will short-circuit your plan.",
        PokeType.ICE to "Patience carves glaciers. Let's test your nerve in the cold.",
        PokeType.GROUND to "Solid footing wins battles. Can you shake my foundation?",
        PokeType.ROCK to "Every fossil remembers a tougher foe. Stand firm, Challenger!",
        PokeType.BUG to "Small wings, sharp teamwork—never underestimate the swarm.",
        PokeType.POISON to "A clever plan lingers long after the first strike.",
        PokeType.GHOST to "Listen to the lanterns flicker. Are you sure who leads this dance?",
        PokeType.PSYCHIC to "I've mapped three turns ahead. Surprise me!",
        PokeType.DARK to "No fair lights out here—only crisp instincts win.",
        PokeType.STEEL to "Tempered steel bends for no one. Bring your strongest strikes!",
        PokeType.FAIRY to "Dazzle, disrupt, and finish with grace!",
        PokeType.DRAGON to "Only trainers who climbed this ridge earn my respect.",
        PokeType.FIGHTING to "Hands up, feet set! Show me true spirit in the ring.",
        PokeType.FLYING to "Ride the updraft and control the pace from above!",
        PokeType.NORMAL to "Classics endure for a reason. Ready for an honest match?"
    )

    private val townFlavors: List<String> = listOf(
        "Known for its fresh morning market, warm Poké Center hospitality, and friendly local breeders.",
        "Trainers gather here before crossing the next route to swap berries, maps, and battle tips.",
        "A breezy hub bustling with ferry crews, young challengers, and old stories of nearby peaks.",
        "Quiet cobblestone lanes lead straight to the town square where locals celebrate every badge win.",
        "Famous regionally for herbal tea, hand-crafted Poké Balls, and sunset views over the water.",
        "A vital rest stop stocked with supplies, field maps, and rumors of rare sightings off the beaten path."
    )

    // Curated iconic type-matched species pools for instant offline teams even before PokéAPI sync
    private val curatedByType: Map<PokeType, List<Triple<Int, String, String>>> = mapOf(
        PokeType.GRASS to listOf(Triple(1, "Bulbasaur", "bulbasaur"), Triple(3, "Venusaur", "venusaur"), Triple(182, "Bellossom", "bellossom"), Triple(407, "Roserade", "roserade"), Triple(549, "Lilligant", "lilligant"), Triple(812, "Rillaboom", "rillaboom")),
        PokeType.FIRE to listOf(Triple(4, "Charmander", "charmander"), Triple(6, "Charizard", "charizard"), Triple(59, "Arcanine", "arcanine"), Triple(609, "Chandelure", "chandelure"), Triple(637, "Volcarona", "volcarona"), Triple(911, "Skeledirge", "skeledirge")),
        PokeType.WATER to listOf(Triple(7, "Squirtle", "squirtle"), Triple(9, "Blastoise", "blastoise"), Triple(131, "Lapras", "lapras"), Triple(134, "Vaporeon", "vaporeon"), Triple(350, "Milotic", "milotic"), Triple(658, "Greninja", "greninja")),
        PokeType.ELECTRIC to listOf(Triple(25, "Pikachu", "pikachu"), Triple(26, "Raichu", "raichu"), Triple(135, "Jolteon", "jolteon"), Triple(181, "Ampharos", "ampharos"), Triple(405, "Luxray", "luxray"), Triple(479, "Rotom", "rotom")),
        PokeType.ICE to listOf(Triple(131, "Lapras", "lapras"), Triple(215, "Sneasel", "sneasel"), Triple(461, "Weavile", "weavile"), Triple(473, "Mamoswine", "mamoswine"), Triple(478, "Froslass", "froslass"), Triple(873, "Frosmoth", "frosmoth")),
        PokeType.GROUND to listOf(Triple(31, "Nidoqueen", "nidoqueen"), Triple(330, "Flygon", "flygon"), Triple(445, "Garchomp", "garchomp"), Triple(450, "Hippowdon", "hippowdon"), Triple(530, "Excadrill", "excadrill"), Triple(553, "Krookodile", "krookodile")),
        PokeType.ROCK to listOf(Triple(74, "Geodude", "geodude"), Triple(76, "Golem", "golem"), Triple(248, "Tyranitar", "tyranitar"), Triple(306, "Aggron", "aggron"), Triple(745, "Lycanroc", "lycanroc-midday"), Triple(934, "Garganacl", "garganacl")),
        PokeType.BUG to listOf(Triple(12, "Butterfree", "butterfree"), Triple(123, "Scyther", "scyther"), Triple(212, "Scizor", "scizor"), Triple(214, "Heracross", "heracross"), Triple(596, "Galvantula", "galvantula"), Triple(637, "Volcarona", "volcarona")),
        PokeType.POISON to listOf(Triple(34, "Nidoking", "nidoking"), Triple(94, "Gengar", "gengar"), Triple(169, "Crobat", "crobat"), Triple(407, "Roserade", "roserade"), Triple(748, "Toxapex", "toxapex"), Triple(980, "Clodsire", "clodsire")),
        PokeType.GHOST to listOf(Triple(92, "Gastly", "gastly"), Triple(94, "Gengar", "gengar"), Triple(478, "Froslass", "froslass"), Triple(609, "Chandelure", "chandelure"), Triple(778, "Mimikyu", "mimikyu-disguised"), Triple(887, "Dragapult", "dragapult")),
        PokeType.PSYCHIC to listOf(Triple(65, "Alakazam", "alakazam"), Triple(196, "Espeon", "espeon"), Triple(282, "Gardevoir", "gardevoir"), Triple(376, "Metagross", "metagross"), Triple(475, "Gallade", "gallade"), Triple(936, "Armarouge", "armarouge")),
        PokeType.DARK to listOf(Triple(197, "Umbreon", "umbreon"), Triple(229, "Houndoom", "houndoom"), Triple(248, "Tyranitar", "tyranitar"), Triple(359, "Absol", "absol"), Triple(553, "Krookodile", "krookodile"), Triple(983, "Kingambit", "kingambit")),
        PokeType.STEEL to listOf(Triple(208, "Steelix", "steelix"), Triple(212, "Scizor", "scizor"), Triple(306, "Aggron", "aggron"), Triple(376, "Metagross", "metagross"), Triple(448, "Lucario", "lucario"), Triple(823, "Corviknight", "corviknight")),
        PokeType.FAIRY to listOf(Triple(36, "Clefable", "clefable"), Triple(282, "Gardevoir", "gardevoir"), Triple(468, "Togekiss", "togekiss"), Triple(700, "Sylveon", "sylveon"), Triple(778, "Mimikyu", "mimikyu-disguised"), Triple(959, "Tinkaton", "tinkaton")),
        PokeType.DRAGON to listOf(Triple(149, "Dragonite", "dragonite"), Triple(330, "Flygon", "flygon"), Triple(373, "Salamence", "salamence"), Triple(445, "Garchomp", "garchomp"), Triple(635, "Hydreigon", "hydreigon"), Triple(887, "Dragapult", "dragapult")),
        PokeType.FIGHTING to listOf(Triple(68, "Machamp", "machamp"), Triple(214, "Heracross", "heracross"), Triple(448, "Lucario", "lucario"), Triple(475, "Gallade", "gallade"), Triple(534, "Conkeldurr", "conkeldurr"), Triple(979, "Annihilape", "annihilape")),
        PokeType.FLYING to listOf(Triple(18, "Pidgeot", "pidgeot"), Triple(169, "Crobat", "crobat"), Triple(227, "Skarmory", "skarmory"), Triple(398, "Staraptor", "staraptor"), Triple(468, "Togekiss", "togekiss"), Triple(823, "Corviknight", "corviknight")),
        PokeType.NORMAL to listOf(Triple(18, "Pidgeot", "pidgeot"), Triple(115, "Kangaskhan", "kangaskhan"), Triple(133, "Eevee", "eevee"), Triple(143, "Snorlax", "snorlax"), Triple(242, "Blissey", "blissey"), Triple(398, "Staraptor", "staraptor"))
    )

    private val championPool: List<Triple<Int, String, String>> = listOf(
        Triple(445, "Garchomp", "garchomp"),
        Triple(376, "Metagross", "metagross"),
        Triple(149, "Dragonite", "dragonite"),
        Triple(282, "Gardevoir", "gardevoir"),
        Triple(448, "Lucario", "lucario"),
        Triple(637, "Volcarona", "volcarona"),
        Triple(823, "Corviknight", "corviknight"),
        Triple(350, "Milotic", "milotic"),
        Triple(248, "Tyranitar", "tyranitar"),
        Triple(887, "Dragapult", "dragapult"),
        Triple(983, "Kingambit", "kingambit"),
        Triple(658, "Greninja", "greninja")
    )

    fun buildDossierForPin(
        pin: TtrpgPin,
        culture: RegionNamingCulture,
        regionSeed: Long,
        allPokemon: List<PokemonSummary> = emptyList(),
        allowedGens: Set<Int> = (1..9).toSet()
    ): LocationDossier? {
        val hash = pin.id.hashCode().toLong()
        val rng0 = BattleRngState(regionSeed xor (hash * 0x9E3779B97F4A7C15UL.toLong()))

        return when (pin.category) {
            TtrpgPinCategory.GYM -> buildGymDossier(pin, culture, rng0, allPokemon, allowedGens)
            TtrpgPinCategory.LEAGUE -> buildLeagueDossier(pin, culture, rng0, allPokemon, allowedGens)
            TtrpgPinCategory.CITY -> buildTownDossier(pin, isMajor = true, isPort = false, rng0)
            TtrpgPinCategory.PORT -> buildTownDossier(pin, isMajor = true, isPort = true, rng0)
            TtrpgPinCategory.TOWN -> buildTownDossier(pin, isMajor = false, isPort = false, rng0)
            TtrpgPinCategory.CAMP -> LocationDossier(
                flavorText = "A sheltered clearing with warm campfires, fresh water, and a calm spot to rest your team.",
                services = listOf(TownService.POKE_CENTER)
            )
            else -> null
        }
    }

    private fun buildGymDossier(
        pin: TtrpgPin,
        culture: RegionNamingCulture,
        rng0: BattleRngState,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>
    ): LocationDossier {
        val type = pin.specialtyType ?: PokeType.NORMAL
        val names = firstNamesByCulture[culture] ?: firstNamesByCulture.getValue(RegionNamingCulture.NATURE_COMPOUND)
        val titles = leaderTitlesByType[type] ?: listOf("Gym Leader")
        val badges = badgeNamesByType[type] ?: listOf("${type.displayName} Badge")

        val (nIdx, r1) = rng0.nextInt(names.size)
        val (tIdx, r2) = r1.nextInt(titles.size)
        val (bIdx, r3) = r2.nextInt(badges.size)

        val teamSize = when {
            pin.recommendedLevel >= 40 -> 5
            pin.recommendedLevel >= 26 -> 4
            else -> 3
        }
        val team = pickTypeTeam(type, teamSize, pin.recommendedLevel, r3, allPokemon, allowedGens)

        return LocationDossier(
            leaderName = names[nIdx],
            leaderTitle = "${type.displayName} ${titles[tIdx]}",
            badgeName = badges[bIdx],
            leaderQuote = quoteTemplates[type] ?: "Show me your best strategy!",
            leaderTeam = team,
            services = listOf(TownService.POKE_CENTER, TownService.POKE_MART),
            flavorText = "Sanctioned ${type.displayName}-type Gym awarding the ${badges[bIdx]}."
        )
    }

    private fun buildLeagueDossier(
        pin: TtrpgPin,
        culture: RegionNamingCulture,
        rng0: BattleRngState,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>
    ): LocationDossier {
        val names = firstNamesByCulture[culture] ?: firstNamesByCulture.getValue(RegionNamingCulture.NATURE_COMPOUND)
        val (nIdx, r1) = rng0.nextInt(names.size)
        var r = r1
        val used = mutableSetOf<Int>()
        val team = mutableListOf<LeaderPokemonSlot>()
        val pool = championPool.filter { PokemonEcologyEngine.generationOf(it.first) in allowedGens }
            .ifEmpty { championPool }

        val targetSize = 6
        while (team.size < targetSize && used.size < pool.size) {
            val (idx, nr) = r.nextInt(pool.size)
            r = nr
            val entry = pool[idx]
            if (used.add(entry.first)) {
                val lv = (pin.recommendedLevel - 3 + team.size).coerceIn(10, 100)
                val role = if (team.size == targetSize - 1) "Ace" else "Elite"
                team += LeaderPokemonSlot(entry.first, entry.second, lv, role)
            }
        }
        // If allowedGens narrowed the curated list below 6, fill from cached index
        if (team.size < targetSize && allPokemon.isNotEmpty()) {
            val extra = allPokemon
                .filter { it.id !in used && PokemonEcologyEngine.generationOf(it.id) in allowedGens && it.bst >= 480 }
                .ifEmpty { allPokemon.filter { it.id !in used } }
            for (p in extra.take(targetSize - team.size)) {
                used += p.id
                val lv = (pin.recommendedLevel - 2 + team.size).coerceIn(10, 100)
                team += LeaderPokemonSlot(p.id, p.displayName, lv, if (team.size == targetSize - 1) "Ace" else "Elite")
            }
        }

        return LocationDossier(
            leaderName = names[nIdx],
            leaderTitle = "Regional Champion",
            badgeName = "League Trophy",
            leaderQuote = "You conquered every ridge and badge to stand here. Give me your finest battle!",
            leaderTeam = team,
            services = listOf(TownService.POKE_CENTER, TownService.POKE_MART, TownService.MOVE_TUTOR),
            flavorText = "The pinnacle arena at the top of Victory Road."
        )
    }

    private fun buildTownDossier(
        pin: TtrpgPin,
        isMajor: Boolean,
        isPort: Boolean,
        rng0: BattleRngState
    ): LocationDossier {
        val services = mutableListOf(TownService.POKE_CENTER, TownService.POKE_MART)
        var r = rng0
        if (isPort) services += TownService.FERRY
        if (isMajor) {
            val extras = listOf(TownService.MOVE_TUTOR, TownService.DAY_CARE, TownService.BATTLE_CAFE)
            val (pick1, r1) = r.nextInt(extras.size)
            r = r1
            services += extras[pick1]
            val (coin, r2) = r.nextInt(2)
            r = r2
            if (coin == 0) {
                val (pick2, r3) = r.nextInt(extras.size)
                r = r3
                if (extras[pick2] !in services) services += extras[pick2]
            }
        } else {
            val (coin, r1) = r.nextInt(3)
            r = r1
            if (coin == 0) services += TownService.DAY_CARE
        }
        val (fIdx, _) = r.nextInt(townFlavors.size)
        return LocationDossier(
            services = services,
            flavorText = townFlavors[fIdx]
        )
    }

    private fun pickTypeTeam(
        type: PokeType,
        count: Int,
        baseLevel: Int,
        rng0: BattleRngState,
        allPokemon: List<PokemonSummary>,
        allowedGens: Set<Int>
    ): List<LeaderPokemonSlot> {
        var r = rng0
        val curated = (curatedByType[type] ?: curatedByType.getValue(PokeType.NORMAL))
            .filter { PokemonEcologyEngine.generationOf(it.first) in allowedGens }
            .ifEmpty { curatedByType[type] ?: curatedByType.getValue(PokeType.NORMAL) }

        val dexMatches = if (allPokemon.size >= 40) {
            allPokemon.filter { p ->
                type in p.types &&
                    PokemonEcologyEngine.generationOf(p.id) in allowedGens &&
                    p.id !in PokemonEcologyEngine.legendaryAndMythicalIds &&
                    (if (baseLevel >= 32) p.bst >= 420 else p.bst in 260..515)
            }
        } else emptyList()

        val result = mutableListOf<LeaderPokemonSlot>()
        val used = mutableSetOf<Int>()

        // Prefer matching cached index entries when available for variety
        if (dexMatches.size >= count) {
            val pool = dexMatches.toMutableList()
            repeat(count) { i ->
                val (idx, nr) = r.nextInt(pool.size)
                r = nr
                val p = pool.removeAt(idx)
                used += p.id
                val lv = (baseLevel - (count - 1 - i) * 2).coerceIn(5, 100)
                val role = if (i == count - 1) "Ace" else "Partner"
                result += LeaderPokemonSlot(p.id, p.displayName, lv, role)
            }
            return result
        }

        val sortedCurated = curated.toMutableList()
        while (result.size < count && sortedCurated.isNotEmpty()) {
            val (idx, nr) = r.nextInt(sortedCurated.size)
            r = nr
            val entry = sortedCurated.removeAt(idx)
            if (used.add(entry.first)) {
                val lv = (baseLevel - (count - 1 - result.size) * 2).coerceIn(5, 100)
                val role = if (result.size == count - 1) "Ace" else "Partner"
                result += LeaderPokemonSlot(entry.first, entry.second, lv, role)
            }
        }
        return result
    }
}
