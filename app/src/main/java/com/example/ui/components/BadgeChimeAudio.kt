package com.example.ui.components

import com.example.domain.DsSfxType

/**
 * Procedural DS badge-polish chime backed by DsChiptunePlayer (zero DTMF keypad tones, zero assets).
 */
object BadgeChimeAudio {
    suspend fun playPolishTone(polishLevel: Int, enabled: Boolean) {
        if (!enabled) return
        val sfx = when (polishLevel.coerceIn(0, 3)) {
            0 -> DsSfxType.BADGE_CHIME_0
            1 -> DsSfxType.BADGE_CHIME_1
            2 -> DsSfxType.BADGE_CHIME_2
            else -> DsSfxType.BADGE_CHIME_3
        }
        DsChiptunePlayer.playSuspend(sfx, enabled = true)
    }
}
