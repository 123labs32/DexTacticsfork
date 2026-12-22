package com.example.domain

data class EvSpreadPreset(
    val id: String,
    val label: String,
    val roleTag: String,
    val nature: Nature,
    val ivs: StatsBlock,
    val evs: StatsBlock,
    val suggestedItem: HeldItem = HeldItem.NONE,
    val suggestedTera: PokeType? = null
) {
    val summary: String
        get() {
            val parts = mutableListOf<String>()
            if (evs.hp > 0) parts.add("${evs.hp} HP")
            if (evs.atk > 0) parts.add("${evs.atk} Atk")
            if (evs.def > 0) parts.add("${evs.def} Def")
            if (evs.spa > 0) parts.add("${evs.spa} SpA")
            if (evs.spd > 0) parts.add("${evs.spd} SpD")
            if (evs.spe > 0) parts.add("${evs.spe} Spe")
            return "${nature.displayName} · ${parts.joinToString(" / ")}"
        }
}

object CompetitivePresets {

    private val curatedById: Map<Int, List<EvSpreadPreset>> = mapOf(
        // Charizard
        6 to listOf(
            EvSpreadPreset("zard_spec", "Sun Wallbreaker", "Choice Specs", Nature.TIMID, StatsBlock.MAX_IVS, StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.CHOICE_SPECS, PokeType.FIRE),
            EvSpreadPreset("zard_dd", "Dragon Dance", "Sweeper", Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, def = 4, spe = 252), HeldItem.HEAVY_DUTY_BOOTS, PokeType.DRAGON)
        ),
        // Gengar
        94 to listOf(
            EvSpreadPreset("gengar_lo", "Fast Attacker", "Sweeper", Nature.TIMID, StatsBlock.MAX_IVS, StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.FOCUS_SASH, PokeType.GHOST)
        ),
        // Tyranitar
        248 to listOf(
            EvSpreadPreset("ttar_av", "Sand Tank", "Assault Vest", Nature.ADAMANT, StatsBlock.MAX_IVS, StatsBlock(hp = 252, atk = 252, spd = 4), HeldItem.ASSAULT_VEST, PokeType.FLYING),
            EvSpreadPreset("ttar_dd", "DD Sweeper", "Setup", Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, spd = 4, spe = 252), HeldItem.WEAKNESS_POLICY, PokeType.ROCK)
        ),
        // Garchomp
        445 to listOf(
            EvSpreadPreset("chomp_sd", "Swords Dance", "Wallbreaker", Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, spd = 4, spe = 252), HeldItem.LIFE_ORB, PokeType.GROUND),
            EvSpreadPreset("chomp_tank", "Rough Skin Wall", "Tank", Nature.IMPISH, StatsBlock.MAX_IVS, StatsBlock(hp = 252, def = 160, spe = 96), HeldItem.ROCKY_HELMET, PokeType.STEEL)
        ),
        // Incineroar
        727 to listOf(
            EvSpreadPreset("incin_vgc", "VGC Pivot", "Intimidate", Nature.CAREFUL, StatsBlock.MAX_IVS, StatsBlock(hp = 244, atk = 4, def = 76, spd = 156, spe = 28), HeldItem.SITRUS_BERRY, PokeType.GRASS)
        ),
        // Dragapult
        887 to listOf(
            EvSpreadPreset("pult_specs", "Specs Breaker", "Special", Nature.TIMID, StatsBlock.MAX_IVS, StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.CHOICE_SPECS, PokeType.GHOST),
            EvSpreadPreset("pult_band", "Choice Band", "Physical", Nature.JOLLY, StatsBlock.MAX_IVS, StatsBlock(atk = 252, spd = 4, spe = 252), HeldItem.CHOICE_BAND, PokeType.DRAGON)
        ),
        // Flutter Mane
        987 to listOf(
            EvSpreadPreset("flutter_vgc", "Specs Sweeper", "VGC S-Tier", Nature.TIMID, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 4, spa = 252, spe = 252), HeldItem.CHOICE_SPECS, PokeType.FAIRY),
            EvSpreadPreset("flutter_bulky", "Bulky Booster", "Support", Nature.MODEST, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 116, def = 204, spa = 116, spd = 4, spe = 68), HeldItem.LIFE_ORB, PokeType.FAIRY)
        ),
        // Kingambit
        983 to listOf(
            EvSpreadPreset("gambit_sd", "Supreme Overlord", "Cleaner", Nature.ADAMANT, StatsBlock.MAX_IVS, StatsBlock(hp = 212, atk = 252, spe = 44), HeldItem.ASSAULT_VEST, PokeType.DARK)
        ),
        // Gholdengo
        1000 to listOf(
            EvSpreadPreset("ghold_scarf", "Make It Rain Scarf", "Speed Control", Nature.TIMID, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(spa = 252, spd = 4, spe = 252), HeldItem.CHOICE_SCARF, PokeType.STEEL),
            EvSpreadPreset("ghold_np", "Nasty Plot Bulky", "Balance", Nature.BOLD, StatsBlock(31, 0, 31, 31, 31, 31), StatsBlock(hp = 252, def = 196, spe = 60), HeldItem.LEFTOVERS, PokeType.FAIRY)
        )
    )

    /**
     * Returns curated Smogon/VGC presets (when available) plus smart stat-driven templates
     * so every one of the 1,025 Pokémon gets instant legal competitive spreads.
     */
    fun presetsFor(detail: PokemonDetail): List<EvSpreadPreset> =
        presetsFor(detail.id, detail.baseStats, detail.types.firstOrNull())

    fun presetsFor(pokemonId: Int, base: StatsBlock, primaryType: PokeType? = null): List<EvSpreadPreset> {
        val result = mutableListOf<EvSpreadPreset>()
        curatedById[pokemonId]?.let { result.addAll(it) }

        val prefersPhysical = base.atk >= base.spa
        val isFast = base.spe >= 80
        val isSlow = base.spe <= 60

        if (prefersPhysical) {
            result.add(
                EvSpreadPreset(
                    id = "auto_phys_sweep",
                    label = if (isFast) "Physical Sweeper" else "Bulky Attacker",
                    roleTag = "Auto · PHY",
                    nature = if (isFast) Nature.JOLLY else Nature.ADAMANT,
                    ivs = StatsBlock.MAX_IVS,
                    evs = if (isFast) StatsBlock(atk = 252, spd = 4, spe = 252) else StatsBlock(hp = 252, atk = 252, spd = 4),
                    suggestedItem = if (isFast) HeldItem.LIFE_ORB else HeldItem.CHOICE_BAND,
                    suggestedTera = primaryType
                )
            )
        } else {
            result.add(
                EvSpreadPreset(
                    id = "auto_spec_sweep",
                    label = if (isFast) "Special Sweeper" else "Special Breaker",
                    roleTag = "Auto · SPC",
                    nature = if (isFast) Nature.TIMID else Nature.MODEST,
                    ivs = StatsBlock(31, 0, 31, 31, 31, 31),
                    evs = if (isFast) StatsBlock(spa = 252, spd = 4, spe = 252) else StatsBlock(hp = 252, spa = 252, spd = 4),
                    suggestedItem = if (isFast) HeldItem.CHOICE_SPECS else HeldItem.LIFE_ORB,
                    suggestedTera = primaryType
                )
            )
        }

        // Choice Scarf preset
        if (!isSlow) {
            result.add(
                EvSpreadPreset(
                    id = "auto_scarf",
                    label = "Choice Scarf",
                    roleTag = "Speed Control",
                    nature = if (prefersPhysical) Nature.JOLLY else Nature.TIMID,
                    ivs = if (prefersPhysical) StatsBlock.MAX_IVS else StatsBlock(31, 0, 31, 31, 31, 31),
                    evs = if (prefersPhysical) StatsBlock(atk = 252, spd = 4, spe = 252) else StatsBlock(spa = 252, spd = 4, spe = 252),
                    suggestedItem = HeldItem.CHOICE_SCARF,
                    suggestedTera = primaryType
                )
            )
        }

        // Defensive Tank presets
        result.add(
            EvSpreadPreset(
                id = "auto_phys_wall",
                label = "Physical Wall",
                roleTag = "Defense",
                nature = Nature.IMPISH,
                ivs = StatsBlock.MAX_IVS,
                evs = StatsBlock(hp = 252, def = 252, spd = 4),
                suggestedItem = HeldItem.ROCKY_HELMET,
                suggestedTera = PokeType.FAIRY
            )
        )
        result.add(
            EvSpreadPreset(
                id = "auto_spec_wall",
                label = "Special Wall",
                roleTag = "Sp. Def",
                nature = Nature.CALM,
                ivs = StatsBlock(31, 0, 31, 31, 31, 31),
                evs = StatsBlock(hp = 252, def = 4, spd = 252),
                suggestedItem = HeldItem.LEFTOVERS,
                suggestedTera = PokeType.STEEL
            )
        )

        // Trick Room preset for slower Pokémon
        if (base.spe <= 75) {
            result.add(
                EvSpreadPreset(
                    id = "auto_trick_room",
                    label = "Trick Room (0 Spe)",
                    roleTag = "TR Sweeper",
                    nature = if (prefersPhysical) Nature.BRAVE else Nature.QUIET,
                    ivs = StatsBlock(31, 31, 31, 31, 31, 0),
                    evs = if (prefersPhysical) StatsBlock(hp = 252, atk = 252, def = 4) else StatsBlock(hp = 252, spa = 252, spd = 4),
                    suggestedItem = HeldItem.LIFE_ORB,
                    suggestedTera = primaryType
                )
            )
        }

        return result
    }
}
