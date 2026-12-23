package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Audiotrack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeMute
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.outlined.WindPower
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlaybackState
import com.example.model.SleepScene
import com.example.model.SoundCatalog
import com.example.model.formatTimer
import com.example.ui.theme.SerenaMonoStyle
import kotlin.math.roundToInt

fun soundIcon(soundId: String): ImageVector = when (soundId) {
  SoundCatalog.WAVES -> Icons.Outlined.Waves
  SoundCatalog.NIGHT_SEA -> Icons.Outlined.AutoAwesome
  SoundCatalog.RAIN -> Icons.Outlined.WaterDrop
  SoundCatalog.STREAM -> Icons.Outlined.Water
  SoundCatalog.THUNDER -> Icons.Outlined.Thunderstorm
  SoundCatalog.WIND -> Icons.Outlined.Air
  SoundCatalog.LEAVES -> Icons.Outlined.Forest
  SoundCatalog.FIRE -> Icons.Outlined.LocalFireDepartment
  SoundCatalog.BROWN_NOISE -> Icons.Outlined.VolumeUp
  SoundCatalog.WHITE_NOISE,
  SoundCatalog.PINK_NOISE,
  SoundCatalog.VIOLET_NOISE,
  -> Icons.Outlined.GraphicEq
  SoundCatalog.RADIO_STATIC -> Icons.Outlined.Radio
  SoundCatalog.FAN -> Icons.Outlined.WindPower
  SoundCatalog.CRICKETS,
  SoundCatalog.CICADAS,
  SoundCatalog.OWL,
  -> Icons.Outlined.NightsStay
  SoundCatalog.BIRDS -> Icons.Outlined.WbTwilight
  SoundCatalog.WATERFALL -> Icons.Outlined.Waves
  SoundCatalog.PLAYGROUND -> Icons.Outlined.ChildCare
  SoundCatalog.WIND_CHIMES -> Icons.Outlined.NotificationsActive
  SoundCatalog.PINE_WIND -> Icons.Outlined.Air
  SoundCatalog.CLASSIC_NOCTURNE -> Icons.Outlined.MusicNote
  SoundCatalog.CELTIC_LUTE -> Icons.Outlined.QueueMusic
  SoundCatalog.VIOLIN -> Icons.Outlined.MusicNote
  SoundCatalog.HARP -> Icons.Outlined.QueueMusic
  SoundCatalog.CELLO -> Icons.Outlined.LibraryMusic
  SoundCatalog.FLUTE -> Icons.Outlined.Audiotrack
  SoundCatalog.STUDY_PIANO -> Icons.Outlined.MusicNote
  SoundCatalog.STUDY_PAD -> Icons.Outlined.LibraryMusic
  else -> Icons.Outlined.GraphicEq
}

@Composable
fun SceneBackdrop(
  artworkKey: String,
  contentDescription: String?,
  modifier: Modifier = Modifier,
) {
  val resId = SoundCatalog.artworkResOrNull(artworkKey)
  if (resId != null) {
    Image(
      painter = painterResource(resId),
      contentDescription = contentDescription,
      contentScale = ContentScale.Crop,
      modifier = modifier,
    )
  } else {
    val colors = remember(artworkKey) { SoundCatalog.gradientColors(artworkKey) }
    Box(
      modifier = modifier.background(Brush.linearGradient(colors))
    )
  }
}

@Composable
fun SerenaAtmosphere(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val bg = MaterialTheme.colorScheme.background
  val accentGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
  val secondaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.04f)

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(bg)
      .drawBehind {
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(accentGlow, Color.Transparent),
            center = Offset(size.width * 0.14f, size.height * 0.06f),
            radius = size.width * 0.85f,
          )
        )
        drawCircle(
          brush = Brush.radialGradient(
            colors = listOf(secondaryGlow, Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.78f),
            radius = size.width * 0.70f,
          )
        )
      }
  ) {
    content()
  }
}

@Composable
fun BreathingWaveIndicator(
  isPlaying: Boolean,
  color: Color,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "wave")
  val p1 by infinite.animateFloat(
    initialValue = 0.35f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
    label = "p1",
  )
  val p2 by infinite.animateFloat(
    initialValue = 0.95f,
    targetValue = 0.30f,
    animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Reverse),
    label = "p2",
  )
  val p3 by infinite.animateFloat(
    initialValue = 0.45f,
    targetValue = 0.90f,
    animationSpec = infiniteRepeatable(tween(1020, easing = LinearEasing), RepeatMode.Reverse),
    label = "p3",
  )

  val heights = if (isPlaying) listOf(p1, p2, p3) else listOf(0.32f, 0.50f, 0.32f)

  Row(
    modifier = modifier.height(18.dp),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    heights.forEach { factor ->
      Box(
        modifier = Modifier
          .width(3.dp)
          .height((16.dp * factor).coerceAtLeast(4.dp))
          .clip(RoundedCornerShape(99.dp))
          .background(color)
      )
    }
  }
}

@Composable
fun MiniPlayerBar(
  playback: PlaybackState,
  onTogglePlay: () -> Unit,
  onMasterVolumeChange: (Float) -> Unit,
  onOpenTimer: () -> Unit,
  onOpenMixer: () -> Unit,
  showMasterVolume: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.primary

  Surface(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 8.dp)
      .testTag("mini_player_bar"),
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    tonalElevation = 4.dp,
    shadowElevation = 6.dp,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onOpenMixer)
        .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(
        onClick = onTogglePlay,
        modifier = Modifier
          .clip(CircleShape)
          .background(primary)
          .testTag("mini_player_play_button"),
      ) {
        Icon(
          imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = stringResource(R.string.cd_play_pause),
          tint = MaterialTheme.colorScheme.onPrimary,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = playback.activeSceneTitle,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = when {
            playback.isTimerRunning -> "${if (playback.isPlaying) "Reproduciendo" else "En pausa"} · ${formatTimer(playback.timerRemainingSeconds)}"
            playback.isPlaying -> "Reproduciendo · ${playback.activeLayers.size} ${if (playback.activeLayers.size == 1) "sonido" else "sonidos"}"
            else -> "En pausa · ${playback.activeLayers.size} ${if (playback.activeLayers.size == 1) "sonido" else "sonidos"}"
          },
          style = if (playback.isTimerRunning) SerenaMonoStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize) else MaterialTheme.typography.bodySmall,
          color = if (playback.isTimerRunning) primary else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      if (showMasterVolume) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.width(148.dp),
        ) {
          IconButton(
            onClick = { onMasterVolumeChange(if (playback.masterVolume > 0.02f) 0f else 0.85f) },
            modifier = Modifier.testTag("player_mute_button"),
          ) {
            Icon(
              imageVector = if (playback.masterVolume <= 0.02f) Icons.Outlined.VolumeMute else Icons.Outlined.VolumeUp,
              contentDescription = stringResource(R.string.cd_mute_toggle),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(19.dp),
            )
          }
          Slider(
            value = playback.masterVolume,
            onValueChange = onMasterVolumeChange,
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f),
          )
        }
      }

      IconButton(
        onClick = onOpenTimer,
        modifier = Modifier.testTag("mini_player_timer_button"),
      ) {
        Icon(
          imageVector = if (playback.isTimerRunning) Icons.Rounded.Timer else Icons.Outlined.Timer,
          contentDescription = stringResource(R.string.cd_timer_button),
          tint = if (playback.isTimerRunning) primary else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(21.dp),
        )
      }

      if (showMasterVolume) {
        IconButton(onClick = onOpenMixer) {
          Icon(
            imageVector = Icons.Outlined.Tune,
            contentDescription = stringResource(R.string.cd_edit_scene),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimerBottomSheet(
  remainingSeconds: Long,
  fadeOutSeconds: Int,
  onSelectMinutes: (Int) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val presets = listOf(0 to "Sin límite", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min", 90 to "90 min")
  var customMinutes by remember(remainingSeconds) {
    mutableFloatStateOf(if (remainingSeconds > 0L) (remainingSeconds / 60f).coerceIn(5f, 180f) else 40f)
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp)
        .padding(bottom = 32.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = "Temporizador", style = MaterialTheme.typography.headlineMedium)
          Spacer(Modifier.height(4.dp))
          Text(
            text = if (fadeOutSeconds > 0) {
              "El audio se atenúa suavemente durante los últimos $fadeOutSeconds s."
            } else {
              "El audio se detendrá al cumplirse el tiempo."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (remainingSeconds > 0L) {
        Spacer(Modifier.height(14.dp))
        Surface(
          color = MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Tiempo restante",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = formatTimer(remainingSeconds),
              style = SerenaMonoStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Spacer(Modifier.height(16.dp))

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        presets.forEach { (mins, label) ->
          val selected = if (mins == 0) remainingSeconds == 0L else {
            remainingSeconds in ((mins - 1) * 60L + 1)..(mins * 60L)
          }
          FilterChip(
            selected = selected,
            onClick = {
              onSelectMinutes(mins)
              onDismiss()
            },
            label = { Text(label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag("timer_chip_$mins"),
          )
        }
      }

      Spacer(Modifier.height(18.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(text = "Duración personalizada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = "${customMinutes.roundToInt()} min", style = SerenaMonoStyle, color = MaterialTheme.colorScheme.onSurface)
      }

      Slider(
        value = customMinutes,
        onValueChange = { customMinutes = it },
        valueRange = 5f..180f,
        steps = 34,
        colors = SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.primary,
          activeTrackColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = Modifier.testTag("timer_custom_slider"),
      )

      Spacer(Modifier.height(12.dp))
      Button(
        onClick = {
          onSelectMinutes(customMinutes.roundToInt())
          onDismiss()
        },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("timer_apply_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
      ) {
        Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Fijar ${customMinutes.roundToInt()} min")
      }
    }
  }
}

@Composable
fun SaveSceneDialog(
  editingScene: SleepScene?,
  activeLayerCount: Int,
  prefillName: String? = null,
  onSave: (name: String, subtitle: String, artworkKey: String, favorite: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember(editingScene, prefillName) {
    mutableStateOf(prefillName ?: editingScene?.name ?: "")
  }
  var subtitle by remember(editingScene) { mutableStateOf(editingScene?.subtitle ?: "Mezcla personalizada") }
  var selectedArtwork by remember(editingScene) {
    mutableStateOf(editingScene?.artworkKey ?: SoundCatalog.artworkPickerKeys.first())
  }
  var markFavorite by remember(editingScene) {
    mutableStateOf(editingScene?.isFavorite ?: true)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    title = {
      Text(
        text = if (editingScene != null) "Editar escena" else "Guardar escena",
        style = MaterialTheme.typography.headlineMedium,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
          text = "$activeLayerCount ${if (activeLayerCount == 1) "sonido" else "sonidos"} listos para volver a escuchar cuando quieras.",
          style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 40) name = it },
          label = { Text("Nombre de la escena") },
          placeholder = { Text("Ej. Noche de lluvia en casa") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("scene_name_input"),
        )
        OutlinedTextField(
          value = subtitle,
          onValueChange = { if (it.length <= 70) subtitle = it },
          label = { Text("Descripción corta") },
          placeholder = { Text("Ej. Para dormir rápido") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        Text(
          text = "Imagen de portada",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          SoundCatalog.artworkPickerKeys.chunked(3).forEach { rowKeys ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              rowKeys.forEach { key ->
                val selected = key == selectedArtwork
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                      width = if (selected) 2.5.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                      shape = RoundedCornerShape(10.dp),
                    )
                    .clickable { selectedArtwork = key },
                ) {
                  SceneBackdrop(
                    artworkKey = key,
                    contentDescription = key,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
              imageVector = if (markFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
              contentDescription = null,
              tint = if (markFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            Text("Guardar en favoritos", style = MaterialTheme.typography.bodyMedium)
          }
          Switch(checked = markFavorite, onCheckedChange = { markFavorite = it })
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, subtitle, selectedArtwork, markFavorite) },
        modifier = Modifier.testTag("confirm_save_scene_button"),
      ) {
        Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Guardar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancelar")
      }
    },
  )
}
