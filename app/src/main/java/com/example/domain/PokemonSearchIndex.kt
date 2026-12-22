package com.example.domain

/**
 * Immutable pre-indexed Pokédex search structure for sub-millisecond filtering
 * and sorting across 1,025+ species with zero per-keystroke string allocations.
 */
class PokemonSearchIndex private constructor(
    val items: List<PokemonSummary>,
    private val displayLower: Array<String>,
    private val idStrings: Array<String>,
    private val typeMasks: IntArray,
    private val sortedIndicesByMode: Map<Int, IntArray>
) {
    val size: Int get() = items.size

    fun query(
        queryText: String,
        genRange: IntRange,
        type1: PokeType?,
        type2: PokeType?,
        favoritesOnly: Boolean,
        cachedOnly: Boolean,
        minBst: Int,
        minSpe: Int,
        minAtk: Int,
        minSpa: Int,
        sortOrdinal: Int
    ): List<PokemonSummary> {
        if (items.isEmpty()) return emptyList()
        val q = queryText.trim().lowercase()
        val qNoHash = q.removePrefix("#")
        val qIntStr = qNoHash.toIntOrNull()?.toString()
        val hasQ = q.isNotEmpty()
        val t1Bit = if (type1 != null) (1 shl type1.ordinal) else 0
        val t2Bit = if (type2 != null) (1 shl type2.ordinal) else 0
        val requiredMask = t1Bit or t2Bit

        val order = sortedIndicesByMode[sortOrdinal] ?: IntArray(items.size) { it }
        val out = ArrayList<PokemonSummary>(minOf(items.size, 256))
        for (i in order) {
            val item = items[i]
            if (item.id !in genRange) continue
            if (requiredMask != 0 && (typeMasks[i] and requiredMask) != requiredMask) continue
            if (favoritesOnly && !item.isFavorite) continue
            if (cachedOnly && !item.isCached) continue
            if (minBst > 0 && item.bst < minBst) continue
            if (minSpe > 0 && item.baseStats.spe < minSpe) continue
            if (minAtk > 0 && item.baseStats.atk < minAtk) continue
            if (minSpa > 0 && item.baseStats.spa < minSpa) continue
            if (hasQ) {
                val matched = displayLower[i].contains(q) ||
                    item.apiName.contains(q) ||
                    idStrings[i] == qNoHash ||
                    (qIntStr != null && idStrings[i] == qIntStr) ||
                    item.formattedId.contains(q)
                if (!matched) continue
            }
            out.add(item)
        }
        return out
    }

    companion object {
        val EMPTY = PokemonSearchIndex(emptyList(), emptyArray(), emptyArray(), IntArray(0), emptyMap())

        // Matches DexSortMode ordinals: 0=ID, 1=NAME, 2=CACHED, 3=BST, 4=SPEED, 5=ATK, 6=SPA, 7=HP
        fun build(list: List<PokemonSummary>): PokemonSearchIndex {
            val n = list.size
            if (n == 0) return EMPTY
            val displayLower = Array(n) { list[it].displayName.lowercase() }
            val idStrings = Array(n) { list[it].id.toString() }
            val typeMasks = IntArray(n) { idx ->
                var mask = 0
                list[idx].types.forEach { t -> mask = mask or (1 shl t.ordinal) }
                mask
            }
            val base = Array(n) { it }
            fun sortedBy(cmp: Comparator<Int>): IntArray = base.sortedWith(cmp).toIntArray()

            val byMode = mapOf(
                0 to sortedBy { a, b -> list[a].id.compareTo(list[b].id) },
                1 to sortedBy { a, b -> displayLower[a].compareTo(displayLower[b]) },
                2 to sortedBy { a, b ->
                    val c = list[b].isCached.compareTo(list[a].isCached)
                    if (c != 0) c else list[a].id.compareTo(list[b].id)
                },
                3 to sortedBy { a, b ->
                    val c = list[b].bst.compareTo(list[a].bst)
                    if (c != 0) c else list[a].id.compareTo(list[b].id)
                },
                4 to sortedBy { a, b ->
                    val c = list[b].baseStats.spe.compareTo(list[a].baseStats.spe)
                    if (c != 0) c else list[a].id.compareTo(list[b].id)
                },
                5 to sortedBy { a, b ->
                    val c = list[b].baseStats.atk.compareTo(list[a].baseStats.atk)
                    if (c != 0) c else list[a].id.compareTo(list[b].id)
                },
                6 to sortedBy { a, b ->
                    val c = list[b].baseStats.spa.compareTo(list[a].baseStats.spa)
                    if (c != 0) c else list[a].id.compareTo(list[b].id)
                },
                7 to sortedBy { a, b ->
                    val c = list[b].baseStats.hp.compareTo(list[a].baseStats.hp)
                    if (c != 0) c else list[a].id.compareTo(list[b].id)
                }
            )
            return PokemonSearchIndex(list, displayLower, idStrings, typeMasks, byMode)
        }
    }
}
