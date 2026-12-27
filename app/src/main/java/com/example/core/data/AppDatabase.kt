package com.example.core.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.core.model.AutomationHistoryEntity
import com.example.core.model.AutomationProfileEntity
import com.example.core.model.CleanupHistoryEntity
import com.example.core.model.ScriptLogEntity
import com.example.core.model.ShellScriptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ShellScriptDao {
    @Query("SELECT * FROM shell_scripts ORDER BY isBuiltIn DESC, updatedAtMs DESC")
    fun observeAll(): Flow<List<ShellScriptEntity>>

    @Query("SELECT COUNT(*) FROM shell_scripts")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(script: ShellScriptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(scripts: List<ShellScriptEntity>)

    @Update
    suspend fun update(script: ShellScriptEntity)

    @Delete
    suspend fun delete(script: ShellScriptEntity)
}

@Dao
interface ScriptLogDao {
    @Query("SELECT * FROM script_logs ORDER BY executedAtMs DESC LIMIT 50")
    fun observeRecent(): Flow<List<ScriptLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ScriptLogEntity)

    @Query("DELETE FROM script_logs")
    suspend fun clearAll()
}

@Dao
interface CleanupHistoryDao {
    @Query("SELECT * FROM cleanup_history ORDER BY cleanedAtMs DESC LIMIT 50")
    fun observeRecent(): Flow<List<CleanupHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CleanupHistoryEntity)

    @Query("DELETE FROM cleanup_history")
    suspend fun clearAll()
}

@Dao
interface AutomationProfileDao {
    @Query("SELECT * FROM automation_profiles ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<AutomationProfileEntity>>

    @Query("SELECT COUNT(*) FROM automation_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: AutomationProfileEntity): Long

    @Update
    suspend fun update(profile: AutomationProfileEntity)

    @Delete
    suspend fun delete(profile: AutomationProfileEntity)

    @Query("UPDATE automation_profiles SET isActive = CASE WHEN id = :activeId THEN 1 ELSE 0 END")
    suspend fun setSingleActive(activeId: Long)

    @Query("UPDATE automation_profiles SET isActive = 0")
    suspend fun deactivateAll()
}

@Dao
interface AutomationHistoryDao {
    @Query("SELECT * FROM automation_history ORDER BY timestampMs DESC LIMIT 50")
    fun observeRecent(): Flow<List<AutomationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: AutomationHistoryEntity)
}

@Database(
    entities = [
        ShellScriptEntity::class,
        ScriptLogEntity::class,
        CleanupHistoryEntity::class,
        AutomationProfileEntity::class,
        AutomationHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun shellScriptDao(): ShellScriptDao
    abstract fun scriptLogDao(): ScriptLogDao
    abstract fun cleanupHistoryDao(): CleanupHistoryDao
    abstract fun automationProfileDao(): AutomationProfileDao
    abstract fun automationHistoryDao(): AutomationHistoryDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "capa_automatico_xts.db"
                ).fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
