package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SoundCatalog
import com.example.model.SoundCategory
import com.example.ui.CustomizeEditorState
import com.example.ui.components.soundIcon
import com.example.ui.theme.SerenaMonoStyle
import kotlin.math.roundToInt

/**
 * Minimalist high-density scene calibration view allowing users to see and adjust
 * many sound layers on a single screen, add more sounds, save with a new name, or export JSON.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeSceneScreen(
  editorState: CustomizeEditorState,
  isPlaying: Boolean,
  globalAudioMuted: Boolean,
  onToggleGlobalAudioMute: () -> Unit,
  onBack: () -> Unit,
  onTogglePlay: () -> Unit,
  onLayerVolumeChange: (String, Float) -> Unit,
  onToggleSound: (String) -> Unit,
  onSaveAsNew: () -> Unit,
  onExportConfig: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var addCategory by remember { mutableStateOf(SoundCategory.ALL) }
  val activeEntries = remember(editorState.draftLayers) {
    editorState.draftLayers.entries.mapNotNull { (id, vol) ->
      SoundCatalog.findById(id)?.let { it to vol }
    }
  }
  val availableSounds = remember(editorState.draftLayers, addCategory) {
    SoundCatalog.allSounds.filter { sound ->
      sound.id !in editorState.draftLayers &&
        (addCategory == SoundCategory.ALL || sound.category == addCategory)
    }
  }

  Surface(
    color = MaterialTheme.colorScheme.background,
    modifier = Modifier.fillMaxSize(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding(),
    ) {
      // Minimalist Top Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onBack,
          modifier = Modifier.testTag("customize_back_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = MaterialTheme.colorScheme.onBackground,
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = editorState.baseScene.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Calibrar mezcla · ${activeEntries.size} ${if (activeEntries.size == 1) "capa" else "capas"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onExportConfig,
          modifier = Modifier.testTag("customize_export_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Download,
            contentDescription = stringResource(R.string.cd_export_scene),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onToggleGlobalAudioMute,
          modifier = Modifier.testTag("customize_global_audio_toggle"),
        ) {
          Icon(
            imageVector = if (globalAudioMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
            contentDescription = stringResource(
              if (globalAudioMuted) R.string.cd_global_audio_off else R.string.cd_global_audio_on
            ),
            tint = if (globalAudioMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = onTogglePlay,
          modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .testTag("customize_play_button"),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(6.dp))
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

      LazyColumn(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (activeEntries.isEmpty()) {
          item {
            Text(
              text = "Sin capas activas. Toca un sonido abajo para comenzar tu mezcla.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 18.dp),
            )
          }
        } else {
          items(activeEntries, key = { it.first.id }) { (sound, volume) ->
            CompactMixerRow(
              soundId = sound.id,
              name = sound.name,
              volume = volume,
              onVolumeChange = { onLayerVolumeChange(sound.id, it) },
              onRemove = { onToggleSound(sound.id) },
            )
          }
        }

        item {
          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
          Spacer(Modifier.height(10.dp))
          Text(
            text = "Agregar sonidos",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(Modifier.height(6.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SoundCategory.entries) { cat ->
              FilterChip(
                selected = addCategory == cat,
                onClick = { addCategory = cat },
                label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                  selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                  selectedLabelColor = MaterialTheme.colorScheme.primary,
                ),
              )
            }
          }
          Spacer(Modifier.height(8.dp))
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            availableSounds.forEach { sound ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                  .clickable { onToggleSound(sound.id) }
                  .testTag("customize_add_${sound.id}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = sound.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }
          Spacer(Modifier.height(16.dp))
        }
      }

      // Slim Bottom Action Strip: Guardar nueva / Exportar
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier
            .clickable(onClick = onExportConfig)
            .testTag("customize_footer_export_button"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(Icons.Outlined.Download, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
            Text("Exportar", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
          }
        }

        Button(
          onClick = onSaveAsNew,
          enabled = activeEntries.isNotEmpty(),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("customize_save_new_button"),
        ) {
          Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Guardar como nueva", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

@Composable
private fun CompactMixerRow(
  soundId: String,
  name: String,
  volume: Float,
  onVolumeChange: (Float) -> Unit,
  onRemove: () -> Unit,
) {
  val primary = MaterialTheme.colorScheme.primary
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 2.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .size(30.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = soundIcon(soundId),
        contentDescription = name,
        tint = primary,
        modifier = Modifier.size(16.dp),
      )
    }

    Spacer(Modifier.width(8.dp))

    Column(modifier = Modifier.weight(1f)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = name,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "${(volume * 100).roundToInt()}%",
          style = SerenaMonoStyle.copy(fontSize = MaterialTheme.typography.labelSmall.fontSize),
          color = primary,
        )
      }
      Slider(
        value = volume,
        onValueChange = onVolumeChange,
        valueRange = 0f..1f,
        colors = SliderDefaults.colors(
          thumbColor = primary,
          activeTrackColor = primary,
          inactiveTrackColor = MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(28.dp)
          .testTag("customize_slider_$soundId"),
      )
    }

    IconButton(
      onClick = onRemove,
      modifier = Modifier.testTag("customize_remove_$soundId"),
    ) {
      Icon(
        imageVector = Icons.Outlined.Close,
        contentDescription = stringResource(R.string.cd_remove_sound),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}
