package com.yemg.ubik2admin.local

import android.content.Context
import androidx.room.Room

/** Preferencias no sensibles (nombre del negocio, moneda, interruptor de envío). */
class LocalPrefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("catalog_local_prefs", Context.MODE_PRIVATE)
    var businessName: String
        get() = p.getString("business", "Mi negocio") ?: "Mi negocio"
        set(v) = p.edit().putString("business", v.trim().ifBlank { "Mi negocio" }).apply()
    var currency: String
        get() = p.getString("currency", "CUP") ?: "CUP"
        set(v) = p.edit().putString("currency", v.trim().uppercase().ifBlank { "CUP" }).apply()
    /** APAGADO por defecto: no existe servidor configurado. */
    var syncEnabled: Boolean
        get() = p.getBoolean("syncEnabled", false)
        set(v) = p.edit().putBoolean("syncEnabled", v).apply()
}

enum class PushResult { OK, RETRY, REJECTED }
interface SyncTarget { suspend fun push(op: LOp): PushResult }

/**
 * Interruptor de envío. Con syncEnabled=false o sin destino, NO se envía nada y la cola solo acumula.
 * Si algún día hay un destino, se implementa SyncTarget y se llama drain().
 */
class SyncGate(private val dao: LDao, private val prefs: LocalPrefs) {
    suspend fun drain(target: SyncTarget?) {
        if (!prefs.syncEnabled || target == null) return
        for (op in dao.pendingOps()) {
            when (target.push(op)) {
                PushResult.OK -> dao.deleteOp(op.id)
                PushResult.RETRY -> { dao.updateOp(op.copy(attempts = op.attempts + 1)); return }
                PushResult.REJECTED -> dao.updateOp(op.copy(status = "FAILED", attempts = op.attempts + 1))
            }
        }
    }
}

/** Contenedor singleton; no requiere tocar AppContainer. */
class LocalCatalog private constructor(ctx: Context) {
    private val db = Room.databaseBuilder(ctx, CatalogDb::class.java, "catalog_local.db").build()
    val prefs = LocalPrefs(ctx)
    val repo = LocalCatalogRepository(db)
    val gate = SyncGate(db.dao(), prefs)

    companion object {
        @Volatile private var inst: LocalCatalog? = null
        fun get(ctx: Context): LocalCatalog =
            inst ?: synchronized(this) { inst ?: LocalCatalog(ctx.applicationContext).also { inst = it } }
    }
}
