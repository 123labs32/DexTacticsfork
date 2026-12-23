package com.example.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lightweight procedural badge-polish chime (zero bundled audio assets!).
 * Uses ascending C-major scale pitches matching polish tier 0..3 (C5, E5, G5, C6 style).
 * Fails silently on headless/muted/emulator environments.
 */
object BadgeChimeAudio {
    suspend fun playPolishTone(polishLevel: Int, enabled: Boolean) {
        if (!enabled) return
        val toneType = when (polishLevel.coerceIn(0, 3)) {
            0 -> ToneGenerator.TONE_DTMF_1
            1 -> ToneGenerator.TONE_DTMF_4
            2 -> ToneGenerator.TONE_DTMF_7
            else -> ToneGenerator.TONE_DTMF_D
        }
        withContext(Dispatchers.Default) {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 28)
                try {
                    tg.startTone(toneType, 65)
                } finally {
                    Thread.sleep(75L)
                    tg.release()
                }
            }
        }
    }
}
