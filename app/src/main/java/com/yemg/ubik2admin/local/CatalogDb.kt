package com.yemg.ubik2admin.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** Base de datos propia del catálogo local. NO toca AppDatabase ni su cola (wipe() no la borra). */
@Entity(tableName = "l_products")
data class LProduct(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double,
    val stock: Int,
    val category: String?,
    val active: Boolean,
    val version: Int,
    val updatedAt: Long
) {
    /** Visible en catálogo público: activo y con existencia > 0. */
    val visible: Boolean get() = active && stock > 0
}

@Entity(tableName = "l_categories")
data class LCategory(@PrimaryKey val name: String)

/** Cola persistente. Sin servidor, las operaciones se acumulan en PENDING y no se borran. */
@Entity(tableName = "l_ops")
data class LOp(
    @PrimaryKey val id: String,
    val productId: String,
    val type: String,
    val payload: String,
    val createdAt: Long,
    val status: String = "PENDING",
    val attempts: Int = 0,
    val lastError: String? = null
)

object OpType {
    const val CREATE = "CREATE"; const val EDIT = "EDIT"; const val STOCK = "STOCK"; const val PRICE = "PRICE"
    const val ACTIVATE = "ACTIVATE"; const val DEACTIVATE = "DEACTIVATE"; const val CATEGORY = "CATEGORY"
}

@Dao
interface LDao {
    @Query("SELECT * FROM l_products ORDER BY name COLLATE NOCASE") fun observeProducts(): Flow<List<LProduct>>
    @Query("SELECT * FROM l_products") suspend fun allProducts(): List<LProduct>
    @Query("SELECT * FROM l_products WHERE id = :id") suspend fun product(id: String): LProduct?
    @Query("SELECT * FROM l_products WHERE category = :c") suspend fun byCategory(c: String): List<LProduct>
    @Upsert suspend fun upsert(p: LProduct)

    @Query("SELECT * FROM l_categories ORDER BY name COLLATE NOCASE") fun observeCategories(): Flow<List<LCategory>>
    @Query("SELECT * FROM l_categories") suspend fun allCategories(): List<LCategory>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertCategory(c: LCategory)
    @Query("DELETE FROM l_categories WHERE name = :n") suspend fun deleteCategory(n: String)

    @Insert suspend fun insertOp(op: LOp)
    @Update suspend fun updateOp(op: LOp)
    @Query("DELETE FROM l_ops WHERE id = :id") suspend fun deleteOp(id: String)
    @Query("SELECT * FROM l_ops WHERE status = 'PENDING' ORDER BY createdAt, rowid") suspend fun pendingOps(): List<LOp>
    @Query("SELECT COUNT(*) FROM l_ops WHERE status = 'PENDING'") fun observePending(): Flow<Int>
    @Query("SELECT COUNT(*) FROM l_ops WHERE status = 'FAILED'") fun observeFailed(): Flow<Int>
    @Query("SELECT COUNT(*) FROM l_ops WHERE productId = :pid AND status = 'PENDING'") suspend fun pendingFor(pid: String): Int
}

@Database(entities = [LProduct::class, LCategory::class, LOp::class], version = 1, exportSchema = false)
abstract class CatalogDb : RoomDatabase() { abstract fun dao(): LDao }
