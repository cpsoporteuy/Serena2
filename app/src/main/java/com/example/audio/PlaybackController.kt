package com.example.audio

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class PlaybackState(
  val isPlaying: Boolean = false,
  val globalAudioMuted: Boolean = false,
  val isMixerMode: Boolean = false,
  val activeSceneId: Long? = null,
  val activeSceneKey: String = "noctilucas",
  val activeSceneTitle: String = "Sin mezcla activa",
  val activeLayers: Map<String, Float> = emptyMap(),
  val masterVolume: Float = 0.85f,
  val timerTotalSeconds: Long = 0L,
  val timerRemainingSeconds: Long = 0L,
  val timerEndAtElapsedMs: Long = 0L,
  val fadeOutSeconds: Int = 30,
  val backgroundPlaybackEnabled: Boolean = true,
  val lockScreenControlsEnabled: Boolean = true,
) {
  val hasActiveLayers: Boolean get() = activeLayers.isNotEmpty()
  val isTimerRunning: Boolean get() = timerRemainingSeconds > 0L
}

/**
 * Shared reactive bridge connecting Jetpack Compose UI / ViewModel with SerenaAudioService.
 */
object PlaybackController {
  val engine = NatureAudioEngine()

  private val _state = MutableStateFlow(PlaybackState())
  val state: StateFlow<PlaybackState> = _state.asStateFlow()

  @Volatile
  var sceneSwitchHandler: ((offset: Int) -> Unit)? = null

  fun updateState(transform: (PlaybackState) -> PlaybackState) {
    _state.update(transform)
  }

  fun setTimerSeconds(seconds: Long) {
    val safe = seconds.coerceAtLeast(0L)
    val endAt = if (safe > 0L) SystemClock.elapsedRealtime() + safe * 1000L else 0L
    _state.update {
      it.copy(
        timerTotalSeconds = safe,
        timerRemainingSeconds = safe,
        timerEndAtElapsedMs = endAt,
      )
    }
    engine.setFadeMultiplier(computeFadeMultiplier(_state.value))
  }

  fun refreshWallClockTimerAnchor() {
    _state.update { current ->
      if (current.timerRemainingSeconds > 0L && current.timerEndAtElapsedMs <= 0L) {
        current.copy(timerEndAtElapsedMs = SystemClock.elapsedRealtime() + current.timerRemainingSeconds * 1000L)
      } else {
        current
      }
    }
  }

  fun syncEngine() {
    val current = _state.value
    engine.updateLayers(current.activeLayers)
    engine.setMasterVolume(current.masterVolume)
    engine.setFadeMultiplier(computeFadeMultiplier(current))
  }

  fun computeFadeMultiplier(current: PlaybackState): Float {
    val remaining = current.timerRemainingSeconds
    val fade = current.fadeOutSeconds.toLong()
    if (remaining <= 0L || fade <= 0L) return 1f
    if (remaining >= fade) return 1f
    return (remaining.toFloat() / fade.toFloat()).coerceIn(0.02f, 1f)
  }
}
