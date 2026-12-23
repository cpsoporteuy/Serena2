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
  val prefillName: String? = null,
  val overrideLayers: Map<String, Float>? = null,
)

data class CustomizeEditorState(
  val baseScene: SleepScene,
  val draftLayers: Map<String, Float>,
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

  private val _mixerLayers = MutableStateFlow<Map<String, Float>>(emptyMap())
  val mixerLayers: StateFlow<Map<String, Float>> = _mixerLayers.asStateFlow()

  private val _customizeState = MutableStateFlow<CustomizeEditorState?>(null)
  val customizeState: StateFlow<CustomizeEditorState?> = _customizeState.asStateFlow()

  private var rememberedScene: SleepScene? = null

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
          rememberedScene = matching ?: loadedScenes.firstOrNull { it.sceneKey == "noctilucas" } ?: loadedScenes.firstOrNull()
          PlaybackController.updateState {
            it.copy(
              isMixerMode = false,
              activeSceneId = matching?.id,
              activeSceneKey = lastKey ?: matching?.sceneKey ?: "noctilucas",
              activeSceneTitle = lastTitle.ifBlank { matching?.name ?: "Última mezcla" },
              activeLayers = lastLayers,
            )
          }
          PlaybackController.syncEngine()
        } else if (loadedScenes.isNotEmpty()) {
          val first = loadedScenes.firstOrNull { it.sceneKey == "noctilucas" } ?: loadedScenes.first()
          rememberedScene = first
          PlaybackController.updateState {
            it.copy(
              isMixerMode = false,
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
    if (tab == SerenaTab.SCENES && playback.value.isMixerMode) {
      stopMixerAndRestoreScene()
    }
    _currentTab.value = tab
  }

  private fun stopMixerAndRestoreScene() {
    val fallbackScene = rememberedScene
      ?: scenes.value.firstOrNull { it.sceneKey == "noctilucas" }
      ?: scenes.value.firstOrNull()
      ?: SoundCatalog.presetScenes.first()

    PlaybackController.engine.pauseSoftly()
    SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_STOP)
    PlaybackController.updateState {
      it.copy(
        isPlaying = false,
        isMixerMode = false,
        activeSceneId = fallbackScene.id,
        activeSceneKey = fallbackScene.sceneKey,
        activeSceneTitle = fallbackScene.name,
        activeLayers = fallbackScene.layers,
        timerRemainingSeconds = 0L,
        timerTotalSeconds = 0L,
        timerEndAtElapsedMs = 0L,
      )
    }
    PlaybackController.syncEngine()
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
    val hasLayers = if (editing != null) editing.layers.isNotEmpty() else _mixerLayers.value.isNotEmpty()
    if (!hasLayers) {
      showMessage("Activa al menos un sonido en el mezclador para guardar tu escena.")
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
    val currentKey = rememberedScene?.sceneKey ?: playback.value.activeSceneKey
    val currentIdx = all.indexOfFirst { it.sceneKey == currentKey }
    val nextIdx = if (currentIdx == -1) 0 else (currentIdx + offset + all.size) % all.size
    val nextScene = all[nextIdx]
    rememberedScene = nextScene
    PlaybackController.updateState {
      it.copy(
        isMixerMode = false,
        activeSceneId = nextScene.id,
        activeSceneKey = nextScene.sceneKey,
        activeSceneTitle = nextScene.name,
        activeLayers = nextScene.layers,
      )
    }
    settingsRepository.saveLastMix(nextScene.sceneKey, nextScene.name, nextScene.layers)
    PlaybackController.syncEngine()
  }

  fun toggleGlobalAudioMute() {
    val current = playback.value
    if (!current.globalAudioMuted) {
      PlaybackController.engine.pauseSoftly()
      PlaybackController.updateState {
        it.copy(
          globalAudioMuted = true,
          isPlaying = false,
          timerEndAtElapsedMs = 0L,
        )
      }
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_STOP)
      showMessage("Audio general apagado. Toca una escena o sonido para reactivarlo.")
    } else {
      PlaybackController.updateState { it.copy(globalAudioMuted = false) }
      if (current.hasActiveLayers) {
        PlaybackController.syncEngine()
        SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
      }
    }
  }

  fun playScene(scene: SleepScene) {
    val current = playback.value
    val isSamePlaying = !current.globalAudioMuted &&
      !current.isMixerMode &&
      current.isPlaying &&
      current.activeSceneKey == scene.sceneKey &&
      current.activeLayers == scene.layers
    if (isSamePlaying) {
      pausePlayback()
      return
    }

    rememberedScene = scene
    val currentSettings = settings.value
    PlaybackController.updateState {
      it.copy(
        globalAudioMuted = false,
        isMixerMode = false,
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

  /**
   * Opens the dedicated minimalist scene customization view to calibrate layers, add sounds,
   * save under a new name, or export its JSON configuration.
   */
  fun customizeScene(scene: SleepScene) {
    rememberedScene = scene
    val draft = LinkedHashMap(scene.layers)
    _customizeState.value = CustomizeEditorState(baseScene = scene, draftLayers = draft)
    PlaybackController.updateState {
      it.copy(
        globalAudioMuted = false,
        isMixerMode = false,
        activeSceneId = scene.id,
        activeSceneKey = scene.sceneKey,
        activeSceneTitle = scene.name,
        activeLayers = draft,
      )
    }
    PlaybackController.syncEngine()
    if (draft.isNotEmpty()) {
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
    }
  }

  fun closeCustomizeEditor() {
    _customizeState.value = null
  }

  fun setCustomizeLayerVolume(soundId: String, volume: Float) {
    val state = _customizeState.value ?: return
    val clamped = volume.coerceIn(0f, 1f)
    val next = LinkedHashMap(state.draftLayers)
    val adding = !next.containsKey(soundId) && clamped > 0.01f
    if (clamped <= 0.01f) {
      next.remove(soundId)
    } else {
      next[soundId] = clamped
    }
    _customizeState.value = state.copy(draftLayers = next)
    PlaybackController.updateState {
      it.copy(
        globalAudioMuted = if (clamped > 0.01f) false else it.globalAudioMuted,
        activeLayers = next,
      )
    }
    if (adding || !playback.value.isPlaying && next.isNotEmpty()) {
      PlaybackController.syncEngine()
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
    } else {
      PlaybackController.engine.setLayerVolume(soundId, if (clamped <= 0.01f) 0f else clamped)
      if (next.isEmpty()) {
        PlaybackController.engine.pauseSoftly()
        SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_PAUSE)
      }
    }
  }

  fun toggleCustomizeSound(soundId: String) {
    val state = _customizeState.value ?: return
    val next = LinkedHashMap(state.draftLayers)
    val adding: Boolean
    if (next.containsKey(soundId)) {
      next.remove(soundId)
      adding = false
    } else {
      next[soundId] = SoundCatalog.findById(soundId)?.defaultVolume ?: 0.45f
      adding = true
    }
    _customizeState.value = state.copy(draftLayers = next)
    PlaybackController.updateState {
      it.copy(
        globalAudioMuted = if (adding) false else it.globalAudioMuted,
        activeLayers = next,
      )
    }
    PlaybackController.syncEngine()
    if (next.isEmpty()) {
      PlaybackController.engine.pauseSoftly()
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_PAUSE)
    } else if (adding || !playback.value.isPlaying) {
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
    }
  }

  fun toggleCustomizePlayPause() {
    val state = _customizeState.value ?: return
    if (state.draftLayers.isEmpty()) return
    if (playback.value.isPlaying) {
      pausePlayback()
    } else {
      PlaybackController.updateState {
        it.copy(globalAudioMuted = false, activeLayers = state.draftLayers)
      }
      PlaybackController.syncEngine()
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
    }
  }

  fun openSaveFromCustomizeEditor() {
    val state = _customizeState.value ?: return
    if (state.draftLayers.isEmpty()) {
      showMessage("Agrega al menos un sonido para guardar la escena.")
      return
    }
    _saveDialog.value = SaveDialogState(
      isVisible = true,
      editingScene = null,
      prefillName = "${state.baseScene.name} (personalizada)",
      overrideLayers = LinkedHashMap(state.draftLayers),
    )
  }

  fun exportCustomizeConfigToUri(uri: Uri) {
    val state = _customizeState.value ?: return
    if (state.draftLayers.isEmpty()) {
      showMessage("Agrega al menos un sonido antes de exportar.")
      return
    }
    viewModelScope.launch {
      val ok = withContext(Dispatchers.IO) {
        runCatching {
          val customScene = state.baseScene.copy(
            id = 0L,
            sceneKey = "custom-${state.baseScene.sceneKey}-${System.currentTimeMillis() % 100000}",
            name = "${state.baseScene.name} (personalizada)",
            category = SceneCategory.PERSONALIZADA,
            layers = state.draftLayers,
            isPreset = false,
            isFavorite = true,
          )
          val json = BackupCodec.encode(listOf(customScene), customScene.sceneKey, settings.value)
          appContext.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          } ?: error("No se pudo abrir el archivo")
        }.isSuccess
      }
      showMessage(if (ok) "Configuración exportada correctamente." else "No se pudo exportar la configuración.")
    }
  }

  fun togglePlayPause() {
    val current = playback.value
    if (!current.hasActiveLayers) {
      val fallback = rememberedScene ?: scenes.value.firstOrNull() ?: SoundCatalog.presetScenes.first()
      playScene(fallback)
      return
    }
    if (current.isPlaying) {
      pausePlayback()
    } else {
      val currentSettings = settings.value
      PlaybackController.updateState { it.copy(globalAudioMuted = false) }
      if (current.timerRemainingSeconds <= 0L && currentSettings.defaultTimerMinutes > 0) {
        PlaybackController.setTimerSeconds(currentSettings.defaultTimerMinutes * 60L)
      }
      PlaybackController.syncEngine()
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_START_PLAY)
    }
  }

  fun toggleMixerPlayPause() {
    val layers = _mixerLayers.value
    if (layers.isEmpty()) return
    val current = playback.value
    if (current.isMixerMode && current.isPlaying) {
      pausePlayback()
    } else {
      applyMixerLayers(layers, autoStartIfAdding = true)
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
    val nextLayers = LinkedHashMap(_mixerLayers.value)
    val adding: Boolean
    if (nextLayers.containsKey(soundId)) {
      nextLayers.remove(soundId)
      adding = false
    } else {
      val defaultVol = SoundCatalog.findById(soundId)?.defaultVolume ?: 0.5f
      nextLayers[soundId] = defaultVol
      adding = true
    }
    _mixerLayers.value = nextLayers
    applyMixerLayers(nextLayers, autoStartIfAdding = adding)
  }

  /**
   * Direct always-visible slider update in Sonidos: independent from active Scenes.
   */
  fun setLayerVolume(soundId: String, volume: Float) {
    val clamped = volume.coerceIn(0f, 1f)
    val prevMixer = _mixerLayers.value
    val wasActiveInMixer = prevMixer.containsKey(soundId)
    val nextLayers = LinkedHashMap(prevMixer)
    if (clamped <= 0.01f) {
      if (!wasActiveInMixer) return
      nextLayers.remove(soundId)
      _mixerLayers.value = nextLayers
      applyMixerLayers(nextLayers, autoStartIfAdding = false)
    } else {
      nextLayers[soundId] = clamped
      _mixerLayers.value = nextLayers
      if (!wasActiveInMixer || !playback.value.isMixerMode) {
        applyMixerLayers(nextLayers, autoStartIfAdding = true)
      } else {
        val nextTitle = mixerTitleFor(nextLayers)
        PlaybackController.updateState {
          it.copy(
            isMixerMode = true,
            activeSceneId = null,
            activeSceneKey = "mixer-libre",
            activeSceneTitle = nextTitle,
            activeLayers = nextLayers,
          )
        }
        PlaybackController.engine.setLayerVolume(soundId, clamped)
      }
    }
  }

  private fun mixerTitleFor(layers: Map<String, Float>): String = when {
    layers.isEmpty() -> "Mezcla de sonidos"
    layers.size == 1 -> SoundCatalog.findById(layers.keys.first())?.name ?: "Mezcla libre"
    else -> "Mezcla libre · ${layers.size} sonidos"
  }

  private fun applyMixerLayers(nextLayers: Map<String, Float>, autoStartIfAdding: Boolean) {
    val current = playback.value
    val nextTitle = mixerTitleFor(nextLayers)
    PlaybackController.updateState {
      it.copy(
        globalAudioMuted = if (nextLayers.isNotEmpty() && autoStartIfAdding) false else it.globalAudioMuted,
        isMixerMode = nextLayers.isNotEmpty(),
        activeSceneId = null,
        activeSceneKey = "mixer-libre",
        activeSceneTitle = nextTitle,
        activeLayers = nextLayers,
      )
    }
    PlaybackController.syncEngine()

    if (nextLayers.isEmpty()) {
      PlaybackController.updateState {
        it.copy(
          isPlaying = false,
          isMixerMode = false,
          timerRemainingSeconds = 0L,
          timerTotalSeconds = 0L,
          timerEndAtElapsedMs = 0L,
        )
      }
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_STOP)
    } else if ((!current.isPlaying || !current.isMixerMode) && autoStartIfAdding) {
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
    _mixerLayers.value = emptyMap()
    if (playback.value.isMixerMode) {
      PlaybackController.engine.pauseSoftly()
      PlaybackController.updateState {
        it.copy(
          isPlaying = false,
          isMixerMode = false,
          activeSceneId = null,
          activeSceneTitle = "Sin mezcla activa",
          activeLayers = emptyMap(),
          timerRemainingSeconds = 0L,
          timerTotalSeconds = 0L,
          timerEndAtElapsedMs = 0L,
        )
      }
      PlaybackController.syncEngine()
      SerenaAudioService.sendAction(appContext, SerenaAudioService.ACTION_STOP)
    }
  }

  fun saveScene(name: String, subtitle: String, artworkKey: String, markFavorite: Boolean) {
    val dialog = _saveDialog.value
    val editing = dialog.editingScene
    val layers = when {
      dialog.overrideLayers != null -> dialog.overrideLayers
      editing != null -> if (playback.value.isMixerMode && _mixerLayers.value.isNotEmpty()) _mixerLayers.value else editing.layers
      else -> _mixerLayers.value
    }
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
        rememberedScene = updated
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
        rememberedScene = saved
        settingsRepository.saveLastMix(saved.sceneKey, safeName, layers)
        showMessage("Tu escena \"$safeName\" se guardó en Escenas.")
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
