package com.example.engine.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Studio-grade procedural DSP audio synthesizer for inline-6 diesel engine,
 * turbocharger whistle, reverse warning beeper, air brakes, dual-tone horn,
 * turn signal relay, emergency siren, rain ambience, thunder, and cash chimes.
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
    @Volatile var reverseBeepOn: Boolean = false
    @Volatile var speedRatio: Float = 0f
    @Volatile var cobbleActive: Boolean = false
    @Volatile var jakeBrakeOn: Boolean = false
    @Volatile var inCabin: Boolean = false
    @Volatile var passengerCount: Int = 0
    @Volatile var wiperActive: Boolean = false
    @Volatile var suspensionVib: Float = 0f

    @Volatile private var airBrakeSamples = 0
    @Volatile private var clickSamples = 0
    @Volatile private var chimeSamples = 0
    @Volatile private var thunderSamples = 0
    @Volatile private var doorHissSamples = 0
    @Volatile private var impactSamples = 0
    @Volatile private var crankSamples = 0
    @Volatile private var blowOffSamples = 0
    @Volatile private var trafficHornSamples = 0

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
            var turboPhase = 0.0
            var hornPhase1 = 0.0
            var hornPhase2 = 0.0
            var hornPhase3 = 0.0
            var hornEnv = 0.0
            var sirenPhase = 0.0
            var sirenSweep = 0.0
            var sirenEnv = 0.0
            var revTimer = 0.0
            var revPhase = 0.0
            var noiseLP = 0.0
            var noiseLP2 = 0.0
            var smoothRpm = 0.16
            var smoothLoad = 0.0
            var smoothSpeed = 0.0
            var cobblePhase = 0.0
            var prevEngineOn = false
            var prevTargetRpm = 0.16
            var crankPhase = 0.0
            var blowOffPhase = 0.0
            var jakePhase = 0.0
            var cabinRattlePhase = 0.0
            var wiperTimer = 0.0
            var murmurLP = 0.0
            var murmurPhase = 0.0
            val rng = Random(123)

            while (running) {
                val vol = masterVolume.coerceIn(0f, 1f)
                val targetRpm = engineRpm.coerceIn(0.12f, 1.0f).toDouble()
                val targetLoad = throttleLoad.coerceIn(0f, 1.0f).toDouble()
                val targetSpeed = speedRatio.coerceIn(0f, 1.0f).toDouble()
                val cobbleOn = cobbleActive && engineOn
                val cabinMode = inCabin
                val paxAmt = (passengerCount / 14.0).coerceIn(0.0, 1.0)
                val suspAmp = suspensionVib.coerceIn(0f, 1.0f).toDouble()
                val wipersOn = wiperActive && engineOn

                // Trigger diesel starter crank on ignition on, or air-valve sigh on shutdown
                if (engineOn && !prevEngineOn) {
                    crankSamples = 13200
                } else if (!engineOn && prevEngineOn && airBrakeSamples < 3000) {
                    airBrakeSamples = 5200
                }
                prevEngineOn = engineOn

                // Subtle turbo wastegate blow-off flutter on sharp upshift/lift-off
                if (engineOn && prevTargetRpm > 0.56 && (prevTargetRpm - targetRpm) > 0.14 && blowOffSamples == 0) {
                    blowOffSamples = 4600
                }
                prevTargetRpm = targetRpm

                val h1Step = 2.0 * PI * 311.13 / sampleRate // D#4 air horn
                val h2Step = 2.0 * PI * 392.00 / sampleRate // G4 major third harmony
                val h3Step = 2.0 * PI * 466.16 / sampleRate // A#4 fifth (triple corneta chord)
                val revStep = 2.0 * PI * 1120.0 / sampleRate

                for (i in chunk.indices) {
                    smoothRpm += (targetRpm - smoothRpm) * 0.0025
                    smoothLoad += (targetLoad - smoothLoad) * 0.0035
                    smoothSpeed += (targetSpeed - smoothSpeed) * 0.0018
                    val engFreq = 42.0 + smoothRpm * 112.0
                    val engStep = 2.0 * PI * engFreq / sampleRate
                    val subStep = engStep * 0.5
                    val turboFreq = 1280.0 + smoothRpm * 1680.0 + smoothLoad * 520.0
                    val turboStep = 2.0 * PI * turboFreq / sampleRate

                    var sample = 0.0
                    val white = rng.nextDouble() * 2.0 - 1.0
                    noiseLP += (white - noiseLP) * 0.14
                    noiseLP2 += (noiseLP - noiseLP2) * 0.08

                    if (engineOn) {
                        // Subtle organic idle RPM breathing so the diesel feels alive
                        val idleWobble = if (smoothRpm < 0.25) sin(subPhase * 0.22) * 1.6 else 0.0
                        val wobbleStep = 2.0 * PI * idleWobble / sampleRate
                        // Rich 5-harmonic inline-6 diesel firing cycle + subtle idle chop
                        val cyl = sin(engPhase) * 0.42 +
                            sin(engPhase * 2.0) * 0.23 +
                            sin(engPhase * 3.0) * 0.11 +
                            sin(engPhase * 4.0) * 0.05 +
                            sin(subPhase) * 0.34
                        val chug = 0.76 + 0.24 * sin(subPhase * 0.5)
                        val loadBoost = (0.14 + smoothLoad * 0.15) * if (cabinMode) 0.88 else 1.0
                        val rawDiesel = if (cabinMode) {
                            // Inside-cabin acoustics: warmer deep engine block thrum, gentler harsh highs
                            cyl * chug * 0.84 + sin(subPhase) * 0.24 + noiseLP2 * 0.28 + noiseLP * 0.03
                        } else {
                            cyl * chug + noiseLP2 * 0.22 + noiseLP * 0.08
                        }
                        sample += rawDiesel * loadBoost
                        engPhase += wobbleStep

                        // Authentic DT466 / Cummins Turbocharger spool whistle under boost
                        val turboGain = ((smoothRpm - 0.26) * (if (cabinMode) 0.042 else 0.056) * (0.35 + smoothLoad * 0.65)).coerceIn(0.0, 0.052)
                        if (turboGain > 0.001) {
                            sample += sin(turboPhase) * turboGain
                        }

                        // Classic Guatemalan mountain-pass Jake Brake (Jacobs exhaust compression stutter)
                        if (jakeBrakeOn && smoothLoad < 0.08 && smoothSpeed > 0.14) {
                            val jakeHz = 21.0 + smoothRpm * 24.0
                            jakePhase += 2.0 * PI * jakeHz / sampleRate
                            if (jakePhase > 200 * PI) jakePhase -= 200 * PI
                            val pop = if (sin(jakePhase) > 0.15) 1.0 else 0.12
                            val rattle = sin(engPhase * 1.5) * 0.45 + noiseLP * 0.45 + sin(subPhase) * 0.35
                            sample += rattle * pop * 0.24 * (0.45 + smoothSpeed * 0.55)
                        }

                        engPhase += engStep
                        subPhase += subStep
                        turboPhase += turboStep
                        if (engPhase > 200 * PI) engPhase -= 200 * PI
                        if (subPhase > 200 * PI) subPhase -= 200 * PI
                        if (turboPhase > 200 * PI) turboPhase -= 200 * PI
                    }

                    // Heavy diesel starter crank swelling into idle rumble
                    if (crankSamples > 0) {
                        val norm = (crankSamples / 13200.0).coerceIn(0.0, 1.0)
                        val env = sin((1.0 - norm) * PI).coerceIn(0.0, 1.0)
                        crankPhase += (2.0 * PI * (28.0 + (1.0 - norm) * 26.0)) / sampleRate
                        if (crankPhase > 200 * PI) crankPhase -= 200 * PI
                        val chugPulse = 0.55 + 0.45 * sin(crankPhase * 0.5)
                        sample += (sin(crankPhase) * 0.55 + sin(crankPhase * 3.0) * 0.25 + noiseLP2 * 0.28) * 0.24 * env * chugPulse
                        crankSamples--
                    }

                    // Triple-chime Guatemalan corneta air horn chord with smooth pneumatic attack & brass shimmer
                    val targetHorn = if (hornOn) 1.0 else 0.0
                    hornEnv += (targetHorn - hornEnv) * 0.016
                    if (hornEnv > 0.004) {
                        val h = sin(hornPhase1) * 0.36 + sin(hornPhase1 * 2.0) * 0.12 + sin(hornPhase1 * 3.0) * 0.05 +
                            sin(hornPhase2) * 0.34 + sin(hornPhase2 * 2.0) * 0.10 + sin(hornPhase2 * 3.0) * 0.04 +
                            sin(hornPhase3) * 0.30 + sin(hornPhase3 * 2.0) * 0.09
                        sample += h * 0.27 * hornEnv
                        hornPhase1 += h1Step
                        hornPhase2 += h2Step
                        hornPhase3 += h3Step
                        if (hornPhase1 > 200 * PI) hornPhase1 -= 200 * PI
                        if (hornPhase2 > 200 * PI) hornPhase2 -= 200 * PI
                        if (hornPhase3 > 200 * PI) hornPhase3 -= 200 * PI
                    }

                    // Realistic bus backup warning beeper in reverse gear
                    if (reverseBeepOn && engineOn) {
                        revTimer += 1.0 / sampleRate
                        if ((revTimer % 0.85) < 0.42) {
                            sample += sin(revPhase) * 0.10
                        }
                        revPhase += revStep
                        if (revPhase > 200 * PI) revPhase -= 200 * PI
                    } else {
                        revTimer = 0.0
                    }

                    // Dual-layer rain patter ambience (softer muffled roof drumming inside cabin)
                    if (rainIntensity > 0.01f) {
                        val rainGain = if (cabinMode) 0.068 else 0.09
                        val rainTone = if (cabinMode) {
                            white * 0.12 + noiseLP * 0.44 + noiseLP2 * 0.44
                        } else {
                            white * 0.32 + noiseLP * 0.48 + noiseLP2 * 0.20
                        }
                        sample += rainTone * rainGain * rainIntensity
                    }

                    // Rhythmic rubber windshield wiper blade sweep inside cabin
                    if (cabinMode && wipersOn) {
                        wiperTimer = (wiperTimer + 1.0 / sampleRate) % 1.45
                        val sweep = if (wiperTimer < 0.34) {
                            sin((wiperTimer / 0.34) * PI)
                        } else if (wiperTimer in 0.72..1.04) {
                            sin(((wiperTimer - 0.72) / 0.32) * PI)
                        } else 0.0
                        if (sweep > 0.01) {
                            val friction = (noiseLP * 0.68 + white * 0.22) * (0.55 + 0.45 * (1.0 - rainIntensity))
                            sample += friction * sweep * 0.032
                        }
                    } else {
                        wiperTimer = 0.0
                    }

                    // Subtle cozy passenger cabin murmur ambience (only audible inside bus when passengers ride)
                    if (cabinMode && paxAmt > 0.05) {
                        murmurPhase += (2.0 * PI * (0.55 + paxAmt * 0.35)) / sampleRate
                        if (murmurPhase > 200 * PI) murmurPhase -= 200 * PI
                        val breathMod = 0.42 + 0.58 * (0.5 + 0.5 * sin(murmurPhase) * sin(murmurPhase * 2.3 + 1.1))
                        murmurLP += (noiseLP2 - murmurLP) * 0.035
                        sample += (murmurLP * 0.75 + noiseLP2 * 0.25) * 0.055 * paxAmt * breathMod
                    }

                    // Speed-sensitive tire rolling hum, wind rush, wet spray & cabin trim vibration rattle
                    if (engineOn && smoothSpeed > 0.06) {
                        val wetBoost = 1.0 + rainIntensity * 0.65
                        val tireHum = (noiseLP2 * 0.70 + noiseLP * 0.30) * (if (cabinMode) 0.11 else 0.14) * smoothSpeed * wetBoost
                        val windRush = (noiseLP * 0.55 + white * 0.25) * (if (cabinMode) 0.042 else 0.085) * smoothSpeed * smoothSpeed
                        sample += tireHum + windRush
                        if (cobbleOn || suspAmp > 0.08) {
                            val vibScale = (if (cobbleOn) 0.07 else 0.0) + suspAmp * 0.065
                            cobblePhase += (2.0 * PI * (10.0 + smoothSpeed * 22.0)) / sampleRate
                            if (cobblePhase > 200 * PI) cobblePhase -= 200 * PI
                            val thump = sin(cobblePhase)
                            sample += (thump * thump * thump) * vibScale * (0.35 + smoothSpeed * 0.65)
                            if (cabinMode) {
                                cabinRattlePhase += (2.0 * PI * (34.0 + smoothRpm * 24.0)) / sampleRate
                                if (cabinRattlePhase > 200 * PI) cabinRattlePhase -= 200 * PI
                                val trimRattle = sin(cabinRattlePhase) * 0.5 + noiseLP * 0.5
                                sample += trimRattle * 0.034 * (suspAmp + if (cobbleOn) 0.55 else 0.0).coerceAtMost(1.0)
                            }
                        }
                    }

                    // Smooth-envelope emergency siren (police + ambulance blend)
                    val targetSiren = if (sirenOn) 1.0 else 0.0
                    sirenEnv += (targetSiren - sirenEnv) * 0.004
                    if (sirenEnv > 0.004) {
                        sirenSweep += 1.0 / sampleRate
                        val wail = sin(2.0 * PI * 0.68 * sirenSweep)
                        val hiLo = if ((sirenSweep * 1.85).toInt() % 2 == 0) 645.0 else 865.0
                        val sFreq = hiLo + wail * 105.0
                        sirenPhase += 2.0 * PI * sFreq / sampleRate
                        if (sirenPhase > 200 * PI) sirenPhase -= 200 * PI
                        sample += (sin(sirenPhase) * 0.62 + sin(sirenPhase * 2.0) * 0.18) * 0.15 * sirenEnv
                    }

                    if (airBrakeSamples > 0) {
                        val norm = (airBrakeSamples / 9500.0).coerceIn(0.0, 1.0)
                        val attack = ((1.0 - norm) * 14.0).coerceIn(0.0, 1.0)
                        val env = norm * norm * attack
                        sample += (white * 0.65 + noiseLP * 0.35) * 0.16 * env
                        airBrakeSamples--
                    }

                    if (blowOffSamples > 0) {
                        val norm = (blowOffSamples / 4600.0).coerceIn(0.0, 1.0)
                        blowOffPhase += (2.0 * PI * 14.0) / sampleRate
                        if (blowOffPhase > 200 * PI) blowOffPhase -= 200 * PI
                        val flutter = 0.65 + 0.35 * sin(blowOffPhase)
                        sample += (white * 0.55 + noiseLP * 0.45) * 0.075 * norm * flutter
                        blowOffSamples--
                    }

                    if (doorHissSamples > 0) {
                        val norm = (doorHissSamples / 7800.0).coerceIn(0.0, 1.0)
                        val attack = ((1.0 - norm) * 8.0).coerceIn(0.0, 1.0)
                        val env = norm * norm * attack
                        sample += (white * 0.72 + noiseLP * 0.28) * 0.15 * env
                        doorHissSamples--
                    }

                    if (clickSamples > 0) {
                        val norm = (clickSamples / 450.0).coerceIn(0.0, 1.0)
                        val doubleDetent = if (clickSamples in 180..240) 0.55 else 1.0
                        sample += (sin(clickSamples * 0.42) * 0.12 + white * 0.04) * norm * doubleDetent
                        clickSamples--
                    }

                    if (chimeSamples > 0) {
                        val freq = if (chimeSamples > 4200) 659.25 else 880.0
                        val env = ((chimeSamples % 4200) / 4200.0).coerceIn(0.0, 1.0)
                        sample += (sin(chimeSamples * 2.0 * PI * freq / sampleRate) * 0.18 +
                            sin(chimeSamples * 4.0 * PI * freq / sampleRate) * 0.04) * env
                        chimeSamples--
                    }

                    if (thunderSamples > 0) {
                        val env = (thunderSamples / 28000.0).coerceIn(0.0, 1.0)
                        // Sharp initial crack transient followed by deep rolling rumble
                        val crack = if (thunderSamples > 25200) {
                            ((thunderSamples - 25200) / 2800.0) * white * 0.34
                        } else 0.0
                        sample += (noiseLP2 * 0.78 + noiseLP * 0.22) * 0.62 * env + crack
                        thunderSamples--
                    }

                    if (impactSamples > 0) {
                        val env = (impactSamples / 4800.0).coerceIn(0.0, 1.0)
                        sample += (noiseLP * 0.68 + sin(impactSamples * 0.075) * 0.32) * 0.48 * env
                        impactSamples--
                    }

                    if (trafficHornSamples > 0) {
                        val env = (trafficHornSamples / 6200.0).coerceIn(0.0, 1.0)
                        val tPos = (6200 - trafficHornSamples).toDouble() / sampleRate
                        val gate = if (tPos < 0.02) tPos / 0.02 else env
                        val f1 = sin(2.0 * PI * 415.0 * tPos)
                        val f2 = sin(2.0 * PI * 523.0 * tPos)
                        sample += (f1 * 0.55 + f2 * 0.45) * 0.14 * gate
                        trafficHornSamples--
                    }

                    // Smooth analog soft-clipper prevents harsh digital distortion
                    val raw = sample * vol
                    val limited = raw / (1.0 + kotlin.math.abs(raw) * 0.42)
                    chunk[i] = (limited.coerceIn(-0.98, 0.98) * 32767.0).toInt().toShort()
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
        airBrakeSamples = 9500
    }

    fun triggerDoorHiss() {
        doorHissSamples = 7800
    }

    fun triggerSignalClick() {
        clickSamples = 450
    }

    fun triggerChime() {
        chimeSamples = 8400
    }

    fun triggerThunder() {
        thunderSamples = 28000
    }

    fun triggerImpact() {
        impactSamples = 4800
    }

    fun triggerTrafficHorn() {
        if (trafficHornSamples <= 0) trafficHornSamples = 6200
    }
}
