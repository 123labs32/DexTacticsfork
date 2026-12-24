package com.example.domain

import java.util.UUID

/**
 * Pure Kotlin compact offline share codec & QR matrix payload generator for GM Encounter Cards.
 * Format: DT1|<title>|<catCode>|<region>|<biome>|<weather>|<level>|<loot>|<notes>|<id:name:lv:role,...>
 * Strictly validated with bounds checking and zero external dependencies.
 */
object GmCardQrCodec {
    private const val HEADER = "DT1"

    private fun sanitize(raw: String): String =
        raw.replace("|", " ").replace("~", " ").replace("\n", " ").replace("\r", "").trim()

    fun encode(card: GmEncounterCard): String {
        val slotsPacked = card.slots.take(6).joinToString(",") { s ->
            val safeName = sanitize(s.speciesName).replace(",", " ").replace(":", " ").take(24)
            val safeRole = sanitize(s.role).replace(",", " ").replace(":", " ").take(12)
            "${s.pokemonId.coerceIn(1, 1025)}:$safeName:${s.level.coerceIn(1, 100)}:$safeRole"
        }
        val fields = listOf(
            HEADER,
            sanitize(card.title).take(40),
            card.category.code,
            sanitize(card.regionName).take(24),
            sanitize(card.biomeTag).take(16),
            sanitize(card.weatherTag).take(16),
            card.targetLevel.coerceIn(1, 100).toString(),
            sanitize(card.lootText).take(40),
            sanitize(card.notes).take(64),
            slotsPacked
        )
        return fields.joinToString("|")
    }

    fun encodeQrMatrix(card: GmEncounterCard): Array<BooleanArray> =
        QrMatrixEncoder.encode(encode(card))

    fun decode(rawInput: String): Result<GmEncounterCard> {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Empty share code."))
        val parts = trimmed.split("|")
        if (parts.size < 10 || parts[0] != HEADER) {
            return Result.failure(IllegalArgumentException("Invalid card header (expected DT1|...)."))
        }
        val title = parts[1].trim().ifBlank { return Result.failure(IllegalArgumentException("Card title is blank.")) }
        val category = GmEncounterCategory.fromCode(parts[2])
        val regionName = parts[3].trim()
        val biomeTag = parts[4].trim().ifBlank { "Grass" }
        val weatherTag = parts[5].trim().ifBlank { "Clear" }
        val targetLv = parts[6].toIntOrNull()?.coerceIn(1, 100)
            ?: return Result.failure(IllegalArgumentException("Invalid target level."))
        val lootText = parts[7].trim()
        val notes = parts[8].trim()
        val slots = parts[9].split(",")
            .mapNotNull { entry ->
                val tok = entry.trim().split(":")
                if (tok.size < 3) return@mapNotNull null
                val id = tok[0].toIntOrNull()?.coerceIn(1, 1025) ?: return@mapNotNull null
                val name = tok[1].trim().ifBlank { "Pokemon #$id" }
                val lv = tok[2].toIntOrNull()?.coerceIn(1, 100) ?: targetLv
                val role = tok.getOrNull(3)?.trim()?.ifBlank { "Lead" } ?: "Lead"
                GmEncounterSlot(pokemonId = id, speciesName = name, level = lv, role = role)
            }
            .take(6)
        if (slots.isEmpty()) {
            return Result.failure(IllegalArgumentException("Encounter card has no valid Pokémon slots."))
        }
        val cr = GmEncounterCodec.computeCr(slots, targetLv, category)
        return Result.success(
            GmEncounterCard(
                id = UUID.randomUUID().toString(),
                title = title,
                category = category,
                regionName = regionName,
                biomeTag = biomeTag,
                weatherTag = weatherTag,
                targetLevel = targetLv,
                crScore = cr,
                notes = notes,
                lootText = lootText,
                slots = slots,
                updatedAt = System.currentTimeMillis()
            )
        )
    }
}
