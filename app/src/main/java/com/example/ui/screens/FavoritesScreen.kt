package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.PlaybackState
import com.example.model.SleepScene

@Composable
fun FavoritesScreen(
  favorites: List<SleepScene>,
  playback: PlaybackState,
  contentPadding: PaddingValues,
  onPlayScene: (SleepScene) -> Unit,
  onCustomizeScene: (SleepScene) -> Unit,
  onEditCustomScene: (SleepScene) -> Unit,
  onToggleFavorite: (SleepScene) -> Unit,
  onDeleteCustomScene: (SleepScene) -> Unit,
  onExploreScenes: () -> Unit,
) {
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
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Favoritos",
          style = MaterialTheme.typography.displayMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(end = 52.dp),
        )
        Text(
          text = "Acceso rápido a tus escenas nocturnas preferidas y a tus mezclas personalizadas.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (favorites.isEmpty()) {
      item {
        Spacer(Modifier.height(18.dp))
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Outlined.FavoriteBorder,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
              text = "Aún no tienes escenas favoritas",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Pulsa el corazón en Noctilucas, Atardecer en la playa o en cualquier mezcla que crees para tenerlas aquí al alcance antes de dormir.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
              onClick = onExploreScenes,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("favorites_explore_button"),
            ) {
              Icon(Icons.Outlined.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Explorar escenas")
            }
          }
        }
      }
    } else {
      items(favorites, key = { it.sceneKey }) { scene ->
        val isPlaying = playback.isPlaying && playback.activeSceneKey == scene.sceneKey
        CustomSceneRowCard(
          scene = scene,
          isPlaying = isPlaying,
          onPlay = { onPlayScene(scene) },
          onCustomize = { onCustomizeScene(scene) },
          onEdit = if (!scene.isPreset) ({ onEditCustomScene(scene) }) else null,
          onToggleFavorite = { onToggleFavorite(scene) },
          onDelete = if (!scene.isPreset) ({ onDeleteCustomScene(scene) }) else null,
        )
      }
    }
  }
}
