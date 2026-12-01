package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class SoundEffect {
    WALL_BOUNCE,
    HOLE_FALL,
    GATE_PASS,
    UI_CLICK,
    LEVEL_COMPLETE,
    GAME_OVER,
}

class SoundEngine {

    private companion object {
        const val SAMPLE_RATE = 22050
    }

    private val audioExecutor = Executors.newSingleThreadExecutor()
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val tracks = mutableMapOf<SoundEffect, AudioTrack>()
    @Volatile
    private var isReleased = false
    private var lastBounceTimeMs = 0L

    init {
        initScope.launch {
            prepareAllSounds()
        }
    }

    fun play(effect: SoundEffect, enabled: Boolean, intensity: Float = 1f) {
        if (!enabled || isReleased) return
        if (effect == SoundEffect.WALL_BOUNCE) {
            val now = System.currentTimeMillis()
            if (now - lastBounceTimeMs < 75L) return
            lastBounceTimeMs = now
        }
        val clampedVolume = intensity.coerceIn(0.25f, 1f)
        audioExecutor.execute {
            if (isReleased) return@execute
            val track = tracks[effect] ?: return@execute
            try {
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.setPlaybackHeadPosition(0)
                    track.setVolume(clampedVolume)
                    track.play()
                }
            } catch (_: IllegalStateException) {
                // Ignore transient audio focus or emulator audio errors
            }
        }
    }

    fun release() {
        isReleased = true
        initScope.cancel()
        audioExecutor.execute {
            tracks.values.forEach { track ->
                try {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                } catch (_: Exception) {
                }
            }
            tracks.clear()
        }
        audioExecutor.shutdown()
    }

    private fun prepareAllSounds() {
        val clips = mapOf(
            SoundEffect.WALL_BOUNCE to synthesizeSweep(
                durationMs = 50,
                startFreq = 260f,
                endFreq = 110f,
                decay = 18f,
                amplitude = 0.45f,
            ),
            SoundEffect.HOLE_FALL to synthesizeSweep(
                durationMs = 340,
                startFreq = 460f,
                endFreq = 75f,
                decay = 3.5f,
                amplitude = 0.65f,
                addHarmonic = true,
            ),
            SoundEffect.GATE_PASS to synthesizeSweep(
                durationMs = 130,
                startFreq = 520f,
                endFreq = 980f,
                decay = 7.5f,
                amplitude = 0.50f,
                addHarmonic = true,
            ),
            SoundEffect.UI_CLICK to synthesizeSweep(
                durationMs = 24,
                startFreq = 920f,
                endFreq = 640f,
                decay = 35f,
                amplitude = 0.35f,
            ),
            SoundEffect.LEVEL_COMPLETE to synthesizeArpeggio(
                notesHz = listOf(523.25f, 659.25f, 783.99f, 1046.50f),
                noteDurationMs = 115,
                amplitude = 0.60f,
            ),
            SoundEffect.GAME_OVER to synthesizeArpeggio(
                notesHz = listOf(311.13f, 261.63f, 207.65f, 146.83f),
                noteDurationMs = 130,
                amplitude = 0.55f,
            ),
        )

        audioExecutor.execute {
            if (isReleased) return@execute
            clips.forEach { (effect, samples) ->
                createStaticTrack(samples)?.let { tracks[effect] = it }
            }
        }
    }

    private fun createStaticTrack(samples: ShortArray): AudioTrack? {
        return try {
            val bufferSizeBytes = samples.size * 2
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(bufferSizeBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track
        } catch (_: Throwable) {
            null
        }
    }

    private fun synthesizeSweep(
        durationMs: Int,
        startFreq: Float,
        endFreq: Float,
        decay: Float,
        amplitude: Float,
        addHarmonic: Boolean = false,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        var harmonicPhase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            val env = exp(-decay * t) * (1f - t * t)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            var sample = sin(phase)
            if (addHarmonic) {
                harmonicPhase += 2.0 * PI * (freq * 1.5) / SAMPLE_RATE
                sample = sample * 0.72 + sin(harmonicPhase) * 0.28
            }
            val scaled = (sample * env * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = scaled.toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(
        notesHz: List<Float>,
        noteDurationMs: Int,
        amplitude: Float,
    ): ShortArray {
        val samplesPerNote = (SAMPLE_RATE * noteDurationMs) / 1000
        val total = samplesPerNote * notesHz.size
        val out = ShortArray(total)
        for ((idx, freq) in notesHz.withIndex()) {
            var phase = 0.0
            var subPhase = 0.0
            val offset = idx * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val localT = i.toFloat() / samplesPerNote
                val attack = (localT * 12f).coerceAtMost(1f)
                val env = attack * exp(-3.2f * localT)
                phase += 2.0 * PI * freq / SAMPLE_RATE
                subPhase += 2.0 * PI * (freq * 2.0) / SAMPLE_RATE
                val wave = sin(phase) * 0.75 + sin(subPhase) * 0.25
                val scaled = (wave * env * amplitude * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                out[offset + i] = scaled.toShort()
            }
        }
        return out
    }
}
