package com.example.domain

data class MetaThreat(
    val pokemonId: Int,
    val name: String,
    val tierTag: String,
    val types: List<PokeType>,
    val baseStats: StatsBlock,
    val nature: Nature,
    val ivs: StatsBlock = StatsBlock.MAX_IVS,
    val evs: StatsBlock,
    val heldItem: HeldItem = HeldItem.NONE,
    val ability: String,
    val teraType: PokeType? = null
) {
    val statsAt50: StatsBlock = MainlineMechanics.calculateStats(baseStats, ivs, evs, 50, nature, pokemonId)
    val artworkUrl: String get() = artworkUrlFor(pokemonId, shiny = false)
    fun displayArtwork(shiny: Boolean): String = artworkUrlFor(pokemonId, shiny = shiny)
}

/**
 * Offline competitive benchmark gauntlet (24 iconic OU & VGC threats) powering instant
 * Showdown-style "One vs All" matchup analysis.
 */
object MetaGauntlet {
    val threats: List<MetaThreat> = listOf(
        MetaThreat(987, "Flutter Mane", "VGC S+", listOf(PokeType.GHOST, PokeType.FAIRY), StatsBlock(55, 55, 55, 135, 135, 135), Nature.TIMID, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 4, spa = 252, spe = 252), HeldItem.CHOICE_SPECS, "Protosynthesis", PokeType.FAIRY),
        MetaThreat(727, "Incineroar", "VGC S+", listOf(PokeType.FIRE, PokeType.DARK), StatsBlock(95, 115, 90, 80, 90, 60), Nature.CAREFUL, StatsBlock.MAX_IVS, StatsBlock(hp = 244, def = 76, spd = 156, spe = 28), HeldItem.SITRUS_BERRY, "Intimidate", PokeType.GRASS),
        MetaThreat(812, "Rillaboom", "VGC S", listOf(PokeType.GRASS), StatsBlock(100, 125, 90, 60, 70, 85), Nature.ADAMANT, StatsBlock.MAX_IVS, StatsBlock(hp = 252, atk = 116, def = 4, spd = 60, spe = 76), HeldItem.ASSAULT_VEST, "Grassy Surge", PokeType.FIRE),
        MetaThreat(892, "Urshifu (Single)", "VGC S", listOf(PokeType.FIGHTING, PokeType.DARK), StatsBlock(100, 130, 100, 63, 60, 97), Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, spd = 4, spe = 252), HeldItem.FOCUS_SASH, "Unseen Fist", PokeType.DARK),
        MetaThreat(1000, "Gholdengo", "OU S+", listOf(PokeType.STEEL, PokeType.GHOST), StatsBlock(87, 60, 95, 133, 91, 84), Nature.TIMID, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.CHOICE_SCARF, "Good As Gold", PokeType.STEEL),
        MetaThreat(983, "Kingambit", "OU S+", listOf(PokeType.DARK, PokeType.STEEL), StatsBlock(100, 135, 120, 60, 85, 50), Nature.ADAMANT, StatsBlock.MAX_IVS, StatsBlock(hp = 212, atk = 252, spe = 44), HeldItem.ASSAULT_VEST, "Supreme Overlord", PokeType.DARK),
        MetaThreat(984, "Great Tusk", "OU S", listOf(PokeType.GROUND, PokeType.FIGHTING), StatsBlock(115, 131, 131, 53, 53, 87), Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, spd = 4, spe = 252), HeldItem.HEAVY_DUTY_BOOTS, "Protosynthesis", PokeType.STEEL),
        MetaThreat(887, "Dragapult", "OU S", listOf(PokeType.DRAGON, PokeType.GHOST), StatsBlock(88, 120, 75, 100, 75, 142), Nature.TIMID, StatsBlock.MAX_IVS, StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.CHOICE_SPECS, "Infiltrator", PokeType.GHOST),
        MetaThreat(645, "Landorus", "VGC S", listOf(PokeType.GROUND, PokeType.FLYING), StatsBlock(89, 125, 90, 115, 80, 101), Nature.TIMID, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.LIFE_ORB, "Sheer Force", PokeType.POISON),
        MetaThreat(1002, "Chien-Pao", "VGC S", listOf(PokeType.DARK, PokeType.ICE), StatsBlock(80, 120, 80, 90, 65, 135), Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, def = 4, spe = 252), HeldItem.FOCUS_SASH, "Sword Of Ruin", PokeType.GHOST),
        MetaThreat(1004, "Chi-Yu", "VGC A+", listOf(PokeType.DARK, PokeType.FIRE), StatsBlock(55, 80, 80, 135, 120, 100), Nature.MODEST, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 4, spa = 252, spe = 252), HeldItem.CHOICE_SCARF, "Beads Of Ruin", PokeType.GHOST),
        MetaThreat(1021, "Raging Bolt", "VGC S", listOf(PokeType.ELECTRIC, PokeType.DRAGON), StatsBlock(125, 73, 91, 137, 89, 75), Nature.MODEST, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 196, def = 4, spa = 252, spd = 4, spe = 52), HeldItem.ASSAULT_VEST, "Protosynthesis", PokeType.FAIRY),
        MetaThreat(1006, "Iron Valiant", "OU A+", listOf(PokeType.FAIRY, PokeType.FIGHTING), StatsBlock(74, 130, 90, 120, 60, 116), Nature.NAIVE, StatsBlock.MAX_IVS, StatsBlock(atk = 4, spa = 252, spe = 252), HeldItem.LIFE_ORB, "Quark Drive", PokeType.FAIRY),
        MetaThreat(149, "Dragonite", "OU A+", listOf(PokeType.DRAGON, PokeType.FLYING), StatsBlock(91, 134, 95, 100, 100, 80), Nature.ADAMANT, StatsBlock.MAX_IVS, StatsBlock(atk = 252, spd = 4, spe = 252), HeldItem.HEAVY_DUTY_BOOTS, "Multiscale", PokeType.NORMAL),
        MetaThreat(472, "Gliscor", "OU A+", listOf(PokeType.GROUND, PokeType.FLYING), StatsBlock(75, 95, 125, 45, 75, 95), Nature.IMPISH, StatsBlock.MAX_IVS, StatsBlock(hp = 244, def = 252, spd = 12), HeldItem.NONE, "Poison Heal", PokeType.WATER),
        MetaThreat(823, "Corviknight", "OU A", listOf(PokeType.FLYING, PokeType.STEEL), StatsBlock(98, 87, 105, 53, 85, 67), Nature.IMPISH, StatsBlock.MAX_IVS, StatsBlock(hp = 252, def = 168, spd = 88), HeldItem.ROCKY_HELMET, "Pressure", PokeType.DRAGON),
        MetaThreat(748, "Toxapex", "OU A", listOf(PokeType.POISON, PokeType.WATER), StatsBlock(50, 63, 152, 53, 142, 35), Nature.BOLD, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 252, def = 192, spd = 64), HeldItem.BLACK_SLUDGE, "Regenerator", PokeType.FAIRY),
        MetaThreat(591, "Amoonguss", "VGC S", listOf(PokeType.GRASS, PokeType.POISON), StatsBlock(114, 85, 70, 85, 80, 30), Nature.RELAXED, StatsBlock(31, 0, 31, 31, 31, 0), StatsBlock(hp = 236, def = 156, spd = 116), HeldItem.ROCKY_HELMET, "Regenerator", PokeType.WATER),
        MetaThreat(485, "Heatran", "OU A", listOf(PokeType.FIRE, PokeType.STEEL), StatsBlock(91, 90, 106, 130, 106, 77), Nature.CALM, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 252, spd = 228, spe = 28), HeldItem.LEFTOVERS, "Flash Fire", PokeType.GRASS),
        MetaThreat(1003, "Ting-Lu", "OU S", listOf(PokeType.DARK, PokeType.GROUND), StatsBlock(155, 110, 125, 55, 80, 45), Nature.CAREFUL, StatsBlock.MAX_IVS, StatsBlock(hp = 252, def = 4, spd = 252), HeldItem.LEFTOVERS, "Vessel Of Ruin", PokeType.POISON),
        MetaThreat(279, "Pelipper", "VGC A", listOf(PokeType.WATER, PokeType.FLYING), StatsBlock(60, 50, 100, 95, 70, 65), Nature.BOLD, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 252, def = 252, spd = 4), HeldItem.FOCUS_SASH, "Drizzle", PokeType.GHOST),
        MetaThreat(248, "Tyranitar", "OU B+", listOf(PokeType.ROCK, PokeType.DARK), StatsBlock(100, 134, 110, 95, 100, 61), Nature.ADAMANT, StatsBlock.MAX_IVS, StatsBlock(hp = 252, atk = 252, spd = 4), HeldItem.ASSAULT_VEST, "Sand Stream", PokeType.FLYING),
        MetaThreat(445, "Garchomp", "OU B+", listOf(PokeType.DRAGON, PokeType.GROUND), StatsBlock(108, 130, 95, 80, 85, 102), Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, spd = 4, spe = 252), HeldItem.LIFE_ORB, "Rough Skin", PokeType.GROUND),
        MetaThreat(637, "Volcarona", "OU A+", listOf(PokeType.BUG, PokeType.FIRE), StatsBlock(85, 60, 65, 135, 105, 100), Nature.TIMID, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.HEAVY_DUTY_BOOTS, "Flame Body", PokeType.GRASS)
    )
}
