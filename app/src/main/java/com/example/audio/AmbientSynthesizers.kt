package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shared biquad/SVF helpers and procedural tonal/event synthesizers for Serena's
 * expanded WebApp sound recipes (birds, owl, wind chimes, study piano, study pad, playground).
 */
internal class BiquadFilter {
  private var low = 0f
  private var band = 0f

  fun bandpass(input: Float, cutoffHz: Float, damping: Float, sr: Int): Float {
    val f = (2f * sin(PI.toFloat() * cutoffHz.coerceIn(60f, sr * 0.42f) / sr)).coerceIn(0.01f, 0.85f)
    low += f * band
    val high = input - low - damping * band
    band += f * high
    return band.coerceIn(-3f, 3f)
  }

  fun lowpass(input: Float, cutoffHz: Float, damping: Float, sr: Int): Float {
    val f = (2f * sin(PI.toFloat() * cutoffHz.coerceIn(40f, sr * 0.42f) / sr)).coerceIn(0.008f, 0.85f)
    low += f * band
    val high = input - low - damping * band
    band += f * high
    return low.coerceIn(-3f, 3f)
  }
}

internal class PinkFilter {
  private var b0 = 0f
  private var b1 = 0f
  private var b2 = 0f
  private var b3 = 0f
  private var b4 = 0f
  private var b5 = 0f
  private var b6 = 0f

  fun process(x: Float): Float {
    b0 = 0.99886f * b0 + x * 0.0555179f
    b1 = 0.99332f * b1 + x * 0.0750759f
    b2 = 0.96900f * b2 + x * 0.1538520f
    b3 = 0.86650f * b3 + x * 0.3104856f
    b4 = 0.55000f * b4 + x * 0.5329522f
    b5 = -0.7616f * b5 - x * 0.0168980f
    val out = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + x * 0.5362f) * 0.095f
    b6 = x * 0.115926f
    return out
  }
}

internal class StereoSimpleReverb(sr: Int) {
  private val delayL = FloatArray((sr * 0.043f).toInt())
  private val delayR = FloatArray((sr * 0.059f).toInt())
  private val delay2L = FloatArray((sr * 0.089f).toInt())
  private val delay2R = FloatArray((sr * 0.107f).toInt())
  private var idxL = 0
  private var idxR = 0
  private var idx2L = 0
  private var idx2R = 0
  private var lpL = 0f
  private var lpR = 0f

  fun process(inL: Float, inR: Float): Pair<Float, Float> {
    val dL = delayL[idxL]
    val dR = delayR[idxR]
    val d2L = delay2L[idx2L]
    val d2R = delay2R[idx2R]

    lpL += ((dL + d2R) * 0.5f - lpL) * 0.32f
    lpR += ((dR + d2L) * 0.5f - lpR) * 0.32f

    delayL[idxL] = (inL + lpR * 0.42f).coerceIn(-2f, 2f)
    delayR[idxR] = (inR + lpL * 0.42f).coerceIn(-2f, 2f)
    delay2L[idx2L] = (inL * 0.7f + lpL * 0.35f).coerceIn(-2f, 2f)
    delay2R[idx2R] = (inR * 0.7f + lpR * 0.35f).coerceIn(-2f, 2f)

    if (++idxL >= delayL.size) idxL = 0
    if (++idxR >= delayR.size) idxR = 0
    if (++idx2L >= delay2L.size) idx2L = 0
    if (++idx2R >= delay2R.size) idx2R = 0

    return (lpL * 0.42f) to (lpR * 0.42f)
  }
}

/**
 * Polyphonic voice synth for felt study piano arpeggios and melody (~73 BPM).
 */
internal class StudyPianoSynth(private val sr: Int) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private class Voice(
    var freq: Float = 0f,
    var phase1: Float = 0f,
    var phase2: Float = 0f,
    var phase3: Float = 0f,
    var age: Int = 0,
    var total: Int = 1,
    var peak: Float = 0f,
    var pan: Float = 0.5f,
    var lp: Float = 0f,
    var active: Boolean = false,
  )

  private val voices = Array(10) { Voice() }
  private val bars = arrayOf(
    floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f) to floatArrayOf(523.25f, 440.00f, 392.00f),
    floatArrayOf(196.00f, 246.94f, 293.66f, 329.63f) to floatArrayOf(493.88f, 392.00f),
    floatArrayOf(164.81f, 196.00f, 246.94f, 293.66f) to floatArrayOf(440.00f, 392.00f, 329.63f),
    floatArrayOf(110.00f, 164.81f, 220.00f, 261.63f) to floatArrayOf(392.00f, 329.63f),
    floatArrayOf(146.83f, 174.61f, 220.00f, 261.63f) to floatArrayOf(349.23f, 440.00f, 392.00f),
    floatArrayOf(196.00f, 261.63f, 293.66f, 349.23f) to floatArrayOf(392.00f, 349.23f),
    floatArrayOf(130.81f, 196.00f, 246.94f, 329.63f) to floatArrayOf(523.25f, 493.88f, 392.00f),
    floatArrayOf(130.81f, 196.00f, 261.63f, 293.66f) to floatArrayOf(329.63f, 293.66f),
  )
  private val arpPattern = intArrayOf(0, 1, 2, 3, 2, 1)
  private val barSamples = (sr * 3.28f).toInt()
  private var barSample = 0
  private var barIdx = 0

  private fun trigger(freq: Float, durSec: Float, peak: Float, pan: Float) {
    val v = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.age } ?: return
    v.freq = freq
    v.phase1 = 0f
    v.phase2 = 0f
    v.phase3 = 0f
    v.age = 0
    v.total = (sr * durSec).toInt().coerceAtLeast(1)
    v.peak = peak
    v.pan = pan.coerceIn(0.1f, 0.9f)
    v.lp = 0f
    v.active = true
  }

  fun render(): Pair<Float, Float> {
    val bar = bars[barIdx % bars.size]
    val arpStepSamples = (sr * 0.533f).toInt()
    if (barSample % arpStepSamples == 0) {
      val step = barSample / arpStepSamples
      if (step < arpPattern.size) {
        val idx = arpPattern[step]
        val vel = if (step == 0) 0.24f else if (step == 3) 0.17f else 0.14f
        trigger(bar.first[idx], 2.4f, vel, 0.35f + idx * 0.06f)
      }
    }
    val mel = bar.second
    if (barSample == (sr * 0.42f).toInt() && mel.isNotEmpty()) trigger(mel[0], 2.3f, 0.20f, 0.62f)
    if (barSample == (sr * 1.55f).toInt() && mel.size > 1) trigger(mel[1], 2.2f, 0.17f, 0.68f)
    if (barSample == (sr * 2.38f).toInt() && mel.size > 2) trigger(mel[2], 2.1f, 0.15f, 0.72f)

    if (++barSample >= barSamples) {
      barSample = 0
      barIdx++
    }

    var outL = 0f
    var outR = 0f
    for (v in voices) {
      if (!v.active) continue
      val t = v.age.toFloat() / v.total
      val env = if (v.age < 900) v.age / 900f else exp(-3.4f * (t - 900f / v.total))
      val f = v.freq * twoPiOverSr
      v.phase1 += f
      v.phase2 += f * 2f
      v.phase3 += f * 3.002f
      if (v.phase1 > 6.283185f) v.phase1 -= 6.283185f
      if (v.phase2 > 6.283185f) v.phase2 -= 6.283185f
      if (v.phase3 > 6.283185f) v.phase3 -= 6.283185f

      val tri = (2f / PI.toFloat()) * kotlin.math.asin(sin(v.phase1))
      val raw = tri * 0.75f + sin(v.phase2) * 0.22f + sin(v.phase3) * 0.06f
      val lpCut = (0.38f - t * 0.28f).coerceIn(0.06f, 0.42f)
      v.lp += (raw - v.lp) * lpCut
      val sample = v.lp * env * v.peak
      outL += sample * (1f - v.pan * 0.65f)
      outR += sample * (0.35f + v.pan * 0.65f)
      if (++v.age >= v.total) v.active = false
    }
    return outL to outR
  }
}

/**
 * Evolving warm stereo ambient chord pad (Fmaj7 -> Em7 -> Dm7 -> Cmaj7).
 */
internal class StudyPadSynth(private val sr: Int) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private val chords = arrayOf(
    floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f),
    floatArrayOf(164.81f, 196.00f, 246.94f, 293.66f),
    floatArrayOf(146.83f, 174.61f, 220.00f, 261.63f),
    floatArrayOf(130.81f, 196.00f, 246.94f, 329.63f),
  )
  private var chordIdx = 0
  private var pos = 0
  private val dur = (sr * 6.4f).toInt()
  private val phases = FloatArray(4)
  private val detunePhases = FloatArray(4)
  private val lp = FloatArray(4)

  fun render(): Pair<Float, Float> {
    val chord = chords[chordIdx % chords.size]
    val p = pos.toFloat() / dur
    val env = when {
      p < 0.28f -> p / 0.28f
      p > 0.72f -> (1f - p) / 0.28f
      else -> 1f
    }.coerceIn(0f, 1f)
    val cutoff = (0.045f + 0.08f * sin(p * PI.toFloat())).coerceIn(0.03f, 0.14f)

    var outL = 0f
    var outR = 0f
    for (i in 0..3) {
      val f = chord[i] * twoPiOverSr
      phases[i] += f
      detunePhases[i] += f * 1.004f
      if (phases[i] > 6.283185f) phases[i] -= 6.283185f
      if (detunePhases[i] > 6.283185f) detunePhases[i] -= 6.283185f

      val raw = (sin(phases[i]) * 0.6f + sin(detunePhases[i]) * 0.4f)
      lp[i] += (raw - lp[i]) * cutoff
      val amp = (if (i == 0) 0.16f else 0.095f) * env
      val pan = 0.2f + i * 0.2f
      outL += lp[i] * amp * (1f - pan * 0.6f)
      outR += lp[i] * amp * (0.4f + pan * 0.6f)
    }

    if (++pos >= dur) {
      pos = 0
      chordIdx++
    }
    return outL to outR
  }
}

/**
 * Pentatonic metallic garden wind chimes with natural harmonic partials.
 */
internal class WindChimesSynth(private val sr: Int, private val rng: Random) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private val scale = floatArrayOf(523.25f, 587.33f, 659.25f, 783.99f, 880.0f, 1046.5f, 1174.66f)
  private class Chime(var freq: Float = 523f, var p1: Float = 0f, var p2: Float = 0f, var p3: Float = 0f, var age: Int = 0, var total: Int = 1, var pan: Float = 0.5f, var active: Boolean = false)
  private val chimes = Array(6) { Chime() }
  private var cooldown = sr / 2

  fun render(): Pair<Float, Float> {
    if (--cooldown <= 0) {
      val c = chimes.firstOrNull { !it.active }
      if (c != null) {
        c.freq = scale[rng.nextInt(scale.size)]
        c.p1 = 0f; c.p2 = 0f; c.p3 = 0f
        c.age = 0
        c.total = (sr * (2.6f + rng.nextFloat() * 0.8f)).toInt()
        c.pan = 0.15f + rng.nextFloat() * 0.7f
        c.active = true
      }
      cooldown = if (rng.nextFloat() < 0.45f) (sr * (0.22f + rng.nextFloat() * 0.35f)).toInt()
      else (sr * (1.4f + rng.nextFloat() * 2.4f)).toInt()
    }
    var outL = 0f
    var outR = 0f
    for (c in chimes) {
      if (!c.active) continue
      val t = c.age.toFloat() / c.total
      val f = c.freq * twoPiOverSr
      c.p1 += f; c.p2 += f * 2.756f; c.p3 += f * 5.404f
      if (c.p1 > 6.283185f) c.p1 -= 6.283185f
      if (c.p2 > 6.283185f) c.p2 -= 6.283185f
      if (c.p3 > 6.283185f) c.p3 -= 6.283185f
      val e1 = exp(-3.8f * t) * 0.18f
      val e2 = exp(-9.5f * t) * 0.05f
      val e3 = exp(-16f * t) * 0.02f
      val att = (c.age / 350f).coerceAtMost(1f)
      val s = (sin(c.p1) * e1 + sin(c.p2) * e2 + sin(c.p3) * e3) * att
      outL += s * (1f - c.pan * 0.65f)
      outR += s * (0.35f + c.pan * 0.65f)
      if (++c.age >= c.total) c.active = false
    }
    return outL to outR
  }
}

/**
 * Multi-species birdsong (sparrow trills, blackbird flutes, gentle dove coo).
 */
internal class BirdsSynth(private val sr: Int, private val rng: Random) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private var cooldown = sr / 2
  private var activeSamples = 0
  private var totalSamples = 1
  private var startFreq = 2400f
  private var endFreq = 3200f
  private var phase = 0f
  private var vibPhase = 0f
  private var pan = 0.5f
  private var isDove = false
  private var repeatCount = 0

  fun render(): Pair<Float, Float> {
    if (activeSamples > 0) {
      val progress = 1f - activeSamples.toFloat() / totalSamples
      val env = sin(progress * PI.toFloat()).pow(1.6f)
      val freq = if (isDove) {
        startFreq + (endFreq - startFreq) * progress
      } else {
        vibPhase += 38f * twoPiOverSr
        startFreq + (endFreq - startFreq) * progress + sin(vibPhase) * 95f
      }
      phase += freq * twoPiOverSr
      if (phase > 6.283185f) phase -= 6.283185f
      val amp = if (isDove) 0.09f else 0.14f
      val s = sin(phase) * env * amp
      activeSamples--
      return (s * (1f - pan * 0.65f)) to (s * (0.35f + pan * 0.65f))
    }
    if (--cooldown <= 0) {
      if (repeatCount > 0) {
        repeatCount--
        totalSamples = (sr * (0.07f + rng.nextFloat() * 0.11f)).toInt().coerceAtLeast(1)
        activeSamples = totalSamples
        startFreq = if (isDove) 510f else 1950f + rng.nextFloat() * 1650f
        endFreq = if (isDove) 465f else startFreq * (if (rng.nextFloat() > 0.35f) 1.24f else 0.80f)
        cooldown = (sr * (0.055f + rng.nextFloat() * 0.12f)).toInt()
      } else {
        val roll = rng.nextFloat()
        isDove = roll > 0.84f
        pan = 0.12f + rng.nextFloat() * 0.76f
        repeatCount = if (isDove) 2 else (1 + rng.nextInt(3))
        totalSamples = if (isDove) (sr * 0.24f).toInt() else (sr * (0.08f + rng.nextFloat() * 0.14f)).toInt()
        activeSamples = totalSamples
        startFreq = if (isDove) 500f else if (roll < 0.45f) 2800f + rng.nextFloat() * 950f else 1750f + rng.nextFloat() * 650f
        endFreq = if (isDove) 560f else startFreq * (if (rng.nextFloat() > 0.4f) 1.22f else 0.84f)
        cooldown = (sr * (1.2f + rng.nextFloat() * 2.2f)).toInt()
      }
    }
    return 0f to 0f
  }
}

/**
 * Distant soft owl hoot ("hoo-hoo").
 */
internal class OwlSynth(private val sr: Int, private val rng: Random) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private var cooldown = sr * 2
  private var hootStep = 0
  private var active = 0
  private var total = 1
  private var phase = 0f
  private var pan = 0.5f

  fun render(): Pair<Float, Float> {
    if (active > 0) {
      val p = 1f - active.toFloat() / total
      val base = if (hootStep == 0) 392f else 349f
      val freq = base * (1f - 0.06f * p)
      phase += freq * twoPiOverSr
      if (phase > 6.283185f) phase -= 6.283185f
      val env = sin(p * PI.toFloat()).pow(1.4f) * 0.11f
      val s = sin(phase) * env
      active--
      return (s * (1f - pan * 0.6f)) to (s * (0.4f + pan * 0.6f))
    }
    if (--cooldown <= 0) {
      if (hootStep == 0) {
        hootStep = 1
        total = (sr * 0.42f).toInt()
        active = total
        cooldown = (sr * 0.16f).toInt()
      } else {
        hootStep = 0
        pan = 0.2f + rng.nextFloat() * 0.6f
        total = (sr * 0.38f).toInt()
        active = total
        cooldown = (sr * (8f + rng.nextFloat() * 9f)).toInt()
      }
    }
    return 0f to 0f
  }
}

/**
 * Nostalgic schoolyard afternoon ambience: airy formant chatter + joyful distant calls + ball bounce.
 */
internal class PlaygroundSynth(private val sr: Int, private val rng: Random) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private val pink = PinkFilter()
  private val f1 = BiquadFilter()
  private val f2 = BiquadFilter()
  private var lfo = 0.0

  private var callCooldown = sr / 2
  private var callActive = 0
  private var callTotal = 1
  private var callPhase = 0f
  private var callF0 = 420f
  private var callF1 = 520f
  private var callPan = 0.5f
  private val voiceBp = BiquadFilter()

  private var ballCooldown = sr * 3
  private var ballActive = 0
  private var ballTotal = 1
  private var ballPhase = 0f
  private var ballBounces = 0

  fun render(): Pair<Float, Float> {
    lfo += (2.0 * PI * 0.35) / sr
    val w = rng.nextFloat() * 2f - 1f
    val air = pink.process(w)
    val modF = 980f + 260f * sin(lfo).toFloat()
    val murmur = f2.lowpass(f1.bandpass(air, modF, 0.65f, sr), 1850f, 0.9f, sr) * (0.28f + 0.1f * cos(lfo * 0.77).toFloat())

    var outL = murmur * 0.95f
    var outR = murmur * 1.05f

    if (callActive > 0) {
      val p = 1f - callActive.toFloat() / callTotal
      val f0 = callF0 + (callF1 - callF0) * p
      callPhase += f0 * twoPiOverSr
      if (callPhase > 6.283185f) callPhase -= 6.283185f
      val rawVoice = (callPhase / PI.toFloat() - 1f) * 0.45f + sin(callPhase) * 0.3f
      val formant = voiceBp.bandpass(rawVoice, 1080f + 350f * p, 0.25f, sr)
      val env = sin(p * PI.toFloat()).pow(1.2f) * 0.095f
      val vs = formant * env
      outL += vs * (1f - callPan * 0.65f)
      outR += vs * (0.35f + callPan * 0.65f)
      callActive--
    } else if (--callCooldown <= 0) {
      callTotal = (sr * (0.11f + rng.nextFloat() * 0.18f)).toInt().coerceAtLeast(1)
      callActive = callTotal
      callF0 = 370f + rng.nextFloat() * 160f
      callF1 = if (rng.nextFloat() > 0.35f) callF0 * 1.24f else callF0 * 0.88f
      callPan = 0.15f + rng.nextFloat() * 0.7f
      callCooldown = if (rng.nextFloat() < 0.45f) (sr * (0.09f + rng.nextFloat() * 0.12f)).toInt()
      else (sr * (1.1f + rng.nextFloat() * 2.2f)).toInt()
    }

    if (ballActive > 0) {
      val p = 1f - ballActive.toFloat() / ballTotal
      val f = 170f * (1f - p * 0.55f)
      ballPhase += f * twoPiOverSr
      val env = exp(-8f * p) * 0.13f * 0.72f.pow(3 - ballBounces.coerceIn(0, 3))
      val bs = sin(ballPhase) * env
      outL += bs * 0.6f
      outR += bs * 0.4f
      ballActive--
    } else if (--ballCooldown <= 0) {
      if (ballBounces <= 0) {
        ballBounces = 4
        ballCooldown = (sr * (5f + rng.nextFloat() * 6f)).toInt()
      } else {
        ballBounces--
        ballTotal = (sr * 0.12f).toInt()
        ballActive = ballTotal
        ballPhase = 0f
        ballCooldown = (sr * (0.18f + ballBounces * 0.07f)).toInt()
      }
    }

    return outL to outR
  }
}

/**
 * Warm bowed violin & viola ensemble playing slow legato melodies and soft harmonic thirds/fifths.
 */
internal class ViolinStringsSynth(private val sr: Int) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()

  private class BowedVoice(
    var freq: Float = 440f,
    var p1: Float = 0f,
    var p2: Float = 0f,
    var p3: Float = 0f,
    var vibPhase: Float = 0f,
    var age: Int = 0,
    var total: Int = 1,
    var peak: Float = 0f,
    var pan: Float = 0.5f,
    var lp: Float = 0f,
    var active: Boolean = false,
  )

  private val voices = Array(6) { BowedVoice() }
  private val progression = arrayOf(
    floatArrayOf(349.23f, 523.25f, 440.00f), // F4 -> C5 -> A4
    floatArrayOf(293.66f, 440.00f, 392.00f), // D4 -> A4 -> G4
    floatArrayOf(329.63f, 493.88f, 440.00f), // E4 -> B4 -> A4
    floatArrayOf(261.63f, 392.00f, 349.23f), // C4 -> G4 -> F4
  )
  private val phraseSamples = (sr * 6.4f).toInt()
  private var phrasePos = 0
  private var chordIdx = 0

  private fun trigger(freq: Float, durSec: Float, peak: Float, pan: Float) {
    val v = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.age } ?: return
    v.freq = freq
    v.p1 = 0f; v.p2 = 0f; v.p3 = 0f
    v.vibPhase = 0f
    v.age = 0
    v.total = (sr * durSec).toInt().coerceAtLeast(1)
    v.peak = peak
    v.pan = pan.coerceIn(0.15f, 0.85f)
    v.lp = 0f
    v.active = true
  }

  fun render(): Pair<Float, Float> {
    val notes = progression[chordIdx % progression.size]
    if (phrasePos == 0) {
      trigger(notes[0], 6.0f, 0.14f, 0.34f)
      trigger(notes[1], 3.4f, 0.11f, 0.64f)
    }
    if (phrasePos == (sr * 3.1f).toInt()) {
      trigger(notes[2], 3.5f, 0.12f, 0.56f)
    }
    if (++phrasePos >= phraseSamples) {
      phrasePos = 0
      chordIdx++
    }

    var outL = 0f
    var outR = 0f
    for (v in voices) {
      if (!v.active) continue
      val t = v.age.toFloat() / v.total
      val bowEnv = when {
        t < 0.28f -> sin((t / 0.28f) * (PI.toFloat() * 0.5f))
        t > 0.68f -> cos(((t - 0.68f) / 0.32f) * (PI.toFloat() * 0.5f))
        else -> 1f
      }.coerceIn(0f, 1f)

      v.vibPhase += 4.7f * twoPiOverSr
      if (v.vibPhase > 6.283185f) v.vibPhase -= 6.283185f
      val vibDepth = (t * 2.2f).coerceAtMost(1f) * 0.0042f
      val instFreq = v.freq * (1f + sin(v.vibPhase) * vibDepth)
      val step = instFreq * twoPiOverSr

      v.p1 += step
      v.p2 += step * 1.003f
      v.p3 += step * 0.997f
      if (v.p1 > 6.283185f) v.p1 -= 6.283185f
      if (v.p2 > 6.283185f) v.p2 -= 6.283185f
      if (v.p3 > 6.283185f) v.p3 -= 6.283185f

      // Warm bowed harmonic blend (rich odd/even series smoothed into silky string body)
      val s1 = sin(v.p1) * 0.56f + sin(v.p1 * 2f) * 0.26f + sin(v.p1 * 3f) * 0.14f + sin(v.p1 * 4f) * 0.05f
      val s2 = sin(v.p2) * 0.56f + sin(v.p2 * 2f) * 0.24f + sin(v.p2 * 3f) * 0.12f
      val s3 = sin(v.p3) * 0.54f + sin(v.p3 * 2f) * 0.24f + sin(v.p3 * 3f) * 0.11f
      val ensemble = (s1 + s2 * 0.72f + s3 * 0.72f) * 0.44f

      v.lp += (ensemble - v.lp) * 0.14f
      val sample = v.lp * bowEnv * v.peak
      outL += sample * (1f - v.pan * 0.6f)
      outR += sample * (0.4f + v.pan * 0.6f)
      if (++v.age >= v.total) v.active = false
    }
    return outL to outR
  }
}

/**
 * Acoustic concert harp playing serene rolling pentatonic arpeggios across the stereo field.
 */
internal class HarpSynth(private val sr: Int, private val rng: Random) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()

  private class StringVoice(
    var freq: Float = 261.63f,
    var p1: Float = 0f,
    var p2: Float = 0f,
    var p3: Float = 0f,
    var age: Int = 0,
    var total: Int = 1,
    var peak: Float = 0f,
    var pan: Float = 0.5f,
    var lp: Float = 0f,
    var active: Boolean = false,
  )

  private val voices = Array(12) { StringVoice() }
  private val chords = arrayOf(
    floatArrayOf(261.63f, 329.63f, 392.00f, 493.88f, 587.33f), // Cmaj9
    floatArrayOf(220.00f, 261.63f, 329.63f, 392.00f, 493.88f), // Am9
    floatArrayOf(174.61f, 220.00f, 261.63f, 329.63f, 392.00f), // Fmaj9
    floatArrayOf(196.00f, 246.94f, 293.66f, 392.00f, 440.00f), // G6
  )
  private val pattern = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1)
  private var stepCooldown = sr / 4
  private var stepIdx = 0
  private var chordIdx = 0

  private fun pluck(freq: Float, durSec: Float, peak: Float, pan: Float) {
    val v = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.age } ?: return
    v.freq = freq
    v.p1 = 0f; v.p2 = 0f; v.p3 = 0f
    v.age = 0
    v.total = (sr * durSec).toInt().coerceAtLeast(1)
    v.peak = peak
    v.pan = pan.coerceIn(0.15f, 0.85f)
    v.lp = 0f
    v.active = true
  }

  fun render(): Pair<Float, Float> {
    if (--stepCooldown <= 0) {
      val chord = chords[chordIdx % chords.size]
      val noteIdx = pattern[stepIdx % pattern.size]
      val freq = chord[noteIdx]
      val pan = 0.25f + (noteIdx / 4f) * 0.5f
      val peak = if (stepIdx % 8 == 0) 0.23f else 0.16f + rng.nextFloat() * 0.04f
      pluck(freq, 3.6f, peak, pan)

      stepIdx++
      if (stepIdx >= pattern.size) {
        stepIdx = 0
        chordIdx++
        stepCooldown = (sr * 1.15f).toInt()
      } else {
        stepCooldown = (sr * (0.36f + rng.nextFloat() * 0.08f)).toInt()
      }
    }

    var outL = 0f
    var outR = 0f
    for (v in voices) {
      if (!v.active) continue
      val t = v.age.toFloat() / v.total
      val att = (v.age / 240f).coerceAtMost(1f)
      val e1 = exp(-2.9f * t)
      val e2 = exp(-6.5f * t) * 0.42f
      val e3 = exp(-13.0f * t) * 0.16f
      val step = v.freq * twoPiOverSr

      v.p1 += step; v.p2 += step * 2f; v.p3 += step * 3f
      if (v.p1 > 6.283185f) v.p1 -= 6.283185f
      if (v.p2 > 6.283185f) v.p2 -= 6.283185f
      if (v.p3 > 6.283185f) v.p3 -= 6.283185f

      val raw = sin(v.p1) * e1 + sin(v.p2) * e2 + sin(v.p3) * e3
      v.lp += (raw - v.lp) * (0.45f - t * 0.28f).coerceIn(0.08f, 0.48f)
      val sample = v.lp * att * v.peak
      outL += sample * (1f - v.pan * 0.65f)
      outR += sample * (0.35f + v.pan * 0.65f)
      if (++v.age >= v.total) v.active = false
    }
    return outL to outR
  }
}

/**
 * Deep velvety solo cello sustaining warm low bass/tenor notes.
 */
internal class CelloSynth(private val sr: Int) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private val notes = floatArrayOf(130.81f, 110.00f, 87.31f, 98.00f) // C3 -> A2 -> F2 -> G2
  private var noteIdx = 0
  private var pos = 0
  private val noteSamples = (sr * 6.4f).toInt()
  private var p1 = 0f
  private var p2 = 0f
  private var vib = 0f
  private var lp = 0f

  fun render(): Pair<Float, Float> {
    val freq = notes[noteIdx % notes.size]
    val t = pos.toFloat() / noteSamples
    val env = when {
      t < 0.24f -> sin((t / 0.24f) * (PI.toFloat() * 0.5f))
      t > 0.72f -> cos(((t - 0.72f) / 0.28f) * (PI.toFloat() * 0.5f))
      else -> 1f
    }.coerceIn(0f, 1f)

    vib += 4.1f * twoPiOverSr
    if (vib > 6.283185f) vib -= 6.283185f
    val f = freq * (1f + sin(vib) * 0.0036f * (t * 2f).coerceAtMost(1f))
    val step = f * twoPiOverSr

    p1 += step
    p2 += step * 1.002f
    if (p1 > 6.283185f) p1 -= 6.283185f
    if (p2 > 6.283185f) p2 -= 6.283185f

    val rich1 = sin(p1) * 0.60f + sin(p1 * 2f) * 0.28f + sin(p1 * 3f) * 0.14f + sin(p1 * 4f) * 0.06f
    val rich2 = sin(p2) * 0.56f + sin(p2 * 2f) * 0.24f + sin(p2 * 3f) * 0.12f
    lp += ((rich1 + rich2) * 0.5f - lp) * 0.085f
    val s = lp * env * 0.20f

    if (++pos >= noteSamples) {
      pos = 0
      noteIdx++
    }
    return (s * 0.94f) to (s * 1.06f)
  }
}

/**
 * Airy peaceful wooden flute phrases with soft breath texture.
 */
internal class WoodFluteSynth(private val sr: Int, private val rng: Random) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()
  private val scale = floatArrayOf(392.00f, 440.00f, 523.25f, 587.33f, 659.25f)
  private val breathFilter = BiquadFilter()
  private var cooldown = sr
  private var active = 0
  private var total = 1
  private var baseFreq = 523.25f
  private var phase = 0f
  private var vib = 0f
  private var pan = 0.55f

  fun render(): Pair<Float, Float> {
    if (active > 0) {
      val p = 1f - active.toFloat() / total
      val env = when {
        p < 0.20f -> sin((p / 0.20f) * (PI.toFloat() * 0.5f))
        p > 0.72f -> cos(((p - 0.72f) / 0.28f) * (PI.toFloat() * 0.5f))
        else -> 1f
      }.coerceIn(0f, 1f)
      vib += 4.6f * twoPiOverSr
      if (vib > 6.283185f) vib -= 6.283185f
      val slide = if (p < 0.08f) 0.97f + (p / 0.08f) * 0.03f else 1f
      val freq = baseFreq * slide * (1f + sin(vib) * 0.0045f)
      phase += freq * twoPiOverSr
      if (phase > 6.283185f) phase -= 6.283185f

      val tone = sin(phase) * 0.78f + sin(phase * 2f) * 0.14f
      val breath = breathFilter.bandpass(rng.nextFloat() * 2f - 1f, baseFreq * 2.2f, 0.55f, sr) * 0.07f
      val s = (tone * 0.13f + breath) * env
      active--
      return (s * (1f - pan * 0.55f)) to (s * (0.45f + pan * 0.55f))
    }

    if (--cooldown <= 0) {
      baseFreq = scale[rng.nextInt(scale.size)]
      total = (sr * (1.8f + rng.nextFloat() * 1.4f)).toInt()
      active = total
      pan = 0.30f + rng.nextFloat() * 0.45f
      cooldown = if (rng.nextFloat() < 0.45f) (sr * 0.45f).toInt() else (sr * (2.6f + rng.nextFloat() * 3.2f)).toInt()
    }
    return 0f to 0f
  }
}

/**
 * Ethereal whistling breeze drifting softly through pine needles (resonant drifting harmonics + airy rustle).
 */
internal class PineWindSynth(private val sr: Int, private val rng: Random) {
  private val pinkL = PinkFilter()
  private val pinkR = PinkFilter()
  private val whistle1L = BiquadFilter()
  private val whistle2L = BiquadFilter()
  private val whistle1R = BiquadFilter()
  private val whistle2R = BiquadFilter()
  private val airBpL = BiquadFilter()
  private val airBpR = BiquadFilter()
  private var ph1 = 0.0
  private var ph2 = 1.7
  private var gustPh = 0.4

  fun render(): Pair<Float, Float> {
    ph1 += (2.0 * PI * 0.055) / sr
    ph2 += (2.0 * PI * 0.038) / sr
    gustPh += (2.0 * PI * 0.095) / sr

    val gustL = (0.48f + 0.34f * sin(gustPh).toFloat() + 0.18f * sin(ph2 * 1.9).toFloat()).coerceIn(0.18f, 1.0f)
    val gustR = (0.48f + 0.34f * sin(gustPh + 1.15).toFloat() + 0.18f * cos(ph1 * 1.7).toFloat()).coerceIn(0.18f, 1.0f)

    val wL = pinkL.process(rng.nextFloat() * 2f - 1f)
    val wR = pinkR.process(rng.nextFloat() * 2f - 1f)

    val f1L = 560f + 165f * sin(ph1).toFloat()
    val f2L = 940f + 220f * cos(ph2).toFloat()
    val f1R = 620f + 175f * cos(ph1 * 0.92).toFloat()
    val f2R = 1040f + 240f * sin(ph2 * 1.08).toFloat()

    // Narrow damping creates the soft singing pine-needle whistle; high-mid air keeps it distinctly forest, never sea.
    val singL = whistle1L.bandpass(wL, f1L, 0.11f, sr) * 0.24f + whistle2L.bandpass(wL, f2L, 0.13f, sr) * 0.16f
    val singR = whistle1R.bandpass(wR, f1R, 0.11f, sr) * 0.24f + whistle2R.bandpass(wR, f2R, 0.13f, sr) * 0.16f
    val needlesL = airBpL.bandpass(wL, 1950f + 350f * sin(gustPh).toFloat(), 0.72f, sr) * 0.22f
    val needlesR = airBpR.bandpass(wR, 2150f + 380f * cos(gustPh).toFloat(), 0.72f, sr) * 0.22f

    return ((singL + needlesL) * gustL) to ((singR + needlesR) * gustR)
  }
}

/**
 * Timeless classical felt-piano progression inspired by public-domain Baroque harmonies
 * (Canon in D & Prelude in C arpeggio motifs).
 */
internal class ClassicNocturneSynth(private val sr: Int) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()

  private class Voice(
    var freq: Float = 261.63f,
    var p1: Float = 0f,
    var p2: Float = 0f,
    var p3: Float = 0f,
    var age: Int = 0,
    var total: Int = 1,
    var peak: Float = 0f,
    var pan: Float = 0.5f,
    var lp: Float = 0f,
    var active: Boolean = false,
  )

  private val voices = Array(10) { Voice() }
  // Public-domain Canon-inspired harmonic progression: D - A - Bm - F#m - G - D - G - A
  private val bars = arrayOf(
    floatArrayOf(146.83f, 220.00f, 293.66f, 369.99f, 440.00f), // D
    floatArrayOf(110.00f, 164.81f, 220.00f, 277.18f, 329.63f), // A
    floatArrayOf(123.47f, 185.00f, 246.94f, 293.66f, 369.99f), // Bm
    floatArrayOf(92.50f, 185.00f, 220.00f, 277.18f, 369.99f),  // F#m
    floatArrayOf(98.00f, 146.83f, 196.00f, 246.94f, 293.66f),  // G
    floatArrayOf(146.83f, 220.00f, 293.66f, 369.99f, 587.33f), // D
    floatArrayOf(98.00f, 146.83f, 196.00f, 293.66f, 392.00f),  // G
    floatArrayOf(110.00f, 164.81f, 220.00f, 277.18f, 440.00f), // A
  )
  private val pattern = intArrayOf(0, 1, 2, 3, 4, 3, 2, 1)
  private val barSamples = (sr * 4.4f).toInt()
  private val stepSamples = barSamples / 8
  private var barPos = 0
  private var barIdx = 0

  private fun trigger(freq: Float, durSec: Float, peak: Float, pan: Float) {
    val v = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.age } ?: return
    v.freq = freq
    v.p1 = 0f; v.p2 = 0f; v.p3 = 0f
    v.age = 0
    v.total = (sr * durSec).toInt().coerceAtLeast(1)
    v.peak = peak
    v.pan = pan.coerceIn(0.15f, 0.85f)
    v.lp = 0f
    v.active = true
  }

  fun render(): Pair<Float, Float> {
    if (barPos % stepSamples == 0) {
      val step = barPos / stepSamples
      if (step < pattern.size) {
        val bar = bars[barIdx % bars.size]
        val noteIdx = pattern[step]
        val peak = when (step) {
          0 -> 0.24f
          4 -> 0.19f
          else -> 0.135f
        }
        val dur = if (step == 0) 4.2f else 2.7f
        trigger(bar[noteIdx], dur, peak, 0.24f + noteIdx * 0.13f)
      }
    }
    if (++barPos >= barSamples) {
      barPos = 0
      barIdx++
    }

    var outL = 0f
    var outR = 0f
    for (v in voices) {
      if (!v.active) continue
      val t = v.age.toFloat() / v.total
      val env = if (v.age < 700) v.age / 700f else exp(-3.1f * (t - 700f / v.total))
      val f = v.freq * twoPiOverSr
      v.p1 += f; v.p2 += f * 2f; v.p3 += f * 3.0015f
      if (v.p1 > 6.283185f) v.p1 -= 6.283185f
      if (v.p2 > 6.283185f) v.p2 -= 6.283185f
      if (v.p3 > 6.283185f) v.p3 -= 6.283185f

      val raw = sin(v.p1) * 0.72f + sin(v.p2) * 0.21f + sin(v.p3) * 0.06f
      v.lp += (raw - v.lp) * (0.34f - t * 0.24f).coerceIn(0.06f, 0.36f)
      val sample = v.lp * env * v.peak
      outL += sample * (1f - v.pan * 0.62f)
      outR += sample * (0.38f + v.pan * 0.62f)
      if (++v.age >= v.total) v.active = false
    }
    return outL to outR
  }
}

/**
 * Gentle acoustic lute / folk guitar playing peaceful traditional Dorian/Aeolian progressions
 * (public-domain inspired lullaby mood: Am - G - F - Em - C - G - Am).
 */
internal class CelticLuteSynth(private val sr: Int, private val rng: Random) {
  private val twoPiOverSr = (2.0 * PI / sr).toFloat()

  private class PluckVoice(
    var freq: Float = 220f,
    var p1: Float = 0f,
    var p2: Float = 0f,
    var p3: Float = 0f,
    var age: Int = 0,
    var total: Int = 1,
    var peak: Float = 0f,
    var pan: Float = 0.5f,
    var lp: Float = 0f,
    var active: Boolean = false,
  )

  private val voices = Array(10) { PluckVoice() }
  private val chords = arrayOf(
    floatArrayOf(220.00f, 261.63f, 329.63f, 440.00f), // Am
    floatArrayOf(196.00f, 246.94f, 293.66f, 392.00f), // G
    floatArrayOf(174.61f, 220.00f, 261.63f, 349.23f), // F
    floatArrayOf(164.81f, 196.00f, 246.94f, 329.63f), // Em
    floatArrayOf(130.81f, 196.00f, 261.63f, 329.63f), // C
    floatArrayOf(196.00f, 246.94f, 293.66f, 392.00f), // G
    floatArrayOf(220.00f, 261.63f, 329.63f, 440.00f), // Am
    floatArrayOf(164.81f, 220.00f, 261.63f, 329.63f), // Am/E
  )
  private val pickPattern = intArrayOf(0, 2, 1, 3, 2, 1)
  private var cooldown = sr / 3
  private var stepIdx = 0
  private var chordIdx = 0

  private fun pluck(freq: Float, durSec: Float, peak: Float, pan: Float) {
    val v = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.age } ?: return
    v.freq = freq
    v.p1 = 0f; v.p2 = 0f; v.p3 = 0f
    v.age = 0
    v.total = (sr * durSec).toInt().coerceAtLeast(1)
    v.peak = peak
    v.pan = pan.coerceIn(0.2f, 0.8f)
    v.lp = 0f
    v.active = true
  }

  fun render(): Pair<Float, Float> {
    if (--cooldown <= 0) {
      val chord = chords[chordIdx % chords.size]
      val noteIdx = pickPattern[stepIdx % pickPattern.size]
      val peak = if (stepIdx == 0) 0.23f else 0.145f + rng.nextFloat() * 0.03f
      val dur = if (stepIdx == 0) 3.4f else 2.2f
      pluck(chord[noteIdx], dur, peak, 0.28f + noteIdx * 0.15f)
      stepIdx++
      if (stepIdx >= pickPattern.size) {
        stepIdx = 0
        chordIdx++
        cooldown = (sr * 0.92f).toInt()
      } else {
        cooldown = (sr * (0.48f + rng.nextFloat() * 0.06f)).toInt()
      }
    }

    var outL = 0f
    var outR = 0f
    for (v in voices) {
      if (!v.active) continue
      val t = v.age.toFloat() / v.total
      val att = (v.age / 280f).coerceAtMost(1f)
      val e1 = exp(-3.4f * t)
      val e2 = exp(-7.5f * t) * 0.36f
      val e3 = exp(-14.0f * t) * 0.12f
      val f = v.freq * twoPiOverSr
      v.p1 += f; v.p2 += f * 2f; v.p3 += f * 3f
      if (v.p1 > 6.283185f) v.p1 -= 6.283185f
      if (v.p2 > 6.283185f) v.p2 -= 6.283185f
      if (v.p3 > 6.283185f) v.p3 -= 6.283185f

      val raw = sin(v.p1) * e1 + sin(v.p2) * e2 + sin(v.p3) * e3
      v.lp += (raw - v.lp) * (0.40f - t * 0.26f).coerceIn(0.08f, 0.42f)
      val sample = v.lp * att * v.peak
      outL += sample * (1f - v.pan * 0.6f)
      outR += sample * (0.4f + v.pan * 0.6f)
      if (++v.age >= v.total) v.active = false
    }
    return outL to outR
  }
}
