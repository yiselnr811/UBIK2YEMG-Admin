package com.yemg.ubik2admin.core.network

import com.yemg.ubik2admin.core.common.AppJson
import com.yemg.ubik2admin.core.common.asObj
import com.yemg.ubik2admin.core.common.str
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import java.io.IOException

sealed interface ApiResult<out T> {
    data class Ok<T>(val data: T) : ApiResult<T>
    data class Err(val code: Int, val message: String) : ApiResult<Nothing>
    data object Offline : ApiResult<Nothing>
}

suspend fun call(block: suspend () -> Response<JsonElement>): ApiResult<JsonElement?> = try {
    val r = block()
    if (r.isSuccessful) ApiResult.Ok(r.body())
    else ApiResult.Err(r.code(), errorText(r.code(), r.errorBody()?.string()))
} catch (e: CancellationException) {
    throw e
} catch (e: IOException) {
    ApiResult.Offline
} catch (e: Exception) {
    ApiResult.Err(-1, "Error inesperado")
}

private fun errorText(code: Int, body: String?): String {
    val server = runCatching { AppJson.parseToJsonElement(body ?: "").asObj()?.str("message", "error", "detail", "mensaje") }.getOrNull()
    return server ?: when (code) {
        401 -> "Sesión no válida o expirada"
        403 -> "No autorizado o cuenta suspendida"
        404 -> "Recurso no encontrado"
        409 -> "Conflicto: los datos cambiaron en el servidor"
        in 500..599 -> "Error del servidor"
        else -> "Error $code"
    }
}
