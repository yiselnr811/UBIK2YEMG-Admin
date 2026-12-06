package com.yemg.ubik2admin.data

import com.yemg.ubik2admin.core.common.AppJson
import com.yemg.ubik2admin.core.common.asObj
import com.yemg.ubik2admin.core.common.str
import com.yemg.ubik2admin.core.database.AppDao
import com.yemg.ubik2admin.core.database.CacheEntry
import com.yemg.ubik2admin.core.database.PendingOp
import com.yemg.ubik2admin.core.datastore.Prefs
import com.yemg.ubik2admin.core.network.ApiResult
import com.yemg.ubik2admin.core.network.ApiRoutes
import com.yemg.ubik2admin.core.network.SessionManager
import com.yemg.ubik2admin.core.network.UbikApi
import com.yemg.ubik2admin.core.network.call
import com.yemg.ubik2admin.core.sync.SyncManager
import com.yemg.ubik2admin.domain.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID

data class Loaded(val root: JsonElement?, val fromCache: Boolean, val lastSync: Long?, val error: String?)

sealed interface Mutation {
    data object Confirmed : Mutation
    data object Queued : Mutation
    data class Rejected(val msg: String) : Mutation
}

fun Mutation.text() = when (this) {
    Mutation.Confirmed -> "Confirmado por el servidor"
    Mutation.Queued -> "Pendiente de confirmación del servidor"
    is Mutation.Rejected -> "Rechazado: $msg"
}

class Repository(
    private val api: UbikApi,
    private val dao: AppDao,
    private val sync: SyncManager,
    private val prefs: Prefs,
    private val session: SessionManager,
) {
    private val _notice = MutableStateFlow<String?>(null)
    val notice: StateFlow<String?> = _notice

    suspend fun login(user: String, pass: String): String? {
        _notice.value = null
        val body = buildJsonObject { put(ApiRoutes.LOGIN_USER_FIELD, user); put(ApiRoutes.LOGIN_PASS_FIELD, pass) }
        return when (val r = call { api.post(ApiRoutes.LOGIN, body, null) }) {
            is ApiResult.Ok -> {
                val o = r.data.asObj()
                val token = o?.str("token", "access_token", "accessToken")
                if (o == null || token == null) "Respuesta de inicio de sesión no reconocida"
                else {
                    val u = (o["user"] as? JsonObject) ?: o
                    session.save(
                        Session(
                            token,
                            u.str("role", "rol") ?: "merchant",
                            u.str("name", "nombre", "email") ?: user,
                            (o["business"] as? JsonObject)?.str("name", "nombre") ?: u.str("businessName", "negocio"),
                        ),
                    )
                    null
                }
            }
            is ApiResult.Err -> r.message
            ApiResult.Offline -> "Sin conexión: se necesita internet para iniciar sesión"
        }
    }

    /** Recupera sesión: 401 la cierra el interceptor; 403 (suspendida/no autorizada) la cierra aquí. */
    suspend fun validateSession() {
        if (session.token == null) return
        val r = call { api.get(ApiRoutes.ME, emptyMap()) }
        if (r is ApiResult.Err && r.code == 403) { _notice.value = r.message; wipe() }
        if (r is ApiResult.Err && r.code == 401) _notice.value = "Tu sesión expiró. Inicia sesión de nuevo."
    }

    suspend fun logout() = wipe()

    private suspend fun wipe() { session.clear(); dao.clearCache(); dao.clearOps() }

    suspend fun list(path: String, key: String): Loaded =
        when (val r = call { api.get(path, emptyMap()) }) {
            is ApiResult.Ok -> {
                val now = System.currentTimeMillis()
                r.data?.let {
                    dao.putCache(CacheEntry(key, AppJson.encodeToString(JsonElement.serializer(), it), now))
                    prefs.setLastSync(now)
                }
                Loaded(r.data, false, now, null)
            }
            ApiResult.Offline -> cached(key, null)
            is ApiResult.Err -> if (r.code == 401 || r.code == 403) Loaded(null, false, null, r.message) else cached(key, r.message)
        }

    private suspend fun cached(key: String, err: String?): Loaded {
        val c = dao.cache(key)
        val root = c?.let { runCatching { AppJson.parseToJsonElement(it.json) }.getOrNull() }
        return Loaded(root, root != null, c?.updatedAt, err ?: if (root == null) "Sin conexión y sin datos sincronizados" else null)
    }

    /**
     * Toda escritura se valida en el servidor. Si no hay conexión queda en cola (pendiente, NUNCA confirmada)
     * y se reintenta con la misma Idempotency-Key para no ejecutarse dos veces.
     */
    suspend fun mutate(kind: String, label: String, method: String, path: String, body: JsonElement): Mutation {
        val id = UUID.randomUUID().toString()
        return when (val r = sync.send(method, path, body, id)) {
            is ApiResult.Ok -> Mutation.Confirmed
            is ApiResult.Err ->
                if (r.code == 408 || r.code == 429 || r.code >= 500) enqueue(id, kind, label, method, path, body)
                else Mutation.Rejected(r.message)
            ApiResult.Offline -> enqueue(id, kind, label, method, path, body)
        }
    }

    private suspend fun enqueue(id: String, kind: String, label: String, method: String, path: String, body: JsonElement): Mutation {
        dao.putOp(PendingOp(id, kind, label, method, path, body.toString(), "PENDING", 0, System.currentTimeMillis(), null))
        sync.schedule()
        return Mutation.Queued
    }
}
