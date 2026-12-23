package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.PlaybackState
import com.example.model.SceneCategory
import com.example.model.SleepScene
import com.example.model.SoundCatalog
import com.example.model.formatTimer
import com.example.ui.components.SceneAmbientCanvas
import com.example.ui.components.SceneBackdrop
import com.example.ui.theme.SerenaMonoStyle

@Composable
fun ScenesScreen(
  scenes: List<SleepScene>,
  selectedCategory: SceneCategory,
  playback: PlaybackState,
  contentPadding: PaddingValues,
  onSelectCategory: (SceneCategory) -> Unit,
  onPlayScene: (SleepScene) -> Unit,
  onCustomizeScene: (SleepScene) -> Unit,
  onToggleFavorite: (SleepScene) -> Unit,
  onOpenMixer: () -> Unit,
  onOpenTimer: () -> Unit,
) {
  val featuredScene = remember(scenes, playback.activeSceneKey) {
    scenes.firstOrNull { it.sceneKey == playback.activeSceneKey } ?: scenes.firstOrNull()
  }
  val filteredScenes = remember(scenes, selectedCategory) {
    if (selectedCategory == SceneCategory.ALL) scenes
    else scenes.filter { it.category == selectedCategory }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 18.dp,
      end = 18.dp,
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 112.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    // Top Brand + Primary Timer Action (right edge reserved for persistent Global Audio button)
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 52.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val greeting = buildAnnotatedString {
          withStyle(
            SpanStyle(
              fontStyle = FontStyle.Italic,
              fontWeight = FontWeight.Normal,
              fontSize = 16.sp,
            )
          ) {
            append("Ten una noche ")
          }
          withStyle(
            SpanStyle(
              fontStyle = FontStyle.Normal,
              fontWeight = FontWeight.Bold,
              fontSize = 28.sp,
              color = MaterialTheme.colorScheme.primary,
            )
          ) {
            append("Serena")
          }
          withStyle(
            SpanStyle(
              fontStyle = FontStyle.Italic,
              fontWeight = FontWeight.Normal,
              fontSize = 16.sp,
            )
          ) {
            append("...")
          }
        }
        Text(
          text = greeting,
          style = MaterialTheme.typography.displayMedium,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f).padding(end = 8.dp),
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .clickable(onClick = onOpenTimer)
            .testTag("scenes_timer_pill"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Timer,
              contentDescription = stringResource(R.string.cd_timer_button),
              tint = MaterialTheme.colorScheme.onPrimary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (playback.isTimerRunning) formatTimer(playback.timerRemainingSeconds) else "Tiempo",
              style = if (playback.isTimerRunning) SerenaMonoStyle else MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          }
        }
      }
    }

    // Immersive Featured Stage with Ambient Canvas
    if (featuredScene != null) {
      item {
        val isFeaturedPlaying = playback.isPlaying && playback.activeSceneKey == featuredScene.sceneKey
        FeaturedSceneHeroCard(
          scene = featuredScene,
          activeMixCount = playback.activeLayers.size.takeIf { it > 0 } ?: featuredScene.layers.size,
          isPlaying = isFeaturedPlaying,
          timerRemainingSec = playback.timerRemainingSeconds,
          onPlay = { onPlayScene(featuredScene) },
          onCustomize = { onCustomizeScene(featuredScene) },
          onOpenTimer = onOpenTimer,
          onToggleFavorite = { onToggleFavorite(featuredScene) },
        )
      }
    }

    // Heading & WebApp Category Filter Tabs
    item {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
          Text(
            text = "Escenas para descansar",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "Experiencias listas para reproducir o ajustar sonido por sonido.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(SceneCategory.entries) { category ->
            val active = category == selectedCategory
            FilterChip(
              selected = active,
              onClick = { onSelectCategory(category) },
              label = { Text(category.label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("scene_filter_${category.id}"),
            )
          }
        }
      }
    }

    if (filteredScenes.isEmpty()) {
      item {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Todavía no guardaste escenas propias",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            Text(
              text = "Ve a Sonidos, combina las capas que más te gusten con su volumen independiente y guárdala como escena.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Button(
              onClick = onOpenMixer,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("create_custom_mix_button"),
            ) {
              Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Crear mi mezcla")
            }
          }
        }
      }
    } else {
      items(filteredScenes, key = { it.sceneKey }) { scene ->
        val isSelected = scene.sceneKey == playback.activeSceneKey
        val playingThis = isSelected && playback.isPlaying
        WebAppSceneCard(
          scene = scene,
          isSelected = isSelected,
          isPlaying = playingThis,
          onPlay = { onPlayScene(scene) },
          onToggleFavorite = { onToggleFavorite(scene) },
        )
      }
    }
  }
}

@Composable
private fun FeaturedSceneHeroCard(
  scene: SleepScene,
  activeMixCount: Int,
  isPlaying: Boolean,
  timerRemainingSec: Long,
  onPlay: () -> Unit,
  onCustomize: () -> Unit,
  onOpenTimer: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .height(340.dp)
      .testTag("featured_scene_card"),
    shape = RoundedCornerShape(24.dp),
    color = Color(0xFF09121A),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clickable(onClick = onPlay),
    ) {
      SceneBackdrop(
        artworkKey = scene.artworkKey,
        contentDescription = scene.name,
        modifier = Modifier.fillMaxSize(),
      )

      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color(0xFF060C12).copy(alpha = 0.34f),
                Color(0xFF060C12).copy(alpha = 0.38f),
                Color(0xFF060C12).copy(alpha = 0.90f),
              )
            )
          )
      )

      SceneAmbientCanvas(
        sceneKey = scene.sceneKey,
        isPlaying = isPlaying,
        subtle = false,
      )

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.TopStart)
          .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${scene.subtitle} · $activeMixCount ${if (activeMixCount == 1) "sonido" else "sonidos"} activos",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.85f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .testTag("featured_favorite_button"),
        ) {
          Icon(
            imageVector = if (scene.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_toggle_favorite),
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.BottomStart)
          .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = scene.name,
          style = MaterialTheme.typography.displayMedium,
          color = Color.White,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = scene.description,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.84f),
          maxLines = 3,
          overflow = TextOverflow.Ellipsis,
        )

        Row(
          modifier = Modifier.padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onPlay,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = Color(0xFF102029),
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = Modifier.testTag("featured_play_button"),
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(if (isPlaying) "Pausar" else "Reproducir", style = MaterialTheme.typography.labelLarge)
          }

          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .clickable(onClick = onCustomize)
              .testTag("featured_customize_button"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(Icons.Outlined.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
              Text("Personalizar", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
          }

          Surface(
            color = Color.White.copy(alpha = 0.16f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .clickable(onClick = onOpenTimer)
              .testTag("featured_timer_button"),
          ) {
            Box(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
              contentAlignment = Alignment.Center,
            ) {
              if (timerRemainingSec > 0L) {
                Text(formatTimer(timerRemainingSec), style = SerenaMonoStyle, color = Color.White)
              } else {
                Icon(Icons.Outlined.Timer, contentDescription = stringResource(R.string.cd_timer_button), tint = Color.White, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WebAppSceneCard(
  scene: SleepScene,
  isSelected: Boolean,
  isPlaying: Boolean,
  onPlay: () -> Unit,
  onToggleFavorite: () -> Unit,
) {
  val layerSummary = remember(scene.layers) {
    val names = scene.layers.entries.filter { it.value > 0f }.mapNotNull { SoundCatalog.findById(it.key)?.name }
    if (names.isEmpty()) "Sin sonidos"
    else names.take(3).joinToString(" · ") + if (names.size > 3) " +${names.size - 3}" else ""
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("scene_card_${scene.sceneKey}"),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isSelected) 1.5.dp else 1.dp,
      color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
    ),
  ) {
    Column(modifier = Modifier.clickable(onClick = onPlay)) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(176.dp)
          .background(Color(0xFF0E1922)),
      ) {
        SceneBackdrop(
          artworkKey = scene.artworkKey,
          contentDescription = scene.name,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xFF060C12).copy(alpha = 0.78f))
              )
            )
        )
        if (isPlaying) {
          SceneAmbientCanvas(sceneKey = scene.sceneKey, isPlaying = true, subtle = true)
        }

        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(6.dp)
            .clip(CircleShape)
            .background(Color(0xFF060C12).copy(alpha = 0.45f)),
        ) {
          Icon(
            imageVector = if (scene.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
            contentDescription = stringResource(R.string.cd_toggle_favorite),
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomStart)
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = scene.subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.88f),
          )
          Box(
            modifier = Modifier
              .size(36.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = null,
              tint = Color(0xFF102029),
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = scene.name,
          style = MaterialTheme.typography.titleLarge,
          color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = scene.description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = layerSummary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          if (isPlaying) {
            Spacer(Modifier.width(8.dp))
            Text(
              text = "Sonando",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun CustomSceneRowCard(
  scene: SleepScene,
  isPlaying: Boolean,
  onPlay: () -> Unit,
  onCustomize: () -> Unit,
  onEdit: (() -> Unit)?,
  onToggleFavorite: () -> Unit,
  onDelete: (() -> Unit)?,
) {
  val layerSummary = remember(scene.layers) {
    scene.layers.entries.filter { it.value > 0f }.mapNotNull { SoundCatalog.findById(it.key)?.name }.joinToString(" · ")
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("custom_scene_${scene.sceneKey}"),
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (isPlaying) 1.5.dp else 1.dp,
      color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clickable(onClick = onPlay)
        .padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(width = 88.dp, height = 88.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(Color(0xFF0D1822)),
      ) {
        SceneBackdrop(
          artworkKey = scene.artworkKey,
          contentDescription = scene.name,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060C12).copy(alpha = 0.35f)),
        )
        if (isPlaying) {
          SceneAmbientCanvas(sceneKey = scene.sceneKey, isPlaying = true, subtle = true)
        }
        Box(
          modifier = Modifier
            .size(38.dp)
            .align(Alignment.Center)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.9f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = stringResource(R.string.cd_play_pause),
            tint = Color(0xFF102029),
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(Modifier.width(12.dp))

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = if (!scene.isPreset) "Personalizada" else scene.subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Text(
          text = scene.name,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = layerSummary.ifBlank { "Sin sonidos configurados" },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (isPlaying) "Sonando ahora" else "Reproducir",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Row {
            IconButton(onClick = onToggleFavorite) {
              Icon(
                imageVector = if (scene.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(R.string.cd_toggle_favorite),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            if (onEdit != null) {
              IconButton(onClick = onEdit) {
                Icon(
                  imageVector = Icons.Outlined.Edit,
                  contentDescription = stringResource(R.string.cd_edit_scene),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            } else {
              IconButton(onClick = onCustomize) {
                Icon(
                  imageVector = Icons.Outlined.Tune,
                  contentDescription = stringResource(R.string.cd_edit_scene),
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            if (onDelete != null) {
              IconButton(onClick = onDelete) {
                Icon(
                  imageVector = Icons.Outlined.DeleteOutline,
                  contentDescription = stringResource(R.string.cd_delete_scene),
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }
  }
}
