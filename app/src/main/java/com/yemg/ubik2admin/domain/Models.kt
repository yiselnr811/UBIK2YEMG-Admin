package com.yemg.ubik2admin.domain

import com.yemg.ubik2admin.core.common.bool
import com.yemg.ubik2admin.core.common.dbl
import com.yemg.ubik2admin.core.common.id
import com.yemg.ubik2admin.core.common.int
import com.yemg.ubik2admin.core.common.str
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

/** Sesión: el servidor decide rol y negocio; aquí solo se muestran. */
data class Session(val token: String, val role: String, val userName: String, val businessName: String?) {
    private val r get() = role.lowercase()
    val isEmployee get() = "employee" in r || "empleado" in r
    val isPlatformAdmin get() = "platform" in r || r == "admin" || r == "superadmin"
    val roleLabel get() = when {
        isPlatformAdmin -> "Administrador de plataforma"
        isEmployee -> "Empleado autorizado"
        else -> "Comerciante"
    }
}

enum class StockState(val label: String) {
    UNKNOWN("Pendiente de confirmación"), OUT("Agotado"), LOW("Existencia baja"), OK("Disponible")
}

data class Product(
    val id: String,
    val name: String,
    val price: Double?,
    val currency: String,
    val stock: Int?,
    val reserved: Int?,
    val minStock: Int,
    val active: Boolean,
    val published: Boolean,
    val authorized: Boolean?,
    val category: String?,
) {
    /** Disponible = físico - reservado. Null si el físico es desconocido (nunca se inventa). */
    val available: Int? get() = stock?.let { it - (reserved ?: 0) }

    val stockState: StockState
        get() {
            val a = available
            return when {
                a == null -> StockState.UNKNOWN
                a <= 0 -> StockState.OUT
                a <= minStock -> StockState.LOW
                else -> StockState.OK
            }
        }

    /** Motivo por el que NO debe aparecer en catálogos públicos; null si es elegible. */
    fun publicExclusion(): String? = when {
        !active -> "Desactivado"
        stockState == StockState.UNKNOWN -> "Existencia desconocida"
        stockState == StockState.OUT -> "Agotado"
        price == null || price <= 0.0 -> "Sin precio válido"
        authorized != true -> "Sin autorización"
        else -> null
    }
}

fun JsonObject.toProduct(): Product? {
    val id = id() ?: return null
    return Product(
        id = id,
        name = str("name", "nombre", "title") ?: "(sin nombre)",
        price = dbl("price", "precio"),
        currency = str("currency", "moneda") ?: "—",
        stock = int("stock", "existencia", "quantity", "qty"),
        reserved = int("reserved", "reservado"),
        minStock = int("minStock", "stockMinimo") ?: 5,
        active = bool("active", "activo", "isActive") ?: true,
        published = bool("published", "marketplace", "publicado") ?: false,
        authorized = bool("authorized", "autorizado", "approved"),
        category = str("category", "categoria"),
    )
}

data class OrderItem(val name: String, val qty: Int?, val price: Double?)

data class Order(
    val id: String, val code: String, val date: String?, val status: String,
    val total: Double?, val currency: String?, val payment: String?,
    val items: List<OrderItem>, val delivery: String?,
)

fun JsonObject.toOrder(): Order? {
    val id = id() ?: str("code", "codigo", "orderNumber") ?: return null
    val arr = (this["items"] ?: this["products"] ?: this["productos"]) as? JsonArray
    val items = arr?.mapNotNull { it as? JsonObject }?.map {
        OrderItem(it.str("name", "nombre", "title") ?: "(producto)", it.int("quantity", "qty", "cantidad"), it.dbl("price", "precio"))
    } ?: emptyList()
    return Order(
        id = id,
        code = str("code", "codigo", "orderNumber") ?: id,
        date = str("createdAt", "date", "fecha"),
        status = str("status", "estado") ?: "desconocido",
        total = dbl("total", "amount", "monto"),
        currency = str("currency", "moneda"),
        payment = str("paymentMethod", "metodoPago", "payment"),
        items = items,
        delivery = str("address", "direccion", "delivery"),
    )
}
