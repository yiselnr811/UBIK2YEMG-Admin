package com.ubik2yemg.admin.data

import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    @POST("api/productos")
    suspend fun crearProducto(@Body producto: Producto): Response<Producto>

    @GET("api/productos")
    suspend fun obtenerProductos(): Response<List<Producto>>

    @DELETE("api/productos/{id}")
    suspend fun eliminarProducto(@Path("id") id: String): Response<Unit>
}
