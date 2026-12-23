package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SettingsRepository
import com.example.ui.SerenaTab
import com.example.ui.SerenaViewModel
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.SaveSceneDialog
import com.example.ui.components.SerenaAtmosphere
import com.example.ui.components.TimerBottomSheet
import com.example.ui.screens.CustomizeSceneScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.ScenesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SoundsScreen
import com.example.ui.theme.SerenaTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
  private var serenaViewModelRef: SerenaViewModel? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val vm: SerenaViewModel = viewModel()
      serenaViewModelRef = vm
      SerenaAppRoot(
        viewModel = vm,
        onApplySystemBars = { isDark ->
          enableEdgeToEdge(
            statusBarStyle = if (isDark) {
              SystemBarStyle.dark(Color.Transparent.toArgb())
            } else {
              SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
            },
            navigationBarStyle = if (isDark) {
              SystemBarStyle.dark(Color.Transparent.toArgb())
            } else {
              SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
            },
          )
        },
      )
    }
  }

  override fun onStop() {
    super.onStop()
    serenaViewModelRef?.onAppStopped()
  }
}

private data class NavDestination(
  val tab: SerenaTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val serenaDestinations = listOf(
  NavDestination(SerenaTab.SCENES, R.string.nav_scenes, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_scenes"),
  NavDestination(SerenaTab.SOUNDS, R.string.nav_sounds, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_sounds"),
  NavDestination(SerenaTab.FAVORITES, R.string.nav_favorites, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder, "nav_favorites"),
  NavDestination(SerenaTab.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
)

@Composable
private fun SerenaAppRoot(
  viewModel: SerenaViewModel,
  onApplySystemBars: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val scenes by viewModel.scenes.collectAsStateWithLifecycle()
  val favorites by viewModel.favoriteScenes.collectAsStateWithLifecycle()
  val playback by viewModel.playback.collectAsStateWithLifecycle()
  val mixerLayers by viewModel.mixerLayers.collectAsStateWithLifecycle()
  val customizeState by viewModel.customizeState.collectAsStateWithLifecycle()
  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val selectedSceneCategory by viewModel.selectedSceneCategory.collectAsStateWithLifecycle()
  val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
  val showTimerSheet by viewModel.showTimerSheet.collectAsStateWithLifecycle()
  val saveDialog by viewModel.saveDialog.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
  LaunchedEffect(Unit) {
    while (true) {
      delay(60_000L)
      currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }
  }

  val systemIsDark = isSystemInDarkTheme()
  val isDarkTheme = SettingsRepository.resolveDarkTheme(settings, systemIsDark, currentHour)

  DisposableEffect(isDarkTheme) {
    onApplySystemBars(isDarkTheme)
    onDispose {}
  }

  var notificationsGranted by remember {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    )
  }
  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    notificationsGranted = granted
  }

  // Zero-permission SAF launchers for WebApp-compatible JSON backup export/import
  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) viewModel.exportBackupToUri(uri)
  }
  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) viewModel.importBackupFromUri(uri)
  }
  val exportSingleSceneLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) viewModel.exportCustomizeConfigToUri(uri)
  }

  var askedNotificationOnce by remember { mutableStateOf(false) }
  LaunchedEffect(playback.isPlaying) {
    if (playback.isPlaying && !notificationsGranted && !askedNotificationOnce && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      askedNotificationOnce = true
      permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.consumeSnackbar()
  }

  BackHandler(enabled = currentTab != SerenaTab.SCENES) {
    viewModel.selectTab(SerenaTab.SCENES)
  }

  val customScenesCount = remember(scenes) { scenes.count { !it.isPreset } }

  val showMiniPlayer = playback.hasActiveLayers && (currentTab != SerenaTab.SOUNDS || playback.isMixerMode)

  SerenaTheme(darkTheme = isDarkTheme) {
    SerenaAtmosphere {
      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
          containerColor = Color.Transparent,
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          snackbarHost = {
            SnackbarHost(
              hostState = snackbarHostState,
              modifier = Modifier
                .navigationBarsPadding()
                .padding(bottom = if (showMiniPlayer) 84.dp else 12.dp),
            )
          },
          bottomBar = {
            if (!useRail) {
              Column {
                AnimatedVisibility(
                  visible = showMiniPlayer,
                  enter = slideInVertically { it } + fadeIn(),
                  exit = slideOutVertically { it } + fadeOut(),
                ) {
                  MiniPlayerBar(
                    playback = playback,
                    onTogglePlay = if (playback.isMixerMode) viewModel::toggleMixerPlayPause else viewModel::togglePlayPause,
                    onMasterVolumeChange = viewModel::updateMasterVolume,
                    onOpenTimer = viewModel::openTimerSheet,
                    onOpenMixer = {
                      viewModel.selectTab(if (playback.isMixerMode) SerenaTab.SOUNDS else SerenaTab.SCENES)
                    },
                    showMasterVolume = false,
                  )
                }

                NavigationBar(
                  containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                  windowInsets = WindowInsets.navigationBars,
                  tonalElevation = 2.dp,
                ) {
                  serenaDestinations.forEach { dest ->
                    val selected = currentTab == dest.tab
                    NavigationBarItem(
                      selected = selected,
                      onClick = { viewModel.selectTab(dest.tab) },
                      icon = {
                        Icon(
                          imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                          contentDescription = stringResource(dest.labelRes),
                        )
                      },
                      label = { Text(stringResource(dest.labelRes)) },
                      colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      ),
                      modifier = Modifier.testTag(dest.testTag),
                    )
                  }
                }
              }
            }
          },
        ) { innerPadding ->
          Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
              ) {
                serenaDestinations.forEach { dest ->
                  val selected = currentTab == dest.tab
                  NavigationRailItem(
                    selected = selected,
                    onClick = { viewModel.selectTab(dest.tab) },
                    icon = {
                      Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes),
                      )
                    },
                    label = { Text(stringResource(dest.labelRes)) },
                    modifier = Modifier.testTag(dest.testTag),
                  )
                }
              }
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .fillMaxSize(),
              contentAlignment = Alignment.TopCenter,
            ) {
              val contentPadding = if (useRail) {
                PaddingValues(top = 12.dp, bottom = 96.dp)
              } else {
                innerPadding
              }

              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .widthIn(max = 760.dp),
              ) {
                AnimatedContent(
                  targetState = currentTab,
                  transitionSpec = { fadeIn() togetherWith fadeOut() },
                  label = "tab_content",
                ) { tab ->
                  when (tab) {
                    SerenaTab.SCENES -> ScenesScreen(
                      scenes = scenes,
                      selectedCategory = selectedSceneCategory,
                      playback = playback,
                      contentPadding = contentPadding,
                      onSelectCategory = viewModel::selectSceneCategory,
                      onPlayScene = viewModel::playScene,
                      onCustomizeScene = viewModel::customizeScene,
                      onToggleFavorite = viewModel::toggleFavorite,
                      onOpenMixer = { viewModel.selectTab(SerenaTab.SOUNDS) },
                      onOpenTimer = viewModel::openTimerSheet,
                    )
                    SerenaTab.SOUNDS -> SoundsScreen(
                      selectedCategory = selectedCategory,
                      mixerLayers = mixerLayers,
                      isMixerPlaying = playback.isPlaying && playback.isMixerMode,
                      contentPadding = contentPadding,
                      onSelectCategory = viewModel::selectCategory,
                      onTogglePlay = viewModel::toggleMixerPlayPause,
                      onToggleSound = viewModel::toggleSoundLayer,
                      onVolumeChange = viewModel::setLayerVolume,
                      onSaveMix = { viewModel.openSaveMixDialog(null) },
                      onClearMix = viewModel::clearActiveMix,
                    )
                    SerenaTab.FAVORITES -> FavoritesScreen(
                      favorites = favorites,
                      playback = playback,
                      contentPadding = contentPadding,
                      onPlayScene = viewModel::playScene,
                      onCustomizeScene = viewModel::customizeScene,
                      onEditCustomScene = { viewModel.openSaveMixDialog(it) },
                      onToggleFavorite = viewModel::toggleFavorite,
                      onDeleteCustomScene = viewModel::deleteCustomScene,
                      onExploreScenes = { viewModel.selectTab(SerenaTab.SCENES) },
                    )
                    SerenaTab.SETTINGS -> SettingsScreen(
                      settings = settings,
                      favoritesCount = favorites.size,
                      customScenesCount = customScenesCount,
                      notificationsGranted = notificationsGranted,
                      contentPadding = contentPadding,
                      onSelectThemeMode = viewModel::updateThemeMode,
                      onUpdateDarkSchedule = viewModel::updateDarkSchedule,
                      onUpdateFadeOutSeconds = viewModel::updateFadeOutSeconds,
                      onUpdateDefaultTimer = viewModel::updateDefaultTimerMinutes,
                      onUpdateMasterVolume = viewModel::updateMasterVolume,
                      onUpdateBackgroundPlayback = viewModel::updateBackgroundPlayback,
                      onUpdateLockScreenControls = viewModel::updateLockScreenControls,
                      onUpdateResumeLastMix = viewModel::updateResumeLastMix,
                      onExportBackup = {
                        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        exportLauncher.launch("serena-escenas-$stamp.json")
                      },
                      onImportBackup = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                      },
                      onResetDefaults = viewModel::resetSettingsDefaults,
                      onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                          permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                      },
                    )
                  }
                }
              }

              if (useRail && showMiniPlayer) {
                MiniPlayerBar(
                  playback = playback,
                  onTogglePlay = if (playback.isMixerMode) viewModel::toggleMixerPlayPause else viewModel::togglePlayPause,
                  onMasterVolumeChange = viewModel::updateMasterVolume,
                  onOpenTimer = viewModel::openTimerSheet,
                  onOpenMixer = {
                    viewModel.selectTab(if (playback.isMixerMode) SerenaTab.SOUNDS else SerenaTab.SCENES)
                  },
                  showMasterVolume = true,
                  modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 680.dp)
                    .navigationBarsPadding(),
                )
              }
            }
          }
        }

        // Always-visible global audio toggle pinned in the top-right corner
        if (customizeState == null) {
          Surface(
            shape = CircleShape,
            color = if (playback.globalAudioMuted) {
              MaterialTheme.colorScheme.errorContainer
            } else {
              MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
            },
            border = BorderStroke(
              1.dp,
              if (playback.globalAudioMuted) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
              else MaterialTheme.colorScheme.outline,
            ),
            shadowElevation = 3.dp,
            modifier = Modifier
              .align(Alignment.TopEnd)
              .statusBarsPadding()
              .padding(top = 8.dp, end = 12.dp),
          ) {
            IconButton(
              onClick = viewModel::toggleGlobalAudioMute,
              modifier = Modifier.testTag("global_audio_toggle"),
            ) {
              Icon(
                imageVector = if (playback.globalAudioMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                contentDescription = stringResource(
                  if (playback.globalAudioMuted) R.string.cd_global_audio_off else R.string.cd_global_audio_on
                ),
                tint = if (playback.globalAudioMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        val activeEditor = customizeState
        if (activeEditor != null) {
          CustomizeSceneScreen(
            editorState = activeEditor,
            isPlaying = playback.isPlaying && !playback.globalAudioMuted,
            globalAudioMuted = playback.globalAudioMuted,
            onToggleGlobalAudioMute = viewModel::toggleGlobalAudioMute,
            onBack = viewModel::closeCustomizeEditor,
            onTogglePlay = viewModel::toggleCustomizePlayPause,
            onLayerVolumeChange = viewModel::setCustomizeLayerVolume,
            onToggleSound = viewModel::toggleCustomizeSound,
            onSaveAsNew = viewModel::openSaveFromCustomizeEditor,
            onExportConfig = {
              val slug = activeEditor.baseScene.sceneKey.replace(Regex("[^a-zA-Z0-9_-]"), "-")
              exportSingleSceneLauncher.launch("serena-$slug.json")
            },
          )
        }

        if (showTimerSheet) {
          TimerBottomSheet(
            remainingSeconds = playback.timerRemainingSeconds,
            fadeOutSeconds = settings.fadeOutSeconds,
            onSelectMinutes = viewModel::setTimerMinutes,
            onDismiss = viewModel::closeTimerSheet,
          )
        }

        if (saveDialog.isVisible) {
          SaveSceneDialog(
            editingScene = saveDialog.editingScene,
            activeLayerCount = saveDialog.overrideLayers?.size
              ?: saveDialog.editingScene?.layers?.size
              ?: mixerLayers.size,
            prefillName = saveDialog.prefillName,
            onSave = viewModel::saveScene,
            onDismiss = viewModel::closeSaveDialog,
          )
        }
      }
    }
  }
}
