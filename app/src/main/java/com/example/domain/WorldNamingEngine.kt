package com.example.domain

/**
 * Crisp Japanese-inspired (Johto / Sinnoh feel) regional place-naming engine
 * paired with grounded everyday descriptors.
 *
 * Strictly avoids generic AI/high-fantasy words.
 */
enum class RegionNamingCulture(
    val displayName: String,
    val inspiration: String
) {
    PIGMENT_HUE("Color & Ink", "Kanto-style hues"),
    BOTANY_WOOD("Trees & Plants", "Johto-style flora"),
    NATURE_COMPOUND("Land & Water", "Hoenn/Sinnoh-style"),
    WEATHER_SKY("Wind & Sky", "Short weather roots"),
    AROMATIC_FLORA("Tea & Herbs", "Clean garden names"),
    PASTORAL_IBERIAN("Hill & Coast", "Old port town names")
}

object WorldNamingEngine {

    private data class CultureBank(
        val regionNames: List<String>,
        val starterTowns: List<String>,
        val cities: List<String>,
        val ports: List<String>,
        val dungeons: List<String>,
        val shrines: List<String>,
        val mountainPrefix: List<String>,
        val gymFormats: List<String>
    )

    private val banks: Map<RegionNamingCulture, CultureBank> = mapOf(
        RegionNamingCulture.PIGMENT_HUE to CultureBank(
            regionNames = listOf("Akane", "Konjo", "Kuroba", "Suna", "Aoiro", "Koge"),
            starterTowns = listOf("Shiro Town", "Kusa Town", "Mori Town", "Sora Town", "Tani Town", "Kiri Town"),
            cities = listOf("Akane City", "Aoi City", "Kuroba City", "Beni City", "Tetsu City", "Kiwada City", "Murasaki City", "Haiiro City"),
            ports = listOf("Minato Port", "Aonami Bay", "Kuroiso Quay", "Shiohara Port", "Nami Town", "Isohara Port"),
            dungeons = listOf("Kuro Cave", "Tetsu Tunnel", "Hai Mine", "Suna Ruins", "Koge Hollow", "Iwa Passage"),
            shrines = listOf("Aoi Shrine", "Beni Well", "Shiro Tower", "Kuro Bell", "Tani Grotto", "Akane Altar"),
            mountainPrefix = listOf("Mt. Kuro", "Mt. Akane", "Mt. Tetsu", "Mt. Suna", "Mt. Hai"),
            gymFormats = listOf("%s Gym", "%s Hall", "%s Dojo", "%s Court")
        ),
        RegionNamingCulture.BOTANY_WOOD to CultureBank(
            regionNames = listOf("Hinoki", "Kusuha", "Wakaba", "Momoji", "Sugi", "Keyaki"),
            starterTowns = listOf("Wakaba Town", "Kusa Town", "Noha Town", "Megi Town", "Sasa Town", "Kino Town"),
            cities = listOf("Hinoki City", "Kusuha City", "Sugi City", "Matsu City", "Kaba City", "Yanagi City", "Tsubaki City", "Keyaki City"),
            ports = listOf("Pinecove Port", "Aoshio Harbor", "Kiso Quay", "Matsu Bay", "Umi Town", "Tsurumi Port"),
            dungeons = listOf("Mori Cave", "Sugi Woods", "Old Mill Tower", "Take Ravine", "Koke Tunnel", "Kino Ruins"),
            shrines = listOf("Hinoki Shrine", "Lotus Pond", "Old Bell Tower", "Yanagi Well", "Matsu Grove", "Cedar Hill"),
            mountainPrefix = listOf("Mt. Hinoki", "Mt. Sugi", "Mt. Matsu", "Mt. Kaba", "Mt. Take"),
            gymFormats = listOf("%s Gym", "%s Garden", "%s Dojo", "%s Yard")
        ),
        RegionNamingCulture.NATURE_COMPOUND to CultureBank(
            regionNames = listOf("Midorino", "Aokawa", "Kurokawa", "Takao", "Shirakawa", "Iwata"),
            starterTowns = listOf("Kawa Town", "Hama Town", "Mizu Town", "Sato Town", "Iwa Town", "Oka Town"),
            cities = listOf("Aokawa City", "Takao City", "Sakaishi City", "Hinano City", "Iwata City", "Kawaguchi City", "Mishima City", "Yamaoka City"),
            ports = listOf("Shiohara Port", "Minami Bay", "Tsuruga Port", "Kuroshio Quay", "Hama Port", "Aomi Harbor"),
            dungeons = listOf("Iwata Cave", "Tide Cave", "Tetsu Mine", "Yuki Cave", "Akatsuchi Gap", "Old Canal"),
            shrines = listOf("Kaze Pillar", "Deep Trench", "Yuki Shrine", "Hoshi Well", "Mirror Lake", "Basalt Hill"),
            mountainPrefix = listOf("Mt. Takao", "Mt. Iwata", "Mt. Yuki", "Mt. Kawa", "Mt. Kaze"),
            gymFormats = listOf("%s Gym", "%s Field", "%s Ring", "%s Hall")
        ),
        RegionNamingCulture.WEATHER_SKY to CultureBank(
            regionNames = listOf("Kazeoka", "Amasora", "Kirino", "Haruno", "Yukino", "Soraishi"),
            starterTowns = listOf("Kaze Town", "Kumo Town", "Haru Town", "Ame Town", "Shiro Town", "Sora Town"),
            cities = listOf("Kiriya City", "Kazama City", "Amasora City", "Haruno City", "Yukino City", "Soraishi City", "Niji City", "Tsukioka City"),
            ports = listOf("Kazehama Port", "Kumo Harbor", "Kirinami Bay", "Shiozaki Quay", "Sora Port", "Amegawa Town"),
            dungeons = listOf("Kaminari Tunnel", "Cold Depot", "Wind Mill", "Arare Cave", "Kiri Hollow", "North Pass"),
            shrines = listOf("Arashi Peak", "Kiri Island", "Niji Cliff", "Haru Terrace", "Yuki Cavern", "Kaze Shrine"),
            mountainPrefix = listOf("Mt. Kaze", "Mt. Kiri", "Mt. Arashi", "Mt. Yuki", "Mt. Sora"),
            gymFormats = listOf("%s Gym", "%s Club", "%s Dome", "%s Station")
        ),
        RegionNamingCulture.AROMATIC_FLORA to CultureBank(
            regionNames = listOf("Sumire", "Yuzuha", "Kikyo", "Umeoka", "Aoiro", "Tsubaki"),
            starterTowns = listOf("Ume Town", "Momo Town", "Kiku Town", "Yuzu Town", "Cha Town", "Hana Town"),
            cities = listOf("Sumire City", "Yuzuha City", "Kikyo City", "Umeoka City", "Aizome City", "Tsubaki City", "Renka City", "Shion City"),
            ports = listOf("Hana Port", "Ume Harbor", "Kikyo Quay", "Shiohana Port", "Momo Bay", "Nami Cove"),
            dungeons = listOf("Kiku Cave", "Cha Cellar", "Mori Path", "Amber Mine", "Kino Ruins", "Old Kiln"),
            shrines = listOf("Hana Grove", "Tsuki Terrace", "Ume Well", "Quiet Pond", "Glass House", "Moss Arch"),
            mountainPrefix = listOf("Mt. Ume", "Mt. Kikyo", "Mt. Yuzu", "Mt. Sumire", "Mt. Hana"),
            gymFormats = listOf("%s Gym", "%s Hall", "%s House", "%s Tower")
        ),
        RegionNamingCulture.PASTORAL_IBERIAN to CultureBank(
            regionNames = listOf("Takara", "Koshin", "Hoshioka", "Mikawa", "Tsukuba", "Naraoka"),
            starterTowns = listOf("Nozomi Town", "Tanaka Town", "Hira Town", "Kita Town", "Minami Town", "Nishi Town"),
            cities = listOf("Mikawa City", "Tsukuba City", "Koshin City", "Hoshioka City", "Naraoka City", "Kuroda City", "Fujimi City", "Oshima City"),
            ports = listOf("Oshima Port", "Minato Bay", "Takahama Quay", "Kuroiso Port", "Nishi Harbor", "Aomi Port"),
            dungeons = listOf("Old Quarry", "Iwa Ruins", "Red Mesa Cave", "Iron Works", "Kita Cave", "Salt Mine"),
            shrines = listOf("Stone Circle", "White Well", "Hill Mound", "Sea Arch", "Ash Bowl", "Lake Shrine"),
            mountainPrefix = listOf("Mt. Iwa", "Mt. Fuji", "Mt. Kita", "Mt. Hoshi", "Mt. Oka"),
            gymFormats = listOf("%s Field", "%s Gym", "%s Court", "%s Hall")
        )
    )

    private val typeGymDescriptor: Map<PokeType, List<String>> = mapOf(
        PokeType.GRASS to listOf("Leaf", "Clover", "Garden", "Sprout"),
        PokeType.FIRE to listOf("Kiln", "Hearth", "Stove", "Ash"),
        PokeType.WATER to listOf("Pier", "Bay", "Brook", "Pool"),
        PokeType.ELECTRIC to listOf("Wire", "Coil", "Power", "Spark"),
        PokeType.ICE to listOf("Snow", "Frost", "Ice", "Sleet"),
        PokeType.GROUND to listOf("Clay", "Sand", "Pit", "Dirt"),
        PokeType.ROCK to listOf("Stone", "Flint", "Rock", "Cliff"),
        PokeType.BUG to listOf("Hive", "Silk", "Web", "Wood"),
        PokeType.POISON to listOf("Moss", "Reed", "Bog", "Root"),
        PokeType.GHOST to listOf("Bell", "Lamp", "Dusk", "Tower"),
        PokeType.PSYCHIC to listOf("Lens", "Glass", "Chime", "Mind"),
        PokeType.DARK to listOf("Lane", "Night", "Back", "Port"),
        PokeType.STEEL to listOf("Iron", "Mill", "Rail", "Gear"),
        PokeType.FAIRY to listOf("Ribbon", "Cake", "Bow", "Pink"),
        PokeType.DRAGON to listOf("Scale", "Ridge", "Peak", "Cave"),
        PokeType.FIGHTING to listOf("Mat", "Ring", "Spar", "Fist"),
        PokeType.FLYING to listOf("Wind", "Roof", "Roost", "Sky"),
        PokeType.NORMAL to listOf("Town", "Main", "Oak", "Plain")
    )

    /** Generic AI / high-fantasy words that must never appear in generated names. */
    val bannedAiFantasyTokens: Set<String> = setOf(
        "aetherion", "aether", "aurelia", "vesper", "caelum", "lyra", "orion",
        "nova", "zephyr", "zephyra", "astra", "astral", "helios", "drakon",
        "thalor", "kyros", "erynd", "vael", "mythra", "oakhaven", "keldor",
        "halcyon", "elysium", "obsidian", "syndicate", "vanguard", "citadel",
        "sanctum", "ignis", "boreal", "glacia", "corvus", "nyx", "draven",
        "wyrm", "aegis", "horizon keep", "wyrmrest", "starfall", "realm",
        "whispering cavern", "echoing vault", "sanctum of dawn", "sunken reliquary",
        "altar of storms", "biscuit town", "puffcloud town", "obsidian hollow"
    )

    fun pickCulturesForWorld(
        count: Int,
        preferred: RegionNamingCulture?,
        rng: BattleRngState
    ): Pair<List<RegionNamingCulture>, BattleRngState> {
        if (preferred != null) return List(count) { preferred } to rng
        var r = rng
        val deck = RegionNamingCulture.entries.toMutableList()
        val chosen = mutableListOf<RegionNamingCulture>()
        repeat(count) {
            if (deck.isEmpty()) deck.addAll(RegionNamingCulture.entries)
            val (idx, next) = r.nextInt(deck.size)
            r = next
            chosen += deck.removeAt(idx)
        }
        return chosen to r
    }

    fun regionName(culture: RegionNamingCulture, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> {
        val list = banks.getValue(culture).regionNames
        return pickUnique(list, used, rng)
    }

    fun starterTown(culture: RegionNamingCulture, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> =
        pickUnique(banks.getValue(culture).starterTowns, used, rng)

    fun city(culture: RegionNamingCulture, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> =
        pickUnique(banks.getValue(culture).cities, used, rng)

    fun port(culture: RegionNamingCulture, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> =
        pickUnique(banks.getValue(culture).ports, used, rng)

    fun dungeon(culture: RegionNamingCulture, biome: TtrpgBiome, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> {
        val bank = banks.getValue(culture)
        return when (biome) {
            TtrpgBiome.MOUNTAIN_PEAK, TtrpgBiome.SNOW_ALPINE -> pickUnique(bank.mountainPrefix, used, rng)
            else -> pickUnique(bank.dungeons, used, rng)
        }
    }

    fun shrine(culture: RegionNamingCulture, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> =
        pickUnique(banks.getValue(culture).shrines, used, rng)

    fun lakeName(culture: RegionNamingCulture, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> {
        val base = banks.getValue(culture).mountainPrefix.map { "Lake ${it.removePrefix("Mt. ")}" }
        return pickUnique(base, used, rng)
    }

    fun gymName(culture: RegionNamingCulture, type: PokeType, rng: BattleRngState): Pair<String, BattleRngState> {
        val bank = banks.getValue(culture)
        val descList = typeGymDescriptor[type] ?: listOf(type.displayName)
        val (dIdx, r1) = rng.nextInt(descList.size)
        val (fIdx, r2) = r1.nextInt(bank.gymFormats.size)
        return bank.gymFormats[fIdx].format(descList[dIdx]) to r2
    }

    private fun pickUnique(pool: List<String>, used: Set<String>, rng: BattleRngState): Pair<String, BattleRngState> {
        val avail = pool.filter { it !in used }.ifEmpty { pool }
        val (idx, next) = rng.nextInt(avail.size)
        return avail[idx] to next
    }
}
