package com.example.domain

/**
 * Pure Kotlin "Win in N Turns" tactical battle puzzles + balanced Draft Mode pool generator.
 */
data class BattlePuzzle(
    val id: String,
    val title: String,
    val difficulty: String,
    val maxTurns: Int,
    val objective: String,
    val hint: String,
    val initialState: BattleArenaState
)

object BattlePuzzles {

    private fun mv(
        apiName: String,
        displayName: String,
        type: PokeType,
        category: MoveCategory,
        power: Int?,
        acc: Int?,
        pp: Int = 15,
        priority: Int = 0
    ) = BattleMoveSlot(apiName, displayName, type, category, power, acc, pp, pp, priority)

    private fun unit(
        id: Int,
        name: String,
        types: List<PokeType>,
        ability: String,
        base: StatsBlock,
        moves: List<BattleMoveSlot>,
        item: HeldItem = HeldItem.NONE,
        hpOverride: Int? = null,
        status: MajorStatus = MajorStatus.NONE
    ): BattleUnit {
        val u = BattleUnit(
            pokemonId = id,
            name = name,
            types = types,
            level = 50,
            nature = Nature.HARDY,
            ability = ability,
            heldItem = item,
            baseStats = base,
            ivs = StatsBlock.MAX_IVS,
            evs = StatsBlock.ZERO_EVS,
            moves = moves,
            currentHp = 0,
            status = status
        )
        return u.copy(currentHp = (hpOverride ?: u.maxHp).coerceIn(1, u.maxHp))
    }

    fun all(): List<BattlePuzzle> = listOf(
        // Puzzle 1: Finish with Fake Out / priority + Swords Dance immunity read
        BattlePuzzle(
            id = "puzzle_priority_ko",
            title = "First Strike",
            difficulty = "Easy",
            maxTurns = 1,
            objective = "KO Garchomp in 1 turn before it sweeps you.",
            hint = "Check priority & 4× Ice weakness!",
            initialState = BattleArenaState(
                format = BattleFormat.SINGLES,
                sideA = BattleSideState(
                    BattleSideId.SIDE_A, "Puzzle A",
                    listOf(
                        unit(
                            461, "Weavile", listOf(PokeType.DARK, PokeType.ICE), "Pressure",
                            StatsBlock(70, 120, 65, 45, 85, 125),
                            listOf(
                                mv("ice-shard", "Ice Shard", PokeType.ICE, MoveCategory.PHYSICAL, 40, 100, priority = 1),
                                mv("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100),
                                mv("protect", "Protect", PokeType.NORMAL, MoveCategory.STATUS, null, null, 10, priority = 4),
                                mv("swords-dance", "Swords Dance", PokeType.NORMAL, MoveCategory.STATUS, null, null, 20)
                            ),
                            hpOverride = 12
                        )
                    ),
                    activeIndex = 0
                ),
                sideB = BattleSideState(
                    BattleSideId.SIDE_B, "Boss B",
                    listOf(
                        unit(
                            445, "Garchomp", listOf(PokeType.DRAGON, PokeType.GROUND), "Rough Skin",
                            StatsBlock(108, 130, 95, 80, 85, 102),
                            listOf(mv("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100)),
                            hpOverride = 48
                        )
                    ),
                    activeIndex = 0
                ),
                field = BattleFieldState(),
                isBattleActive = true,
                rng = BattleRngState(seed = 101L)
            )
        ),
        // Puzzle 2: Protect stall for toxic/burn chip
        BattlePuzzle(
            id = "puzzle_toxic_stall",
            title = "Last Breath Stall",
            difficulty = "Easy",
            maxTurns = 1,
            objective = "Survive and let Burn/Poison KO the threat in 1 turn.",
            hint = "Use Protect while status damage finishes the job.",
            initialState = BattleArenaState(
                format = BattleFormat.SINGLES,
                sideA = BattleSideState(
                    BattleSideId.SIDE_A, "Puzzle A",
                    listOf(
                        unit(
                            197, "Umbreon", listOf(PokeType.DARK), "Synchronize",
                            StatsBlock(95, 65, 110, 60, 130, 65),
                            listOf(
                                mv("protect", "Protect", PokeType.NORMAL, MoveCategory.STATUS, null, null, 10, priority = 4),
                                mv("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100)
                            ),
                            hpOverride = 10
                        )
                    ),
                    activeIndex = 0
                ),
                sideB = BattleSideState(
                    BattleSideId.SIDE_B, "Boss B",
                    listOf(
                        unit(
                            248, "Tyranitar", listOf(PokeType.ROCK, PokeType.DARK), "Sand Stream",
                            StatsBlock(100, 134, 110, 95, 100, 61),
                            listOf(mv("close-combat", "Close Combat", PokeType.FIGHTING, MoveCategory.PHYSICAL, 120, 100)),
                            hpOverride = 8,
                            status = MajorStatus.BURN
                        )
                    ),
                    activeIndex = 0
                ),
                field = BattleFieldState(),
                isBattleActive = true,
                rng = BattleRngState(seed = 202L)
            )
        ),
        // Puzzle 3: Swords Dance break through
        BattlePuzzle(
            id = "puzzle_setup_sweep",
            title = "Blade Dance Break",
            difficulty = "Normal",
            maxTurns = 2,
            objective = "Win within 2 turns against a bulky Water wall.",
            hint = "Boost Attack first with Swords Dance, then strike super effectively.",
            initialState = BattleArenaState(
                format = BattleFormat.SINGLES,
                sideA = BattleSideState(
                    BattleSideId.SIDE_A, "Puzzle A",
                    listOf(
                        unit(
                            6, "Charizard", listOf(PokeType.FIRE, PokeType.FLYING), "Blaze",
                            StatsBlock(78, 84, 78, 109, 85, 100),
                            listOf(
                                mv("swords-dance", "Swords Dance", PokeType.NORMAL, MoveCategory.STATUS, null, null, 20),
                                mv("thunder-punch", "Thunder Punch", PokeType.ELECTRIC, MoveCategory.PHYSICAL, 75, 100),
                                mv("tackle", "Tackle", PokeType.NORMAL, MoveCategory.PHYSICAL, 40, 100),
                                mv("protect", "Protect", PokeType.NORMAL, MoveCategory.STATUS, null, null, 10, priority = 4)
                            )
                        )
                    ),
                    activeIndex = 0
                ),
                sideB = BattleSideState(
                    BattleSideId.SIDE_B, "Boss B",
                    listOf(
                        unit(
                            130, "Gyarados", listOf(PokeType.WATER, PokeType.FLYING), "Intimidate",
                            StatsBlock(95, 125, 79, 60, 100, 81),
                            listOf(mv("splash", "Splash", PokeType.NORMAL, MoveCategory.STATUS, null, null))
                        )
                    ),
                    activeIndex = 0
                ),
                field = BattleFieldState(),
                isBattleActive = true,
                rng = BattleRngState(seed = 303L)
            )
        ),
        // Puzzle 4: Type immunity read
        BattlePuzzle(
            id = "puzzle_immunity_read",
            title = "Grounded Trap",
            difficulty = "Normal",
            maxTurns = 1,
            objective = "Deal decisive super-effective damage without wasting a turn on an immunity.",
            hint = "Ground moves whiff on Flying types — pick the right coverage move!",
            initialState = BattleArenaState(
                format = BattleFormat.SINGLES,
                sideA = BattleSideState(
                    BattleSideId.SIDE_A, "Puzzle A",
                    listOf(
                        unit(
                            473, "Mamoswine", listOf(PokeType.ICE, PokeType.GROUND), "Thick Fat",
                            StatsBlock(110, 130, 80, 70, 60, 80),
                            listOf(
                                mv("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100),
                                mv("icicle-crash", "Icicle Crash", PokeType.ICE, MoveCategory.PHYSICAL, 85, 90),
                                mv("rock-slide", "Rock Slide", PokeType.ROCK, MoveCategory.PHYSICAL, 75, 90)
                            )
                        )
                    ),
                    activeIndex = 0
                ),
                sideB = BattleSideState(
                    BattleSideId.SIDE_B, "Boss B",
                    listOf(
                        unit(
                            645, "Landorus", listOf(PokeType.GROUND, PokeType.FLYING), "Intimidate",
                            StatsBlock(89, 145, 90, 105, 80, 91),
                            listOf(mv("earthquake", "Earthquake", PokeType.GROUND, MoveCategory.PHYSICAL, 100, 100)),
                            hpOverride = 90
                        )
                    ),
                    activeIndex = 0
                ),
                field = BattleFieldState(),
                isBattleActive = true,
                rng = BattleRngState(seed = 404L)
            )
        )
    )
}

object DraftPoolBuilder {
    /**
     * Deterministically generates a balanced draft pool of `poolSize` unique Pokémon
     * using seeded randomness so leagues can reproduce the exact same board.
     */
    fun buildDraftPool(
        allPokemon: List<PokemonSummary>,
        poolSize: Int = 12,
        seed: Long = 42L
    ): List<PokemonSummary> {
        if (allPokemon.isEmpty() || poolSize <= 0) return emptyList()
        val remaining = allPokemon.toMutableList()
        var rng = BattleRngState(seed)
        val picked = mutableListOf<PokemonSummary>()
        val count = poolSize.coerceAtMost(remaining.size)
        repeat(count) {
            val (idx, next) = rng.nextInt(remaining.size)
            rng = next
            picked += remaining.removeAt(idx)
        }
        return picked
    }
}
