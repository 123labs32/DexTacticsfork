package com.example.domain

/**
 * Authentic Pokémon-style regional place-naming engine inspired by Game Freak's real etymologies:
 * - Pigment & Hue (Kanto)
 * - Botany & Wood (Johto)
 * - Nature Compounds (Hoenn / Sinnoh)
 * - Weather & Sky (Unova)
 * - Aromatic Flora (Kalos)
 * - Pastoral & Iberian (Galar / Paldea)
 *
 * Strictly avoids generic AI/high-fantasy words.
 */
enum class RegionNamingCulture(
    val displayName: String,
    val inspiration: String
) {
    PIGMENT_HUE("Pigment & Hue", "Kanto-style colors"),
    BOTANY_WOOD("Botany & Wood", "Johto-style plants"),
    NATURE_COMPOUND("Nature Compound", "Hoenn/Sinnoh-style"),
    WEATHER_SKY("Weather & Sky", "Unova-style clouds"),
    AROMATIC_FLORA("Aromatic Flora", "Kalos-style scents"),
    PASTORAL_IBERIAN("Pastoral & Iberian", "Galar/Paldea-style")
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
            regionNames = listOf("Indigoa", "Ochrean", "Sienna", "Cobaltia", "Sepia", "Bistre"),
            starterTowns = listOf("Chalk Town", "Ivory Town", "Linen Town", "Cream Town", "Ochre Town", "Biscuit Town"),
            cities = listOf("Cobalt City", "Sienna City", "Carmine City", "Chartreuse City", "Russet City", "Plum City", "Umber City", "Teal City"),
            ports = listOf("Cerise Port", "Maroon Harbor", "Slate Quay", "Prussian Port", "Coral Cove", "Tawny Bay"),
            dungeons = listOf("Charcoal Cave", "Umber Tunnel", "Amber Quarry", "Ivory Tower", "Ochre Ruins", "Rust Hollow"),
            shrines = listOf("Indigo Grotto", "Crimson Peak", "Ivory Well", "Bronze Sanctum", "Cobalt Shrine", "Sable Alcove"),
            mountainPrefix = listOf("Mt. Ochre", "Mt. Pewter", "Mt. Slate", "Mt. Umber", "Mt. Flint"),
            gymFormats = listOf("%s Gym", "%s Hall", "%s Arena", "%s Dojo")
        ),
        RegionNamingCulture.BOTANY_WOOD to CultureBank(
            regionNames = listOf("Kamellia", "Kusuha", "Hinoki", "Wakaba", "Momoji", "Sugi"),
            starterTowns = listOf("New Leaf Town", "Sprout Town", "Acorn Town", "Seedling Town", "Fern Town", "Twig Town"),
            cities = listOf("Camellia City", "Juniper City", "Teakdale City", "Hawthorn City", "Birchwood City", "Cypress City", "Magnolia City", "Alder City"),
            ports = listOf("Driftwood Port", "Kelp Harbor", "Reedwood Quay", "Pinecove Port", "Cattail Bay", "Seagrass Port"),
            dungeons = listOf("Rootbark Cave", "Cypress Woods", "Maple Tower", "Bamboo Ravine", "Mossbark Grotto", "Burnt Mill"),
            shrines = listOf("Cedar Shrine", "Lotus Pond", "Old Bell Tower", "Willow Altar", "Golden Leaf Grove", "Pine Crest"),
            mountainPrefix = listOf("Mt. Hinoki", "Mt. Cedar", "Mt. Birch", "Mt. Maple", "Mt. Laurel"),
            gymFormats = listOf("%s Gym", "%s Garden", "%s Dojo", "%s Courtyard")
        ),
        RegionNamingCulture.NATURE_COMPOUND to CultureBank(
            regionNames = listOf("Verdale", "Shorehaven", "Mossland", "Crestvale", "Suncoast", "Peakward"),
            starterTowns = listOf("Dewdrop Town", "Twinbrook Town", "Leafbend Town", "Pinefoot Town", "Springdale Town", "Cloverpatch"),
            cities = listOf("Mossford City", "Pebblebay City", "Hearthglen City", "Sandgem City", "Leafbrook City", "Tidecliff City", "Stoneford City", "Frostpoint City"),
            ports = listOf("Saltcove Port", "Shellbay Harbor", "Wavecrest Town", "Pearlshore Port", "Clearwater Quay", "Gullsrest Port"),
            dungeons = listOf("Granite Cave", "Tidepool Grotto", "Ironpeak Mine", "Frostfall Cave", "Redrock Canyon", "Sunken Ruins"),
            shrines = listOf("Sky Pillar", "Deepsea Trench", "Snowcap Sanctum", "Sunwell Cave", "Clear Lake Isle", "Basalt Peak"),
            mountainPrefix = listOf("Mt. Pebble", "Mt. Ridge", "Mt. Cinder", "Mt. Frost", "Mt. Tide"),
            gymFormats = listOf("%s Gym", "%s Stadium", "%s Ring", "%s Hall")
        ),
        RegionNamingCulture.WEATHER_SKY to CultureBank(
            regionNames = listOf("Cirrena", "Nimbia", "Stratos", "Ventia", "Boreas", "Zephyra"),
            starterTowns = listOf("Breeze Town", "Drizzle Town", "Fairwind Town", "Clearview Town", "Dewfall Town", "Puffcloud Town"),
            cities = listOf("Cirrus City", "Straton City", "Galecrest City", "Mistral City", "Nimba City", "Driftcloud City", "Sunburst City", "Overcast City"),
            ports = listOf("Squallport", "Tradewind Harbor", "Fogbay Port", "Stormlee Quay", "Fairsea Port", "Seabreeze Town"),
            dungeons = listOf("Thunder Tunnel", "Cold Storage", "Windmill Plant", "Hailstone Cave", "Mist Hollow", "Rift Canyon"),
            shrines = listOf("Stormeye Peak", "Fogbound Isle", "Rainbow Cliff", "Sunray Terrace", "Frostwind Cavern", "Squall Shrine"),
            mountainPrefix = listOf("Mt. Gale", "Mt. Cirrus", "Mt. Squall", "Mt. Frostwind", "Mt. Thunder"),
            gymFormats = listOf("%s Gym", "%s Club", "%s Dome", "%s Station")
        ),
        RegionNamingCulture.AROMATIC_FLORA to CultureBank(
            regionNames = listOf("Verbenis", "Nerolia", "Clovelle", "Santal", "Laverne", "Orisa"),
            starterTowns = listOf("Vanilla Town", "Mintleaf Town", "Chamomile Town", "Basil Town", "Fennel Town", "Sorrel Town"),
            cities = listOf("Bergamot City", "Verbena City", "Clovelle City", "Rosemary City", "Starlisle City", "Oris City", "Thymevale City", "Saffra City"),
            ports = listOf("Neroli Port", "Dillshore Harbor", "Anise Quay", "Tarragon Port", "Sagebay Town", "Jasmin Cove"),
            dungeons = listOf("Cardamom Cave", "Saffron Vault", "Parfum Woods", "Amber Resin Mine", "Rosewood Ruins", "Cinder Kiln"),
            shrines = listOf("Bloomwell Grove", "Starlight Terrace", "Spicecliff Altar", "Mirage Pool", "Silent Conservatory", "Mossy Arch"),
            mountainPrefix = listOf("Mt. Clove", "Mt. Sage", "Mt. Anise", "Mt. Laurel", "Mt. Oris"),
            gymFormats = listOf("%s Salon", "%s Gym", "%s Pavilion", "%s Tower")
        ),
        RegionNamingCulture.PASTORAL_IBERIAN to CultureBank(
            regionNames = listOf("Solwick", "Brisamar", "Cairnshire", "Almarosa", "Fenmore", "Cordova"),
            starterTowns = listOf("Postfield", "Brisa Town", "Haywick", "Solana Town", "Mossbury", "Calma Town"),
            cities = listOf("Millwick", "Ironstoke", "Fenbury", "Ashhurst", "Terrazón", "Miracosta", "Almarosa", "Craglocke"),
            ports = listOf("Hulport", "Barcomar", "Portbury", "Caleta Quay", "Harborford", "Roca Harbor"),
            dungeons = listOf("Old Quarry", "Stonechester Ruins", "Red Mesa Cave", "Smelter Works", "North Moor Cave", "Salt Mine"),
            shrines = listOf("Standing Stones", "White Cliff Well", "Crown Cairn", "Sea Arch Shrine", "Cinder Caldera", "Lake Shrine"),
            mountainPrefix = listOf("Mt. Crag", "Sierra Roja", "Mt. Moor", "Pico Alto", "Mt. Fen"),
            gymFormats = listOf("%s Stadium", "%s Gym", "%s Court", "%s Hall")
        )
    )

    private val typeGymDescriptor: Map<PokeType, List<String>> = mapOf(
        PokeType.GRASS to listOf("Leaf", "Petal", "Orchard", "Clover"),
        PokeType.FIRE to listOf("Hearth", "Kiln", "Cinder", "Forge"),
        PokeType.WATER to listOf("Tide", "Pier", "Cascade", "Brook"),
        PokeType.ELECTRIC to listOf("Dynamo", "Volt", "Beacon", "Circuit"),
        PokeType.ICE to listOf("Frost", "Glacier", "Rime", "Snow"),
        PokeType.GROUND to listOf("Quarry", "Clay", "Dune", "Loam"),
        PokeType.ROCK to listOf("Pebble", "Cobble", "Basalt", "Flint"),
        PokeType.BUG to listOf("Hive", "Meadow", "Canopy", "Amber"),
        PokeType.POISON to listOf("Bramble", "Mire", "Thistle", "Vapour"),
        PokeType.GHOST to listOf("Lantern", "Belfry", "Crypt", "Dusk"),
        PokeType.PSYCHIC to listOf("Prism", "Lens", "Sunburst", "Chime"),
        PokeType.DARK to listOf("Alley", "Night", "Bramble", "Harbor"),
        PokeType.STEEL to listOf("Anvil", "Foundry", "Girder", "Iron"),
        PokeType.FAIRY to listOf("Blossom", "Ribbon", "Sugar", "Cloud"),
        PokeType.DRAGON to listOf("Fang", "Scale", "Ridge", "Crest"),
        PokeType.FIGHTING to listOf("Brawl", "Sparring", "Brick", "Iron"),
        PokeType.FLYING to listOf("Updraft", "Roost", "Gale", "Cliff"),
        PokeType.NORMAL to listOf("Town", "Square", "Guild", "Plain")
    )

    /** Words that sound generic AI / high-fantasy and must never appear in generated names. */
    val bannedAiFantasyTokens: Set<String> = setOf(
        "aetherion", "oakhaven", "halcyon", "elysium", "obsidian hollow",
        "altar of storms", "whispering cavern", "echoing vault", "sanctum of dawn",
        "sunken reliquary", "wyrmrest", "starfall"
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
        val base = banks.getValue(culture).mountainPrefix.map { "Lake ${it.removePrefix("Mt. ").removePrefix("Sierra ").removePrefix("Pico ")}" }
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
