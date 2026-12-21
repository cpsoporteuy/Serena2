package com.example.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.model.formatTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SerenaAudioService : Service() {

  companion object {
    const val CHANNEL_ID = "serena_playback_channel"
    const val NOTIFICATION_ID = 4108

    const val ACTION_START_PLAY = "com.example.serena.ACTION_START_PLAY"
    const val ACTION_PAUSE = "com.example.serena.ACTION_PAUSE"
    const val ACTION_TOGGLE = "com.example.serena.ACTION_TOGGLE"
    const val ACTION_STOP = "com.example.serena.ACTION_STOP"
    const val ACTION_PREV = "com.example.serena.ACTION_PREV"
    const val ACTION_NEXT = "com.example.serena.ACTION_NEXT"
    const val ACTION_REFRESH_NOTIFICATION = "com.example.serena.ACTION_REFRESH_NOTIFICATION"

    fun sendAction(context: Context, action: String) {
      val intent = Intent(context, SerenaAudioService::class.java).apply { this.action = action }
      try {
        if (action == ACTION_START_PLAY || action == ACTION_TOGGLE) {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
          } else {
            context.startService(intent)
          }
        } else {
          context.startService(intent)
        }
      } catch (_: Throwable) {
      }
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private var timerJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var audioManager: AudioManager? = null
  private var focusRequest: AudioFocusRequest? = null
  private var hasAudioFocus = false

  private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
    when (change) {
      AudioManager.AUDIOFOCUS_LOSS,
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
      -> pausePlayback()
      AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
        PlaybackController.engine.setFadeMultiplier(0.32f)
      }
      AudioManager.AUDIOFOCUS_GAIN -> {
        val current = PlaybackController.state.value
        PlaybackController.engine.setFadeMultiplier(PlaybackController.computeFadeMultiplier(current))
      }
    }
  }

  override fun onCreate() {
    super.onCreate()
    audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    createNotificationChannel()
    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
    wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Serena::SleepAudioWakeLock")?.apply {
      setReferenceCounted(false)
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_START_PLAY -> startPlayback()
      ACTION_PAUSE -> pausePlayback()
      ACTION_TOGGLE -> {
        if (PlaybackController.state.value.isPlaying) pausePlayback() else startPlayback()
      }
      ACTION_PREV -> {
        PlaybackController.sceneSwitchHandler?.invoke(-1)
        updateNotificationIfActive()
      }
      ACTION_NEXT -> {
        PlaybackController.sceneSwitchHandler?.invoke(1)
        updateNotificationIfActive()
      }
      ACTION_STOP -> stopAll()
      ACTION_REFRESH_NOTIFICATION -> updateNotificationIfActive()
    }
    return START_STICKY
  }

  private fun startPlayback() {
    val current = PlaybackController.state.value
    if (!current.hasActiveLayers) {
      stopAll()
      return
    }
    requestFocus()
    PlaybackController.updateState { it.copy(isPlaying = true) }
    PlaybackController.refreshWallClockTimerAnchor()
    PlaybackController.syncEngine()
    acquireWakeLock()
    PlaybackController.engine.start()
    promoteToForeground(buildNotification())
    ensureTimerLoop()
  }

  private fun pausePlayback() {
    // Freeze remaining seconds when pausing so resuming continues cleanly from the same point
    val cur = PlaybackController.state.value
    val remaining = if (cur.timerEndAtElapsedMs > 0L) {
      ((cur.timerEndAtElapsedMs - SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L)
    } else {
      cur.timerRemainingSeconds
    }
    PlaybackController.updateState {
      it.copy(
        isPlaying = false,
        timerRemainingSeconds = remaining,
        timerEndAtElapsedMs = 0L,
      )
    }
    PlaybackController.engine.pauseSoftly()
    PlaybackController.engine.setFadeMultiplier(1f)
    releaseWakeLock()
    abandonFocus()
    timerJob?.cancel()
    timerJob = null
    updateNotificationIfActive()
  }

  private fun stopAll() {
    timerJob?.cancel()
    timerJob = null
    PlaybackController.updateState {
      it.copy(
        isPlaying = false,
        timerRemainingSeconds = 0L,
        timerTotalSeconds = 0L,
        timerEndAtElapsedMs = 0L,
      )
    }
    PlaybackController.engine.stop()
    releaseWakeLock()
    abandonFocus()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      stopForeground(STOP_FOREGROUND_REMOVE)
    } else {
      @Suppress("DEPRECATION")
      stopForeground(true)
    }
    stopSelf()
  }

  private fun ensureTimerLoop() {
    if (timerJob?.isActive == true) return
    timerJob = serviceScope.launch {
      while (isActive) {
        delay(500L)
        val current = PlaybackController.state.value
        if (!current.isPlaying) break
        if (current.timerEndAtElapsedMs > 0L) {
          val remaining = ((current.timerEndAtElapsedMs - SystemClock.elapsedRealtime() + 500L) / 1000L)
            .coerceAtLeast(0L)
          if (remaining != current.timerRemainingSeconds) {
            PlaybackController.updateState { it.copy(timerRemainingSeconds = remaining) }
            val updated = PlaybackController.state.value
            PlaybackController.engine.setFadeMultiplier(PlaybackController.computeFadeMultiplier(updated))
            updateNotificationIfActive()
          }
          if (remaining <= 0L) {
            PlaybackController.setTimerSeconds(0L)
            pausePlayback()
            break
          }
        }
      }
    }
  }

  private fun promoteToForeground(notification: Notification) {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(
          NOTIFICATION_ID,
          notification,
          ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
      } else {
        startForeground(NOTIFICATION_ID, notification)
      }
    } catch (_: Throwable) {
    }
  }

  private fun updateNotificationIfActive() {
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    val current = PlaybackController.state.value
    if (current.hasActiveLayers) {
      nm.notify(NOTIFICATION_ID, buildNotification())
    }
  }

  private fun servicePending(requestCode: Int, action: String): PendingIntent =
    PendingIntent.getService(
      this,
      requestCode,
      Intent(this, SerenaAudioService::class.java).apply { this.action = action },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

  private fun buildNotification(): Notification {
    val current = PlaybackController.state.value
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPending = PendingIntent.getActivity(
      this,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val statusText = when {
      current.isPlaying && current.timerRemainingSeconds > 0L ->
        getString(R.string.notification_timer_remaining, formatTimer(current.timerRemainingSeconds))
      current.isPlaying -> getString(R.string.notification_playing_default)
      else -> getString(R.string.notification_paused_default)
    }

    val toggleLabel = if (current.isPlaying) {
      getString(R.string.notification_action_pause)
    } else {
      getString(R.string.notification_action_play)
    }
    val toggleIcon = if (current.isPlaying) {
      android.R.drawable.ic_media_pause
    } else {
      android.R.drawable.ic_media_play
    }

    val visibility = if (current.lockScreenControlsEnabled) {
      NotificationCompat.VISIBILITY_PUBLIC
    } else {
      NotificationCompat.VISIBILITY_SECRET
    }

    val builder = NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
      .setContentTitle(current.activeSceneTitle.ifBlank { getString(R.string.app_name) })
      .setContentText(statusText)
      .setSubText(getString(R.string.app_name))
      .setContentIntent(contentPending)
      .setOngoing(current.isPlaying)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setVisibility(visibility)
      .setPriority(NotificationCompat.PRIORITY_LOW)

    if (current.lockScreenControlsEnabled) {
      builder.addAction(
        android.R.drawable.ic_media_previous,
        getString(R.string.notification_action_prev),
        servicePending(3, ACTION_PREV),
      )
      builder.addAction(toggleIcon, toggleLabel, servicePending(1, ACTION_TOGGLE))
      builder.addAction(
        android.R.drawable.ic_media_next,
        getString(R.string.notification_action_next),
        servicePending(4, ACTION_NEXT),
      )
    } else {
      builder.addAction(toggleIcon, toggleLabel, servicePending(1, ACTION_TOGGLE))
      builder.addAction(
        android.R.drawable.ic_menu_close_clear_cancel,
        getString(R.string.notification_action_stop),
        servicePending(2, ACTION_STOP),
      )
    }

    return builder.build()
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        CHANNEL_ID,
        getString(R.string.notification_channel_name),
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        description = getString(R.string.notification_channel_desc)
        setShowBadge(false)
        setSound(null, null)
        enableVibration(false)
      }
      val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      nm?.createNotificationChannel(channel)
    }
  }

  private fun acquireWakeLock() {
    try {
      if (wakeLock?.isHeld == false) {
        wakeLock?.acquire(6 * 60 * 60 * 1000L)
      }
    } catch (_: Throwable) {
    }
  }

  private fun releaseWakeLock() {
    try {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
    } catch (_: Throwable) {
    }
  }

  private fun requestFocus() {
    val am = audioManager ?: return
    if (hasAudioFocus) return
    val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        )
        .setOnAudioFocusChangeListener(focusChangeListener)
        .build()
      focusRequest = req
      am.requestAudioFocus(req)
    } else {
      @Suppress("DEPRECATION")
      am.requestAudioFocus(focusChangeListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
    }
    hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
  }

  private fun abandonFocus() {
    val am = audioManager ?: return
    if (!hasAudioFocus) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      focusRequest?.let { am.abandonAudioFocusRequest(it) }
    } else {
      @Suppress("DEPRECATION")
      am.abandonAudioFocus(focusChangeListener)
    }
    hasAudioFocus = false
  }

  override fun onDestroy() {
    timerJob?.cancel()
    serviceScope.cancel()
    releaseWakeLock()
    abandonFocus()
    PlaybackController.engine.stop()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null
}
