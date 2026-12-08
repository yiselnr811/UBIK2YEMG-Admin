package com.yemg.ubik2admin.core.network

/**
 * ⚠ CONTRATO NO VERIFICADO.
 * No fue posible leer app/api endpoints del backend (GitHub bloquea el acceso automatizado).
 * Estas rutas y nombres de campo son PROVISIONALES: confirmarlos contra el backend real
 * y corregirlos únicamente en este archivo. El resto de la app no conoce URLs.
 */
object ApiRoutes {
    const val AUTH_HEADER = "Authorization"
    const val AUTH_PREFIX = "Bearer "
    const val LOGIN_USER_FIELD = "email"
    const val LOGIN_PASS_FIELD = "password"

    const val LOGIN = "api/auth/login"
    const val ME = "api/auth/me"
    const val STATS = "api/merchant/stats"
    const val ANALYTICS = "api/merchant/analytics"
    const val PRODUCTS = "api/merchant/products"
    const val ORDERS = "api/merchant/orders"
    const val CAMPAIGNS = "api/merchant/campaigns"
    const val CHANNELS = "api/merchant/channels"

    fun product(id: String) = "$PRODUCTS/$id"
    fun stockMove(id: String) = "$PRODUCTS/$id/stock"
    fun channel(id: String) = "$CHANNELS/$id"
}
