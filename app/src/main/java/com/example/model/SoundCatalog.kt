package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

object SoundCatalog {
  // 30 sound IDs (WebApp + instrumental strings/woodwind + pine wind + public-domain classic harmonies)
  const val PINE_WIND = "pine_wind"
  const val CLASSIC_NOCTURNE = "classic_nocturne"
  const val CELTIC_LUTE = "celtic_lute"
  const val VIOLIN = "violin"
  const val HARP = "harp"
  const val CELLO = "cello"
  const val FLUTE = "flute"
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
    NatureSound(CLASSIC_NOCTURNE, "Nocturno clásico", "Piano sereno inspirado en armonías barrocas de dominio público.", SoundCategory.INSTRUMENTAL, 0.54f),
    NatureSound(CELTIC_LUTE, "Laúd celta", "Arpegios suaves de cuerda pulsada con aire tradicional y libre.", SoundCategory.INSTRUMENTAL, 0.52f),
    NatureSound(VIOLIN, "Violines suaves", "Cuerdas cálidas con legato lento y vibrato sutil.", SoundCategory.INSTRUMENTAL, 0.56f),
    NatureSound(HARP, "Arpa tranquila", "Arpegios cristalinos de arpa en escala pentatónica.", SoundCategory.INSTRUMENTAL, 0.54f),
    NatureSound(CELLO, "Violonchelo", "Notas graves y aterciopeladas que abrazan el ambiente.", SoundCategory.INSTRUMENTAL, 0.50f),
    NatureSound(FLUTE, "Flauta de madera", "Melodía aérea y pausada entre la brisa.", SoundCategory.INSTRUMENTAL, 0.44f),
    NatureSound(STUDY_PIANO, "Piano suave", "Acordes instrumentales lentos para estudiar o leer.", SoundCategory.INSTRUMENTAL, 0.56f),
    NatureSound(STUDY_PAD, "Acordes suaves", "Fondo musical cálido y continuo para concentrarse.", SoundCategory.INSTRUMENTAL, 0.42f),
    NatureSound(BIRDS, "Pájaros", "Trinos espaciados de jardín al amanecer.", SoundCategory.ALEGRES, 0.45f),
    NatureSound(WATERFALL, "Cataratas", "Caída fresca de agua con bruma constante.", SoundCategory.AGUA, 0.58f),
    NatureSound(PLAYGROUND, "Patio de escuela", "Murmullo lejano y alegre de tarde en el parque.", SoundCategory.ALEGRES, 0.46f),
    NatureSound(WIND_CHIMES, "Campanas viento", "Notas luminosas mecidas por la brisa.", SoundCategory.ALEGRES, 0.36f),
    NatureSound(RADIO_STATIC, "Estática de radio", "Sintonía AM/FM suave para enmascarar tinnitus.", SoundCategory.ENMASCARAR, 0.45f),
    NatureSound(WHITE_NOISE, "Ruido blanco", "Espectro plano que cubre pitidos y sobresaltos.", SoundCategory.ENMASCARAR, 0.35f),
    NatureSound(PINK_NOISE, "Ruido rosa", "Cálido y equilibrado para descansar toda la noche.", SoundCategory.ENMASCARAR, 0.50f),
    NatureSound(VIOLET_NOISE, "Ruido violeta", "Tonos agudos para disimular zumbidos altos.", SoundCategory.ENMASCARAR, 0.28f),
    NatureSound(BROWN_NOISE, "Ruido marrón", "Manto grave continuo que amortigua ruidos profundos.", SoundCategory.ENMASCARAR, 0.45f),
    NatureSound(FAN, "Ventilador", "Flujo constante de aire tibio sin cortes.", SoundCategory.ENMASCARAR, 0.52f),
    NatureSound(WAVES, "Olas suaves", "Vaivén pausado sobre arena tranquila.", SoundCategory.AGUA, 0.65f),
    NatureSound(NIGHT_SEA, "Marea nocturna", "Oleaje profundo y aire marino calmo.", SoundCategory.AGUA, 0.55f),
    NatureSound(RAIN, "Lluvia fina", "Gotas constantes sobre hojas y cristal.", SoundCategory.AGUA, 0.65f),
    NatureSound(STREAM, "Arroyo", "Agua clara corriendo entre piedras húmedas.", SoundCategory.AGUA, 0.55f),
    NatureSound(THUNDER, "Truenos lejanos", "Retumbo grave y distante en intervalos lentos.", SoundCategory.AGUA, 0.40f),
    NatureSound(PINE_WIND, "Viento en pinos", "Silbido suave y etéreo cruzando agujas de pino.", SoundCategory.TIERRA, 0.42f),
    NatureSound(WIND, "Brisa en ramas", "Aire tibio moviendo copas y ramas en el campo.", SoundCategory.TIERRA, 0.34f),
    NatureSound(LEAVES, "Hojas y pasto", "Susurro delicado de follaje al caer la tarde.", SoundCategory.TIERRA, 0.32f),
    NatureSound(FIRE, "Fogata", "Calor sereno con chasquidos discretos.", SoundCategory.TIERRA, 0.48f),
    NatureSound(CRICKETS, "Grillos", "Coro rítmico de una noche templada.", SoundCategory.NOCHE, 0.35f),
    NatureSound(CICADAS, "Tarde de campo", "Zumbido cálido propio de la hora dorada.", SoundCategory.NOCHE, 0.28f),
    NatureSound(OWL, "Búho lejano", "Llamado suave y espaciado en la penumbra.", SoundCategory.NOCHE, 0.25f),
  )

  fun findById(id: String): NatureSound? = allSounds.find { it.id == id }

  val artworkPickerKeys = listOf(
    "noctilucas",
    "violines_lluvia",
    "arpa_bosque",
    "nocturno_cuerdas",
    "atardecer_playa",
    "cabana_lluvia",
    "arroyo_montana",
    "cataratas",
    "estudio_calma",
  )

  @DrawableRes
  fun artworkResOrNull(key: String): Int? = when (key) {
    "noctilucas" -> R.drawable.img_scene_noctilucas
    "violines_lluvia" -> R.drawable.img_scene_violines_lluvia_1797975922000
    "arpa_bosque" -> R.drawable.img_scene_arpa_bosque_1797975923235
    "nocturno_cuerdas" -> R.drawable.img_scene_nocturno_cuerdas_1797975923425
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
      description = "Algas azules bajo la vía láctea y marea en calma.",
      category = SceneCategory.COSTA,
      artworkKey = "noctilucas",
      layers = mapOf(WAVES to 0.54f, NIGHT_SEA to 0.48f, WIND to 0.12f, CRICKETS to 0.26f),
      isFavorite = true,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "conservatorio-lluvia",
      name = "Violines bajo la lluvia",
      subtitle = "Salón de cuerdas y cristal",
      description = "Cuerdas cálidas junto al murmullo de lluvia tras el cristal.",
      category = SceneCategory.INSTRUMENTAL,
      artworkKey = "violines_lluvia",
      layers = mapOf(VIOLIN to 0.62f, CELLO to 0.48f, RAIN to 0.34f, FIRE to 0.16f),
      isFavorite = true,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "canon-nocturno",
      name = "Nocturno clásico",
      subtitle = "Armonías de dominio público",
      description = "Piano y cuerdas en un canon lento bajo pinos nocturnos.",
      category = SceneCategory.INSTRUMENTAL,
      artworkKey = "estudio_calma",
      layers = mapOf(CLASSIC_NOCTURNE to 0.68f, VIOLIN to 0.36f, CELLO to 0.32f, PINE_WIND to 0.22f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "claro-arpa",
      name = "Arpa en el bosque claro",
      subtitle = "Cuerdas y arroyo",
      description = "Arpegios de arpa y flauta junto a un arroyo cristalino.",
      category = SceneCategory.INSTRUMENTAL,
      artworkKey = "arpa_bosque",
      layers = mapOf(HARP to 0.64f, FLUTE to 0.40f, STREAM to 0.28f, BIRDS to 0.20f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "orquesta-nocturna",
      name = "Nocturno de cuerdas",
      subtitle = "Violines, arpa y mar",
      description = "Terraza iluminada por faroles frente al vaivén del mar.",
      category = SceneCategory.INSTRUMENTAL,
      artworkKey = "nocturno_cuerdas",
      layers = mapOf(VIOLIN to 0.52f, HARP to 0.48f, CELLO to 0.44f, NIGHT_SEA to 0.22f, CRICKETS to 0.15f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "atardecer-playa",
      name = "Atardecer en la playa",
      subtitle = "Horizonte en calma",
      description = "Última luz sobre la arena húmeda y oleaje constante.",
      category = SceneCategory.COSTA,
      artworkKey = "atardecer_playa",
      layers = mapOf(WAVES to 0.62f, WIND to 0.10f, BROWN_NOISE to 0.10f),
      isFavorite = true,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "atardecer-campo",
      name = "Atardecer en el campo",
      subtitle = "Pradera y silencio",
      description = "Ramas y pasto al viento con grillos de la hora dorada.",
      category = SceneCategory.CAMPO,
      artworkKey = "atardecer_campo",
      layers = mapOf(LEAVES to 0.34f, WIND to 0.26f, CRICKETS to 0.44f, CICADAS to 0.22f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "cabana-lluvia",
      name = "Lluvia en la cabaña",
      subtitle = "Refugio y chimenea",
      description = "Gotas en el cristal al calor sereno del fuego.",
      category = SceneCategory.BOSQUE,
      artworkKey = "cabana_lluvia",
      layers = mapOf(RAIN to 0.58f, FIRE to 0.56f, THUNDER to 0.30f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "bosque-nocturno",
      name = "Bosque nocturno",
      subtitle = "Pinos y luna",
      description = "Silbido suave entre pinos, hojas y un búho distante.",
      category = SceneCategory.BOSQUE,
      artworkKey = "bosque_nocturno",
      layers = mapOf(PINE_WIND to 0.42f, LEAVES to 0.24f, CRICKETS to 0.38f, OWL to 0.40f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "arroyo-montana",
      name = "Arroyo en la montaña",
      subtitle = "Agua y musgo",
      description = "Corriente fresca sobre piedras en la hora azul.",
      category = SceneCategory.BOSQUE,
      artworkKey = "arroyo_montana",
      layers = mapOf(STREAM to 0.68f, LEAVES to 0.16f, WIND to 0.12f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "tormenta-lejana",
      name = "Tormenta lejana",
      subtitle = "Lluvia envolvente",
      description = "Chubasco continuo con truenos suaves en el horizonte.",
      category = SceneCategory.COSTA,
      artworkKey = "gradient_storm",
      layers = mapOf(RAIN to 0.64f, THUNDER to 0.56f, WIND to 0.14f, BROWN_NOISE to 0.12f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "noche-serena",
      name = "Noche serena",
      subtitle = "Descanso profundo",
      description = "Manto grave de calma con grillos bajos y brisa suave.",
      category = SceneCategory.CAMPO,
      artworkKey = "gradient_night",
      layers = mapOf(BROWN_NOISE to 0.42f, CRICKETS to 0.30f, WIND to 0.12f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "radio-nocturna",
      name = "Radio nocturna",
      subtitle = "Enmascarar tinnitus",
      description = "Estática tibia que abraza y suaviza pitidos nocturnos.",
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
      description = "Ruido rosa, violeta y aire suave para silenciar zumbidos.",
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
      description = "Ramas en flor al alba con cantos delicados.",
      category = SceneCategory.ALEGRES,
      artworkKey = "manana_pajaros",
      layers = mapOf(BIRDS to 0.82f, LEAVES to 0.14f, WIND to 0.08f, STREAM to 0.14f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "cataratas-serenas",
      name = "Cataratas serenas",
      subtitle = "Fuerza y frescura",
      description = "Agua clara cayendo entre helechos y bruma ligera.",
      category = SceneCategory.ALEGRES,
      artworkKey = "cataratas",
      layers = mapOf(WATERFALL to 0.72f, BIRDS to 0.42f, WIND to 0.06f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "patio-escuela",
      name = "Patio de escuela",
      subtitle = "Recuerdo de tarde",
      description = "Murmullo alegre y lejano bajo los árboles tibios.",
      category = SceneCategory.ALEGRES,
      artworkKey = "gradient_playground",
      layers = mapOf(PLAYGROUND to 0.88f, BIRDS to 0.34f, LEAVES to 0.12f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "jardin-campanas",
      name = "Jardín con campanas",
      subtitle = "Brisa luminosa",
      description = "Campanas pentatónicas suspendidas entre trinos y hojas.",
      category = SceneCategory.ALEGRES,
      artworkKey = "gradient_chimes",
      layers = mapOf(WIND_CHIMES to 0.78f, BIRDS to 0.40f, LEAVES to 0.14f, WIND to 0.08f),
      isFavorite = false,
      isPreset = true,
    ),
    SleepScene(
      sceneKey = "estudio-calma",
      name = "Estudio en calma",
      subtitle = "Música sin letra",
      description = "Piano suave y lluvia tenue para leer o concentrarse.",
      category = SceneCategory.INSTRUMENTAL,
      artworkKey = "estudio_calma",
      layers = mapOf(STUDY_PIANO to 0.82f, STUDY_PAD to 0.58f, RAIN to 0.08f),
      isFavorite = false,
      isPreset = true,
    ),
  )
}
