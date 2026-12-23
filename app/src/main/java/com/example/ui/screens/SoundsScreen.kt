package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.ClearAll
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.NatureSound
import com.example.model.SoundCatalog
import com.example.model.SoundCategory
import com.example.ui.components.soundIcon
import com.example.ui.theme.SerenaMonoStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundsScreen(
  selectedCategory: SoundCategory,
  mixerLayers: Map<String, Float>,
  isMixerPlaying: Boolean,
  contentPadding: PaddingValues,
  onSelectCategory: (SoundCategory) -> Unit,
  onTogglePlay: () -> Unit,
  onToggleSound: (String) -> Unit,
  onVolumeChange: (String, Float) -> Unit,
  onSaveMix: () -> Unit,
  onClearMix: () -> Unit,
) {
  val filteredSounds = remember(selectedCategory) {
    if (selectedCategory == SoundCategory.ALL) SoundCatalog.allSounds
    else SoundCatalog.allSounds.filter { it.category == selectedCategory }
  }
  val activeCount = mixerLayers.size

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 18.dp,
      end = 18.dp,
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 112.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Mezclador de sonidos",
          style = MaterialTheme.typography.displayMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(end = 52.dp),
        )
        Text(
          text = "Activa y suma los sonidos que quieras en una mezcla independiente de las escenas ($activeCount ${if (activeCount == 1) "activo" else "activos"}). Al volver a Escenas esta mezcla se detiene.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onTogglePlay,
            enabled = activeCount > 0,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            modifier = Modifier.testTag("mixer_play_button"),
          ) {
            Icon(
              imageVector = if (isMixerPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (isMixerPlaying) "Pausar mezcla" else "Escuchar mezcla")
          }

          OutlinedButton(
            onClick = onSaveMix,
            enabled = activeCount > 0,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("sounds_save_mix_button"),
          ) {
            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Guardar escena")
          }

          TextButton(
            onClick = onClearMix,
            enabled = activeCount > 0,
            modifier = Modifier.testTag("sounds_clear_mix_button"),
          ) {
            Icon(Icons.Outlined.ClearAll, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Limpiar")
          }
        }
      }
    }

    item {
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SoundCategory.entries) { category ->
          FilterChip(
            selected = category == selectedCategory,
            onClick = { onSelectCategory(category) },
            label = { Text(category.label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              selectedLabelColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag("category_chip_${category.id}"),
          )
        }
      }
    }

    items(filteredSounds, key = { it.id }) { sound ->
      val volume = mixerLayers[sound.id] ?: 0f
      SoundLayerCard(
        sound = sound,
        volume = volume,
        onToggle = { onToggleSound(sound.id) },
        onVolumeChange = { onVolumeChange(sound.id, it) },
      )
    }
  }
}

@Composable
private fun SoundLayerCard(
  sound: NatureSound,
  volume: Float,
  onToggle: () -> Unit,
  onVolumeChange: (Float) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val isActive = volume > 0.005f
  val primary = MaterialTheme.colorScheme.primary

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("sound_card_${sound.id}"),
    shape = RoundedCornerShape(18.dp),
    color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isActive) 1.5.dp else 1.dp,
      color = if (isActive) primary else MaterialTheme.colorScheme.outline,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onToggle()
          },
        verticalAlignment = Alignment.Top,
      ) {
        Box(
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) primary else MaterialTheme.colorScheme.surfaceContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = soundIcon(sound.id),
            contentDescription = sound.name,
            tint = if (isActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = sound.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isActive) "${(volume * 100).roundToInt()}%" else "Apagado",
              style = SerenaMonoStyle,
              color = if (isActive) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(Modifier.height(2.dp))
          Text(
            text = sound.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Always-visible direct slider matching Serena WebApp: dragging from 0 activates, dragging to 0 turns off.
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
          .testTag("sound_slider_${sound.id}"),
      )
    }
  }
}
