package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.sin

class RetroSoundEngine {
    private val sampleRate = 22050
    private val executor = ThreadPoolExecutor(
        1,
        1,
        0L,
        TimeUnit.MILLISECONDS,
        ArrayBlockingQueue(2),
        ThreadPoolExecutor.DiscardOldestPolicy()
    )

    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var released = false

    @Volatile
    private var activeTrack: AudioTrack? = null

    private val lastWakaAtMs = AtomicLong(0L)

    fun playWaka(highPitch: Boolean) {
        val now = System.currentTimeMillis()
        val prev = lastWakaAtMs.get()
        if (now - prev < 110L) return
        lastWakaAtMs.set(now)

        val startHz = if (highPitch) 420.0 else 300.0
        val endHz = if (highPitch) 640.0 else 190.0
        playSequenceAsync(
            steps = listOf(ToneStep(startHz, endHz, 65, 0.16)),
            interruptCurrent = false
        )
    }

    fun playPowerPellet() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(320.0, 680.0, 80, 0.22),
                ToneStep(680.0, 340.0, 80, 0.22),
                ToneStep(360.0, 760.0, 90, 0.22)
            ),
            interruptCurrent = true
        )
    }

    fun playEatGhost() {
        playSequenceAsync(
            steps = listOf(ToneStep(380.0, 1280.0, 150, 0.25)),
            interruptCurrent = true
        )
    }

    fun playEatFruit() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(523.25, 523.25, 50, 0.22),
                ToneStep(659.25, 659.25, 50, 0.22),
                ToneStep(783.99, 783.99, 50, 0.22),
                ToneStep(1046.5, 1046.5, 90, 0.24)
            ),
            interruptCurrent = true
        )
    }

    fun playExtraLife() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(523.25, 523.25, 65, 0.22),
                ToneStep(659.25, 659.25, 65, 0.22),
                ToneStep(783.99, 783.99, 65, 0.22),
                ToneStep(1046.5, 1046.5, 65, 0.24),
                ToneStep(783.99, 783.99, 65, 0.22),
                ToneStep(1046.5, 1046.5, 140, 0.26)
            ),
            interruptCurrent = true
        )
    }

    fun playIntro() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(493.88, 493.88, 85, 0.18),
                ToneStep(987.77, 987.77, 85, 0.18),
                ToneStep(739.99, 739.99, 85, 0.18),
                ToneStep(622.25, 622.25, 85, 0.18),
                ToneStep(987.77, 987.77, 75, 0.18),
                ToneStep(739.99, 739.99, 120, 0.18),
                ToneStep(523.25, 523.25, 85, 0.18),
                ToneStep(1046.50, 1046.50, 85, 0.18),
                ToneStep(783.99, 783.99, 85, 0.18),
                ToneStep(659.25, 659.25, 85, 0.18),
                ToneStep(1046.50, 1046.50, 75, 0.18),
                ToneStep(783.99, 783.99, 130, 0.20)
            ),
            interruptCurrent = true
        )
    }

    fun playDeath() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(660.0, 520.0, 100, 0.24),
                ToneStep(520.0, 410.0, 100, 0.24),
                ToneStep(410.0, 310.0, 110, 0.24),
                ToneStep(310.0, 180.0, 160, 0.24),
                ToneStep(180.0, 110.0, 200, 0.22)
            ),
            interruptCurrent = true
        )
    }

    fun playLevelClear() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(523.25, 523.25, 80, 0.22),
                ToneStep(659.25, 659.25, 80, 0.22),
                ToneStep(783.99, 783.99, 80, 0.22),
                ToneStep(1046.50, 1318.51, 190, 0.25)
            ),
            interruptCurrent = true
        )
    }

    fun playJump() {
        playSequenceAsync(
            steps = listOf(ToneStep(290.0, 680.0, 75, 0.18)),
            interruptCurrent = false
        )
    }

    fun playPoint() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(680.0, 680.0, 45, 0.18),
                ToneStep(1020.0, 1020.0, 70, 0.20)
            ),
            interruptCurrent = false
        )
    }

    fun playClick() {
        playSequenceAsync(
            steps = listOf(ToneStep(440.0, 520.0, 40, 0.16)),
            interruptCurrent = false
        )
    }

    fun playCheck() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(587.33, 587.33, 60, 0.22),
                ToneStep(880.0, 880.0, 95, 0.24)
            ),
            interruptCurrent = true
        )
    }

    fun playWin() {
        playLevelClear()
    }

    fun playCrash() {
        playSequenceAsync(
            steps = listOf(
                ToneStep(280.0, 110.0, 150, 0.24),
                ToneStep(140.0, 75.0, 140, 0.22)
            ),
            interruptCurrent = true
        )
    }

    private data class ToneStep(
        val startHz: Double,
        val endHz: Double,
        val durationMs: Int,
        val volume: Double
    )

    private fun playSequenceAsync(steps: List<ToneStep>, interruptCurrent: Boolean) {
        if (!enabled || released) return
        if (interruptCurrent) {
            runCatching { activeTrack?.stop() }
        }
        val enqueuedAt = System.currentTimeMillis()
        executor.execute {
            if (!enabled || released) return@execute
            if (!interruptCurrent && System.currentTimeMillis() - enqueuedAt > 120L) {
                return@execute
            }
            var track: AudioTrack? = null
            try {
                val totalSamples = steps.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@execute
                val buffer = ShortArray(totalSamples)
                var offset = 0
                var phase = 0.0

                for (step in steps) {
                    val count = (sampleRate * step.durationMs) / 1000
                    for (i in 0 until count) {
                        val progress = i.toDouble() / count.coerceAtLeast(1)
                        val freq = step.startHz + (step.endHz - step.startHz) * progress
                        phase += 2.0 * PI * freq / sampleRate
                        val fundamental = sin(phase)
                        val harmonic = sin(phase * 3.0) * 0.28
                        val envelope = when {
                            i < count * 0.08 -> i / (count * 0.08)
                            i > count * 0.82 -> (count - i) / (count * 0.18)
                            else -> 1.0
                        }.coerceIn(0.0, 1.0)
                        val sample = ((fundamental + harmonic) * 0.78 * step.volume * envelope * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        buffer[offset++] = sample.toShort()
                    }
                }

                val attributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                track = AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                activeTrack = track
                track.write(buffer, 0, buffer.size)
                track.play()
                val playMs = (totalSamples * 1000L) / sampleRate + 15L
                Thread.sleep(playMs)
            } catch (_: Throwable) {
                // Ignore audio errors or interrupted playback
            } finally {
                if (activeTrack === track) {
                    activeTrack = null
                }
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    fun release() {
        released = true
        runCatching { activeTrack?.stop() }
        executor.shutdownNow()
    }
}
