package com.lisus.scannerinventario.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "lecturas")
data class Lectura(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val codigo: String,
    val formato: String,
    val capturadoEn: String,
    val sincronizada: Boolean = false
)

@Dao
interface LecturaDao {

    @Insert
    suspend fun insertar(lectura: Lectura): Long

    @Query("SELECT * FROM lecturas ORDER BY id DESC")
    fun observarTodas(): Flow<List<Lectura>>

    @Query("SELECT * FROM lecturas WHERE sincronizada = 0 ORDER BY id ASC LIMIT :limite")
    suspend fun pendientes(limite: Int = 100): List<Lectura>

    @Query("UPDATE lecturas SET sincronizada = 1 WHERE codigo IN (:codigos) AND sincronizada = 0")
    suspend fun marcarSincronizadas(codigos: List<String>): Int

    @Query("SELECT COUNT(*) FROM lecturas WHERE sincronizada = 0")
    fun contarPendientes(): Flow<Int>
}

@Database(entities = [Lectura::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lecturaDao(): LecturaDao
}

// --- Modelos de transporte ---

data class LecturaDto(
    val codigo: String,
    val formato: String,
    val capturado_en: String
)

data class LoteRequest(
    val dispositivo_id: String,
    val lecturas: List<LecturaDto>
)

data class LoteResponse(
    val aceptadas: List<String> = emptyList(),
    val rechazadas: List<String> = emptyList()
)
