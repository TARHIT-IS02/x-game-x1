package com.sightline.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline procedural PCM audio synthesizer using Android AudioTrack.
 * Zero external audio files required.
 * Uses a small fixed pool so overlapping footsteps, chimes, and shutters play immediately.
 */
class SoundSynthesizer {
    private val pool = Executors.newFixedThreadPool(4)
    private val disposed = AtomicBoolean(false)
    private val sampleRate = 22050
    @Volatile
    var muted = false

    fun playFootstep() = playToneSweep(165f, 52f, 0.06f, 0.16f)
    fun playJump() = playToneSweep(140f, 280f, 0.12f, 0.22f)
    fun playLand() = playToneSweep(108f, 42f, 0.1f, 0.28f)
    fun playPickup() = playToneSweep(360f, 620f, 0.1f, 0.24f)
    fun playTeleport() = playToneSweep(220f, 980f, 0.35f, 0.32f)
    fun playRewind() = playToneSweep(640f, 180f, 0.24f, 0.2f)
    fun playCatMeow() = playToneSweep(540f, 760f, 0.28f, 0.26f)
    fun playShutter() = playNoiseBurst(0.055f, 0.32f)

    fun playAlignSnap() {
        if (muted || disposed.get()) return
        safeSubmit {
            val freqs = floatArrayOf(392f, 493.88f, 587.33f, 783.99f)
            val total = (sampleRate * 0.55f).toInt()
            val pcm = ShortArray(total)
            for (i in 0 until total) {
                val t = i.toFloat() / sampleRate
                var s = 0f
                for (k in freqs.indices) {
                    val dt = t - k * 0.045f
                    if (dt > 0f) {
                        s += sin(2.0 * PI * freqs[k] * dt).toFloat() * exp(-dt * 4.5f) * 0.22f
                    }
                }
                pcm[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(pcm)
        }
    }

    fun playPhotoStamp() {
        playToneSweep(140f, 48f, 0.26f, 0.38f)
        playToneSweep(523f, 1046f, 0.22f, 0.18f)
    }

    fun playCircuitPower() {
        if (muted || disposed.get()) return
        safeSubmit {
            val notes = floatArrayOf(293.66f, 440f, 587.33f, 880f)
            val total = (sampleRate * 0.65f).toInt()
            val pcm = ShortArray(total)
            for (i in 0 until total) {
                val t = i.toFloat() / sampleRate
                var s = 0f
                for (k in notes.indices) {
                    val dt = t - k * 0.08f
                    if (dt > 0f) s += sin(2.0 * PI * notes[k] * dt).toFloat() * exp(-dt * 4.2f) * 0.25f
                }
                pcm[i] = (s.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(pcm)
        }
    }

    private fun playToneSweep(f0: Float, f1: Float, durSec: Float, amp: Float) {
        if (muted || disposed.get()) return
        safeSubmit {
            val count = (sampleRate * durSec).toInt()
            val pcm = ShortArray(count)
            var phase = 0.0
            for (i in 0 until count) {
                val frac = i.toFloat() / count
                val freq = f0 + (f1 - f0) * frac
                phase += 2.0 * PI * freq / sampleRate
                val env = (1f - frac) * exp(-frac * 2.2f)
                pcm[i] = (sin(phase).toFloat() * env * amp * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(pcm)
        }
    }

    private fun playNoiseBurst(durSec: Float, amp: Float) {
        if (muted || disposed.get()) return
        safeSubmit {
            val count = (sampleRate * durSec).toInt()
            val pcm = ShortArray(count)
            for (i in 0 until count) {
                val frac = i.toFloat() / count
                val env = exp(-frac * 6.5f)
                val n = Random.nextFloat() * 2f - 1f
                pcm[i] = (n * env * amp * Short.MAX_VALUE).toInt().toShort()
            }
            writePcm(pcm)
        }
    }

    private fun safeSubmit(block: () -> Unit) {
        try {
            pool.execute(block)
        } catch (_: Exception) {
            // Executor already shut down
        }
    }

    private fun writePcm(pcm: ShortArray) {
        if (disposed.get()) return
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            Thread.sleep((pcm.size * 1000L / sampleRate) + 40L)
        } catch (_: Exception) {
            // Audio device unavailable or shut down
        } finally {
            try {
                track?.release()
            } catch (_: Exception) {
                // Ignore release errors during shutdown
            }
        }
    }

    fun dispose() {
        disposed.set(true)
        pool.shutdownNow()
    }
}
