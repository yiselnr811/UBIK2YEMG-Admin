package com.yemg.ubik2admin.core.network

import retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.yemg.ubik2admin.BuildConfig
import com.yemg.ubik2admin.core.common.AppJson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/** Añade el token y cierra la sesión local ante 401. Nunca envía businessId ni registra credenciales. */
class AuthInterceptor(private val session: SessionManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val b = chain.request().newBuilder().header("Accept", "application/json")
        session.token?.let { b.header(ApiRoutes.AUTH_HEADER, ApiRoutes.AUTH_PREFIX + it) }
        val resp = chain.proceed(b.build())
        val isLogin = chain.request().url.encodedPath.endsWith(ApiRoutes.LOGIN)
        if (resp.code == 401 && session.token != null && !isLogin) session.clear()
        return resp
    }
}

object NetworkModule {
    fun create(session: SessionManager): UbikApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(session))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS) // el servidor de pruebas (Render) puede tardar en despertar
            .build()
        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(client)
            .addConverterFactory(AppJson.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(UbikApi::class.java)
    }
}
