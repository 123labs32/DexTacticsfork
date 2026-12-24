package com.example.domain

/** Event category stored in the offline World Chronicle timeline. */
enum class ChronicleEventKind(val label: String) {
    GYM_CLEAR("GYM CLEAR"),
    DUNGEON_CLEAR("DUNGEON"),
    NUZLOCKE_CATCH("CAUGHT"),
    NUZLOCKE_LOSS("FALLEN"),
    OUTBREAK("OUTBREAK"),
    DISCOVERY("DISCOVERY"),
    FACTION_SHIFT("FACTION"),
    WEATHER_EVENT("WEATHER"),
    CAMP("CAMP"),
    ROAD_EVENT("EVENT");

    companion object {
        fun fromRaw(raw: String): ChronicleEventKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DISCOVERY
    }
}

data class WorldChronicleEntry(
    val id: Long = 0L,
    val worldId: String,
    val regionId: String = "",
    val worldDay: Int = 1,
    val kind: ChronicleEventKind = ChronicleEventKind.DISCOVERY,
    val title: String,
    val detail: String = "",
    val tileX: Int = -1,
    val tileY: Int = -1,
    val createdAt: Long = System.currentTimeMillis()
)

data class FactionStateModel(
    val id: String,
    val worldId: String,
    val name: String,
    val colorArgb: Long,
    val ethos: String = "",
    val centerLon: Float = 0f,
    val centerLat: Float = 0f,
    val strength: Int = 50,
    val relation: String = "NEUTRAL", // ALLIED, NEUTRAL, RIVAL
    val capitalName: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class DungeonProgressModel(
    val id: String, // "$regionId:$pinId"
    val regionId: String,
    val pinId: String,
    val floorIndex: Int = 0,
    val playerX: Int = 0,
    val playerY: Int = 0,
    val keysHeld: Int = 0,
    val unlockedDoorsCsv: String = "",
    val openedChestsCsv: String = "",
    val activatedSwitchesCsv: String = "",
    val boulderOffsetsJson: String = "",
    val revealedFogHex: String = "",
    val bossDefeated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class RegionPainterOverrideModel(
    val regionId: String,
    val elevDeltaRle: String = "",
    val biomeOverrideRle: String = "",
    val roadMaskRle: String = "",
    val riverMaskRle: String = "",
    val fogOverrideHex: String = "",
    val secretPinsJson: String = "",
    val revision: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)
