package com.example.domain

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class DiceDie(val sides: Int, val label: String) {
    D4(4, "d4"),
    D6(6, "d6"),
    D8(8, "d8"),
    D10(10, "d10"),
    D12(12, "d12"),
    D20(20, "d20"),
    D100(100, "d100")
}

enum class DiceAdvantage(val label: String) {
    NORMAL("NORM"),
    ADVANTAGE("ADV"),
    DISADVANTAGE("DIS")
}

data class DiceRollRequest(
    val die: DiceDie = DiceDie.D20,
    val count: Int = 1,
    val modifier: Int = 0,
    val advantage: DiceAdvantage = DiceAdvantage.NORMAL,
    val targetDc: Int? = null,
    val label: String = ""
)

data class DiceRollResult(
    val id: Long,
    val notation: String,
    val keptRolls: List<Int>,
    val droppedRolls: List<Int>,
    val modifier: Int,
    val total: Int,
    val advantage: DiceAdvantage,
    val targetDc: Int?,
    val dcPassed: Boolean?,
    val isNatMax: Boolean,
    val isNatMin: Boolean,
    val label: String,
    val timestampMs: Long
)

object DiceEngine {
    private var nextSerial = 1L

    fun roll(req: DiceRollRequest, rng: Random = Random.Default): DiceRollResult {
        val qty = req.count.coerceIn(1, 12)
        val sides = req.die.sides
        val setA = List(qty) { rng.nextInt(1, sides + 1) }
        val (kept, dropped) = if (req.advantage == DiceAdvantage.NORMAL) {
            setA to emptyList()
        } else {
            val setB = List(qty) { rng.nextInt(1, sides + 1) }
            val sumA = setA.sum()
            val sumB = setB.sum()
            val pickA = if (req.advantage == DiceAdvantage.ADVANTAGE) sumA >= sumB else sumA <= sumB
            if (pickA) setA to setB else setB to setA
        }
        val rawSum = kept.sum()
        val total = rawSum + req.modifier
        val dcPassed = req.targetDc?.let { total >= it }
        val modStr = when {
            req.modifier > 0 -> "+${req.modifier}"
            req.modifier < 0 -> "${req.modifier}"
            else -> ""
        }
        val advTag = when (req.advantage) {
            DiceAdvantage.NORMAL -> ""
            DiceAdvantage.ADVANTAGE -> " (ADV)"
            DiceAdvantage.DISADVANTAGE -> " (DIS)"
        }
        return DiceRollResult(
            id = nextSerial++,
            notation = "${qty}${req.die.label}$modStr$advTag",
            keptRolls = kept,
            droppedRolls = dropped,
            modifier = req.modifier,
            total = total,
            advantage = req.advantage,
            targetDc = req.targetDc,
            dcPassed = dcPassed,
            isNatMax = qty == 1 && kept.first() == sides,
            isNatMin = qty == 1 && kept.first() == 1,
            label = req.label.trim(),
            timestampMs = System.currentTimeMillis()
        )
    }
}

enum class GmEncounterCategory(val label: String, val code: String, val colorHex: Long) {
    WILD("Wild Ambush", "WLD", 0xFF10B981),
    TRAINER("Trainer", "TRN", 0xFF38BDF8),
    RIVAL("Rival", "RVL", 0xFFF59E0B),
    BOSS("Dungeon Boss", "BSS", 0xFFEF4444);

    companion object {
        fun fromCode(raw: String): GmEncounterCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.code.equals(raw, ignoreCase = true) }
                ?: WILD
    }
}

data class GmEncounterSlot(
    val pokemonId: Int,
    val speciesName: String,
    val level: Int = 50,
    val role: String = "Lead"
)

data class GmEncounterCard(
    val id: String,
    val title: String,
    val category: GmEncounterCategory,
    val regionName: String,
    val biomeTag: String,
    val weatherTag: String,
    val targetLevel: Int,
    val crScore: Int,
    val notes: String,
    val lootText: String,
    val slots: List<GmEncounterSlot>,
    val updatedAt: Long
)

object GmEncounterCodec {
    fun computeCr(slots: List<GmEncounterSlot>, targetLevel: Int, category: GmEncounterCategory): Int {
        if (slots.isEmpty()) return (targetLevel / 5).coerceAtLeast(1)
        val avgLv = slots.map { it.level }.average()
        val mult = when (category) {
            GmEncounterCategory.WILD -> 0.85
            GmEncounterCategory.TRAINER -> 1.0
            GmEncounterCategory.RIVAL -> 1.2
            GmEncounterCategory.BOSS -> 1.45
        }
        return (((avgLv * (0.6 + slots.size * 0.22)) / 5.0) * mult).toInt().coerceIn(1, 30)
    }

    fun serializeSlots(slots: List<GmEncounterSlot>): String {
        val arr = JSONArray()
        slots.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.pokemonId)
                    put("name", s.speciesName)
                    put("lv", s.level)
                    put("role", s.role)
                }
            )
        }
        return arr.toString()
    }

    fun parseSlots(json: String): List<GmEncounterSlot> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GmEncounterSlot(
                    pokemonId = o.optInt("id", 25),
                    speciesName = o.optString("name", "Pikachu"),
                    level = o.optInt("lv", 50).coerceIn(1, 100),
                    role = o.optString("role", "Lead")
                )
            }
        }.getOrDefault(emptyList())
    }
}

enum class InitiativeStatus(val code: String) {
    OK("OK"),
    PAR("PAR"),
    BRN("BRN"),
    PSN("PSN"),
    SLP("SLP"),
    FRZ("FRZ");

    fun next(): InitiativeStatus = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromCode(raw: String): InitiativeStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: OK
    }
}

data class InitiativeUnit(
    val id: Long,
    val name: String,
    val pokemonId: Int,
    val level: Int,
    val baseSpeed: Int,
    val rawSpeed: Int,
    val currentHp: Int,
    val maxHp: Int,
    val status: InitiativeStatus = InitiativeStatus.OK,
    val hasChoiceScarf: Boolean = false,
    val hasTailwind: Boolean = false,
    val speedStage: Int = 0,
    val sortOrder: Int = 0,
    val isActiveTurn: Boolean = false
) {
    val isParalyzed: Boolean get() = status == InitiativeStatus.PAR
    val effectiveSpeed: Int
        get() = CalcExtensions.effectiveSpeed(
            rawSpeed = rawSpeed,
            stage = speedStage,
            hasChoiceScarf = hasChoiceScarf,
            hasTailwind = hasTailwind,
            isParalyzed = isParalyzed
        )
}

object InitiativeOrder {
    fun sort(units: List<InitiativeUnit>, trickRoom: Boolean): List<InitiativeUnit> {
        return if (trickRoom) {
            units.sortedWith(compareBy<InitiativeUnit> { it.effectiveSpeed }.thenBy { it.sortOrder }.thenBy { it.id })
        } else {
            units.sortedWith(compareByDescending<InitiativeUnit> { it.effectiveSpeed }.thenBy { it.sortOrder }.thenBy { it.id })
        }
    }

    fun stepTurn(ordered: List<InitiativeUnit>, forward: Boolean): Long? {
        if (ordered.isEmpty()) return null
        val curIdx = ordered.indexOfFirst { it.isActiveTurn }
        val nextIdx = if (curIdx < 0) 0 else {
            val delta = if (forward) 1 else -1
            (curIdx + delta + ordered.size) % ordered.size
        }
        return ordered[nextIdx].id
    }
}
