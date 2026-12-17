package com.hridoy.presence.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.hridoy.presence.data.model.PresenceDraft
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val details: String,
    val state: String,
    val largeImage: String,
    val smallImage: String,
    val largeImageText: String,
    val smallImageText: String,
    val buttonOneLabel: String,
    val buttonOneUrl: String,
    val buttonTwoLabel: String,
    val buttonTwoUrl: String,
    val startedAtEpochMillis: Long?,
    val endsAtEpochMillis: Long?,
    val activityType: String,
    val updatedAt: Long
) {
    fun toDraft() = PresenceDraft(
        name, details, state, largeImage, smallImage, largeImageText, smallImageText,
        buttonOneLabel, buttonOneUrl, buttonTwoLabel, buttonTwoUrl,
        startedAtEpochMillis, endsAtEpochMillis, activityType
    )
}

@Entity(tableName = "activity_history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val details: String,
    val state: String,
    val occurredAt: Long
)

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey val packageName: String,
    val title: String,
    val platform: String,
    val updatedAt: Long
)

@Dao
interface PresenceDao {
    @Query("SELECT * FROM presets ORDER BY updatedAt DESC")
    fun observePresets(): Flow<List<PresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePreset(preset: PresetEntity)

    @Query("DELETE FROM presets WHERE id = :id")
    suspend fun deletePreset(id: String)

    @Insert
    suspend fun addHistory(entry: HistoryEntity)

    @Query("SELECT * FROM activity_history ORDER BY occurredAt DESC LIMIT 100")
    fun observeHistory(): Flow<List<HistoryEntity>>

    @Query("DELETE FROM activity_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM games ORDER BY title COLLATE NOCASE")
    fun observeGames(): Flow<List<GameEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveGame(game: GameEntity)

    @Query("DELETE FROM games WHERE packageName = :packageName")
    suspend fun deleteGame(packageName: String)
}

@Database(entities = [PresetEntity::class, HistoryEntity::class, GameEntity::class], version = 1, exportSchema = false)
abstract class PresenceDatabase : RoomDatabase() {
    abstract fun presenceDao(): PresenceDao

    companion object {
        @Volatile private var instance: PresenceDatabase? = null

        fun get(context: Context): PresenceDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                PresenceDatabase::class.java,
                "hridoy-presence.db"
            ).build().also { instance = it }
        }
    }
}
