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
