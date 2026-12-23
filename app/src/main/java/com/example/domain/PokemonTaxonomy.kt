package com.example.domain

import kotlin.math.abs

/**
 * Pure Kotlin (zero Android imports) All-Generation (Gen 1–9) Pokémon Ecological Taxonomy.
 *
 * Powers the AAA Pokémon Placement System by giving every species (1..1025) deterministic:
 * - Access/rarity tier (Baby, Common, Uncommon, Rare, Fossil, Starter, Pseudo, Paradox, UB, Sub-Legend, Box/Mythical)
 * - Evolution family root & stage (prevents Gible + Garchomp in the same zone and gates stage 3 off starter routes)
 * - Ecological role (Forager / Flock / Predator / Scavenger / Mystic / Apex)
 * - Preferred latitude band, elevation range, and remote-island endemicity flag
 * - Safe fallback display names so uncached Dex entries never render as raw "#ID" strings
 */
enum class EcologicalTier(val label: String, val wildAllowed: Boolean, val minDifficulty: Float) {
    BABY("Baby", true, 0.0f),
    COMMON_WILD("Common", true, 0.0f),
    UNCOMMON_WILD("Uncommon", true, 0.10f),
    RARE_WILD("Rare", true, 0.25f),
    FOSSIL("Fossil", true, 0.35f),
    STARTER("Starter", true, 0.45f),
    PSEUDO_LINE("Pseudo", true, 0.42f),
    PSEUDO_APEX("Pseudo Apex", true, 0.72f),
    PARADOX("Paradox", false, 1.0f),
    ULTRA_BEAST("Ultra Beast", false, 1.0f),
    SUB_LEGENDARY("Sub-Legendary", false, 1.0f),
    MYTHICAL_BOX("Legendary / Mythical", false, 1.0f)
}

enum class EcologicalRole(val maxPerZone: Int) {
    FORAGER(4),
    FLOCK(3),
    PREDATOR(2),
    SCAVENGER(2),
    MYSTIC(2),
    APEX(1)
}

data class SpeciesProfile(
    val id: Int,
    val tier: EcologicalTier,
    val stage: Int,              // 1 = basic/baby, 2 = middle/strong single, 3 = final/apex
    val familyRoot: Int,
    val role: EcologicalRole,
    val effectiveBst: Int,       // guaranteed > 0 even when PokéAPI detail isn't cached yet
    val preferredAbsLatMin: Float,
    val preferredAbsLatMax: Float,
    val preferredElevMin: Int,   // 0..100
    val preferredElevMax: Int,   // 0..100
    val isEndemicCandidate: Boolean
)

object PokemonTaxonomy {

    /** Box legendaries & mythicals (never on random wild tiles; shrines/events only). */
    val mythicalAndBoxIds: Set<Int> = setOf(
        150, 151,
        249, 250, 251,
        382, 383, 384, 385, 386,
        483, 484, 487, 489, 490, 491, 492, 493, 494,
        643, 644, 646, 647, 648, 649,
        716, 717, 718, 719, 720, 721,
        789, 790, 791, 792, 800, 801, 802, 807, 808, 809,
        888, 889, 890, 893, 898,
        1007, 1008, 1024, 1025
    )

    /** Sub-legendaries (trios, roamers, tapus, swords, treasures of ruin, etc.). */
    val subLegendaryIds: Set<Int> = setOf(
        144, 145, 146,
        243, 244, 245,
        377, 378, 379, 380, 381,
        480, 481, 482, 485, 486, 488,
        638, 639, 640, 641, 642, 645,
        772, 773, 785, 786, 787, 788,
        891, 892, 894, 895, 896, 897, 905,
        1001, 1002, 1003, 1004, 1014, 1015, 1016, 1017
    )

    /** Ultra Beasts (strictly excluded from standard wild grass/routes). */
    val ultraBeastIds: Set<Int> = setOf(
        793, 794, 795, 796, 797, 798, 799, 803, 804, 805, 806
    )

    /** Paradox Pokémon (Past/Future anomalies; strictly excluded from standard wild routes). */
    val paradoxIds: Set<Int> = setOf(
        984, 985, 986, 987, 988, 989, 990, 991, 992, 993, 994, 995,
        1005, 1006, 1009, 1010, 1020, 1021, 1022, 1023
    )

    /** Combined non-wild restricted set. */
    val nonWildRestrictedIds: Set<Int> =
        mythicalAndBoxIds + subLegendaryIds + ultraBeastIds + paradoxIds

    /** Pseudo-legendary apex final evolutions (BST 600). */
    val pseudoApexIds: Set<Int> = setOf(
        149, 248, 373, 376, 445, 635, 706, 784, 887, 998
    )

    /** Pseudo-legendary base & middle stages. */
    val pseudoLineIds: Set<Int> = setOf(
        147, 148, 246, 247, 371, 372, 374, 375, 443, 444,
        633, 634, 704, 705, 782, 783, 885, 886, 996, 997
    )

    /** Fossil lines (restricted to ruins, badlands, caves, volcanic/coast quarries). */
    val fossilIds: Set<Int> = setOf(
        138, 139, 140, 141, 142,
        345, 346, 347, 348,
        408, 409, 410, 411,
        564, 565, 566, 567,
        696, 697, 698, 699,
        880, 881, 882, 883
    )

    /** Starter species lines across Gen 1–9. */
    val starterIds: Set<Int> = setOf(
        1, 2, 3, 4, 5, 6, 7, 8, 9,
        152, 153, 154, 155, 156, 157, 158, 159, 160,
        252, 253, 254, 255, 256, 257, 258, 259, 260,
        387, 388, 389, 390, 391, 392, 393, 394, 395,
        495, 496, 497, 498, 499, 500, 501, 502, 503,
        650, 651, 652, 653, 654, 655, 656, 657, 658,
        722, 723, 724, 725, 726, 727, 728, 729, 730,
        810, 811, 812, 813, 814, 815, 816, 817, 818,
        906, 907, 908, 909, 910, 911, 912, 913, 914
    )

    /** Baby Pokémon (early-route meadows/town edges, never high-tier dungeon bosses). */
    val babyIds: Set<Int> = setOf(
        172, 173, 174, 175, 236, 238, 239, 240,
        298, 360,
        406, 433, 438, 439, 440, 446, 447, 458,
        848
    )

    /** Island/atoll endemic candidates for remote isolated landmasses. */
    val endemicIslandIds: Set<Int> = setOf(
        131, 171, 222, 226, 321, 369, 370, 457, 594, 691,
        741, 742, 743, 746, 747, 748, 764, 771, 779, 781,
        870, 871, 872, 873, 938, 939, 960, 961, 976, 978
    )

    /** Maps common multi-stage lines to (familyRootId, stage). */
    private val familyOverrides: Map<Int, Pair<Int, Int>> = buildMap {
        fun line3(a: Int, b: Int, c: Int) {
            put(a, a to 1); put(b, a to 2); put(c, a to 3)
        }
        fun line2(a: Int, b: Int) {
            put(a, a to 1); put(b, a to 2)
        }
        // Starters
        line3(1, 2, 3); line3(4, 5, 6); line3(7, 8, 9)
        line3(152, 153, 154); line3(155, 156, 157); line3(158, 159, 160)
        line3(252, 253, 254); line3(255, 256, 257); line3(258, 259, 260)
        line3(387, 388, 389); line3(390, 391, 392); line3(393, 394, 395)
        line3(495, 496, 497); line3(498, 499, 500); line3(501, 502, 503)
        line3(650, 651, 652); line3(653, 654, 655); line3(656, 657, 658)
        line3(722, 723, 724); line3(725, 726, 727); line3(728, 729, 730)
        line3(810, 811, 812); line3(813, 814, 815); line3(816, 817, 818)
        line3(906, 907, 908); line3(909, 910, 911); line3(912, 913, 914)
        // Pseudos
        line3(147, 148, 149); line3(246, 247, 248); line3(371, 372, 373)
        line3(374, 375, 376); line3(443, 444, 445); line3(633, 634, 635)
        line3(704, 705, 706); line3(782, 783, 784); line3(885, 886, 887); line3(996, 997, 998)
        // Iconic routes & biomes
        line3(10, 11, 12); line3(13, 14, 15); line3(16, 17, 18)
        line2(19, 20); line2(21, 22); line2(23, 24)
        put(172, 172 to 1); put(25, 172 to 2); put(26, 172 to 3)
        line2(27, 28); line3(29, 30, 31); line3(32, 33, 34)
        put(173, 173 to 1); put(35, 173 to 2); put(36, 173 to 3)
        line2(37, 38); put(174, 174 to 1); put(39, 174 to 2); put(40, 174 to 3)
        line3(41, 42, 169); line3(43, 44, 45); line3(60, 61, 62)
        line3(63, 64, 65); line3(66, 67, 68); line3(69, 70, 71)
        line2(72, 73); line3(74, 75, 76); line2(77, 78); line2(79, 80)
        line3(81, 82, 462); line2(84, 85); line2(86, 87); line2(88, 89)
        line2(90, 91); line3(92, 93, 94); line2(95, 208); line2(96, 97)
        line2(98, 99); line2(100, 101); line2(102, 103); line2(104, 105)
        line2(109, 110); line3(111, 112, 464); line2(116, 117); line2(120, 121)
        line2(123, 212); line2(129, 130)
        // Eeveelutions share root 133
        put(133, 133 to 1)
        listOf(134, 135, 136, 196, 197, 470, 471, 700).forEach { put(it, 133 to 2) }
        // Fossils
        line2(138, 139); line2(140, 141); line2(345, 346); line2(347, 348)
        line2(408, 409); line2(410, 411); line2(564, 565); line2(566, 567)
        line2(696, 697); line2(698, 699)
        // Popular mid/late lines
        line3(179, 180, 181); line3(280, 281, 282); line3(304, 305, 306)
        line3(328, 329, 330); line2(447, 448); line3(220, 221, 473)
        line3(551, 552, 553); line3(607, 608, 609); line2(636, 637)
        line2(679, 680); put(681, 679 to 3); line3(821, 822, 823)
        line3(957, 958, 959); line2(215, 461)
    }

    /** Fallback names for roamers/legendaries/starters so raw "#ID" strings never show up. */
    private val curatedNames: Map<Int, String> = mapOf(
        144 to "Articuno", 145 to "Zapdos", 146 to "Moltres", 150 to "Mewtwo", 151 to "Mew",
        243 to "Raikou", 244 to "Entei", 245 to "Suicune", 249 to "Lugia", 250 to "Ho-Oh", 251 to "Celebi",
        377 to "Regirock", 378 to "Regice", 379 to "Registeel", 380 to "Latias", 381 to "Latios",
        382 to "Kyogre", 383 to "Groudon", 384 to "Rayquaza", 385 to "Jirachi", 386 to "Deoxys",
        480 to "Uxie", 481 to "Mesprit", 482 to "Azelf", 483 to "Dialga", 484 to "Palkia",
        485 to "Heatran", 486 to "Regigigas", 487 to "Giratina", 488 to "Cresselia",
        489 to "Phione", 490 to "Manaphy", 491 to "Darkrai", 492 to "Shaymin", 493 to "Arceus",
        494 to "Victini", 638 to "Cobalion", 639 to "Terrakion", 640 to "Virizion",
        641 to "Tornadus", 642 to "Thundurus", 643 to "Reshiram", 644 to "Zekrom",
        645 to "Landorus", 646 to "Kyurem", 647 to "Keldeo", 648 to "Meloetta", 649 to "Genesect",
        716 to "Xerneas", 717 to "Yveltal", 718 to "Zygarde", 719 to "Diancie", 720 to "Hoopa", 721 to "Volcanion",
        785 to "Tapu Koko", 786 to "Tapu Lele", 787 to "Tapu Bulu", 788 to "Tapu Fini",
        791 to "Solgaleo", 792 to "Lunala", 800 to "Necrozma", 801 to "Magearna", 802 to "Marshadow",
        807 to "Zeraora", 808 to "Meltan", 809 to "Melmetal",
        888 to "Zacian", 889 to "Zamazenta", 890 to "Eternatus", 891 to "Kubfu", 892 to "Urshifu",
        893 to "Zarude", 894 to "Regieleki", 895 to "Regidrago", 896 to "Glastrier",
        897 to "Spectrier", 898 to "Calyrex", 905 to "Enamorus",
        1001 to "Wo-Chien", 1002 to "Chien-Pao", 1003 to "Ting-Lu", 1004 to "Chi-Yu",
        1007 to "Koraidon", 1008 to "Miraidon", 1014 to "Okidogi", 1015 to "Munkidori",
        1016 to "Fezandipiti", 1017 to "Ogerpon", 1024 to "Terapagos", 1025 to "Pecharunt"
    )

    fun curatedName(id: Int, knownName: String? = null): String {
        if (!knownName.isNullOrBlank() && !knownName.startsWith("Roaming #")) return knownName
        return curatedNames[id] ?: "Guardian #$id"
    }

    /** Estimates safe BST when a Pokémon's PokéAPI detail has not been cached locally yet (`bst == 0`). */
    fun estimateBst(pokemon: PokemonSummary): Int {
        if (pokemon.bst > 0) return pokemon.bst
        val id = pokemon.id
        return when {
            id in mythicalAndBoxIds -> 680
            id in subLegendaryIds -> 580
            id in ultraBeastIds -> 570
            id in paradoxIds -> 570
            id in pseudoApexIds -> 600
            id in pseudoLineIds -> 360
            id in babyIds -> 240
            id in starterIds -> when ((id - 1) % 3) {
                0 -> 312
                1 -> 415
                else -> 530
            }
            id in fossilIds -> if (id % 2 == 0) 355 else 495
            else -> {
                val ov = familyOverrides[id]
                when (ov?.second) {
                    1 -> 305
                    2 -> 425
                    3 -> 510
                    else -> 380 // Conservative mid-tier fallback so uncached mons don't flood starter routes
                }
            }
        }
    }

    fun classify(pokemon: PokemonSummary): SpeciesProfile {
        val id = pokemon.id
        val bst = estimateBst(pokemon)
        val fam = familyOverrides[id]
        val familyRoot = fam?.first ?: id
        val inferredStage = fam?.second ?: when {
            id in babyIds -> 1
            id in pseudoApexIds -> 3
            id in mythicalAndBoxIds || id in subLegendaryIds || id in ultraBeastIds || id in paradoxIds -> 3
            bst <= 345 -> 1
            bst <= 465 -> 2
            else -> 3
        }

        val tier = when {
            id in mythicalAndBoxIds -> EcologicalTier.MYTHICAL_BOX
            id in subLegendaryIds -> EcologicalTier.SUB_LEGENDARY
            id in ultraBeastIds -> EcologicalTier.ULTRA_BEAST
            id in paradoxIds -> EcologicalTier.PARADOX
            id in pseudoApexIds -> EcologicalTier.PSEUDO_APEX
            id in pseudoLineIds -> EcologicalTier.PSEUDO_LINE
            id in fossilIds -> EcologicalTier.FOSSIL
            id in starterIds -> EcologicalTier.STARTER
            id in babyIds -> EcologicalTier.BABY
            bst >= 500 || inferredStage >= 3 -> EcologicalTier.RARE_WILD
            bst >= 375 || inferredStage == 2 -> EcologicalTier.UNCOMMON_WILD
            else -> EcologicalTier.COMMON_WILD
        }

        val role = when {
            tier == EcologicalTier.MYTHICAL_BOX || tier == EcologicalTier.SUB_LEGENDARY ||
                tier == EcologicalTier.PARADOX || tier == EcologicalTier.ULTRA_BEAST ||
                tier == EcologicalTier.PSEUDO_APEX -> EcologicalRole.APEX
            PokeType.PSYCHIC in pokemon.types || PokeType.GHOST in pokemon.types || PokeType.FAIRY in pokemon.types ->
                EcologicalRole.MYSTIC
            PokeType.FLYING in pokemon.types || PokeType.BUG in pokemon.types ->
                EcologicalRole.FLOCK
            PokeType.DRAGON in pokemon.types || PokeType.FIRE in pokemon.types ||
                PokeType.FIGHTING in pokemon.types || PokeType.DARK in pokemon.types ->
                if (bst >= 470) EcologicalRole.PREDATOR else EcologicalRole.SCAVENGER
            PokeType.POISON in pokemon.types || PokeType.GROUND in pokemon.types || PokeType.ROCK in pokemon.types ->
                EcologicalRole.SCAVENGER
            else -> EcologicalRole.FORAGER
        }

        val (latMin, latMax) = when {
            PokeType.ICE in pokemon.types -> 38f to 90f
            PokeType.FIRE in pokemon.types -> 0f to 42f
            PokeType.GRASS in pokemon.types || PokeType.BUG in pokemon.types -> 0f to 58f
            PokeType.GROUND in pokemon.types -> 8f to 52f
            PokeType.DRAGON in pokemon.types -> 5f to 75f
            else -> 0f to 85f
        }

        val (elevMin, elevMax) = when {
            PokeType.ROCK in pokemon.types || PokeType.STEEL in pokemon.types -> 38 to 100
            PokeType.ICE in pokemon.types -> 45 to 100
            PokeType.WATER in pokemon.types -> 0 to 46
            PokeType.GRASS in pokemon.types || PokeType.BUG in pokemon.types || PokeType.NORMAL in pokemon.types -> 20 to 68
            PokeType.GHOST in pokemon.types || PokeType.DARK in pokemon.types -> 25 to 90
            else -> 15 to 85
        }

        return SpeciesProfile(
            id = id,
            tier = tier,
            stage = inferredStage,
            familyRoot = familyRoot,
            role = role,
            effectiveBst = bst,
            preferredAbsLatMin = latMin,
            preferredAbsLatMax = latMax,
            preferredElevMin = elevMin,
            preferredElevMax = elevMax,
            isEndemicCandidate = id in endemicIslandIds
        )
    }

    /** Multi-factor geographic & seasonal bonus (0..8) layered on top of biome type affinity. */
    fun environmentBonus(
        profile: SpeciesProfile,
        types: List<PokeType>,
        absLatDeg: Float,
        elevation: Int,
        isIsolatedIsland: Boolean,
        season: WorldSeason
    ): Int {
        var bonus = 0
        if (absLatDeg in profile.preferredAbsLatMin..profile.preferredAbsLatMax) bonus += 2
        if (elevation in profile.preferredElevMin..profile.preferredElevMax) bonus += 2
        if (isIsolatedIsland && profile.isEndemicCandidate) bonus += 4
        if (season == WorldSeason.WINTER && PokeType.ICE in types) bonus += 3
        if (season == WorldSeason.SPRING && (PokeType.FAIRY in types || PokeType.GRASS in types)) bonus += 2
        if (season == WorldSeason.SUMMER && (PokeType.FIRE in types || PokeType.BUG in types)) bonus += 2
        if (season == WorldSeason.AUTUMN && (PokeType.GHOST in types || PokeType.DARK in types)) bonus += 2
        return bonus
    }

    /**
     * Checks whether a species is ecologically fair & balanced for a tile's difficulty & max level.
     * Enforces:
     * - Zero Legendaries, Sub-Legendaries, Mythicals, Paradox Pokémon, or Ultra Beasts on wild tiles.
     * - Zero final-stage Pseudo-Legendaries (BST 600) below late-game routes (diff >= 0.72 / lv >= 42).
     * - Zero Stage 3 fully-evolved species on starter routes (diff < 0.30).
     * - Baby Pokémon limited to calm early/mid zones (diff <= 0.48).
     * - Fossils limited to ruins/badlands/peak/volcanic/coast/victory pass.
     */
    fun isAllowedInSlot(
        profile: SpeciesProfile,
        biome: TtrpgBiome,
        tileDifficulty: Float,
        raritySlot: String // "Common", "Uncommon", "Rare"
    ): Boolean {
        if (!profile.tier.wildAllowed) return false
        val d = tileDifficulty.coerceIn(0f, 1f)
        if (profile.tier == EcologicalTier.BABY && (raritySlot == "Rare" || d > 0.50f)) return false
        if (profile.tier == EcologicalTier.FOSSIL) {
            val fossilOk = biome in setOf(
                TtrpgBiome.ANCIENT_RUINS, TtrpgBiome.BADLANDS_CANYON, TtrpgBiome.DESERT_DUNES,
                TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.VOLCANIC_CALDERA, TtrpgBiome.BEACH_COAST,
                TtrpgBiome.VICTORY_PASS
            )
            if (!fossilOk || d < 0.25f) return false
        }
        if (profile.tier == EcologicalTier.PSEUDO_APEX && (raritySlot != "Rare" || d < 0.72f)) return false
        if (profile.tier == EcologicalTier.PSEUDO_LINE && (raritySlot == "Common" || d < 0.40f)) return false
        if (profile.tier == EcologicalTier.STARTER && (raritySlot == "Common" || d < 0.45f)) return false

        return when (raritySlot) {
            "Common" -> when {
                d < 0.30f -> profile.stage == 1 && profile.effectiveBst <= 360
                d < 0.62f -> profile.stage <= 2 && profile.effectiveBst <= 440
                else -> profile.stage <= 2 && profile.effectiveBst <= 490
            }
            "Uncommon" -> when {
                d < 0.30f -> profile.stage <= 2 && profile.effectiveBst <= 430
                d < 0.62f -> profile.stage <= 2 && profile.effectiveBst <= 495
                else -> profile.effectiveBst in 390..540
            }
            else -> when { // "Rare"
                d < 0.30f -> profile.stage <= 2 && profile.effectiveBst <= 480
                d < 0.62f -> profile.effectiveBst in 430..555
                else -> profile.effectiveBst >= 460
            }
        }
    }

    /** Computes deterministic pack size (leader + companions) scaled by role & difficulty. */
    fun packSizeFor(role: EcologicalRole, tileDifficulty: Float, rng: BattleRngState): Pair<Int, BattleRngState> {
        val (roll, next) = rng.nextInt(100)
        val count = when (role) {
            EcologicalRole.FLOCK -> if (roll < 55) 3 else 2
            EcologicalRole.FORAGER -> if (roll < 35) 2 else 1
            EcologicalRole.SCAVENGER -> if (roll < 25) 2 else 1
            EcologicalRole.PREDATOR -> if (tileDifficulty > 0.65f && roll < 20) 2 else 1
            EcologicalRole.MYSTIC, EcologicalRole.APEX -> 1
        }
        return count to next
    }

    /** Rough climate distance check for species fallback sorting. */
    fun latFitPenalty(absLatDeg: Float, profile: SpeciesProfile): Float {
        if (absLatDeg in profile.preferredAbsLatMin..profile.preferredAbsLatMax) return 0f
        return minOf(abs(absLatDeg - profile.preferredAbsLatMin), abs(absLatDeg - profile.preferredAbsLatMax))
    }
}
