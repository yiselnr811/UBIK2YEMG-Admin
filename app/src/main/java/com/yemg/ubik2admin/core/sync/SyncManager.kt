package com.yemg.ubik2admin.core.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.yemg.ubik2admin.UbikApp
import com.yemg.ubik2admin.core.common.AppJson
import com.yemg.ubik2admin.core.database.AppDao
import com.yemg.ubik2admin.core.network.ApiResult
import com.yemg.ubik2admin.core.network.UbikApi
import com.yemg.ubik2admin.core.network.call
import kotlinx.serialization.json.JsonElement
import java.util.concurrent.TimeUnit

class SyncManager(
    private val ctx: Context,
    private val api: UbikApi,
    private val dao: AppDao,
    private val hasSession: () -> Boolean,
) {
    suspend fun send(method: String, path: String, body: JsonElement, key: String?): ApiResult<JsonElement?> = call {
        when (method) {
            "POST" -> api.post(path, body, key)
            "PUT" -> api.put(path, body, key)
            "PATCH" -> api.patch(path, body, key)
            else -> api.delete(path, key)
        }
    }

    /** Ejecuta la cola. true = nada que reintentar. Cada operación lleva su Idempotency-Key fija (su id). */
    suspend fun flush(): Boolean {
        if (!hasSession()) return true
        var retry = false
        for (op in dao.pending()) {
            val res = send(op.method, op.path, AppJson.parseToJsonElement(op.body), op.id)
            when (res) {
                is ApiResult.Ok -> dao.putOp(op.copy(status = "CONFIRMED", attempts = op.attempts + 1, lastError = null))
                ApiResult.Offline -> { retry = true; break }
                is ApiResult.Err -> when {
                    res.code == 401 -> break // sesión caducada: se conserva pendiente hasta iniciar sesión
                    res.code == 409 -> dao.putOp(op.copy(status = "CONFLICT", attempts = op.attempts + 1, lastError = res.message))
                    res.code == 408 || res.code == 429 || res.code >= 500 -> {
                        retry = true
                        dao.putOp(op.copy(attempts = op.attempts + 1, lastError = res.message))
                    }
                    else -> dao.putOp(op.copy(status = "REJECTED", attempts = op.attempts + 1, lastError = res.message))
                }
            }
        }
        dao.clearConfirmed()
        return !retry
    }

    private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedule() {
        val req = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(net).setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("sync_now", ExistingWorkPolicy.APPEND_OR_REPLACE, req)
    }

    fun schedulePeriodic() {
        val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).setConstraints(net).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("sync_periodic", ExistingPeriodicWorkPolicy.KEEP, req)
    }
}

class SyncWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as UbikApp).container
        return if (c.sync.flush()) Result.success() else Result.retry()
    }
}
