package com.bekacodes.fitnect.data.local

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
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val planTitle: String,
    val durationSeconds: Int,
    val avgBpm: Int,
    val peakBpm: Int,
    val caloriesKcal: Int,
    val syncedToHealthConnect: Boolean = true,
    val completedAtMs: Long = System.currentTimeMillis()
)

@Dao
interface FitNectDao {
    @Query("SELECT COUNT(*) FROM workout_sessions WHERE syncedToHealthConnect = 1")
    fun observeSyncedSessionsCount(): Flow<Int>

    @Query("SELECT * FROM workout_sessions ORDER BY completedAtMs DESC LIMIT 20")
    fun observeRecentSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkoutSessionEntity)
}

@Database(
    entities = [WorkoutSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FitNectDatabase : RoomDatabase() {
    abstract fun dao(): FitNectDao

    companion object {
        @Volatile
        private var INSTANCE: FitNectDatabase? = null

        fun getInstance(context: Context): FitNectDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    FitNectDatabase::class.java,
                    "fitnect_workouts.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}