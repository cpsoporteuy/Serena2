package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class SoundCategory(val id: String, val label: String) {
  ALL("all", "Todos"),
  INSTRUMENTAL("instrumental", "Instrumentales"),
  ALEGRES("alegres", "Alegres"),
  ENMASCARAR("enmascarar", "Ruido y radio"),
  AGUA("agua", "Agua"),
  TIERRA("tierra", "Tierra y viento"),
  NOCHE("noche", "Noche y fauna"),
}

enum class SceneCategory(val id: String, val label: String) {
  ALL("all", "Todas"),
  INSTRUMENTAL("instrumental", "Instrumentales"),
  ALEGRES("alegres", "Alegres"),
  COSTA("costa", "Costa"),
  CAMPO("campo", "Campo"),
  BOSQUE("bosque", "Bosque y agua"),
  ENMASCARAR("enmascarar", "Ruido y radio"),
  PERSONALIZADA("personalizada", "Mis escenas");

  companion object {
    fun fromId(raw: String?): SceneCategory =
      entries.firstOrNull { it.id == raw } ?: PERSONALIZADA
  }
}

data class NatureSound(
  val id: String,
  val name: String,
  val description: String,
  val category: SoundCategory,
  val defaultVolume: Float = 0.5f,
)

data class SleepScene(
  val id: Long = 0L,
  val sceneKey: String,
  val name: String,
  val subtitle: String,
  val description: String,
  val category: SceneCategory,
  val artworkKey: String,
  val layers: Map<String, Float>,
  val isFavorite: Boolean = false,
  val isPreset: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

enum class ThemeMode(val webId: String, val label: String, val description: String) {
  AUTO_SCHEDULE("auto-time", "Automático por hora", "Oscuro por la noche según tu horario"),
  SYSTEM("auto-system", "Según dispositivo", "Sigue el tema del sistema"),
  DARK("dark", "Siempre oscuro", "Ideal en la habitación"),
  LIGHT("light", "Siempre claro", "Tonos suaves de día");

  companion object {
    fun fromAny(raw: String?): ThemeMode = when (raw) {
      "auto-time", "AUTO_SCHEDULE" -> AUTO_SCHEDULE
      "auto-system", "SYSTEM" -> SYSTEM
      "dark", "DARK" -> DARK
      "light", "LIGHT" -> LIGHT
      else -> AUTO_SCHEDULE
    }
  }
}

data class SerenaSettings(
  val themeMode: ThemeMode = ThemeMode.AUTO_SCHEDULE,
  val darkStartHour: Int = 20,
  val darkEndHour: Int = 7,
  val fadeOutSeconds: Int = 30,
  val defaultTimerMinutes: Int = 30,
  val backgroundPlaybackEnabled: Boolean = true,
  val lockScreenControlsEnabled: Boolean = true,
  val resumeLastMix: Boolean = true,
  val masterVolume: Float = 0.85f,
)

object LayerCodec {
  fun encode(layers: Map<String, Float>): String {
    return layers.entries
      .filter { it.value > 0.001f }
      .joinToString(",") { (id, vol) -> "$id:${"%.3f".format(Locale.US, vol.coerceIn(0f, 1f))}" }
  }

  fun decode(raw: String): Map<String, Float> {
    if (raw.isBlank()) return emptyMap()
    val result = LinkedHashMap<String, Float>()
    raw.split(",").forEach { token ->
      val parts = token.split(":")
      if (parts.size == 2) {
        val id = parts[0].trim()
        val vol = parts[1].trim().toFloatOrNull()?.coerceIn(0f, 1f)
        if (id.isNotEmpty() && vol != null && vol > 0f) {
          result[id] = vol
        }
      }
    }
    return result
  }
}

data class SerenaBackupPayload(
  val favoriteKeys: List<String>,
  val customScenes: List<SleepScene>,
  val lastSceneKey: String?,
  val settings: SerenaSettings,
)

/**
 * Compatible JSON backup codec matching Serena WebApp store v2 format.
 */
object BackupCodec {
  fun encode(
    allScenes: List<SleepScene>,
    lastSceneKey: String?,
    settings: SerenaSettings,
  ): String {
    val root = JSONObject()
    root.put("version", 2)

    val favArr = JSONArray()
    allScenes.filter { it.isFavorite }.forEach { favArr.put(it.sceneKey) }
    root.put("favoriteIds", favArr)

    val customArr = JSONArray()
    allScenes.filter { !it.isPreset }.forEach { scene ->
      val obj = JSONObject()
      obj.put("id", scene.sceneKey)
      obj.put("name", scene.name)
      obj.put("subtitle", scene.subtitle)
      obj.put("description", scene.description)
      obj.put("category", scene.category.id)
      obj.put("artworkKey", scene.artworkKey)
      obj.put("isCustom", true)
      val mixObj = JSONObject()
      scene.layers.forEach { (k, v) ->
        if (v > 0.001f) mixObj.put(k, v.toDouble())
      }
      obj.put("mix", mixObj)
      customArr.put(obj)
    }
    root.put("customScenes", customArr)
    root.put("lastSceneId", lastSceneKey ?: "noctilucas")

    val cfg = JSONObject()
    cfg.put("themeMode", settings.themeMode.webId)
    cfg.put("darkStartHour", settings.darkStartHour)
    cfg.put("darkEndHour", settings.darkEndHour)
    cfg.put("masterVolume", settings.masterVolume.toDouble())
    if (settings.defaultTimerMinutes > 0) {
      cfg.put("defaultTimerMinutes", settings.defaultTimerMinutes)
    } else {
      cfg.put("defaultTimerMinutes", JSONObject.NULL)
    }
    cfg.put("fadeOutSeconds", settings.fadeOutSeconds)
    cfg.put("backgroundAudioEnabled", settings.backgroundPlaybackEnabled)
    cfg.put("lockScreenControlsEnabled", settings.lockScreenControlsEnabled)
    cfg.put("resumeLastMix", settings.resumeLastMix)
    root.put("settings", cfg)

    return root.toString(2)
  }

  fun decode(rawJson: String, fallbackSettings: SerenaSettings): SerenaBackupPayload? {
    return runCatching {
      val root = JSONObject(rawJson)
      val favJson = root.optJSONArray("favoriteIds") ?: return null
      val customJson = root.optJSONArray("customScenes") ?: return null

      val favKeys = buildList {
        for (i in 0 until favJson.length()) {
          val k = favJson.optString(i).trim()
          if (k.isNotEmpty()) add(k)
        }
      }

      val customScenes = buildList {
        for (i in 0 until customJson.length()) {
          val obj = customJson.optJSONObject(i) ?: continue
          val name = obj.optString("name").trim()
          if (name.isEmpty()) continue
          val mixObj = obj.optJSONObject("mix") ?: JSONObject()
          val mix = LinkedHashMap<String, Float>()
          mixObj.keys().forEach { key ->
            val v = mixObj.optDouble(key, 0.0).toFloat().coerceIn(0f, 1f)
            if (v > 0.001f) mix[key] = v
          }
          if (mix.isEmpty()) continue
          val sceneKey = obj.optString("id").trim().ifEmpty { "custom-${UUID.randomUUID()}" }
          val artworkKey = obj.optString("artworkKey").trim().ifEmpty { "gradient_custom" }
          add(
            SleepScene(
              sceneKey = sceneKey,
              name = name,
              subtitle = obj.optString("subtitle").trim().ifEmpty { "Mezcla personalizada" },
              description = obj.optString("description").trim()
                .ifEmpty { "Escena creada a partir de tu mezcla personalizada de sonidos naturales." },
              category = SceneCategory.PERSONALIZADA,
              artworkKey = artworkKey,
              layers = mix,
              isFavorite = sceneKey in favKeys,
              isPreset = false,
              createdAt = System.currentTimeMillis() - i * 100L,
            )
          )
        }
      }

      val cfg = root.optJSONObject("settings")
      val mergedSettings = if (cfg != null) {
        val timerVal = if (cfg.isNull("defaultTimerMinutes")) 0 else cfg.optInt("defaultTimerMinutes", fallbackSettings.defaultTimerMinutes)
        fallbackSettings.copy(
          themeMode = ThemeMode.fromAny(cfg.optString("themeMode", fallbackSettings.themeMode.webId)),
          darkStartHour = cfg.optInt("darkStartHour", fallbackSettings.darkStartHour).coerceIn(17, 23),
          darkEndHour = cfg.optInt("darkEndHour", fallbackSettings.darkEndHour).coerceIn(5, 10),
          masterVolume = cfg.optDouble("masterVolume", fallbackSettings.masterVolume.toDouble()).toFloat().coerceIn(0f, 1f),
          defaultTimerMinutes = timerVal.coerceAtLeast(0),
          fadeOutSeconds = cfg.optInt("fadeOutSeconds", fallbackSettings.fadeOutSeconds).let { if (it in listOf(0, 15, 30, 60)) it else 30 },
          backgroundPlaybackEnabled = cfg.optBoolean("backgroundAudioEnabled", fallbackSettings.backgroundPlaybackEnabled),
          lockScreenControlsEnabled = cfg.optBoolean("lockScreenControlsEnabled", fallbackSettings.lockScreenControlsEnabled),
          resumeLastMix = cfg.optBoolean("resumeLastMix", fallbackSettings.resumeLastMix),
        )
      } else {
        fallbackSettings
      }

      val lastKey = root.optString("lastSceneId").trim().ifEmpty { null }
      SerenaBackupPayload(
        favoriteKeys = favKeys,
        customScenes = customScenes,
        lastSceneKey = lastKey,
        settings = mergedSettings,
      )
    }.getOrNull()
  }
}

fun formatTimer(remainingSeconds: Long): String {
  val safe = remainingSeconds.coerceAtLeast(0L)
  val hours = safe / 3600L
  val minutes = (safe % 3600L) / 60L
  val seconds = safe % 60L
  return if (hours > 0) {
    String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
  }
}
