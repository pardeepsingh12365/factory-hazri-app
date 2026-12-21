package com.example.data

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
import kotlinx.coroutines.flow.map

@Entity(tableName = "app_state")
data class AppStateEntity(
    @PrimaryKey val id: Int = 1,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface AppStateDao {
    @Query("SELECT * FROM app_state WHERE id = 1")
    fun observeState(): Flow<AppStateEntity?>

    @Query("SELECT * FROM app_state WHERE id = 1")
    suspend fun getStateOnce(): AppStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(entity: AppStateEntity)
}

@Database(entities = [AppStateEntity::class], version = 1, exportSchema = false)
abstract class FactoryHazriDatabase : RoomDatabase() {
    abstract fun appStateDao(): AppStateDao

    companion object {
        @Volatile
        private var INSTANCE: FactoryHazriDatabase? = null

        fun getInstance(context: Context): FactoryHazriDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FactoryHazriDatabase::class.java,
                    "factory_hazri_pk.db"
                ).build().also { INSTANCE = it }
            }
    }
}

class FactoryHazriRepository(private val dao: AppStateDao) {

    fun observePersistedState(): Flow<PersistedAppState?> =
        dao.observeState().map { entity ->
            entity?.let { StateJsonCodec.decodeState(it.payloadJson) }
        }

    suspend fun loadOrSeed(): PersistedAppState {
        val existing = dao.getStateOnce()
        if (existing != null) {
            return StateJsonCodec.decodeState(existing.payloadJson)
        }
        val initial = PersistedAppState()
        saveState(initial)
        return initial
    }

    suspend fun saveState(state: PersistedAppState) {
        dao.upsertState(
            AppStateEntity(
                id = 1,
                payloadJson = StateJsonCodec.encodeState(state),
                updatedAt = System.currentTimeMillis()
            )
        )
    }
}
