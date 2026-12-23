package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.LayerCodec
import com.example.model.SceneCategory
import com.example.model.SleepScene
import com.example.model.SoundCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

@Entity(
  tableName = "sleep_scenes",
  indices = [Index(value = ["sceneKey"], unique = true)],
)
data class SceneEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val sceneKey: String,
  val name: String,
  val subtitle: String,
  val description: String,
  val categoryId: String,
  val artworkKey: String,
  val layersEncoded: String,
  val isFavorite: Boolean,
  val isPreset: Boolean,
  val createdAt: Long,
) {
  fun toDomain(): SleepScene = SleepScene(
    id = id,
    sceneKey = sceneKey,
    name = name,
    subtitle = subtitle,
    description = description,
    category = SceneCategory.fromId(categoryId),
    artworkKey = artworkKey,
    layers = LayerCodec.decode(layersEncoded),
    isFavorite = isFavorite,
    isPreset = isPreset,
    createdAt = createdAt,
  )

  companion object {
    fun fromDomain(scene: SleepScene): SceneEntity = SceneEntity(
      id = scene.id,
      sceneKey = scene.sceneKey,
      name = scene.name,
      subtitle = scene.subtitle,
      description = scene.description,
      categoryId = scene.category.id,
      artworkKey = scene.artworkKey,
      layersEncoded = LayerCodec.encode(scene.layers),
      isFavorite = scene.isFavorite,
      isPreset = scene.isPreset,
      createdAt = scene.createdAt,
    )
  }
}

@Dao
interface SceneDao {
  @Query("SELECT * FROM sleep_scenes ORDER BY isPreset DESC, createdAt DESC")
  fun observeAllScenes(): Flow<List<SceneEntity>>

  @Query("SELECT * FROM sleep_scenes WHERE isFavorite = 1 ORDER BY isPreset DESC, createdAt DESC")
  fun observeFavoriteScenes(): Flow<List<SceneEntity>>

  @Query("SELECT * FROM sleep_scenes")
  suspend fun getAllOnce(): List<SceneEntity>

  @Query("SELECT sceneKey FROM sleep_scenes")
  suspend fun getAllSceneKeys(): List<String>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertScene(scene: SceneEntity): Long

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertMissing(scenes: List<SceneEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(scenes: List<SceneEntity>)

  @Update
  suspend fun updateScene(scene: SceneEntity)

  @Query("UPDATE sleep_scenes SET isFavorite = :favorite WHERE id = :sceneId")
  suspend fun setFavorite(sceneId: Long, favorite: Boolean)

  @Query("UPDATE sleep_scenes SET isFavorite = :favorite WHERE sceneKey = :sceneKey")
  suspend fun setFavoriteByKey(sceneKey: String, favorite: Boolean)

  @Query("DELETE FROM sleep_scenes WHERE id = :sceneId")
  suspend fun deleteById(sceneId: Long)

  @Query("DELETE FROM sleep_scenes WHERE id = :sceneId AND isPreset = 0")
  suspend fun deleteCustomScene(sceneId: Long)

  @Query("DELETE FROM sleep_scenes WHERE isPreset = 0")
  suspend fun deleteAllCustomScenes()
}

@Database(entities = [SceneEntity::class], version = 3, exportSchema = false)
abstract class SerenaDatabase : RoomDatabase() {
  abstract fun sceneDao(): SceneDao

  companion object {
    @Volatile private var instance: SerenaDatabase? = null

    /**
     * Removes any duplicate rows created by the earlier onCreate/ensureSeeded race
     * (preserving favorite rows and custom scenes) and adds a unique index on sceneKey.
     */
    private val MIGRATION_2_3 = object : Migration(2, 3) {
      override fun migrate(db: SupportSQLiteDatabase) {
        // Keep the best row per sceneKey: favorited first, then lowest id.
        db.execSQL(
          """
          UPDATE sleep_scenes
          SET isFavorite = 1
          WHERE sceneKey IN (
            SELECT DISTINCT sceneKey FROM sleep_scenes WHERE isFavorite = 1
          )
          """.trimIndent()
        )
        db.execSQL(
          """
          DELETE FROM sleep_scenes
          WHERE id NOT IN (
            SELECT MIN(id) FROM sleep_scenes GROUP BY sceneKey
          )
          """.trimIndent()
        )
        db.execSQL(
          "CREATE UNIQUE INDEX IF NOT EXISTS index_sleep_scenes_sceneKey ON sleep_scenes(sceneKey)"
        )
      }
    }

    fun getInstance(context: Context): SerenaDatabase {
      return instance ?: synchronized(this) {
        instance ?: buildDatabase(context.applicationContext).also { instance = it }
      }
    }

    private fun buildDatabase(context: Context): SerenaDatabase {
      return Room.databaseBuilder(context, SerenaDatabase::class.java, "serena_sleep.db")
        .addMigrations(MIGRATION_2_3)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
    }
  }
}

class SceneRepository(private val sceneDao: SceneDao) {
  private val seedMutex = Mutex()

  val allScenes: Flow<List<SleepScene>> = sceneDao.observeAllScenes().map { list ->
    list.distinctBy { it.sceneKey }.map { it.toDomain() }
  }

  val favoriteScenes: Flow<List<SleepScene>> = sceneDao.observeFavoriteScenes().map { list ->
    list.distinctBy { it.sceneKey }.map { it.toDomain() }
  }

  suspend fun getAllOnce(): List<SleepScene> =
    sceneDao.getAllOnce().distinctBy { it.sceneKey }.map { it.toDomain() }

  suspend fun ensureSeeded() {
    seedMutex.withLock {
      // Defensive cleanup in case duplicates exist from an earlier install.
      val existing = sceneDao.getAllOnce()
      val grouped = existing.groupBy { it.sceneKey }
      grouped.forEach { (key, rows) ->
        if (rows.size > 1) {
          val anyFav = rows.any { it.isFavorite }
          val keeper = rows.firstOrNull { it.isFavorite } ?: rows.minBy { it.id }
          if (anyFav && !keeper.isFavorite) {
            sceneDao.setFavoriteByKey(key, true)
          }
          rows.filter { it.id != keeper.id }.forEach { dup ->
            sceneDao.deleteById(dup.id)
          }
        }
      }

      val existingByKey = grouped.mapValues { it.value.first() }
      val presetKeys = SoundCatalog.presetScenes.map { it.sceneKey }.toSet()
      // Remove retired built-in presets while preserving all user-created custom scenes
      existingByKey.values
        .filter { it.isPreset && it.sceneKey !in presetKeys }
        .forEach { retired -> sceneDao.deleteById(retired.id) }

      val existingKeys = existingByKey.keys
      val missing = SoundCatalog.presetScenes.filter { it.sceneKey !in existingKeys }
      if (missing.isNotEmpty()) {
        val baseTime = System.currentTimeMillis()
        sceneDao.insertMissing(
          missing.mapIndexed { idx, scene ->
            SceneEntity.fromDomain(scene.copy(createdAt = baseTime - idx * 1000L))
          }
        )
      }
      // Keep built-in preset copy, categories, and layers synced when updated in catalog (preserves isFavorite)
      SoundCatalog.presetScenes.forEach { preset ->
        val current = existingByKey[preset.sceneKey]
        val encodedLayers = LayerCodec.encode(preset.layers)
        if (
          current != null &&
          current.isPreset &&
          (current.categoryId != preset.category.id ||
            current.description != preset.description ||
            current.subtitle != preset.subtitle ||
            current.name != preset.name ||
            current.artworkKey != preset.artworkKey ||
            (current.sceneKey == "bosque-nocturno" && current.layersEncoded != encodedLayers) ||
            (current.sceneKey == "atardecer-campo" && current.layersEncoded != encodedLayers))
        ) {
          sceneDao.updateScene(
            current.copy(
              name = preset.name,
              subtitle = preset.subtitle,
              description = preset.description,
              categoryId = preset.category.id,
              artworkKey = preset.artworkKey,
              layersEncoded = if (current.sceneKey == "bosque-nocturno" || current.sceneKey == "atardecer-campo") encodedLayers else current.layersEncoded,
            )
          )
        }
      }
    }
  }

  suspend fun saveCustomScene(
    name: String,
    subtitle: String,
    artworkKey: String,
    layers: Map<String, Float>,
    isFavorite: Boolean = true,
  ): SleepScene {
    val scene = SleepScene(
      sceneKey = "custom-${UUID.randomUUID()}",
      name = name.trim(),
      subtitle = subtitle.trim().ifEmpty { "Mezcla personalizada" },
      description = "Escena creada a partir de tu mezcla personalizada de sonidos naturales.",
      category = SceneCategory.PERSONALIZADA,
      artworkKey = artworkKey,
      layers = layers,
      isFavorite = isFavorite,
      isPreset = false,
      createdAt = System.currentTimeMillis(),
    )
    val id = sceneDao.insertScene(SceneEntity.fromDomain(scene))
    return scene.copy(id = id)
  }

  suspend fun updateScene(scene: SleepScene) {
    sceneDao.updateScene(SceneEntity.fromDomain(scene))
  }

  suspend fun toggleFavoriteByKey(sceneKey: String, currentlyFavorite: Boolean) {
    sceneDao.setFavoriteByKey(sceneKey, !currentlyFavorite)
  }

  suspend fun deleteCustomScene(sceneId: Long) {
    sceneDao.deleteCustomScene(sceneId)
  }

  suspend fun restoreBackup(favoriteKeys: List<String>, customScenes: List<SleepScene>) {
    ensureSeeded()
    sceneDao.deleteAllCustomScenes()
    val presetKeys = SoundCatalog.presetScenes.map { it.sceneKey }.toSet()
    val uniqueCustom = customScenes
      .distinctBy { it.sceneKey }
      .filter { it.sceneKey !in presetKeys }
    if (uniqueCustom.isNotEmpty()) {
      sceneDao.insertMissing(uniqueCustom.map { SceneEntity.fromDomain(it.copy(id = 0L, isPreset = false)) })
    }
    val favSet = favoriteKeys.toSet()
    sceneDao.getAllOnce().forEach { entity ->
      val shouldFav = entity.sceneKey in favSet
      if (entity.isFavorite != shouldFav) {
        sceneDao.setFavoriteByKey(entity.sceneKey, shouldFav)
      }
    }
  }
}
