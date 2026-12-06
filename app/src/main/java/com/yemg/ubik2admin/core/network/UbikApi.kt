package com.yemg.ubik2admin.core.network

import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.QueryMap
import retrofit2.http.Url

/** Cliente genérico: las rutas viven en [ApiRoutes]. */
interface UbikApi {
    @GET suspend fun get(@Url path: String, @QueryMap query: Map<String, String>): Response<JsonElement>
    @POST suspend fun post(@Url path: String, @Body body: JsonElement, @Header("Idempotency-Key") key: String?): Response<JsonElement>
    @PUT suspend fun put(@Url path: String, @Body body: JsonElement, @Header("Idempotency-Key") key: String?): Response<JsonElement>
    @PATCH suspend fun patch(@Url path: String, @Body body: JsonElement, @Header("Idempotency-Key") key: String?): Response<JsonElement>
    @DELETE suspend fun delete(@Url path: String, @Header("Idempotency-Key") key: String?): Response<JsonElement>
}
