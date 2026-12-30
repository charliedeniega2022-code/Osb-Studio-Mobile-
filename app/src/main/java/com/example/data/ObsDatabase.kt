package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Entity(tableName = "scenes")
data class SceneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sortOrder: Int,
    val backdropType: String,
    val overlayText: String,
    val overlayVisible: Boolean,
    val overlayPosition: String,
    val overlayStyle: String,
    val overlayFontScale: Float = 1.0f
)

@Entity(
    tableName = "sources",
    foreignKeys = [
        ForeignKey(
            entity = SceneEntity::class,
            parentColumns = ["id"],
            childColumns = ["sceneId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sceneId")]
)
data class SourceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sceneId: Long,
    val name: String,
    val type: String,
    val isVisible: Boolean = true,
    val sortOrder: Int = 0,
    val subtitle: String = ""
)

@Entity(tableName = "audio_channels")
data class AudioChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val channelKey: String,
    val name: String,
    val gainPercent: Int = 100,
    val isMuted: Boolean = false,
    val noiseGateEnabled: Boolean = false,
    val monitorEnabled: Boolean = true
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val displayName: String,
    val contentUri: String,
    val sceneName: String,
    val resolutionLabel: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Dao
interface SceneDao {
    @Query("SELECT * FROM scenes ORDER BY sortOrder ASC, id ASC")
    fun observeAllScenes(): Flow<List<SceneEntity>>

    @Query("SELECT * FROM scenes ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllScenesOnce(): List<SceneEntity>

    @Query("SELECT * FROM scenes WHERE id = :id LIMIT 1")
    suspend fun getSceneById(id: Long): SceneEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScene(scene: SceneEntity): Long

    @Update
    suspend fun updateScene(scene: SceneEntity)

    @Query("DELETE FROM scenes WHERE id = :id")
    suspend fun deleteSceneById(id: Long)

    @Query(
        """
        UPDATE scenes
        SET overlayText = :text,
            overlayVisible = :visible,
            overlayPosition = :position,
            overlayStyle = :style,
            overlayFontScale = :fontScale
        WHERE id = :sceneId
        """
    )
    suspend fun updateOverlay(
        sceneId: Long,
        text: String,
        visible: Boolean,
        position: String,
        style: String,
        fontScale: Float
    )
}

@Dao
interface SourceDao {
    @Query("SELECT * FROM sources ORDER BY sceneId ASC, sortOrder ASC, id ASC")
    fun observeAllSources(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM sources WHERE sceneId = :sceneId ORDER BY sortOrder ASC, id ASC")
    suspend fun getSourcesForScene(sceneId: Long): List<SourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSource(source: SourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSources(sources: List<SourceEntity>)

    @Query("UPDATE sources SET isVisible = :isVisible WHERE id = :id")
    suspend fun updateVisibility(id: Long, isVisible: Boolean)

    @Query("DELETE FROM sources WHERE id = :id")
    suspend fun deleteSourceById(id: Long)
}

@Dao
interface AudioChannelDao {
    @Query("SELECT * FROM audio_channels ORDER BY id ASC")
    fun observeAllChannels(): Flow<List<AudioChannelEntity>>

    @Query("SELECT COUNT(*) FROM audio_channels")
    suspend fun countChannels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannels(channels: List<AudioChannelEntity>)

    @Query("UPDATE audio_channels SET gainPercent = :gainPercent WHERE id = :id")
    suspend fun updateGain(id: Long, gainPercent: Int)

    @Query("UPDATE audio_channels SET isMuted = :isMuted WHERE id = :id")
    suspend fun updateMuted(id: Long, isMuted: Boolean)

    @Query("UPDATE audio_channels SET noiseGateEnabled = :enabled WHERE id = :id")
    suspend fun updateNoiseGate(id: Long, enabled: Boolean)

    @Query("UPDATE audio_channels SET monitorEnabled = :enabled WHERE id = :id")
    suspend fun updateMonitorEnabled(id: Long, enabled: Boolean)
}

@Dao
interface RecordingDao {
    @Query("SELECT * FROM recordings ORDER BY createdAtMs DESC, id DESC")
    fun observeAllRecordings(): Flow<List<RecordingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecording(recording: RecordingEntity): Long

    @Delete
    suspend fun deleteRecording(recording: RecordingEntity)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteRecordingById(id: Long)
}

@Database(
    entities = [
        SceneEntity::class,
        SourceEntity::class,
        AudioChannelEntity::class,
        RecordingEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ObsDatabase : RoomDatabase() {
    abstract fun sceneDao(): SceneDao
    abstract fun sourceDao(): SourceDao
    abstract fun audioChannelDao(): AudioChannelDao
    abstract fun recordingDao(): RecordingDao

    companion object {
        @Volatile
        private var INSTANCE: ObsDatabase? = null

        fun getInstance(context: Context): ObsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): ObsDatabase {
            return Room.databaseBuilder(
                appContext,
                ObsDatabase::class.java,
                "obs_studio_mobile.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaultsIfEmpty(getInstance(appContext))
                        }
                    }
                })
                .build()
        }

        suspend fun seedDefaultsIfEmpty(database: ObsDatabase) {
            val sceneDao = database.sceneDao()
            val sourceDao = database.sourceDao()
            val audioDao = database.audioChannelDao()

            if (sceneDao.getAllScenesOnce().isEmpty()) {
                val mainId = sceneDao.insertScene(
                    SceneEntity(
                        name = "Main Scene",
                        sortOrder = 0,
                        backdropType = SceneBackdrop.CAMERA.name,
                        overlayText = "LIVE • Studio Session",
                        overlayVisible = true,
                        overlayPosition = OverlayPosition.BOTTOM_LEFT.name,
                        overlayStyle = OverlayStyle.SOLID.name,
                        overlayFontScale = 1.0f
                    )
                )
                val startingId = sceneDao.insertScene(
                    SceneEntity(
                        name = "Starting Soon",
                        sortOrder = 1,
                        backdropType = SceneBackdrop.STARTING_SOON.name,
                        overlayText = "STARTING SOON",
                        overlayVisible = true,
                        overlayPosition = OverlayPosition.CENTER.name,
                        overlayStyle = OverlayStyle.EMERALD.name,
                        overlayFontScale = 1.35f
                    )
                )
                val brbId = sceneDao.insertScene(
                    SceneEntity(
                        name = "Be Right Back",
                        sortOrder = 2,
                        backdropType = SceneBackdrop.BRB.name,
                        overlayText = "BE RIGHT BACK",
                        overlayVisible = true,
                        overlayPosition = OverlayPosition.CENTER.name,
                        overlayStyle = OverlayStyle.OUTLINE.name,
                        overlayFontScale = 1.25f
                    )
                )
                val endingId = sceneDao.insertScene(
                    SceneEntity(
                        name = "Ending",
                        sortOrder = 3,
                        backdropType = SceneBackdrop.ENDING.name,
                        overlayText = "THANKS FOR WATCHING",
                        overlayVisible = true,
                        overlayPosition = OverlayPosition.CENTER.name,
                        overlayStyle = OverlayStyle.EMERALD.name,
                        overlayFontScale = 1.2f
                    )
                )

                sourceDao.insertSources(
                    listOf(
                        SourceEntity(
                            sceneId = mainId,
                            name = "Primary Camera",
                            type = SourceType.CAMERA.name,
                            isVisible = true,
                            sortOrder = 0,
                            subtitle = "CameraX live feed"
                        ),
                        SourceEntity(
                            sceneId = mainId,
                            name = "Microphone",
                            type = SourceType.MICROPHONE.name,
                            isVisible = true,
                            sortOrder = 1,
                            subtitle = "AudioRecord + VideoCapture"
                        ),
                        SourceEntity(
                            sceneId = mainId,
                            name = "Lower Third",
                            type = SourceType.TEXT_OVERLAY.name,
                            isVisible = true,
                            sortOrder = 2,
                            subtitle = "Editable overlay layer"
                        ),
                        SourceEntity(
                            sceneId = startingId,
                            name = "Emerald Wave Plate",
                            type = SourceType.BACKDROP_IMAGE.name,
                            isVisible = true,
                            sortOrder = 0,
                            subtitle = "16:9 studio background"
                        ),
                        SourceEntity(
                            sceneId = startingId,
                            name = "Title Overlay",
                            type = SourceType.TEXT_OVERLAY.name,
                            isVisible = true,
                            sortOrder = 1,
                            subtitle = "Centered headline"
                        ),
                        SourceEntity(
                            sceneId = brbId,
                            name = "Standby Radar Plate",
                            type = SourceType.BACKDROP_IMAGE.name,
                            isVisible = true,
                            sortOrder = 0,
                            subtitle = "16:9 intermission slate"
                        ),
                        SourceEntity(
                            sceneId = brbId,
                            name = "Status Banner",
                            type = SourceType.TEXT_OVERLAY.name,
                            isVisible = true,
                            sortOrder = 1,
                            subtitle = "Centered outline badge"
                        ),
                        SourceEntity(
                            sceneId = endingId,
                            name = "Outro Horizon Plate",
                            type = SourceType.BACKDROP_IMAGE.name,
                            isVisible = true,
                            sortOrder = 0,
                            subtitle = "16:9 wrap-up plate"
                        ),
                        SourceEntity(
                            sceneId = endingId,
                            name = "Sign-off Overlay",
                            type = SourceType.TEXT_OVERLAY.name,
                            isVisible = true,
                            sortOrder = 1,
                            subtitle = "Centered emerald badge"
                        )
                    )
                )
            }

            if (audioDao.countChannels() == 0) {
                audioDao.insertChannels(
                    listOf(
                        AudioChannelEntity(
                            channelKey = "mic",
                            name = "Microphone",
                            gainPercent = 100,
                            isMuted = false,
                            noiseGateEnabled = true,
                            monitorEnabled = true
                        ),
                        AudioChannelEntity(
                            channelKey = "device",
                            name = "Device Audio",
                            gainPercent = 85,
                            isMuted = true,
                            noiseGateEnabled = false,
                            monitorEnabled = false
                        )
                    )
                )
            }
        }
    }
}
