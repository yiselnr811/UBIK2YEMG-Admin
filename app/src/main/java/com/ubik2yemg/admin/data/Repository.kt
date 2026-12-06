package com.ubik2yemg.admin.data

import com.ubik2yemg.admin.util.Preferences
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class Repository(private val preferences: Preferences) {
    private fun api(): ApiService {
        val url = preferences.baseUrl.trim().let { if (it.endsWith("/")) it else "$it/" }
        require(url.startsWith("https://")) { "La URL debe comenzar con https://" }
        require(preferences.apiKey.isNotBlank()) { "Configura la API Key" }
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request: Request = chain.request().newBuilder()
                    .header("x-api-key", preferences.apiKey)
                    .build()
                chain.proceed(request)
            }.build()
        return Retrofit.Builder().baseUrl(url).client(client)
            .addConverterFactory(GsonConverterFactory.create()).build()
            .create(ApiService::class.java)
    }

    suspend fun listar(): List<Producto> {
        val response = api().obtenerProductos()
        if (!response.isSuccessful) error("GET falló: HTTP ${response.code()}")
        return response.body() ?: emptyList()
    }
    suspend fun crear(producto: Producto) {
        val response = api().crearProducto(producto)
        if (!response.isSuccessful) error("POST falló: HTTP ${response.code()} ${response.errorBody()?.string().orEmpty()}")
    }
    suspend fun borrar(id: String) {
        val response = api().eliminarProducto(id)
        if (!response.isSuccessful) error("DELETE falló: HTTP ${response.code()}")
    }
}
