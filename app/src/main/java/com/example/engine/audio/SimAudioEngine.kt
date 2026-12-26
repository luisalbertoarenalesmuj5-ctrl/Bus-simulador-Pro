package com.example.engine.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Low-latency procedural DSP audio synthesizer for diesel engine, air brakes,
 * dual-tone horn, turn signal relay, rain ambience, thunder, and cash chimes.
 */
class SimAudioEngine {
    @Volatile private var running = false
    private var worker: Thread? = null

    @Volatile var masterVolume: Float = 0.7f
    @Volatile var engineRpm: Float = 0.16f
    @Volatile var throttleLoad: Float = 0f
    @Volatile var engineOn: Boolean = false
    @Volatile var hornOn: Boolean = false
    @Volatile var rainIntensity: Float = 0f
    @Volatile var sirenOn: Boolean = false

    @Volatile private var airBrakeSamples = 0
    @Volatile private var clickSamples = 0
    @Volatile private var chimeSamples = 0
    @Volatile private var thunderSamples = 0
    @Volatile private var doorHissSamples = 0
    @Volatile private var impactSamples = 0

    private val sampleRate = 22050

    fun start() {
        if (running) return
        running = true
        worker = thread(isDaemon = true, name = "SimAudioThread") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)
            val track = runCatching {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: run {
                running = false
                return@thread
            }

            runCatching { track.play() }
            val chunk = ShortArray(512)
            var engPhase = 0.0
            var subPhase = 0.0
            var hornPhase1 = 0.0
            var hornPhase2 = 0.0
            var sirenPhase = 0.0
            var sirenSweep = 0.0
            var noiseLP = 0.0
            val rng = Random(123)

            while (running) {
                val vol = masterVolume.coerceIn(0f, 1f)
                val rpm = engineRpm.coerceIn(0.12f, 1.0f)
                val engFreq = 46.0 + rpm * 105.0
                val engStep = 2.0 * PI * engFreq / sampleRate
                val subStep = engStep * 0.5
                val h1Step = 2.0 * PI * 311.0 / sampleRate
                val h2Step = 2.0 * PI * 392.0 / sampleRate

                for (i in chunk.indices) {
                    var sample = 0.0
                    val white = rng.nextDouble() * 2.0 - 1.0
                    noiseLP += (white - noiseLP) * 0.14

                    if (engineOn) {
                        val cyl = sin(engPhase) * 0.5 + sin(engPhase * 2.0) * 0.28 + sin(subPhase) * 0.35
                        val chug = 0.78 + 0.22 * sin(subPhase * 0.5)
                        val loadBoost = 0.14 + throttleLoad * 0.12
                        sample += (cyl * chug + noiseLP * 0.15) * loadBoost
                        engPhase += engStep
                        subPhase += subStep
                        if (engPhase > 200 * PI) engPhase -= 200 * PI
                        if (subPhase > 200 * PI) subPhase -= 200 * PI
                    }

                    if (hornOn) {
                        val h = sin(hornPhase1) * 0.5 + sin(hornPhase2) * 0.5
                        sample += h * 0.34
                        hornPhase1 += h1Step
                        hornPhase2 += h2Step
                    }

                    if (rainIntensity > 0.01f) {
                        sample += (white * 0.4 + noiseLP * 0.6) * 0.085 * rainIntensity
                    }

                    if (sirenOn) {
                        sirenSweep += 1.0 / sampleRate
                        val wail = sin(2.0 * PI * 0.72 * sirenSweep)
                        val hiLo = if ((sirenSweep * 1.9).toInt() % 2 == 0) 640.0 else 860.0
                        val sFreq = (hiLo + wail * 110.0)
                        sirenPhase += 2.0 * PI * sFreq / sampleRate
                        if (sirenPhase > 200 * PI) sirenPhase -= 200 * PI
                        sample += (sin(sirenPhase) * 0.65 + sin(sirenPhase * 2.0) * 0.2) * 0.16
                    }

                    if (airBrakeSamples > 0) {
                        val env = (airBrakeSamples / 9000.0).coerceIn(0.0, 1.0)
                        sample += white * 0.16 * env
                        airBrakeSamples--
                    }

                    if (doorHissSamples > 0) {
                        val env = (doorHissSamples / 7500.0).coerceIn(0.0, 1.0)
                        sample += (white * 0.7 + noiseLP * 0.3) * 0.13 * env
                        doorHissSamples--
                    }

                    if (clickSamples > 0) {
                        sample += sin(clickSamples * 0.42) * 0.14 * (clickSamples / 450.0)
                        clickSamples--
                    }

                    if (chimeSamples > 0) {
                        val freq = if (chimeSamples > 4200) 659.25 else 880.0
                        val env = ((chimeSamples % 4200) / 4200.0).coerceIn(0.0, 1.0)
                        sample += sin(chimeSamples * 2.0 * PI * freq / sampleRate) * 0.20 * env
                        chimeSamples--
                    }

                    if (thunderSamples > 0) {
                        val env = (thunderSamples / 26000.0).coerceIn(0.0, 1.0)
                        sample += noiseLP * 0.55 * env
                        thunderSamples--
                    }

                    if (impactSamples > 0) {
                        val env = (impactSamples / 4200.0).coerceIn(0.0, 1.0)
                        sample += (noiseLP * 0.7 + sin(impactSamples * 0.08) * 0.3) * 0.45 * env
                        impactSamples--
                    }

                    val clamped = (sample * vol).coerceIn(-0.98, 0.98)
                    chunk[i] = (clamped * 32767.0).toInt().toShort()
                }

                runCatching { track.write(chunk, 0, chunk.size) }
            }

            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    fun stop() {
        running = false
        worker?.interrupt()
        worker = null
    }

    fun triggerAirBrake() {
        airBrakeSamples = 9000
    }

    fun triggerDoorHiss() {
        doorHissSamples = 7500
    }

    fun triggerSignalClick() {
        clickSamples = 450
    }

    fun triggerChime() {
        chimeSamples = 8400
    }

    fun triggerThunder() {
        thunderSamples = 26000
    }

    fun triggerImpact() {
        impactSamples = 4200
    }
}
