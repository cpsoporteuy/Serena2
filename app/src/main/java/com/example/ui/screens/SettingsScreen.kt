package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.model.SerenaSettings
import com.example.model.ThemeMode
import com.example.ui.theme.SerenaMonoStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: SerenaSettings,
  favoritesCount: Int,
  customScenesCount: Int,
  notificationsGranted: Boolean,
  contentPadding: PaddingValues,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onUpdateDarkSchedule: (startHour: Int, endHour: Int) -> Unit,
  onUpdateFadeOutSeconds: (Int) -> Unit,
  onUpdateDefaultTimer: (Int) -> Unit,
  onUpdateMasterVolume: (Float) -> Unit,
  onUpdateBackgroundPlayback: (Boolean) -> Unit,
  onUpdateLockScreenControls: (Boolean) -> Unit,
  onUpdateResumeLastMix: (Boolean) -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onResetDefaults: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
) {
  val context = LocalContext.current
  val authorEmail = stringResource(R.string.author_email)
  val privacyUrl = stringResource(R.string.privacy_policy_url)
  var showLicensesDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = 18.dp,
      end = 18.dp,
      top = contentPadding.calculateTopPadding() + 12.dp,
      bottom = contentPadding.calculateBottomPadding() + 112.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Configuración",
          style = MaterialTheme.typography.displayMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(end = 52.dp),
        )
        Text(
          text = "Ajusta el modo oscuro automático, el comportamiento del temporizador y la reproducción en segundo plano.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Apariencia y modo oscuro automático
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Text(
            text = "Apariencia y modo oscuro automático",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          ThemeMode.entries.chunked(2).forEach { pair ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              pair.forEach { mode ->
                val active = settings.themeMode == mode
                Surface(
                  shape = RoundedCornerShape(16.dp),
                  color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(
                    width = if (active) 1.5.dp else 1.dp,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                  ),
                  modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectThemeMode(mode) }
                    .testTag("theme_mode_${mode.name.lowercase()}"),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                      text = mode.label,
                      style = MaterialTheme.typography.titleSmall,
                      color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = mode.description,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }

          AnimatedVisibility(visible = settings.themeMode == ThemeMode.AUTO_SCHEDULE) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outline)
              HourSliderRow(
                label = "Inicio modo oscuro",
                hour = settings.darkStartHour,
                range = 17f..23f,
                steps = 5,
                onChange = { onUpdateDarkSchedule(it, settings.darkEndHour) },
              )
              HourSliderRow(
                label = "Vuelta a modo claro",
                hour = settings.darkEndHour,
                range = 5f..10f,
                steps = 4,
                onChange = { onUpdateDarkSchedule(settings.darkStartHour, it) },
              )
            }
          }
        }
      }
    }

    // Audio y descanso
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          Text(
            text = "Audio y descanso",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Volumen maestro", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "${(settings.masterVolume * 100).roundToInt()}%",
                style = SerenaMonoStyle,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Slider(
              value = settings.masterVolume,
              onValueChange = onUpdateMasterVolume,
              valueRange = 0f..1f,
              colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("master_volume_slider"),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Temporizador predeterminado", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(0 to "Sin límite", 15 to "15 min", 30 to "30 min", 45 to "45 min", 60 to "60 min", 90 to "90 min").forEach { (mins, label) ->
                FilterChip(
                  selected = settings.defaultTimerMinutes == mins,
                  onClick = { onUpdateDefaultTimer(mins) },
                  label = { Text(label) },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                  ),
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Desvanecimiento suave al terminar", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(0, 15, 30, 60).forEach { seconds ->
                FilterChip(
                  selected = settings.fadeOutSeconds == seconds,
                  onClick = { onUpdateFadeOutSeconds(seconds) },
                  label = { Text(if (seconds == 0) "Corte directo" else "$seconds segundos") },
                  colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                  ),
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Reproducción en segundo plano", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Mantiene el flujo de audio y el temporizador real al apagar la pantalla.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
              checked = settings.backgroundPlaybackEnabled,
              onCheckedChange = onUpdateBackgroundPlayback,
              modifier = Modifier.testTag("background_playback_switch"),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Mostrar en pantalla de bloqueo", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Muestra escena actual y botones para pausar, reanudar o cambiar de escena con el celular bloqueado.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
              checked = settings.lockScreenControlsEnabled,
              onCheckedChange = onUpdateLockScreenControls,
              modifier = Modifier.testTag("lock_screen_controls_switch"),
            )
          }

          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsGranted) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onRequestNotificationPermission),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text(
                  text = "Toca para habilitar los controles en la barra de notificaciones y pantalla bloqueada.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Outlined.Restore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Recordar última mezcla", style = MaterialTheme.typography.titleSmall)
              Text(
                text = "Recupera tu combinación al volver a abrir Serena.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
              checked = settings.resumeLastMix,
              onCheckedChange = onUpdateResumeLastMix,
            )
          }
        }
      }
    }

    // Respaldo local (compatible con Serena WebApp JSON v2)
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "Tus escenas guardadas",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "$favoritesCount favoritos · $customScenesCount mezclas personalizadas almacenadas localmente en este dispositivo.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilledTonalButton(
              onClick = onExportBackup,
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.testTag("export_backup_button"),
            ) {
              Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Exportar respaldo")
            }

            OutlinedButton(
              onClick = onImportBackup,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("import_backup_button"),
            ) {
              Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Importar respaldo")
            }

            OutlinedButton(
              onClick = onResetDefaults,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.testTag("reset_defaults_button"),
            ) {
              Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("Restablecer ajustes")
            }
          }
        }
      }
    }

    // Acerca de, contacto, licencias y política de privacidad
    item {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("about_section_card"),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Acerca de",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "v${BuildConfig.VERSION_NAME}",
                style = SerenaMonoStyle,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = "Serena · 30 sonidos y armonías de dominio público generados en tiempo real dentro de tu dispositivo, sin conexión ni anuncios.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                runCatching {
                  val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$authorEmail")
                    putExtra(Intent.EXTRA_SUBJECT, "Serena v${BuildConfig.VERSION_NAME} - Contacto")
                  }
                  context.startActivity(intent)
                }
              }
              .padding(vertical = 4.dp)
              .testTag("about_email_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Email,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Correo del autor", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
              Text(
                text = authorEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Icon(
              imageVector = Icons.Outlined.OpenInNew,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                runCatching {
                  context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(privacyUrl)))
                }
              }
              .padding(vertical = 4.dp)
              .testTag("about_privacy_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.Policy,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text("Política de privacidad", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
              Text(
                text = privacyUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Todos tus ajustes y mezclas se guardan únicamente en este dispositivo; no recopilamos datos personales.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector = Icons.Outlined.OpenInNew,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline)

          OutlinedButton(
            onClick = { showLicensesDialog = true },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("about_licenses_button"),
          ) {
            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Ver licencias de componentes")
          }
        }
      }
    }
  }

  if (showLicensesDialog) {
    AlertDialog(
      onDismissRequest = { showLicensesDialog = false },
      containerColor = MaterialTheme.colorScheme.surface,
      titleContentColor = MaterialTheme.colorScheme.onSurface,
      textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      title = {
        Text("Licencias y créditos", style = MaterialTheme.typography.headlineMedium)
      },
      text = {
        Column(
          modifier = Modifier.verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          LicenseEntry(
            title = "Síntesis de audio y armonías",
            license = "Generación local propia · Dominio público / sin regalías",
            detail = "Los paisajes naturales y las progresiones armónicas clásicas (inspiradas en cánones barrocos y modos populares) se sintetizan localmente en tiempo real sin muestras protegidas.",
          )
          LicenseEntry(
            title = "Android Jetpack, Compose y Material 3",
            license = "Apache License 2.0",
            detail = "© Google LLC / Android Open Source Project.",
          )
          LicenseEntry(
            title = "Material Icons Extended",
            license = "Apache License 2.0",
            detail = "© Google LLC.",
          )
          LicenseEntry(
            title = "Kotlin Coroutines",
            license = "Apache License 2.0",
            detail = "© JetBrains s.r.o.",
          )
          LicenseEntry(
            title = "AndroidX Room Persistence Library",
            license = "Apache License 2.0",
            detail = "© The Android Open Source Project.",
          )
          LicenseEntry(
            title = "Tipografías Fraunces, DM Sans e IBM Plex Mono",
            license = "SIL Open Font License 1.1",
            detail = "Empaquetadas localmente para funcionamiento sin conexión.",
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { showLicensesDialog = false }) {
          Text("Cerrar")
        }
      },
    )
  }
}

@Composable
private fun LicenseEntry(
  title: String,
  license: String,
  detail: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
    Text(license, style = SerenaMonoStyle, color = MaterialTheme.colorScheme.primary)
    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun HourSliderRow(
  label: String,
  hour: Int,
  range: ClosedFloatingPointRange<Float>,
  steps: Int,
  onChange: (Int) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(
        text = String.format(java.util.Locale.getDefault(), "%02d:00", hour),
        style = SerenaMonoStyle,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
    Slider(
      value = hour.toFloat().coerceIn(range.start, range.endInclusive),
      onValueChange = { onChange(it.roundToInt()) },
      valueRange = range,
      steps = steps,
      colors = SliderDefaults.colors(
        thumbColor = MaterialTheme.colorScheme.primary,
        activeTrackColor = MaterialTheme.colorScheme.primary,
      ),
    )
  }
}
