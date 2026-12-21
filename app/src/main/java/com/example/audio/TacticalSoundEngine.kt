package com.example.audio

import android.media.AudioManager
import android.media.ToneGenerator
import android.util.Log

/**
 * Lightweight zero-asset tactical SFX synthesizer respecting user master & SFX volume settings.
 */
class TacticalSoundEngine {
    private var toneGenerator: ToneGenerator? = null
    private var currentVolumePct: Int = -1

    private fun ensureGenerator(effectiveVolume: Int): ToneGenerator? {
        val clamped = effectiveVolume.coerceIn(0, 100)
        if (clamped == 0) return null
        if (toneGenerator == null || currentVolumePct != clamped) {
            try {
                toneGenerator?.release()
                toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, clamped)
                currentVolumePct = clamped
            } catch (e: Exception) {
                Log.w("SoundEngine", "ToneGenerator unavailable: ${e.message}")
                return null
            }
        }
        return toneGenerator
    }

    private fun playTone(tone: Int, durationMs: Int, masterVol: Int, sfxVol: Int) {
        val effective = ((masterVol * sfxVol) / 100).coerceIn(0, 100)
        if (effective <= 0) return
        try {
            ensureGenerator(effective)?.startTone(tone, durationMs)
        } catch (_: Exception) {
            // Safe no-op on audio-restricted devices
        }
    }

    fun playShot(category: String, masterVol: Int, sfxVol: Int) {
        when (category) {
            "SHOTGUN" -> playTone(ToneGenerator.TONE_DTMF_0, 75, masterVol, sfxVol)
            "SNIPER_RIFLE" -> playTone(ToneGenerator.TONE_DTMF_D, 110, masterVol, sfxVol)
            else -> playTone(ToneGenerator.TONE_DTMF_1, 40, masterVol, sfxVol)
        }
    }

    fun playHitmarker(masterVol: Int, sfxVol: Int) {
        playTone(ToneGenerator.TONE_PROP_ACK, 30, masterVol, sfxVol)
    }

    fun playPickup(masterVol: Int, sfxVol: Int) {
        playTone(ToneGenerator.TONE_PROP_BEEP2, 65, masterVol, sfxVol)
    }

    fun playReload(masterVol: Int, sfxVol: Int) {
        playTone(ToneGenerator.TONE_PROP_NACK, 55, masterVol, sfxVol)
    }

    fun playZoneAlert(masterVol: Int, sfxVol: Int) {
        playTone(ToneGenerator.TONE_SUP_PIP, 90, masterVol, sfxVol)
    }

    fun playVictory(masterVol: Int, sfxVol: Int) {
        playTone(ToneGenerator.TONE_CDMA_CONFIRM, 240, masterVol, sfxVol)
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Exception) {
        }
        toneGenerator = null
    }
}
