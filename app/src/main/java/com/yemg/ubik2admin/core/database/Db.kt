package com.yemg.ubik2admin.core.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** Caché de respuestas del servidor (NO es fuente de verdad). */
@Entity(tableName = "cache")
data class CacheEntry(@PrimaryKey val cacheKey: String, val json: String, val updatedAt: Long)

/** Cola de operaciones: PENDING → CONFIRMED | REJECTED | CONFLICT. `id` es la clave de idempotencia. */
@Entity(tableName = "pending_ops")
data class PendingOp(
    @PrimaryKey val id: String,
    val kind: String,
    val label: String,
    val method: String,
    val path: String,
    val body: String,
    val status: String,
    val attempts: Int,
    val createdAt: Long,
    val lastError: String?,
)

@Dao
interface AppDao {
    @Query("SELECT * FROM cache WHERE cacheKey = :key") suspend fun cache(key: String): CacheEntry?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putCache(e: CacheEntry)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putOp(op: PendingOp)
    @Query("SELECT * FROM pending_ops WHERE status = 'PENDING' ORDER BY createdAt") suspend fun pending(): List<PendingOp>
    @Query("SELECT * FROM pending_ops WHERE status != 'CONFIRMED' ORDER BY createdAt DESC") fun observeOps(): Flow<List<PendingOp>>
    @Query("DELETE FROM pending_ops WHERE status = 'CONFIRMED'") suspend fun clearConfirmed()
    @Query("DELETE FROM pending_ops WHERE id = :id") suspend fun deleteOp(id: String)
    @Query("DELETE FROM cache") suspend fun clearCache()
    @Query("DELETE FROM pending_ops") suspend fun clearOps()
}

@Database(entities = [CacheEntry::class, PendingOp::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() { abstract fun dao(): AppDao }
