package com.example.domain

enum class HeldItem(
    val id: String,
    val displayName: String,
    val shortEffect: String,
    val badgeTag: String
) {
    NONE("none", "No Item", "No held item equipped.", "—"),
    CHOICE_BAND("choice-band", "Choice Band", "Boosts Physical Attack by 1.5× (locks move in battle).", "1.5× ATK"),
    CHOICE_SPECS("choice-specs", "Choice Specs", "Boosts Special Attack by 1.5× (locks move in battle).", "1.5× SPA"),
    CHOICE_SCARF("choice-scarf", "Choice Scarf", "Boosts Speed by 1.5× (locks move in battle).", "1.5× SPE"),
    LIFE_ORB("life-orb", "Life Orb", "Boosts move damage by 1.3×; costs 10% max HP recoil.", "1.3× DMG"),
    LEFTOVERS("leftovers", "Leftovers", "Restores 1/16 of max HP at the end of every turn.", "+1/16 HP"),
    FOCUS_SASH("focus-sash", "Focus Sash", "Survives a KO hit with 1 HP when at full HP (single use).", "1 HP"),
    ASSAULT_VEST("assault-vest", "Assault Vest", "Boosts Special Defense by 1.5× (damaging moves only).", "1.5× SPD"),
    EVIOLITE("eviolite", "Eviolite", "Boosts Def & Sp. Def by 1.5× for unevolved Pokémon.", "1.5× DEF"),
    EXPERT_BELT("expert-belt", "Expert Belt", "Boosts super-effective attacks by 1.2×.", "1.2× SE"),
    MUSCLE_BAND("muscle-band", "Muscle Band", "Boosts Physical move power by 1.1×.", "1.1× PHY"),
    WISE_GLASSES("wise-glasses", "Wise Glasses", "Boosts Special move power by 1.1×.", "1.1× SPC"),
    ROCKY_HELMET("rocky-helmet", "Rocky Helmet", "Deals 1/6 max HP chip damage to physical attackers.", "CHIP"),
    BLACK_SLUDGE("black-sludge", "Black Sludge", "Heals Poison-types 1/16 HP/turn; harms others 1/8 HP.", "PSN HP"),
    SITRUS_BERRY("sitrus-berry", "Sitrus Berry", "Auto-heals 25% max HP once when dropping to ≤50% HP.", "+25% HP"),
    WEAKNESS_POLICY("weakness-policy", "Weakness Policy", "Grants +2 Atk & +2 SpA once hit by a super-effective move.", "+2/+2 SE"),
    LIGHT_BALL("light-ball", "Light Ball", "Doubles Attack & Sp. Atk for Pikachu (#25).", "2× PIKA"),
    HEAVY_DUTY_BOOTS("heavy-duty-boots", "Heavy-Duty Boots", "Protects the holder from entry hazard damage.", "SAFE"),
    FLAME_ORB("flame-orb", "Flame Orb", "Inflicts Burn on the holder at end of turn.", "BRN");

    companion object {
        fun fromId(raw: String?): HeldItem {
            if (raw.isNullOrBlank()) return NONE
            return entries.firstOrNull {
                it.id.equals(raw.trim(), ignoreCase = true) ||
                    it.displayName.equals(raw.trim(), ignoreCase = true) ||
                    it.name.equals(raw.trim(), ignoreCase = true)
            } ?: NONE
        }
    }
}

enum class MajorStatus(val code: String, val displayName: String) {
    NONE("OK", "Healthy"),
    BURN("BRN", "Burn"),
    PARALYSIS("PAR", "Paralysis"),
    POISON("PSN", "Poison"),
    TOXIC("TOX", "Badly Poisoned"),
    SLEEP("SLP", "Sleep"),
    FREEZE("FRZ", "Freeze")
}
