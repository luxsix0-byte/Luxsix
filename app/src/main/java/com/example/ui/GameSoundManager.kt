package com.example.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight procedural sound effects synthesizer using AudioTrack.
 * Generates crisp game SFX in memory with zero external audio assets or permissions.
 */
class GameSoundManager {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isMuted: Boolean = false

    private val chipBuffer: ShortArray by lazy { synthTone(freqStart = 1280.0, freqEnd = 1640.0, durationMs = 45, volume = 0.28, decay = 48.0) }
    private val betPlaceBuffer: ShortArray by lazy {
        concat(
            synthTone(freqStart = 660.0, freqEnd = 880.0, durationMs = 55, volume = 0.30, decay = 32.0),
            synthTone(freqStart = 990.0, freqEnd = 1180.0, durationMs = 70, volume = 0.26, decay = 28.0)
        )
    }
    private val clearBuffer: ShortArray by lazy {
        synthTone(freqStart = 520.0, freqEnd = 240.0, durationMs = 85, volume = 0.22, decay = 26.0)
    }
    private val rollTickHigh: ShortArray by lazy { synthDiceClick(920.0) }
    private val rollTickLow: ShortArray by lazy { synthDiceClick(640.0) }
    private val winFanfareBuffer: ShortArray by lazy {
        concat(
            synthTone(523.25, 523.25, 85, 0.32, 16.0),  // C5
            synthTone(659.25, 659.25, 85, 0.32, 16.0),  // E5
            synthTone(783.99, 783.99, 95, 0.34, 14.0),  // G5
            synthTone(1046.50, 1046.50, 220, 0.36, 7.5) // C6
        )
    }
    private val lossBuffer: ShortArray by lazy {
        concat(
            synthTone(260.0, 210.0, 120, 0.28, 12.0),
            synthTone(195.0, 130.0, 210, 0.26, 9.0)
        )
    }

    fun playChipSelect() = playAsync(chipBuffer)

    fun playBetPlace() = playAsync(betPlaceBuffer)

    fun playClear() = playAsync(clearBuffer)

    fun playRollTick(step: Int) = playAsync(if (step % 2 == 0) rollTickHigh else rollTickLow)

    fun playWin() = playAsync(winFanfareBuffer)

    fun playLoss() = playAsync(lossBuffer)

    fun release() {
        scope.cancel()
    }

    private fun playAsync(pcm: ShortArray) {
        if (isMuted) return
        scope.launch {
            playPcm(pcm)
        }
    }

    private fun playPcm(pcm: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = pcm.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) return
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
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(maxOf(byteSize, minBuf))
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val sleepMs = ((pcm.size * 1000L) / sampleRate) + 40L
            Thread.sleep(sleepMs)
        } catch (_: Throwable) {
            // Safely ignore audio unavailability on headless/muted devices
        } finally {
            try {
                track?.stop()
            } catch (_: Throwable) {}
            try {
                track?.release()
            } catch (_: Throwable) {}
        }
    }

    private fun synthTone(
        freqStart: Double,
        freqEnd: Double,
        durationMs: Int,
        volume: Double,
        decay: Double
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / count.coerceAtLeast(1)
            val freq = freqStart + (freqEnd - freqStart) * progress
            phase += 2.0 * PI * freq / sampleRate
            val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
            val env = attack * exp(-decay * t)
            val wave = sin(phase) + 0.25 * sin(phase * 2.0)
            out[i] = (wave * env * volume * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthDiceClick(centerFreq: Double): ShortArray {
        val durationMs = 28
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            phase += 2.0 * PI * centerFreq / sampleRate
            val env = exp(-120.0 * t)
            val click = 0.65 * sin(phase) + 0.35 * (Random.nextDouble() * 2.0 - 1.0)
            out[i] = (click * env * 0.22 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun concat(vararg parts: ShortArray): ShortArray {
        val total = parts.sumOf { it.size }
        val result = ShortArray(total)
        var pos = 0
        for (p in parts) {
            System.arraycopy(p, 0, result, pos, p.size)
            pos += p.size
        }
        return result
    }
}
