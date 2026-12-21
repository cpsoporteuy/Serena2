package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

object SoundCatalog {
  // 23 WebApp sound IDs
  const val STUDY_PIANO = "study_piano"
  const val STUDY_PAD = "study_pad"
  const val BIRDS = "birds"
  const val WATERFALL = "waterfall"
  const val PLAYGROUND = "playground"
  const val WIND_CHIMES = "wind_chimes"
  const val RADIO_STATIC = "radio_static"
  const val WHITE_NOISE = "white_noise"
  const val PINK_NOISE = "pink_noise"
  const val VIOLET_NOISE = "violet_noise"
  const val BROWN_NOISE = "brown_noise"
  const val FAN = "fan"
  const val WAVES = "waves"
  const val NIGHT_SEA = "night_sea"
  const val RAIN = "rain"
  const val STREAM = "stream"
  const val THUNDER = "thunder"
  const val WIND = "wind"
  const val LEAVES = "leaves"
  const val FIRE = "fire"
  const val CRICKETS = "crickets"
  const val CICADAS = "cicadas"
  const val OWL = "owl"

  val allSounds: List<NatureSound> = listOf(
    NatureSound(STUDY_PIANO, "Piano suave", "Acordes instrumentales lentos sin letra, ideales para estudiar o leer.", SoundCategory.ALEGRES, 0.56f),
    NatureSound(STUDY_PAD, "Acordes ambientales", "Fondo musical cálido y continuo para sostener la concentración.", SoundCategory.ALEGRES, 0.42f),
    NatureSound(BIRDS, "Cantos de pájaros", "Trinos suaves y espaciados de jardín al amanecer.", SoundCategory.ALEGRES, 0.45f),
    NatureSound(WATERFALL, "Cataratas", "Caída amplia y refrescante de agua con bruma constante.", SoundCategory.AGUA, 0.58f),
    NatureSound(PLAYGROUND, "Patio de escuela", "Murmullo lejano y alegre de tarde en el parque o recreo.", SoundCategory.ALEGRES, 0.46f),
    NatureSound(WIND_CHIMES, "Campanas de viento", "Notas suaves y luminosas mecidas por la brisa.", SoundCategory.ALEGRES, 0.36f),
    NatureSound(RADIO_STATIC, "Estática de radio", "Sintonía AM/FM fuera de estación, suave y envolvente para enmascarar tinnitus.", SoundCategory.ENMASCARAR, 0.45f),
    NatureSound(WHITE_NOISE, "Ruido blanco", "Espectro plano completo que cubre pitidos y ruidos repentinos.", SoundCategory.ENMASCARAR, 0.35f),
    NatureSound(PINK_NOISE, "Ruido rosa", "Más cálido y equilibrado que el blanco para descansar toda la noche.", SoundCategory.ENMASCARAR, 0.50f),
    NatureSound(VIOLET_NOISE, "Ruido violeta", "Enfocado en tonos agudos; muy útil para disimular tinnitus de alta frecuencia.", SoundCategory.ENMASCARAR, 0.28f),
    NatureSound(BROWN_NOISE, "Ruido marrón", "Manto grave continuo que amortigua zumbidos profundos.", SoundCategory.ENMASCARAR, 0.45f),
    NatureSound(FAN, "Ventilador suave", "Flujo constante de aire tibio ideal para dormir sin sobresaltos.", SoundCategory.ENMASCARAR, 0.52f),
    NatureSound(WAVES, "Olas suaves", "Vaivén pausado rompiendo sobre arena tranquila.", SoundCategory.AGUA, 0.65f),
    NatureSound(NIGHT_SEA, "Marea nocturna", "Oleaje profundo y aire marino calmo.", SoundCategory.AGUA, 0.55f),
    NatureSound(RAIN, "Lluvia fina", "Gotas constantes sobre hojas y cristal.", SoundCategory.AGUA, 0.65f),
    NatureSound(STREAM, "Arroyo", "Agua clara fluyendo entre piedras húmedas.", SoundCategory.AGUA, 0.55f),
    NatureSound(THUNDER, "Truenos lejanos", "Retumbo grave y distante en intervalos lentos.", SoundCategory.AGUA, 0.40f),
    NatureSound(WIND, "Brisa suave", "Corriente tibia cruzando el horizonte.", SoundCategory.TIERRA, 0.22f),
    NatureSound(LEAVES, "Hojas y pasto", "Murmullo sutil del campo al atardecer.", SoundCategory.TIERRA, 0.24f),
    NatureSound(FIRE, "Fogata", "Calor constante con chasquidos discretos.", SoundCategory.TIERRA, 0.48f),
    NatureSound(CRICKETS, "Grillos", "Coro rítmico y sereno de una noche templada.", SoundCategory.NOCHE, 0.35f),
    NatureSound(CICADAS, "Tarde de campo", "Zumbido cálido suave típico de la hora dorada.", SoundCategory.NOCHE, 0.28f),
    NatureSound(OWL, "Búho lejano", "Llamado suave y espaciado en la penumbra.", SoundCategory.NOCHE, 0.25f),
  )

  fun findById(id: String): NatureSound? = allSounds.find { it.id == id }

  val artworkPickerKeys = listOf(
    "noctilucas",
    "atardecer_playa",
    "atardecer_campo",
    "cabana_lluvia",
    "arroyo_montana",
    "cataratas",
    "manana_pajaros",
    "estudio_calma",
    "bosque_nocturno",
  )

  @DrawableRes
  fun artworkResOrNull(key: String): Int? = when (key) {
    "noctilucas" -> R.drawable.img_scene_noctilucas
    "atardecer_playa", "sunset_beach" -> R.drawable.img_scene_sunset_beach
    "atardecer_campo" -> R.drawable.img_scene_atardecer_campo_1797881468859
    "cabana_lluvia", "rain_cabin" -> R.drawable.img_scene_rain_cabin
    "bosque_nocturno", "night_forest" -> R.drawable.img_scene_night_forest
    "arroyo_montana" -> R.drawable.img_scene_arroyo_montana_1797881487363
    "manana_pajaros" -> R.drawable.img_scene_manana_pajaros_1797881467814
    "cataratas" -> R.drawable.img_scene_cataratas_1797881470171
    "estudio_calma" -> R.drawable.img_scene_estudio_calma_1797881468672
    "calm_ocean" -> R.drawable.img_scene_calm_ocean
    "warm_hearth" -> R.drawable.img_scene_warm_hearth
    else -> null
  }

  fun gradientColors(key: String): List<Color> = when (key) {
    "gradient_storm" -> listOf(Color(0xFF0D1822), Color(0xFF152836), Color(0xFF0B131B))
    "gradient_night" -> listOf(Color(0xFF101826), Color(0xFF1B2938), Color(0xFF0C131C))
    "gradient_radio" -> listOf(Color(0xFF12161F), Color(0xFF1D2836), Color(0xFF0B1017))
    "gradient_tinnitus" -> listOf(Color(0xFF0E1A21), Color(0xFF19303B), Color(0xFF0A1318))
    "gradient_chimes" -> listOf(Color(0xFF1A2B2D), Color(0xFF2B4440), Color(0xFF162221))
    "gradient_playground" -> listOf(Color(0xFF273A32), Color(0xFF3E5241), Color(0xFF1B2922))
    else -> listOf(Color(0xFF0D1C26), Color(0xFF17333D), Color(0xFF0A141C))
  }

  val presetScenes: List<SleepScene> = listOf(
    SleepScene(
      sceneKey = "noctilucas",
      name = "Noctilucas",
      subtitle = "Costa bioluminiscente",
      description = "Orilla iluminada por algas azules bajo la vía láctea, con olas serenas, marea profunda y brisa nocturna.",
      category = SceneCategory.COSTA,
      artworkKey = "noctilucas",
      layers = mapOf(WAVES to 0.54f, NIGHT_SEA to 0.48f, WIND to 0.10f, CRICKETS to 0.26f),
      isFavorite = true,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "atardecer-playa",
      name = "Atardecer en la playa",
      subtitle = "Horizonte en calma",
      description = "Las últimas luces sobre la arena húmeda con oleaje constante, viento tibio y un leve rumor lejano.",
      category = SceneCategory.COSTA,
      artworkKey = "atardecer_playa",
      layers = mapOf(WAVES to 0.62f, WIND to 0.11f, BROWN_NOISE to 0.10f),
      isFavorite = true,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "atardecer-campo",
      name = "Atardecer en el campo",
      subtitle = "Pradera y silencio",
      description = "Pasto alto meciéndose al caer el sol, grillos suaves, brisa rural y el pulso calmo de la tarde.",
      category = SceneCategory.CAMPO,
      artworkKey = "atardecer_campo",
      layers = mapOf(LEAVES to 0.24f, CRICKETS to 0.48f, CICADAS to 0.24f, WIND to 0.10f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "cabana-lluvia",
      name = "Lluvia en la cabaña",
      subtitle = "Refugio y chimenea",
      description = "Gotas constantes sobre la ventana mientras una fogata discreta acompaña el descanso profundo.",
      category = SceneCategory.BOSQUE,
      artworkKey = "cabana_lluvia",
      layers = mapOf(RAIN to 0.58f, FIRE to 0.56f, THUNDER to 0.30f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "bosque-nocturno",
      name = "Bosque nocturno",
      subtitle = "Niebla y luna",
      description = "Pinos silenciosos bajo luz pálida con viento entre las copas, grillos distantes y un búho ocasional.",
      category = SceneCategory.BOSQUE,
      artworkKey = "bosque_nocturno",
      layers = mapOf(WIND to 0.12f, LEAVES to 0.22f, CRICKETS to 0.42f, OWL to 0.44f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "arroyo-montana",
      name = "Arroyo en la montaña",
      subtitle = "Agua y musgo",
      description = "Corriente fresca sobre piedras oscuras en la hora azul, perfecta para despejar pensamientos.",
      category = SceneCategory.BOSQUE,
      artworkKey = "arroyo_montana",
      layers = mapOf(STREAM to 0.68f, LEAVES to 0.12f, WIND to 0.08f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "tormenta-lejana",
      name = "Tormenta lejana",
      subtitle = "Lluvia envolvente",
      description = "Chubasco continuo con truenos profundos que llegan suaves desde el horizonte.",
      category = SceneCategory.COSTA,
      artworkKey = "gradient_storm",
      layers = mapOf(RAIN to 0.64f, THUNDER to 0.56f, WIND to 0.12f, BROWN_NOISE to 0.12f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "noche-serena",
      name = "Noche serena",
      subtitle = "Descanso profundo",
      description = "Manto grave de ruido marrón suavizado con grillos muy bajos y una brisa casi imperceptible.",
      category = SceneCategory.CAMPO,
      artworkKey = "gradient_night",
      layers = mapOf(BROWN_NOISE to 0.42f, CRICKETS to 0.30f, WIND to 0.08f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "radio-nocturna",
      name = "Radio nocturna",
      subtitle = "Enmascarar tinnitus",
      description = "Estática cálida de radio fuera de estación con ruido marrón suave para cubrir pitidos agudos.",
      category = SceneCategory.ENMASCARAR,
      artworkKey = "gradient_radio",
      layers = mapOf(RADIO_STATIC to 0.48f, BROWN_NOISE to 0.28f, RAIN to 0.12f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "alivio-tinnitus",
      name = "Alivio tinnitus",
      subtitle = "Espectro equilibrado",
      description = "Ruido rosa y un toque de ruido violeta junto a ventilador suave para disimular zumbidos altos.",
      category = SceneCategory.ENMASCARAR,
      artworkKey = "gradient_tinnitus",
      layers = mapOf(PINK_NOISE to 0.48f, VIOLET_NOISE to 0.20f, FAN to 0.34f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "manana-pajaros",
      name = "Mañana con pájaros",
      subtitle = "Luz y trinos suaves",
      description = "Ramas en flor al amanecer con cantos delicados de pájaros, hojas frescas y un hilo de agua.",
      category = SceneCategory.ALEGRES,
      artworkKey = "manana_pajaros",
      layers = mapOf(BIRDS to 0.82f, LEAVES to 0.09f, WIND to 0.05f, STREAM to 0.14f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "cataratas-serenas",
      name = "Cataratas serenas",
      subtitle = "Fuerza y frescura",
      description = "Agua cayendo suavemente en una poza rodeada de helechos, ideal para despejar la mente o enmascarar ruidos.",
      category = SceneCategory.ALEGRES,
      artworkKey = "cataratas",
      layers = mapOf(WATERFALL to 0.72f, BIRDS to 0.42f, WIND to 0.04f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "patio-escuela",
      name = "Patio de escuela",
      subtitle = "Recuerdo de tarde",
      description = "Ambiente cálido y lejano de niños jugando bajo los árboles, mezclado con pájaros y brisa tibia.",
      category = SceneCategory.ALEGRES,
      artworkKey = "gradient_playground",
      layers = mapOf(PLAYGROUND to 0.88f, BIRDS to 0.34f, LEAVES to 0.08f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "jardin-campanas",
      name = "Jardín con campanas",
      subtitle = "Brisa luminosa",
      description = "Campanas de viento pentatónicas acompañadas de trinos suaves y murmullo de hojas.",
      category = SceneCategory.ALEGRES,
      artworkKey = "gradient_chimes",
      layers = mapOf(WIND_CHIMES to 0.78f, BIRDS to 0.40f, LEAVES to 0.08f, WIND to 0.05f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "estudio-calma",
      name = "Estudio en calma",
      subtitle = "Música sin letra",
      description = "Piano instrumental suave y acordes ambientales cálidos con lluvia tenue de fondo para concentrarse sin distracciones.",
      category = SceneCategory.ALEGRES,
      artworkKey = "estudio_calma",
      layers = mapOf(STUDY_PIANO to 0.82f, STUDY_PAD to 0.58f, RAIN to 0.08f),
      isFavorite = false,
      isPreset = true,
    ),
  )
}
