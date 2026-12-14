package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.GameEvent
import com.example.model.WorldTheme
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class NeonAudioEngine {
    private val sampleRate = 22050
    private val twoPi = (2.0 * PI).toFloat()

    @Volatile var soundEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var isPlayingRun: Boolean = false
    @Volatile var activeWorldIndex: Int = 0 // 0 = menu music, 1..5 = world music
    @Volatile private var engineSpeedNorm: Float = 0f
    @Volatile private var engineThrottle: Boolean = false
    @Volatile private var running: Boolean = false

    private val activeSfx = ConcurrentLinkedQueue<ActiveVoice>()
    private var audioThread: Thread? = null
    private var track: AudioTrack? = null

    private data class ActiveVoice(
        val type: GameEvent,
        var phase: Float = 0f,
        var timeSec: Float = 0f,
        val durationSec: Float
    )

    fun start() {
        if (running) return
        running = true
        audioThread = thread(start = true, isDaemon = true, name = "NeonAudioSynth") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val audioTrack = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                null
            }

            if (audioTrack == null) {
                running = false
                return@thread
            }

            track = audioTrack
            try {
                audioTrack.play()
            } catch (_: Throwable) {
                running = false
                return@thread
            }

            val chunkSamples = 512
            val buffer = ShortArray(chunkSamples)
            var musicTimeSec = 0.0
            var enginePhase = 0f
            var bassPhase = 0f
            var leadPhase = 0f
            val dt = 1f / sampleRate

            while (running) {
                val doMusic = musicEnabled
                val doSound = soundEnabled
                val runActive = isPlayingRun
                val worldIdx = activeWorldIndex

                for (i in 0 until chunkSamples) {
                    var mix = 0f

                    // 1. Synthwave Music Synthesizer (menu + 5 distinct world themes)
                    if (doMusic) {
                        val bpm = when (worldIdx) {
                            1 -> 124.0
                            2 -> 132.0
                            3 -> 116.0
                            4 -> 138.0
                            5 -> 144.0
                            else -> 110.0
                        }
                        val beatPos = musicTimeSec * (bpm / 60.0)
                        val step16 = (beatPos * 4.0).toInt() % 16
                        val stepFrac = (beatPos * 4.0) - (beatPos * 4.0).toInt()

                        val bassRoots = when (worldIdx) {
                            1 -> floatArrayOf(55f, 55f, 65.4f, 73.4f) // Am - C - D
                            2 -> floatArrayOf(61.7f, 61.7f, 73.4f, 82.4f) // Bm - D - E
                            3 -> floatArrayOf(49f, 55f, 65.4f, 58.3f) // Gm - Am - C - Bb
                            4 -> floatArrayOf(51.9f, 51.9f, 69.3f, 77.8f) // G#m driving
                            5 -> floatArrayOf(65.4f, 73.4f, 82.4f, 98f) // Cyber space arpeggio
                            else -> floatArrayOf(55f, 65.4f, 73.4f, 61.7f) // Menu chillwave
                        }
                        val bar = (beatPos / 4.0).toInt() % 4
                        val rootFreq = bassRoots[bar]
                        val arpMultipliers = floatArrayOf(1f, 2f, 1.5f, 2f, 1.25f, 2f, 1.5f, 2.5f)
                        val arpFreq = rootFreq * 2f * arpMultipliers[step16 % arpMultipliers.size]

                        bassPhase = (bassPhase + twoPi * rootFreq * dt) % twoPi
                        leadPhase = (leadPhase + twoPi * arpFreq * dt) % twoPi

                        // Saw-like pulse bass + soft sine/triangle lead
                        val bassWave = ((bassPhase / twoPi) * 2f - 1f) * 0.45f + sin(bassPhase) * 0.55f
                        val envBass = exp(-stepFrac * 3.8).toFloat()
                        val leadEnv = exp(-stepFrac * 5.5).toFloat() * (if (step16 % 2 == 0) 1f else 0.55f)
                        val leadWave = sin(leadPhase) * 0.65f + sin(leadPhase * 2f) * 0.2f

                        mix += bassWave * envBass * 0.13f + leadWave * leadEnv * 0.08f
                    }

                    // 2. Dynamic Motorcycle Engine Synth
                    if (doSound && runActive) {
                        val baseHz = 44f + engineSpeedNorm * 110f + (if (engineThrottle) 24f else 0f)
                        enginePhase = (enginePhase + twoPi * baseHz * dt) % twoPi
                        val engineWave = sin(enginePhase) * 0.55f +
                            sin(enginePhase * 2f) * 0.30f +
                            ((enginePhase / twoPi) * 2f - 1f) * 0.15f
                        val vol = if (engineThrottle) 0.09f else 0.045f
                        mix += engineWave * vol
                    }

                    // 3. Active Sound Effects
                    if (doSound && activeSfx.isNotEmpty()) {
                        val it = activeSfx.iterator()
                        while (it.hasNext()) {
                            val v = it.next()
                            v.timeSec += dt
                            if (v.timeSec >= v.durationSec) {
                                it.remove()
                                continue
                            }
                            val p = v.timeSec / v.durationSec
                            val sfxSample = synthesizeSfxSample(v, p, dt)
                            mix += sfxSample
                        }
                    }

                    musicTimeSec += dt
                    val clamped = mix.coerceIn(-0.92f, 0.92f)
                    buffer[i] = (clamped * 32767f).toInt().toShort()
                }

                try {
                    audioTrack.write(buffer, 0, chunkSamples)
                } catch (_: Throwable) {
                    break
                }
            }

            try {
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Throwable) {
            }
            track = null
        }
    }

    private fun synthesizeSfxSample(v: ActiveVoice, progress: Float, dt: Float): Float {
        val env = (1f - progress)
        return when (v.type) {
            GameEvent.COIN -> {
                val freq = if (progress < 0.45f) 880f else 1320f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                sin(v.phase) * env * 0.22f
            }
            GameEvent.DIAMOND -> {
                val freq = 1046f + progress * 900f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                (sin(v.phase) + sin(v.phase * 1.5f) * 0.4f) * env * 0.20f
            }
            GameEvent.JUMP -> {
                val freq = 220f + progress * 340f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                sin(v.phase) * env * 0.18f
            }
            GameEvent.LAND_NORMAL -> {
                val freq = 135f - progress * 75f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                sin(v.phase) * env * 0.22f
            }
            GameEvent.LAND_PERFECT -> {
                val freq = 523f + progress * 523f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                sin(v.phase) * env * 0.24f
            }
            GameEvent.FLIP -> {
                val freq = 587f + sin(progress * PI.toFloat()) * 420f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                sin(v.phase) * env * 0.25f
            }
            GameEvent.BOOST -> {
                val freq = 300f + progress * 750f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                ((v.phase / twoPi) * 2f - 1f) * env * 0.18f
            }
            GameEvent.CHECKPOINT -> {
                val freq = 660f + if (progress > 0.5f) 330f else 0f
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                sin(v.phase) * env * 0.22f
            }
            GameEvent.CRASH -> {
                val noise = Random.nextFloat() * 2f - 1f
                val sub = 110f * (1f - progress)
                v.phase = (v.phase + twoPi * sub * dt) % twoPi
                (noise * 0.65f + sin(v.phase) * 0.35f) * env * 0.32f
            }
            GameEvent.FINISH -> {
                val step = (progress * 4f).toInt()
                val notes = floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f)
                val freq = notes[step.coerceIn(0, 3)]
                v.phase = (v.phase + twoPi * freq * dt) % twoPi
                sin(v.phase) * env * 0.26f
            }
        }
    }

    fun setEngineState(speedNorm: Float, throttle: Boolean) {
        engineSpeedNorm = speedNorm.coerceIn(0f, 1.3f)
        engineThrottle = throttle
    }

    fun setWorldMusic(world: WorldTheme?) {
        activeWorldIndex = world?.index ?: 0
    }

    fun playEvent(event: GameEvent) {
        if (!soundEnabled) return
        val dur = when (event) {
            GameEvent.COIN -> 0.12f
            GameEvent.DIAMOND -> 0.24f
            GameEvent.JUMP -> 0.16f
            GameEvent.LAND_NORMAL -> 0.11f
            GameEvent.LAND_PERFECT -> 0.22f
            GameEvent.FLIP -> 0.26f
            GameEvent.BOOST -> 0.28f
            GameEvent.CHECKPOINT -> 0.24f
            GameEvent.CRASH -> 0.38f
            GameEvent.FINISH -> 0.55f
        }
        if (activeSfx.size < 8) {
            activeSfx.add(ActiveVoice(type = event, durationSec = dur))
        }
    }

    fun stop() {
        running = false
        isPlayingRun = false
        try {
            audioThread?.join(250)
        } catch (_: InterruptedException) {
        }
        audioThread = null
    }
}
