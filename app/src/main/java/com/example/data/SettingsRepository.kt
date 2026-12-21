package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.LayerCodec
import com.example.model.SerenaSettings
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

class SettingsRepository(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences("serena_preferences", Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(loadSettings())
  val settings: StateFlow<SerenaSettings> = _settings.asStateFlow()

  private fun loadSettings(): SerenaSettings {
    val modeName = prefs.getString(KEY_THEME_MODE, ThemeMode.AUTO_SCHEDULE.name)
    val themeMode = ThemeMode.fromAny(modeName)
    return SerenaSettings(
      themeMode = themeMode,
      darkStartHour = prefs.getInt(KEY_DARK_START_HOUR, 20).coerceIn(17, 23),
      darkEndHour = prefs.getInt(KEY_DARK_END_HOUR, 7).coerceIn(5, 10),
      fadeOutSeconds = prefs.getInt(KEY_FADE_OUT_SECONDS, 30),
      defaultTimerMinutes = prefs.getInt(KEY_DEFAULT_TIMER_MINUTES, 30),
      backgroundPlaybackEnabled = prefs.getBoolean(KEY_BACKGROUND_ENABLED, true),
      lockScreenControlsEnabled = prefs.getBoolean(KEY_LOCK_SCREEN_CONTROLS, true),
      resumeLastMix = prefs.getBoolean(KEY_RESUME_LAST_MIX, true),
      masterVolume = prefs.getFloat(KEY_MASTER_VOLUME, 0.85f).coerceIn(0f, 1f),
    )
  }

  fun update(transform: (SerenaSettings) -> SerenaSettings) {
    val next = transform(_settings.value)
    save(next)
  }

  fun save(next: SerenaSettings) {
    _settings.value = next
    prefs.edit()
      .putString(KEY_THEME_MODE, next.themeMode.name)
      .putInt(KEY_DARK_START_HOUR, next.darkStartHour)
      .putInt(KEY_DARK_END_HOUR, next.darkEndHour)
      .putInt(KEY_FADE_OUT_SECONDS, next.fadeOutSeconds)
      .putInt(KEY_DEFAULT_TIMER_MINUTES, next.defaultTimerMinutes)
      .putBoolean(KEY_BACKGROUND_ENABLED, next.backgroundPlaybackEnabled)
      .putBoolean(KEY_LOCK_SCREEN_CONTROLS, next.lockScreenControlsEnabled)
      .putBoolean(KEY_RESUME_LAST_MIX, next.resumeLastMix)
      .putFloat(KEY_MASTER_VOLUME, next.masterVolume)
      .apply()
  }

  fun resetDefaults() {
    save(SerenaSettings())
  }

  fun saveLastMix(sceneKey: String?, title: String, layers: Map<String, Float>) {
    prefs.edit()
      .putString(KEY_LAST_SCENE_KEY, sceneKey ?: "")
      .putString(KEY_LAST_MIX_TITLE, title)
      .putString(KEY_LAST_MIX_LAYERS, LayerCodec.encode(layers))
      .apply()
  }

  fun loadLastMix(): Triple<String?, String, Map<String, Float>> {
    val key = prefs.getString(KEY_LAST_SCENE_KEY, "")?.ifBlank { null }
    val title = prefs.getString(KEY_LAST_MIX_TITLE, "") ?: ""
    val encoded = prefs.getString(KEY_LAST_MIX_LAYERS, "") ?: ""
    return Triple(key, title, LayerCodec.decode(encoded))
  }

  companion object {
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_DARK_START_HOUR = "dark_start_hour"
    private const val KEY_DARK_END_HOUR = "dark_end_hour"
    private const val KEY_FADE_OUT_SECONDS = "fade_out_seconds"
    private const val KEY_DEFAULT_TIMER_MINUTES = "default_timer_minutes"
    private const val KEY_BACKGROUND_ENABLED = "background_enabled"
    private const val KEY_LOCK_SCREEN_CONTROLS = "lock_screen_controls"
    private const val KEY_RESUME_LAST_MIX = "resume_last_mix"
    private const val KEY_MASTER_VOLUME = "master_volume"
    private const val KEY_LAST_SCENE_KEY = "last_scene_key"
    private const val KEY_LAST_MIX_TITLE = "last_mix_title"
    private const val KEY_LAST_MIX_LAYERS = "last_mix_layers"

    fun resolveDarkTheme(
      settings: SerenaSettings,
      systemIsDark: Boolean,
      currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    ): Boolean {
      return when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemIsDark
        ThemeMode.AUTO_SCHEDULE -> {
          val start = settings.darkStartHour
          val end = settings.darkEndHour
          if (start == end) {
            true
          } else if (start < end) {
            currentHour in start until end
          } else {
            currentHour >= start || currentHour < end
          }
        }
      }
    }
  }
}
