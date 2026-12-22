package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackController
import com.example.audio.PlaybackState
import com.example.audio.SerenaAudioService
import com.example.data.SceneRepository
import com.example.data.SerenaDatabase
import com.example.data.SettingsRepository
import com.example.model.BackupCodec
import com.example.model.SceneCategory
import com.example.model.SerenaSettings
import com.example.model.SleepScene
import com.example.model.SoundCatalog
import com.example.model.SoundCategory
import com.example.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SerenaTab(val route: String) {
  SCENES("scenes"),
  SOUNDS("sounds"),
  FAVORITES("favorites"),
  SETTINGS("settings"),
}

data class SaveDialogState(
  val isVisible: Boolean = false,
  val editingScene: SleepScene? = null,
)

class SerenaViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext: Context = application.applicationContext
  private val sceneRepository = SceneRepository(SerenaDatabase.getInstance(appContext).sceneDao())
  private val settingsRepository = SettingsRepository(appContext)

  val scenes: StateFlow<List<SleepScene>> = sceneRepository.allScenes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SoundCatalog.presetScenes)

  val favoriteScenes: StateFlow<List<SleepScene>> = sceneRepository.favoriteScenes
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val settings: StateFlow<SerenaSettings> = settingsRepository.settings
  val playback: StateFlow<PlaybackState> = PlaybackController.state

  private val _currentTab = MutableStateFlow(SerenaTab.SCENES)
  val currentTab: StateFlow<SerenaTab> = _currentTab.asStateFlow()

  private val _selectedSceneCategory = MutableStateFlow(SceneCategory.ALL)
  val selectedSceneCategory: StateFlow<SceneCategory> = _selectedSceneCategory.asStateFlow()

  private val _selectedCategory = MutableStateFlow(SoundCategory.ALL)
  val selectedCategory: StateFlow<SoundCategory> = _selectedCategory.asStateFlow()

  private val _showTimerSheet = MutableStateFlow(false)
  val showTimerSheet: StateFlow<Boolean> = _showTimerSheet.asStateFlow()

  private val _saveDialog = MutableStateFlow(SaveDialogState())
  val saveDialog: StateFlow<SaveDialogState> = _saveDialog.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  init {
    val initialSettings = settings.value
    PlaybackController.updateState {
      it.copy(
        masterVolume = initialSettings.masterVolume,
        fadeOutSeconds = initialSettings.fadeOutSeconds,
        backgroundPlaybackEnabled = initialSettings.backgroundPlaybackEnabled,
        lockScreenControlsEnabled = initialSettings.lockScreenControlsEnabled,
      )
    }

    PlaybackController.sceneSwitchHandler = { offset ->
      switchSceneByOffset(offset)
    }

    viewModelScope.launch {
      sceneRepository.ensureSeeded()
      val loadedScenes = sceneRepository.getAllOnce()
      if (initialSettings.resumeLastMix && !PlaybackController.state.value.hasActiveLayers) {
        val (lastKey, lastTitle, lastLayers) = settingsRepository.loadLastMix()
        if (lastLayers.isNotEmpty()) {
          val matching = loadedScenes.firstOrNull { it.sceneKey == lastKey }
          PlaybackController.updateState {
            it.copy(
              activeSceneId = matching?.id,
              activeSceneKey = lastKey ?: matching?.sceneKey ?: "noctilucas",
              activeSceneTitle = lastTitle.ifBlank { matching?.name ?: "Última mezcla" },
              activeLayers = lastLayers,
            )
          }
          PlaybackController.syncEngine()
        } else if (loadedScenes.isNotEmpty()) {
          val first = loadedScenes.firstOrNull { it.sceneKey == "noctilucas" } ?: loadedScenes.first()
          PlaybackController.updateState {
            it.copy(
              activeSceneId = first.id,
              activeSceneKey = first.sceneKey,
              activeSceneTitle = first.name,
              activeLayers = first.layers,
            )
          }
          PlaybackController.syncEngine()
        }
      }
    }
  }

  override fun onCleared() {
    if (PlaybackController.sceneSwitchHandler != null) {
      PlaybackController.sceneSwitchHandler = null
    }
    super.onCleared()
  }

  fun selectTab(tab: SerenaTab) {
    _currentTab.value = tab
  }

  fun selectSceneCategory(category: SceneCategory) {
    _selectedSceneCategory.value = category
  }

  fun selectCategory(category: SoundCategory) {
    _selectedCategory.value = category
  }

  fun openTimerSheet() {
    _showTimerSheet.value = true
  }

  fun closeTimerSheet() {
    _showTimerSheet.value = false
  }

  fun openSaveMixDialog(editing: SleepScene? = null) {
    if (!playback.value.hasActiveLayers && editing == null) {
      showMessage("Activa al menos un sonido para guardar tu escena.")
      return
    }
    _saveDialog.value = SaveDialogState(isVisible = true, editingScene = editing)
  }

  fun closeSaveDialog() {
    _saveDialog.value = SaveDialogState(isVisible = false, editingScene = null)
  }

  fun consumeSnackbar() {
    _snackbarMessage.value = null
  }

  private fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  private fun switchSceneByOffset(offset: Int) {
    val all = scenes.value
    if (all.isEmpty()) return
    val currentKey = playback.value.activeSceneKey
    val currentIdx = all.indexOfFirst { it.sceneKey == currentKey }
    val nextIdx = if (currentIdx == -1) 0 else (currentIdx + offset + all.size) % all.size
    val nextScene = all[nextIdx]
    PlaybackController.updateState {
      it.copy(
        activeSceneId = nextScene.id,
        activeSceneKey = nextScene.sceneKey,
        activeSceneTitle = nextScene.name,
        activeLayers = nextScene.layers,
      )
    }
    settingsRepository.saveLastMix(nextScene.sceneKey, nextScene.name, nextScene.layers)
    PlaybackController.syncEngine()
  }

  fun playScene(scene: SleepScene) {
    val current = playback.value
    val isSamePlaying = current.isPlaying && current.activeSceneKey == scene.sceneKey && current.activeLayers == scene.layers
    if (isSamePlaying) {
      pausePlayback()
      return
    }

    val currentSettings = settings.value
    PlaybackController.updateState {
      it.copy(
        activeSceneId = scene.id,
        activeSceneKey = scene.sceneKey,
        activeSceneTitle = scene.name,
        activeLayers = scene.layers,
        masterVolume = currentSettings.masterVolume,
        fadeOutSeconds = currentSettings.fadeOutSeconds,
        lockScreenControlsEnabled = currentSettings.lockScreenControlsEnabled,
      )
    }
    if (current.timerRemainingSeconds <= 0L && currentSettings.defaultTimerMinutes > 0) {
      PlaybackController.setTimerSeconds(currentSettings.defaultTimerMinutes * 60L)
    }
    settingsRepository.saveLastMix(scene.sceneKey, scene.name, scene.layers)
    PlaybackController.syncEngine()
    SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
  }

  fun customizeScene(scene: SleepScene) {
    PlaybackController.updateState {
      it.copy(
        activeSceneId = scene.id,
        activeSceneKey = scene.sceneKey,
        activeSceneTitle = scene.name,
        activeLayers = scene.layers,
      )
    }
    settingsRepository.saveLastMix(scene.sceneKey, scene.name, scene.layers)
    PlaybackController.syncEngine()
    _currentTab.value = SerenaTab.SOUNDS
  }

  fun togglePlayPause() {
    val current = playback.value
    if (!current.hasActiveLayers) {
      val fallback = scenes.value.firstOrNull() ?: SoundCatalog.presetScenes.first()
      playScene(fallback)
      return
    }
    if (current.isPlaying) {
      pausePlayback()
    } else {
      val currentSettings = settings.value
      if (current.timerRemainingSeconds <= 0L && currentSettings.defaultTimerMinutes > 0) {
        PlaybackController.setTimerSeconds(currentSettings.defaultTimerMinutes * 60L)
      }
      PlaybackController.syncEngine()
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
    }
  }

  fun pausePlayback() {
    PlaybackController.updateState { it.copy(isPlaying = false, timerEndAtElapsedMs = 0L) }
    PlaybackController.engine.pauseSoftly()
    SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_PAUSE)
  }

  fun onAppStopped() {
    if (!settings.value.backgroundPlaybackEnabled && playback.value.isPlaying) {
      pausePlayback()
    }
  }

  fun toggleSoundLayer(soundId: String) {
    val current = playback.value
    val nextLayers = LinkedHashMap(current.activeLayers)
    if (nextLayers.containsKey(soundId)) {
      nextLayers.remove(soundId)
    } else {
      val defaultVol = SoundCatalog.findById(soundId)?.defaultVolume ?: 0.5f
      nextLayers[soundId] = defaultVol
    }
    applyMixerLayers(nextLayers, autoStartIfAdding = nextLayers.containsKey(soundId))
  }

  /**
   * Direct always-visible slider update: dragging from 0% activates the layer; dragging to 0% turns it off.
   */
  fun setLayerVolume(soundId: String, volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    val current = playback.value
    val wasActive = current.activeLayers.containsKey(soundId)
    val nextLayers = LinkedHashMap(current.activeLayers)
    if (clamped <= 0.01f) {
      if (!wasActive) return
      nextLayers.remove(soundId)
      applyMixerLayers(nextLayers, autoStartIfAdding = false)
    } else {
      nextLayers[soundId] = clamped
      if (!wasActive) {
        applyMixerLayers(nextLayers, autoStartIfAdding = true)
      } else {
        PlaybackController.updateState { it.copy(activeLayers = nextLayers) }
        PlaybackController.engine.setLayerVolume(soundId, clamped)
        settingsRepository.saveLastMix(current.activeSceneKey, current.activeSceneTitle, nextLayers)
      }
    }
  }

  private fun applyMixerLayers(nextLayers: Map<String, Float>, autoStartIfAdding: Boolean) {
    val current = playback.value
    val nextTitle = when {
      nextLayers.isEmpty() -> "Sin mezcla activa"
      nextLayers.size == 1 -> SoundCatalog.findById(nextLayers.keys.first())?.name ?: "Mezcla propia"
      current.activeSceneTitle.isBlank() || current.activeSceneTitle == "Sin mezcla activa" ->
        "Mezcla · ${nextLayers.size} sonidos"
      else -> current.activeSceneTitle
    }
    PlaybackController.updateState {
      it.copy(
        activeLayers = nextLayers,
        activeSceneTitle = nextTitle,
      )
    }
    settingsRepository.saveLastMix(current.activeSceneKey, nextTitle, nextLayers)
    PlaybackController.syncEngine()

    if (nextLayers.isEmpty()) {
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_STOP)
    } else if (!current.isPlaying && autoStartIfAdding) {
      val currentSettings = settings.value
      if (current.timerRemainingSeconds <= 0L && currentSettings.defaultTimerMinutes > 0) {
        PlaybackController.setTimerSeconds(currentSettings.defaultTimerMinutes * 60L)
      }
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
    } else {
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_REFRESH_NOTIFICATION)
    }
  }

  fun clearActiveMix() {
    PlaybackController.updateState {
      it.copy(
        activeSceneId = null,
        activeSceneTitle = "Sin mezcla activa",
        activeLayers = emptyMap(),
        timerRemainingSeconds = 0L,
        timerTotalSeconds = 0L,
        timerEndAtElapsedMs = 0L,
      )
    }
    settingsRepository.saveLastMix(null, "", emptyMap())
    PlaybackController.syncEngine()
    SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_STOP)
  }

  fun saveScene(name: String, subtitle: String, artworkKey: String, markFavorite: Boolean) {
    val editing = _saveDialog.value.editingScene
    val layers = playback.value.activeLayers.ifEmpty { editing?.layers ?: emptyMap() }
    val safeName = name.trim().ifBlank { "Mi calma" }
    val safeSubtitle = subtitle.trim().ifBlank { "Mezcla personalizada" }

    viewModelScope.launch {
      if (editing != null && !editing.isPreset) {
        val updated = editing.copy(
          name = safeName,
          subtitle = safeSubtitle,
          artworkKey = artworkKey,
          layers = layers,
          isFavorite = markFavorite,
        )
        sceneRepository.updateScene(updated)
        PlaybackController.updateState {
          it.copy(activeSceneId = updated.id, activeSceneKey = updated.sceneKey, activeSceneTitle = updated.name)
        }
        settingsRepository.saveLastMix(updated.sceneKey, safeName, layers)
        showMessage("Escena actualizada: $safeName")
      } else {
        val saved = sceneRepository.saveCustomScene(
          name = safeName,
          subtitle = safeSubtitle,
          artworkKey = artworkKey,
          layers = layers,
          isFavorite = markFavorite,
        )
        PlaybackController.updateState {
          it.copy(activeSceneId = saved.id, activeSceneKey = saved.sceneKey, activeSceneTitle = saved.name)
        }
        settingsRepository.saveLastMix(saved.sceneKey, safeName, layers)
        showMessage("Tu escena \"$safeName\" se guardó en Escenas y Favoritos.")
      }
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_REFRESH_NOTIFICATION)
      closeSaveDialog()
    }
  }

  fun toggleFavorite(scene: SleepScene) {
    viewModelScope.launch {
      sceneRepository.toggleFavoriteByKey(scene.sceneKey, scene.isFavorite)
      showMessage(if (!scene.isFavorite) "Añadida a favoritos" else "Quitada de favoritos")
    }
  }

  fun deleteCustomScene(scene: SleepScene) {
    if (scene.isPreset) return
    viewModelScope.launch {
      sceneRepository.deleteCustomScene(scene.id)
      if (playback.value.activeSceneId == scene.id) {
        PlaybackController.updateState { it.copy(activeSceneId = null) }
      }
      showMessage("Escena eliminada")
    }
  }

  fun setTimerMinutes(minutes: Int) {
    PlaybackController.setTimerSeconds((minutes * 60L).coerceAtLeast(0L))
    SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_REFRESH_NOTIFICATION)
    showMessage(
      if (minutes > 0) "Temporizador ajustado a $minutes min" else "Temporizador desactivado"
    )
  }

  fun updateThemeMode(mode: ThemeMode) {
    settingsRepository.update { it.copy(themeMode = mode) }
  }

  fun updateDarkSchedule(startHour: Int, endHour: Int) {
    settingsRepository.update {
      it.copy(
        darkStartHour = startHour.coerceIn(17, 23),
        darkEndHour = endHour.coerceIn(5, 10),
      )
    }
  }

  fun updateFadeOutSeconds(seconds: Int) {
    settingsRepository.update { it.copy(fadeOutSeconds = seconds) }
    PlaybackController.updateState { it.copy(fadeOutSeconds = seconds) }
  }

  fun updateDefaultTimerMinutes(minutes: Int) {
    settingsRepository.update { it.copy(defaultTimerMinutes = minutes) }
  }

  fun updateMasterVolume(volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    settingsRepository.update { it.copy(masterVolume = clamped) }
    PlaybackController.updateState { it.copy(masterVolume = clamped) }
    PlaybackController.engine.setMasterVolume(clamped)
  }

  fun updateBackgroundPlayback(enabled: Boolean) {
    settingsRepository.update { it.copy(backgroundPlaybackEnabled = enabled) }
    PlaybackController.updateState { it.copy(backgroundPlaybackEnabled = enabled) }
  }

  fun updateLockScreenControls(enabled: Boolean) {
    settingsRepository.update { it.copy(lockScreenControlsEnabled = enabled) }
    PlaybackController.updateState { it.copy(lockScreenControlsEnabled = enabled) }
    SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_REFRESH_NOTIFICATION)
  }

  fun updateResumeLastMix(enabled: Boolean) {
    settingsRepository.update { it.copy(resumeLastMix = enabled) }
  }

  fun resetSettingsDefaults() {
    settingsRepository.resetDefaults()
    val defaults = SerenaSettings()
    PlaybackController.updateState {
      it.copy(
        masterVolume = defaults.masterVolume,
        fadeOutSeconds = defaults.fadeOutSeconds,
        backgroundPlaybackEnabled = defaults.backgroundPlaybackEnabled,
        lockScreenControlsEnabled = defaults.lockScreenControlsEnabled,
      )
    }
    PlaybackController.engine.setMasterVolume(defaults.masterVolume)
    SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_REFRESH_NOTIFICATION)
    showMessage("Ajustes restaurados a valores iniciales.")
  }

  fun exportBackupToUri(uri: Uri) {
    viewModelScope.launch {
      val ok = withContext(Dispatchers.IO) {
        runCatching {
          val all = sceneRepository.getAllOnce()
          val json = BackupCodec.encode(all, playback.value.activeSceneKey, settings.value)
          appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          } ?: error("No se pudo abrir el archivo")
        }.isSuccess
      }
      showMessage(if (ok) "Respaldo de escenas y favoritos guardado." else "No se pudo exportar el respaldo.")
    }
  }

  fun importBackupFromUri(uri: Uri) {
    viewModelScope.launch {
      val payload = withContext(Dispatchers.IO) {
        runCatching {
          val text = appContext.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: return@runCatching null
          BackupCodec.decode(text, settings.value)
        }.getOrNull()
      }
      if (payload == null) {
        showMessage("El archivo no coincide con el formato de Serena.")
        return@launch
      }
      settingsRepository.save(payload.settings)
      sceneRepository.restoreBackup(payload.favoriteKeys, payload.customScenes)
      PlaybackController.updateState {
        it.copy(
          masterVolume = payload.settings.masterVolume,
          fadeOutSeconds = payload.settings.fadeOutSeconds,
          backgroundPlaybackEnabled = payload.settings.backgroundPlaybackEnabled,
          lockScreenControlsEnabled = payload.settings.lockScreenControlsEnabled,
        )
      }
      PlaybackController.engine.setMasterVolume(payload.settings.masterVolume)
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_REFRESH_NOTIFICATION)
      showMessage("Escenas y ajustes restaurados.")
    }
  }
}
