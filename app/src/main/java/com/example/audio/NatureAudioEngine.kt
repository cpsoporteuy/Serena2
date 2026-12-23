package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.SoundCatalog
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Real-time stereo procedural DSP nature sound engine supporting all 23 Serena WebApp sounds
 * with smooth per-sample gain interpolation, gentle stereo reverb send, and soft tanh limiting.
 */
class NatureAudioEngine {

  private val sampleRate = 44100
  private val framesPerBuffer = 2048
  private val running = AtomicBoolean(false)
  private var audioThread: Thread? = null

  private val targetVolumes = ConcurrentHashMap<String, Float>()
  @Volatile private var targetMasterVolume: Float = 0.85f
  @Volatile private var targetFadeMultiplier: Float = 1.0f
  @Volatile private var isPaused: Boolean = false

  fun updateLayers(layers: Map<String, Float>) {
    val activeKeys = layers.keys
    SoundCatalog.allSounds.forEach { sound ->
      targetVolumes[sound.id] = if (sound.id in activeKeys) {
        (layers[sound.id] ?: 0f).coerceIn(0f, 1f)
      } else {
        0f
      }
    }
  }

  fun setLayerVolume(soundId: String, volume: Float) {
    targetVolumes[soundId] = volume.coerceIn(0f, 1f)
  }

  fun setMasterVolume(volume: Float) {
    targetMasterVolume = volume.coerceIn(0f, 1f)
  }

  fun setFadeMultiplier(multiplier: Float) {
    targetFadeMultiplier = multiplier.coerceIn(0f, 1f)
  }

  fun start() {
    isPaused = false
    if (running.getAndSet(true)) return

    audioThread = Thread({
      Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
      val minBufBytes = AudioTrack.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_OUT_STEREO,
        AudioFormat.ENCODING_PCM_16BIT,
      )
      val bufferBytes = maxOf(minBufBytes, framesPerBuffer * 4 * 2)

      val track = AudioTrack.Builder()
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        )
        .setAudioFormat(
          AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()
        )
        .setBufferSizeInBytes(bufferBytes)
        .setTransferMode(AudioTrack.MODE_STREAM)
        .build()

      try {
        track.play()
        val pcmBuffer = ShortArray(framesPerBuffer * 2)
        val dsp = DspState(sampleRate)
        val reverb = StereoSimpleReverb(sampleRate)
        val currentGains = HashMap<String, Float>()
        SoundCatalog.allSounds.forEach { currentGains[it.id] = 0f }
        var smoothMaster = 0f
        val gainAlpha = 0.0018f

        while (running.get()) {
          val desiredMaster = if (isPaused) 0f else (targetMasterVolume * targetFadeMultiplier)

          for (i in 0 until framesPerBuffer) {
            smoothMaster += (desiredMaster - smoothMaster) * gainAlpha

            var outL = 0f
            var outR = 0f
            var wetInL = 0f
            var wetInR = 0f

            for (sound in SoundCatalog.allSounds) {
              val id = sound.id
              val target = targetVolumes[id] ?: 0f
              val prev = currentGains[id] ?: 0f
              val next = prev + (target - prev) * gainAlpha
              currentGains[id] = if (next < 0.0004f && target == 0f) 0f else next

              if (next > 0.0005f) {
                val (sL, sR) = dsp.renderSample(id)
                val gL = sL * next
                val gR = sR * next
                outL += gL
                outR += gR
                val send = dsp.reverbSend(id)
                if (send > 0f) {
                  wetInL += gL * send
                  wetInR += gR * send
                }
              }
            }

            val (revL, revR) = reverb.process(wetInL, wetInR)
            val finalL = tanh((outL + revL) * smoothMaster * 0.85).toFloat()
            val finalR = tanh((outR + revR) * smoothMaster * 0.85).toFloat()

            pcmBuffer[i * 2] = (finalL * 32000f).toInt().coerceIn(-32767, 32767).toShort()
            pcmBuffer[i * 2 + 1] = (finalR * 32000f).toInt().coerceIn(-32767, 32767).toShort()
          }

          track.write(pcmBuffer, 0, pcmBuffer.size, AudioTrack.WRITE_BLOCKING)
        }
      } catch (_: Throwable) {
      } finally {
        try {
          track.pause()
          track.flush()
          track.release()
        } catch (_: Throwable) {
        }
      }
    }, "SerenaAudioEngine").apply {
      isDaemon = true
      start()
    }
  }

  fun pauseSoftly() {
    isPaused = true
  }

  fun stop() {
    isPaused = true
    if (!running.getAndSet(false)) return
    try {
      audioThread?.join(600L)
    } catch (_: InterruptedException) {
    }
    audioThread = null
  }

  private class DspState(private val sr: Int) {
    private val rng = Random(System.nanoTime())
    private val twoPiOverSr = (2.0 * PI / sr).toFloat()
    private var sampleIndex = 0L

    private val pinkL = PinkFilter()
    private val pinkR = PinkFilter()
    private var brownL = 0f
    private var brownR = 0f
    private var lastVioletL = 0f
    private var lastVioletR = 0f

    // Waves & Night sea
    private var wavePhase = 0.0
    private var waveLpL = 0f
    private var waveLpR = 0f
    private var foamHpL = 0f
    private var foamHpR = 0f
    private var nightPhase = 0.0
    private var nightLpL = 0f
    private var nightLpR = 0f
    private var nightShimmer = 0f

    // Rain & drops
    private var rainLpL = 0f
    private var rainLpR = 0f
    private var dropEnvL = 0f
    private var dropEnvR = 0f
    private var dropPhaseL = 0f
    private var dropPhaseR = 0f
    private var dropFreqL = 1800f
    private var dropFreqR = 2200f

    // Stream & Waterfall
    private val streamBpL = BiquadFilter()
    private val streamBpR = BiquadFilter()
    private var streamPhase = 0.0
    private var bubbleEnv = 0f
    private var bubblePhase = 0f
    private var bubbleFreq = 600f
    private var wfLowL = 0f
    private var wfLowR = 0f
    private val wfSheetL = BiquadFilter()
    private val wfSheetR = BiquadFilter()
    private var wfPhase = 0.0

    // Thunder
    private var thunderTimer = sr * 3
    private var thunderEnv = 0f
    private var thunderDecay = 0.99993f
    private var thunderAttack = 0f
    private var thunderLpL = 0f
    private var thunderLpR = 0f

    // Wind, Leaves & Fire
    private val windBpL = BiquadFilter()
    private val windBpR = BiquadFilter()
    private val windHighL = BiquadFilter()
    private val windHighR = BiquadFilter()
    private var windPhase = 0.0
    private var windGust = 0.8
    private val leavesBpL = BiquadFilter()
    private val leavesBpR = BiquadFilter()
    private var leavesPhase = 0.0
    private var leavesRustle = 0.5
    private var fireLpL = 0f
    private var fireLpR = 0f
    private var popEnvL = 0f
    private var popEnvR = 0f
    private var popNoiseL = 0f
    private var popNoiseR = 0f

    // Radio & Fan & Colored noises
    private var radioPhase = 0.0
    private var radioHum = 0f
    private var radioSpeckEnv = 0f
    private var radioSpeckPhase = 0f
    private var radioSpeckFreq = 2600f
    private val radioBp = BiquadFilter()
    private var fanPhase = 0.0
    private var fanLpL = 0f
    private var fanLpR = 0f
    private var pinkOutL = 0f
    private var pinkOutR = 0f
    private var brownOutL = 0f
    private var brownOutR = 0f
    private var violetLpL = 0f
    private var violetLpR = 0f

    // Crickets & Cicadas
    private var cricketLfo = 0.0
    private var cricketP1 = 0f
    private var cricketP2 = 0f
    private val cicadaBpL = BiquadFilter()
    private val cicadaBpR = BiquadFilter()
    private var cicadaLfo = 0.0

    // Modular synths
    private val pineWind = PineWindSynth(sr, rng)
    private val classicNocturne = ClassicNocturneSynth(sr)
    private val celticLute = CelticLuteSynth(sr, rng)
    private val violin = ViolinStringsSynth(sr)
    private val harp = HarpSynth(sr, rng)
    private val cello = CelloSynth(sr)
    private val flute = WoodFluteSynth(sr, rng)
    private val piano = StudyPianoSynth(sr)
    private val pad = StudyPadSynth(sr)
    private val chimes = WindChimesSynth(sr, rng)
    private val birds = BirdsSynth(sr, rng)
    private val owl = OwlSynth(sr, rng)
    private val playground = PlaygroundSynth(sr, rng)

    fun reverbSend(id: String): Float = when (id) {
      SoundCatalog.PINE_WIND -> 0.28f
      SoundCatalog.CLASSIC_NOCTURNE -> 0.52f
      SoundCatalog.CELTIC_LUTE -> 0.48f
      SoundCatalog.VIOLIN -> 0.54f
      SoundCatalog.HARP -> 0.60f
      SoundCatalog.CELLO -> 0.48f
      SoundCatalog.FLUTE -> 0.52f
      SoundCatalog.BIRDS -> 0.34f
      SoundCatalog.WATERFALL -> 0.10f
      SoundCatalog.PLAYGROUND -> 0.42f
      SoundCatalog.WIND_CHIMES -> 0.56f
      SoundCatalog.STUDY_PIANO -> 0.48f
      SoundCatalog.STUDY_PAD -> 0.52f
      SoundCatalog.OWL -> 0.40f
      SoundCatalog.CRICKETS -> 0.24f
      SoundCatalog.FIRE -> 0.14f
      else -> 0f
    }

    private fun white(): Float = rng.nextFloat() * 2f - 1f

    fun renderSample(id: String): Pair<Float, Float> {
      sampleIndex++
      return when (id) {
        SoundCatalog.PINE_WIND -> pineWind.render()
        SoundCatalog.CLASSIC_NOCTURNE -> classicNocturne.render()
        SoundCatalog.CELTIC_LUTE -> celticLute.render()
        SoundCatalog.VIOLIN -> violin.render()
        SoundCatalog.HARP -> harp.render()
        SoundCatalog.CELLO -> cello.render()
        SoundCatalog.FLUTE -> flute.render()
        SoundCatalog.WAVES -> renderWaves()
        SoundCatalog.NIGHT_SEA -> renderNightSea()
        SoundCatalog.RAIN -> renderRain()
        SoundCatalog.STREAM -> renderStream()
        SoundCatalog.THUNDER -> renderThunder()
        SoundCatalog.WIND -> renderWind()
        SoundCatalog.LEAVES -> renderLeaves()
        SoundCatalog.FIRE -> renderFire()
        SoundCatalog.BROWN_NOISE -> renderBrownNoise()
        SoundCatalog.WHITE_NOISE -> (white() * 0.24f) to (white() * 0.24f)
        SoundCatalog.PINK_NOISE -> renderPinkNoise()
        SoundCatalog.VIOLET_NOISE -> renderVioletNoise()
        SoundCatalog.RADIO_STATIC -> renderRadioStatic()
        SoundCatalog.FAN -> renderFan()
        SoundCatalog.CRICKETS -> renderCrickets()
        SoundCatalog.CICADAS -> renderCicadas()
        SoundCatalog.OWL -> owl.render()
        SoundCatalog.BIRDS -> birds.render()
        SoundCatalog.WATERFALL -> renderWaterfall()
        SoundCatalog.PLAYGROUND -> playground.render()
        SoundCatalog.WIND_CHIMES -> chimes.render()
        SoundCatalog.STUDY_PIANO -> piano.render()
        SoundCatalog.STUDY_PAD -> pad.render()
        else -> 0f to 0f
      }
    }

    private fun renderWaves(): Pair<Float, Float> {
      wavePhase += (2.0 * PI * 0.105) / sr
      val sL = (0.5 + 0.5 * sin(wavePhase)).toFloat()
      val sR = (0.5 + 0.5 * sin(wavePhase + 0.45)).toFloat()
      val bL = (brownL + 0.02f * white()) / 1.02f
      val bR = (brownR + 0.02f * white()) / 1.02f
      brownL = bL; brownR = bR
      waveLpL += (bL - waveLpL) * (0.04f + sL * 0.08f)
      waveLpR += (bR - waveLpR) * (0.04f + sR * 0.08f)
      val pL = pinkL.process(white())
      val pR = pinkR.process(white())
      foamHpL += (pL - foamHpL) * 0.18f
      foamHpR += (pR - foamHpR) * 0.18f
      val outL = waveLpL * (0.9f + sL * 1.1f) + (pL - foamHpL) * (0.05f + sL * 0.12f)
      val outR = waveLpR * (0.9f + sR * 1.1f) + (pR - foamHpR) * (0.05f + sR * 0.12f)
      return outL to outR
    }

    private fun renderNightSea(): Pair<Float, Float> {
      nightPhase += (2.0 * PI * 0.075) / sr
      val swell = (0.5 + 0.5 * sin(nightPhase)).toFloat()
      val pL = pinkL.process(white()) * 0.34f
      val pR = pinkR.process(white()) * 0.34f
      nightLpL += (pL - nightLpL) * (0.025f + swell * 0.045f)
      nightLpR += (pR - nightLpR) * (0.025f + swell * 0.045f)
      nightShimmer += 174f * twoPiOverSr
      if (nightShimmer > 6.283185f) nightShimmer -= 6.283185f
      val shim = sin(nightShimmer) * 0.012f * (0.5f + 0.5f * swell)
      return (nightLpL * (0.8f + swell * 0.9f) + shim) to (nightLpR * (0.8f + swell * 0.9f) + shim)
    }

    private fun renderRain(): Pair<Float, Float> {
      val nL = pinkL.process(white()) * 0.25f
      val nR = pinkR.process(white()) * 0.25f
      rainLpL += (nL - rainLpL) * 0.26f
      rainLpR += (nR - rainLpR) * 0.24f
      if (rng.nextInt(sr) < 22) { dropEnvL = 0.06f + rng.nextFloat() * 0.06f; dropFreqL = 1600f + rng.nextFloat() * 2400f }
      if (rng.nextInt(sr) < 22) { dropEnvR = 0.06f + rng.nextFloat() * 0.06f; dropFreqR = 1600f + rng.nextFloat() * 2400f }
      dropEnvL *= 0.9965f; dropEnvR *= 0.9965f
      dropPhaseL += dropFreqL * twoPiOverSr; dropPhaseR += dropFreqR * twoPiOverSr
      if (dropPhaseL > 6.283185f) dropPhaseL -= 6.283185f
      if (dropPhaseR > 6.283185f) dropPhaseR -= 6.283185f
      return (rainLpL + sin(dropPhaseL) * dropEnvL * 0.35f) to (rainLpR + sin(dropPhaseR) * dropEnvR * 0.35f)
    }

    private fun renderStream(): Pair<Float, Float> {
      streamPhase += (2.0 * PI * 0.34) / sr
      val sL = streamBpL.bandpass(pinkL.process(white()), 720f + 160f * sin(streamPhase).toFloat(), 0.7f, sr) * 0.55f
      val sR = streamBpR.bandpass(pinkR.process(white()), 860f + 180f * cos(streamPhase * 1.15).toFloat(), 0.7f, sr) * 0.55f
      if (rng.nextInt(sr) < 7) { bubbleEnv = 0.05f + rng.nextFloat() * 0.04f; bubbleFreq = 420f + rng.nextFloat() * 680f }
      bubbleEnv *= 0.995f
      bubbleFreq *= 1.0012f
      bubblePhase += bubbleFreq * twoPiOverSr
      if (bubblePhase > 6.283185f) bubblePhase -= 6.283185f
      val bub = sin(bubblePhase) * bubbleEnv
      return (sL + bub * 0.6f) to (sR + bub * 0.4f)
    }

    private fun renderWaterfall(): Pair<Float, Float> {
      wfPhase += (2.0 * PI * 0.25) / sr
      val bL = (brownL + 0.02f * white()) / 1.02f
      val bR = (brownR + 0.02f * white()) / 1.02f
      brownL = bL; brownR = bR
      wfLowL += (bL - wfLowL) * 0.055f
      wfLowR += (bR - wfLowR) * 0.055f
      val sheetL = wfSheetL.bandpass(pinkL.process(white()), 1650f + 220f * sin(wfPhase).toFloat(), 0.85f, sr) * 0.62f
      val sheetR = wfSheetR.bandpass(pinkR.process(white()), 1800f + 220f * cos(wfPhase).toFloat(), 0.85f, sr) * 0.62f
      val spray = white() * 0.06f
      return (wfLowL * 1.35f + sheetL + spray) to (wfLowR * 1.35f + sheetR + spray)
    }

    private fun renderThunder(): Pair<Float, Float> {
      if (--thunderTimer <= 0) {
        thunderEnv = 0.92f
        thunderAttack = 0f
        thunderDecay = 0.99991f + rng.nextFloat() * 0.00004f
        thunderTimer = sr * (11 + rng.nextInt(14))
      }
      thunderAttack = (thunderAttack + 0.000042f).coerceAtMost(1f)
      thunderEnv *= thunderDecay
      thunderLpL += (white() - thunderLpL) * 0.0062f
      thunderLpR += (white() - thunderLpR) * 0.0056f
      val mod = 0.72f + 0.28f * sin(sampleIndex * 0.00045).toFloat()
      val env = thunderEnv * thunderAttack * mod * 2.5f
      return (thunderLpL * env) to (thunderLpR * env)
    }

    private fun renderWind(): Pair<Float, Float> {
      // Gentle countryside breeze swaying through tree branches (mid-high airy band, never oceanic low surf)
      windPhase += (2.0 * PI * 0.19) / sr
      windGust += (2.0 * PI * 0.068) / sr
      val swellL = (0.54f + 0.26f * sin(windPhase).toFloat() + 0.20f * sin(windGust).toFloat()).coerceIn(0.22f, 1.0f)
      val swellR = (0.54f + 0.26f * cos(windPhase * 0.87).toFloat() + 0.20f * sin(windGust + 1.3).toFloat()).coerceIn(0.22f, 1.0f)
      val pL = pinkL.process(white())
      val pR = pinkR.process(white())
      val branchL = windBpL.bandpass(pL, 860f + 220f * sin(windGust).toFloat(), 0.58f, sr) * 0.34f
      val branchR = windBpR.bandpass(pR, 940f + 240f * cos(windGust * 0.9).toFloat(), 0.58f, sr) * 0.34f
      val twigAirL = windHighL.bandpass(pL, 2350f + 420f * sin(windPhase * 1.4).toFloat(), 0.88f, sr) * 0.22f
      val twigAirR = windHighR.bandpass(pR, 2550f + 420f * cos(windPhase * 1.2).toFloat(), 0.88f, sr) * 0.22f
      return ((branchL + twigAirL) * swellL) to ((branchR + twigAirR) * swellR)
    }

    private fun renderLeaves(): Pair<Float, Float> {
      // Crisp, soft swaying foliage rustle in a meadow/tree canopy
      leavesPhase += (2.0 * PI * 0.29) / sr
      leavesRustle += (2.0 * PI * 0.11) / sr
      val gL = (0.50f + 0.30f * sin(leavesPhase).toFloat() + 0.20f * cos(leavesRustle).toFloat()).coerceIn(0.18f, 1.0f)
      val gR = (0.50f + 0.30f * sin(leavesPhase + 1.1).toFloat() + 0.20f * sin(leavesRustle * 0.85).toFloat()).coerceIn(0.18f, 1.0f)
      val nL = pinkL.process(white())
      val nR = pinkR.process(white())
      val fL = leavesBpL.bandpass(nL, 2850f + 560f * sin(leavesRustle).toFloat(), 0.65f, sr) * 0.36f
      val fR = leavesBpR.bandpass(nR, 3150f + 580f * cos(leavesRustle * 1.1).toFloat(), 0.65f, sr) * 0.36f
      return (fL * gL) to (fR * gR)
    }

    private fun renderFire(): Pair<Float, Float> {
      val bL = (brownL + 0.015f * white()) / 1.015f
      val bR = (brownR + 0.015f * white()) / 1.015f
      brownL = bL; brownR = bR
      fireLpL += (bL - fireLpL) * 0.075f
      fireLpR += (bR - fireLpR) * 0.075f
      if (rng.nextInt(sr) < 16) { popEnvL = 0.22f + rng.nextFloat() * 0.26f; popNoiseL = white() }
      if (rng.nextInt(sr) < 16) { popEnvR = 0.22f + rng.nextFloat() * 0.26f; popNoiseR = white() }
      popEnvL *= 0.986f; popEnvR *= 0.986f
      val flicker = 0.78f + 0.22f * sin(sampleIndex * 0.00028).toFloat()
      return (fireLpL * 2.1f * flicker + popNoiseL * popEnvL * 0.28f) to (fireLpR * 2.1f * flicker + popNoiseR * popEnvR * 0.28f)
    }

    private fun renderBrownNoise(): Pair<Float, Float> {
      brownL = (brownL + 0.02f * white()) / 1.02f
      brownR = (brownR + 0.02f * white()) / 1.02f
      brownOutL += (brownL - brownOutL) * 0.12f
      brownOutR += (brownR - brownOutR) * 0.12f
      return (brownOutL * 2.9f) to (brownOutR * 2.9f)
    }

    private fun renderPinkNoise(): Pair<Float, Float> {
      val pL = pinkL.process(white()) * 0.28f
      val pR = pinkR.process(white()) * 0.28f
      pinkOutL += (pL - pinkOutL) * 0.42f
      pinkOutR += (pR - pinkOutR) * 0.42f
      return pinkOutL to pinkOutR
    }

    private fun renderVioletNoise(): Pair<Float, Float> {
      val wL = white(); val wR = white()
      val vL = (wL - lastVioletL) * 0.14f
      val vR = (wR - lastVioletR) * 0.14f
      lastVioletL = wL; lastVioletR = wR
      violetLpL += (vL - violetLpL) * 0.68f
      violetLpR += (vR - violetLpR) * 0.68f
      return violetLpL to violetLpR
    }

    private fun renderRadioStatic(): Pair<Float, Float> {
      radioPhase += (2.0 * PI * 0.18) / sr
      val mid = radioBp.bandpass(white() * 0.35f, 2200f + 220f * sin(radioPhase).toFloat(), 0.72f, sr)
      radioHum += 100f * twoPiOverSr
      if (radioHum > 6.283185f) radioHum -= 6.283185f
      val hum = sin(radioHum) * 0.015f
      if (rng.nextInt(sr) < 2) { radioSpeckEnv = 0.045f; radioSpeckFreq = 1900f + rng.nextFloat() * 2400f }
      radioSpeckEnv *= 0.992f
      radioSpeckPhase += radioSpeckFreq * twoPiOverSr
      if (radioSpeckPhase > 6.283185f) radioSpeckPhase -= 6.283185f
      val speck = sin(radioSpeckPhase) * radioSpeckEnv
      return (mid + hum + speck * 0.8f) to (mid * 0.96f + hum + speck * 0.6f)
    }

    private fun renderFan(): Pair<Float, Float> {
      fanPhase += (2.0 * PI * 0.85) / sr
      val wobble = 0.86f + 0.14f * sin(fanPhase).toFloat()
      brownL = (brownL + 0.02f * white()) / 1.02f
      brownR = (brownR + 0.02f * white()) / 1.02f
      fanLpL += (brownL - fanLpL) * 0.14f
      fanLpR += (brownR - fanLpR) * 0.14f
      val airL = pinkL.process(white()) * 0.15f
      val airR = pinkR.process(white()) * 0.15f
      return ((fanLpL * 2.2f + airL) * wobble) to ((fanLpR * 2.2f + airR) * wobble)
    }

    private fun renderCrickets(): Pair<Float, Float> {
      cricketLfo += (2.0 * PI * 0.62) / sr
      val gate1 = sin(cricketLfo * 18.0).let { if (it > 0.25) (it - 0.25) / 0.75 else 0.0 }
      val phrase1 = if (sin(cricketLfo) > 0.1) 1f else 0f
      val gate2 = sin(cricketLfo * 15.0 + 1.4).let { if (it > 0.35) (it - 0.35) / 0.65 else 0.0 }
      val phrase2 = if (cos(cricketLfo * 0.72) > 0.2) 1f else 0f
      cricketP1 += 3920f * twoPiOverSr
      cricketP2 += 4220f * twoPiOverSr
      if (cricketP1 > 6.283185f) cricketP1 -= 6.283185f
      if (cricketP2 > 6.283185f) cricketP2 -= 6.283185f
      return (sin(cricketP1) * gate1.toFloat() * phrase1 * 0.068f) to (sin(cricketP2) * gate2.toFloat() * phrase2 * 0.056f)
    }

    private fun renderCicadas(): Pair<Float, Float> {
      cicadaLfo += (2.0 * PI * 0.22) / sr
      val mod = 0.65f + 0.35f * sin(cicadaLfo).toFloat()
      val freq = 3250f + 220f * cos(cicadaLfo * 0.5).toFloat()
      val cL = cicadaBpL.bandpass(pinkL.process(white()), freq, 0.24f, sr) * 0.085f * mod
      val cR = cicadaBpR.bandpass(pinkR.process(white()), freq + 120f, 0.24f, sr) * 0.085f * mod
      return cL to cR
    }
  }
}
