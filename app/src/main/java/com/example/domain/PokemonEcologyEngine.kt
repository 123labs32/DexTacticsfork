package com.example.domain

/**
 * Pure Kotlin all-generation (Gen 1–9) ecological Pokémon placement & encounter roller.
 * Maps PokéAPI/Bulbapedia habitat groups, primary/secondary types, BST tiers, and curated
 * legendary/mythical species into thoughtful biome- and level-scaled TTRPG encounter tables.
 */
object PokemonEcologyEngine {

    val legendaryAndMythicalIds: Set<Int> = setOf(
        // Gen 1
        144, 145, 146, 150, 151,
        // Gen 2
        243, 244, 245, 249, 250, 251,
        // Gen 3
        377, 378, 379, 380, 381, 382, 383, 384, 385, 386,
        // Gen 4
        480, 481, 482, 483, 484, 485, 486, 487, 488, 489, 490, 491, 492, 493,
        // Gen 5
        494, 638, 639, 640, 641, 642, 643, 644, 645, 646, 647, 648, 649,
        // Gen 6
        716, 717, 718, 719, 720, 721,
        // Gen 7
        772, 773, 785, 786, 787, 788, 789, 790, 791, 792, 800, 801, 802, 807, 808, 809,
        // Gen 8
        888, 889, 890, 891, 892, 893, 894, 895, 896, 897, 898, 905,
        // Gen 9
        1001, 1002, 1003, 1004, 1007, 1008, 1014, 1015, 1016, 1017, 1024, 1025
    )

    val roamingIconicIds: Set<Int> = setOf(
        144, 145, 146, 243, 244, 245, 380, 381, 481, 488, 641, 642, 645, 894, 895, 1001, 1002, 1003, 1004
    )

    fun generationOf(pokemonId: Int): Int = when (pokemonId) {
        in 1..151 -> 1
        in 152..251 -> 2
        in 252..386 -> 3
        in 387..493 -> 4
        in 494..649 -> 5
        in 650..721 -> 6
        in 722..809 -> 7
        in 810..905 -> 8
        else -> 9
    }

    /** Returns affinity score (0..10) for how naturally a Pokémon belongs in `biome`. */
    fun biomeAffinity(types: List<PokeType>, pokemonId: Int, biome: TtrpgBiome): Int {
        if (types.isEmpty()) return if (biome == TtrpgBiome.GRASSLAND) 3 else 1
        val preferredTypes: Set<PokeType> = when (biome) {
            TtrpgBiome.DEEP_OCEAN -> setOf(PokeType.WATER, PokeType.DRAGON, PokeType.ICE, PokeType.DARK)
            TtrpgBiome.COASTAL_SEA -> setOf(PokeType.WATER, PokeType.FLYING, PokeType.ELECTRIC)
            TtrpgBiome.BEACH_COAST -> setOf(PokeType.WATER, PokeType.GROUND, PokeType.FLYING, PokeType.NORMAL)
            TtrpgBiome.GRASSLAND -> setOf(PokeType.NORMAL, PokeType.GRASS, PokeType.FLYING, PokeType.BUG, PokeType.ELECTRIC)
            TtrpgBiome.MEADOW_FLOWER -> setOf(PokeType.FAIRY, PokeType.GRASS, PokeType.BUG, PokeType.NORMAL, PokeType.PSYCHIC)
            TtrpgBiome.TEMPERATE_FOREST -> setOf(PokeType.GRASS, PokeType.BUG, PokeType.POISON, PokeType.NORMAL, PokeType.DARK, PokeType.FAIRY)
            TtrpgBiome.JUNGLE -> setOf(PokeType.GRASS, PokeType.BUG, PokeType.POISON, PokeType.DRAGON, PokeType.FIGHTING)
            TtrpgBiome.SWAMP_MARSH -> setOf(PokeType.POISON, PokeType.WATER, PokeType.GROUND, PokeType.GHOST, PokeType.BUG)
            TtrpgBiome.DESERT_DUNES -> setOf(PokeType.GROUND, PokeType.ROCK, PokeType.FIRE, PokeType.BUG, PokeType.FIGHTING)
            TtrpgBiome.BADLANDS_CANYON -> setOf(PokeType.ROCK, PokeType.GROUND, PokeType.FIRE, PokeType.FIGHTING, PokeType.DRAGON)
            TtrpgBiome.HIGHLAND_HILLS -> setOf(PokeType.FLYING, PokeType.NORMAL, PokeType.ROCK, PokeType.GRASS, PokeType.FIGHTING)
            TtrpgBiome.MOUNTAIN_PEAK -> setOf(PokeType.ROCK, PokeType.STEEL, PokeType.FLYING, PokeType.FIGHTING, PokeType.ICE, PokeType.DRAGON)
            TtrpgBiome.VOLCANIC_CALDERA -> setOf(PokeType.FIRE, PokeType.ROCK, PokeType.GROUND, PokeType.STEEL, PokeType.DARK)
            TtrpgBiome.TUNDRA -> setOf(PokeType.ICE, PokeType.STEEL, PokeType.WATER, PokeType.GROUND, PokeType.NORMAL)
            TtrpgBiome.SNOW_ALPINE -> setOf(PokeType.ICE, PokeType.FAIRY, PokeType.FLYING, PokeType.PSYCHIC, PokeType.GHOST)
            TtrpgBiome.ANCIENT_RUINS -> setOf(PokeType.GHOST, PokeType.PSYCHIC, PokeType.ROCK, PokeType.DRAGON, PokeType.DARK, PokeType.STEEL)
            TtrpgBiome.URBAN_METRO -> setOf(PokeType.ELECTRIC, PokeType.STEEL, PokeType.NORMAL, PokeType.POISON, PokeType.PSYCHIC, PokeType.DARK)
            TtrpgBiome.FRESHWATER_LAKE -> setOf(PokeType.WATER, PokeType.GRASS, PokeType.FLYING, PokeType.BUG, PokeType.ICE)
            TtrpgBiome.VICTORY_PASS -> setOf(PokeType.DRAGON, PokeType.FIGHTING, PokeType.ROCK, PokeType.STEEL, PokeType.GROUND, PokeType.PSYCHIC)
            TtrpgBiome.HARBOR_PIER -> setOf(PokeType.WATER, PokeType.FLYING, PokeType.ELECTRIC, PokeType.STEEL, PokeType.NORMAL)
        }
        var score = 0
        types.forEachIndexed { idx, t ->
            if (t in preferredTypes) score += if (idx == 0) 5 else 3
        }
        // Prevent non-Water/Flying land Pokémon from dominating open ocean
        if (biome == TtrpgBiome.DEEP_OCEAN && PokeType.WATER !in types && PokeType.DRAGON !in types) return 0
        if (biome == TtrpgBiome.COASTAL_SEA && PokeType.WATER !in types && PokeType.FLYING !in types) return 0
        if (biome == TtrpgBiome.FRESHWATER_LAKE && PokeType.WATER !in types && PokeType.FLYING !in types && PokeType.GRASS !in types) return 0
        // Slight diversity nudge so all biomes still pull varied iconic mons
        if (score > 0 && pokemonId in 1..1025) score += 1
        return score
    }

    /** Fallback starter pool when local Pokédex index hasn't been synced yet. */
    private val builtInFallbackRoster: List<PokemonSummary> = listOf(
        PokemonSummary(1, "bulbasaur", "Bulbasaur", listOf(PokeType.GRASS, PokeType.POISON), bst = 318),
        PokemonSummary(4, "charmander", "Charmander", listOf(PokeType.FIRE), bst = 309),
        PokemonSummary(7, "squirtle", "Squirtle", listOf(PokeType.WATER), bst = 314),
        PokemonSummary(16, "pidgey", "Pidgey", listOf(PokeType.NORMAL, PokeType.FLYING), bst = 251),
        PokemonSummary(25, "pikachu", "Pikachu", listOf(PokeType.ELECTRIC), bst = 320),
        PokemonSummary(37, "vulpix", "Vulpix", listOf(PokeType.FIRE), bst = 299),
        PokemonSummary(58, "growlithe", "Growlithe", listOf(PokeType.FIRE), bst = 350),
        PokemonSummary(74, "geodude", "Geodude", listOf(PokeType.ROCK, PokeType.GROUND), bst = 300),
        PokemonSummary(92, "gastly", "Gastly", listOf(PokeType.GHOST, PokeType.POISON), bst = 310),
        PokemonSummary(129, "magikarp", "Magikarp", listOf(PokeType.WATER), bst = 200),
        PokemonSummary(131, "lapras", "Lapras", listOf(PokeType.WATER, PokeType.ICE), bst = 535),
        PokemonSummary(133, "eevee", "Eevee", listOf(PokeType.NORMAL), bst = 325),
        PokemonSummary(144, "articuno", "Articuno", listOf(PokeType.ICE, PokeType.FLYING), bst = 580),
        PokemonSummary(145, "zapdos", "Zapdos", listOf(PokeType.ELECTRIC, PokeType.FLYING), bst = 580),
        PokemonSummary(146, "moltres", "Moltres", listOf(PokeType.FIRE, PokeType.FLYING), bst = 580),
        PokemonSummary(197, "umbreon", "Umbreon", listOf(PokeType.DARK), bst = 525),
        PokemonSummary(212, "scizor", "Scizor", listOf(PokeType.BUG, PokeType.STEEL), bst = 500),
        PokemonSummary(215, "sneasel", "Sneasel", listOf(PokeType.DARK, PokeType.ICE), bst = 430),
        PokemonSummary(248, "tyranitar", "Tyranitar", listOf(PokeType.ROCK, PokeType.DARK), bst = 600),
        PokemonSummary(249, "lugia", "Lugia", listOf(PokeType.PSYCHIC, PokeType.FLYING), bst = 680),
        PokemonSummary(282, "gardevoir", "Gardevoir", listOf(PokeType.PSYCHIC, PokeType.FAIRY), bst = 518),
        PokemonSummary(306, "aggron", "Aggron", listOf(PokeType.STEEL, PokeType.ROCK), bst = 530),
        PokemonSummary(330, "flygon", "Flygon", listOf(PokeType.GROUND, PokeType.DRAGON), bst = 520),
        PokemonSummary(359, "absol", "Absol", listOf(PokeType.DARK), bst = 465),
        PokemonSummary(376, "metagross", "Metagross", listOf(PokeType.STEEL, PokeType.PSYCHIC), bst = 600),
        PokemonSummary(384, "rayquaza", "Rayquaza", listOf(PokeType.DRAGON, PokeType.FLYING), bst = 680),
        PokemonSummary(445, "garchomp", "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), bst = 600),
        PokemonSummary(448, "lucario", "Lucario", listOf(PokeType.FIGHTING, PokeType.STEEL), bst = 525),
        PokemonSummary(473, "mamoswine", "Mamoswine", listOf(PokeType.ICE, PokeType.GROUND), bst = 530),
        PokemonSummary(479, "rotom", "Rotom", listOf(PokeType.ELECTRIC, PokeType.GHOST), bst = 440),
        PokemonSummary(553, "krookodile", "Krookodile", listOf(PokeType.GROUND, PokeType.DARK), bst = 519),
        PokemonSummary(609, "chandelure", "Chandelure", listOf(PokeType.GHOST, PokeType.FIRE), bst = 520),
        PokemonSummary(637, "volcarona", "Volcarona", listOf(PokeType.BUG, PokeType.FIRE), bst = 550),
        PokemonSummary(658, "greninja", "Greninja", listOf(PokeType.WATER, PokeType.DARK), bst = 530),
        PokemonSummary(681, "aegislash-shield", "Aegislash", listOf(PokeType.STEEL, PokeType.GHOST), bst = 500),
        PokemonSummary(745, "lycanroc-midday", "Lycanroc", listOf(PokeType.ROCK), bst = 487),
        PokemonSummary(778, "mimikyu-disguised", "Mimikyu", listOf(PokeType.GHOST, PokeType.FAIRY), bst = 476),
        PokemonSummary(823, "corviknight", "Corviknight", listOf(PokeType.FLYING, PokeType.STEEL), bst = 495),
        PokemonSummary(887, "dragapult", "Dragapult", listOf(PokeType.DRAGON, PokeType.GHOST), bst = 600),
        PokemonSummary(959, "tinkaton", "Tinkaton", listOf(PokeType.FAIRY, PokeType.STEEL), bst = 506),
        PokemonSummary(987, "flutter-mane", "Flutter Mane", listOf(PokeType.GHOST, PokeType.FAIRY), bst = 570),
        PokemonSummary(1002, "chien-pao", "Chien-Pao", listOf(PokeType.DARK, PokeType.ICE), bst = 570),
        PokemonSummary(1004, "chi-yu", "Chi-Yu", listOf(PokeType.DARK, PokeType.FIRE), bst = 570),
        PokemonSummary(1007, "koraidon", "Koraidon", listOf(PokeType.FIGHTING, PokeType.DRAGON), bst = 670),
        PokemonSummary(1008, "miraidon", "Miraidon", listOf(PokeType.ELECTRIC, PokeType.DRAGON), bst = 670)
    )

    private fun usablePool(allPokemon: List<PokemonSummary>, allowedGens: Set<Int>): List<PokemonSummary> {
        val base = if (allPokemon.size >= 40) allPokemon else builtInFallbackRoster
        val filtered = base.filter { generationOf(it.id) in allowedGens }
        return filtered.ifEmpty { base }
    }

    /**
     * Builds a deterministic, level-scaled, biome-matched encounter table for any tile on a region map.
     * Ensures Common / Uncommon / Rare / Secret slots pull intelligently from across allowed generations.
     */
    fun buildEncounterTable(
        allPokemon: List<PokemonSummary>,
        biome: TtrpgBiome,
        regionMinLevel: Int,
        regionMaxLevel: Int,
        tileDifficulty: Float, // 0.0 (starter edge) .. 1.0 (deep/late-game)
        allowedGens: Set<Int>,
        seed: Long,
        timeOfDay: TimeOfDay = TimeOfDay.DAY,
        weather: RegionWeather = RegionWeather.CLEAR,
        activeOutbreak: MassOutbreak? = null
    ): List<EncounterSlot> {
        val pool = usablePool(allPokemon, allowedGens)
        val nonLeg = pool.filter { it.id !in legendaryAndMythicalIds }
        val nightBoost = if (timeOfDay == TimeOfDay.NIGHT || timeOfDay == TimeOfDay.DUSK) {
            setOf(PokeType.GHOST, PokeType.DARK, PokeType.PSYCHIC, PokeType.FAIRY)
        } else if (timeOfDay == TimeOfDay.DAWN) {
            setOf(PokeType.FLYING, PokeType.BUG, PokeType.GRASS, PokeType.NORMAL)
        } else {
            emptySet()
        }
        val weatherBoost = weather.boostedTypes

        val scored = nonLeg.mapNotNull { p ->
            var aff = biomeAffinity(p.types, p.id, biome)
            if (aff <= 0) return@mapNotNull null
            if (p.types.any { it in nightBoost }) aff += 2
            if (p.types.any { it in weatherBoost }) aff += 3
            p to aff
        }.ifEmpty { nonLeg.map { it to 1 } }

        val targetBst = 280 + (tileDifficulty.coerceIn(0f, 1f) * 240).toInt()
        val span = (regionMaxLevel - regionMinLevel).coerceAtLeast(4)
        val centerLv = (regionMinLevel + span * tileDifficulty.coerceIn(0f, 1f)).toInt()
        val lvLow = (centerLv - 4).coerceAtLeast(1)
        val lvHigh = (centerLv + 4).coerceAtMost(100)

        var rng = BattleRngState(seed)
        fun pickWeighted(candidates: List<Pair<PokemonSummary, Int>>, count: Int, excludeIds: MutableSet<Int>): List<PokemonSummary> {
            val picked = mutableListOf<PokemonSummary>()
            val avail = candidates.filter { it.first.id !in excludeIds }.toMutableList()
            repeat(count) {
                if (avail.isEmpty()) return@repeat
                val total = avail.sumOf { it.second.coerceAtLeast(1) }
                val (r, next) = rng.nextInt(total)
                rng = next
                var acc = 0
                var chosenIdx = 0
                for (i in avail.indices) {
                    acc += avail[i].second.coerceAtLeast(1)
                    if (r < acc) { chosenIdx = i; break }
                }
                val item = avail.removeAt(chosenIdx).first
                picked += item
                excludeIds += item.id
            }
            return picked
        }

        val used = mutableSetOf<Int>()
        val commonCand = scored.filter { it.first.bst == 0 || it.first.bst <= targetBst + 50 }.ifEmpty { scored }
        val uncommonCand = scored.filter { it.first.bst == 0 || it.first.bst in (targetBst - 90)..(targetBst + 110) }.ifEmpty { scored }
        val rareCand = scored.filter { it.first.bst == 0 || it.first.bst >= 460 }.ifEmpty { scored }

        val result = mutableListOf<EncounterSlot>()
        if (activeOutbreak != null) {
            used += activeOutbreak.speciesId
            result += EncounterSlot(
                pokemonId = activeOutbreak.speciesId,
                displayName = activeOutbreak.displayName,
                types = activeOutbreak.types,
                rarityLabel = "Outbreak",
                weight = 48,
                minLevel = (activeOutbreak.level - 2).coerceAtLeast(1),
                maxLevel = (activeOutbreak.level + 2).coerceAtMost(100),
                generation = generationOf(activeOutbreak.speciesId)
            )
        }
        pickWeighted(commonCand, 3, used).forEach { p ->
            result += EncounterSlot(p.id, p.displayName, p.types, "Common", 20, lvLow, (lvLow + 4).coerceAtMost(lvHigh), generationOf(p.id))
        }
        pickWeighted(uncommonCand, 2, used).forEach { p ->
            result += EncounterSlot(p.id, p.displayName, p.types, "Uncommon", 14, (lvLow + 1).coerceAtMost(lvHigh), lvHigh, generationOf(p.id))
        }
        pickWeighted(rareCand, 2, used).forEach { p ->
            result += EncounterSlot(p.id, p.displayName, p.types, "Rare", 7, (centerLv).coerceAtMost(lvHigh), (lvHigh + 2).coerceAtMost(100), generationOf(p.id))
        }
        val legCand = pool.filter { it.id in legendaryAndMythicalIds && biomeAffinity(it.types, it.id, biome) > 0 }
        if (legCand.isNotEmpty()) {
            val (idx, next) = rng.nextInt(legCand.size)
            rng = next
            val leg = legCand[idx]
            result += EncounterSlot(leg.id, leg.displayName, leg.types, "Secret", 3, (lvHigh + 5).coerceAtLeast(50).coerceAtMost(85), (lvHigh + 10).coerceAtLeast(55).coerceAtMost(90), generationOf(leg.id))
        }
        return result
    }

    fun pickShrineLegendary(
        allPokemon: List<PokemonSummary>,
        biome: TtrpgBiome,
        allowedGens: Set<Int>,
        excludeIds: Set<Int>,
        rng: BattleRngState
    ): Pair<PokemonSummary, BattleRngState> {
        val pool = usablePool(allPokemon, allowedGens)
        val legPool = pool.filter { it.id in legendaryAndMythicalIds && it.id !in excludeIds }
            .ifEmpty { pool.filter { it.id in legendaryAndMythicalIds } }
            .ifEmpty { pool }
        val matched = legPool.filter { biomeAffinity(it.types, it.id, biome) >= 3 }.ifEmpty { legPool }
        val (idx, next) = rng.nextInt(matched.size)
        return matched[idx] to next
    }

    fun rollEncounter(
        table: List<EncounterSlot>,
        biomeName: String,
        seed: Long = System.nanoTime(),
        shinyMultiplier: Int = 1
    ): RolledEncounter? {
        if (table.isEmpty()) return null
        var rng = BattleRngState(seed)
        val total = table.sumOf { it.weight.coerceAtLeast(1) }
        val (pick, n1) = rng.nextInt(total)
        rng = n1
        var acc = 0
        var chosen = table.first()
        for (slot in table) {
            acc += slot.weight.coerceAtLeast(1)
            if (pick < acc) { chosen = slot; break }
        }
        val lvRange = (chosen.maxLevel - chosen.minLevel).coerceAtLeast(0)
        val (lvOff, n2) = rng.nextInt(lvRange + 1)
        rng = n2
        val effectiveDenom = (512 / shinyMultiplier.coerceIn(1, 16)).coerceAtLeast(8)
        val (shinyRoll, _) = rng.nextInt(effectiveDenom)
        return RolledEncounter(
            pokemonId = chosen.pokemonId,
            displayName = chosen.displayName,
            types = chosen.types,
            level = chosen.minLevel + lvOff,
            rarityLabel = chosen.rarityLabel,
            isShiny = shinyRoll == 0,
            generation = chosen.generation,
            biomeName = biomeName
        )
    }
}
