package com.yemg.ubik2admin.feature.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yemg.ubik2admin.core.common.items
import com.yemg.ubik2admin.core.database.AppDao
import com.yemg.ubik2admin.core.database.PendingOp
import com.yemg.ubik2admin.core.network.ApiRoutes
import com.yemg.ubik2admin.data.Mutation
import com.yemg.ubik2admin.data.Repository
import com.yemg.ubik2admin.data.text
import com.yemg.ubik2admin.domain.Product
import com.yemg.ubik2admin.domain.StockState
import com.yemg.ubik2admin.domain.toProduct
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

enum class PFilter(val label: String, val test: (Product) -> Boolean) {
    ALL("Todos", { true }),
    ACTIVE("Activos", { it.active }),
    INACTIVE("Inactivos", { !it.active }),
    OUT("Agotados", { it.stockState == StockState.OUT }),
    LOW("Bajos", { it.stockState == StockState.LOW }),
    UNKNOWN("Pendientes", { it.stockState == StockState.UNKNOWN }),
}

enum class StockMode { IN, OUT, SET }

data class ProductsUi(
    val all: List<Product> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
    val fromCache: Boolean = false,
    val lastSync: Long? = null,
    val query: String = "",
    val message: String? = null,
) {
    fun visible(f: PFilter) = all.filter {
        f.test(it) && (query.isBlank() || it.name.contains(query, true) || it.category?.contains(query, true) == true)
    }
}

class ProductsViewModel(private val repo: Repository, dao: AppDao) : ViewModel() {
    private val _ui = MutableStateFlow(ProductsUi())
    val ui: StateFlow<ProductsUi> = _ui.asStateFlow()
    val ops: StateFlow<List<PendingOp>> = dao.observeOps().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true) }
            val l = repo.list(ApiRoutes.PRODUCTS, "products")
            val ps = l.root.items().mapNotNull { it.toProduct() }
            _ui.update { it.copy(all = ps, loading = false, error = l.error, fromCache = l.fromCache, lastSync = l.lastSync) }
        }
    }

    fun setQuery(q: String) = _ui.update { it.copy(query = q) }
    fun clearMessage() = _ui.update { it.copy(message = null) }

    private fun mutate(label: String, method: String, path: String, body: JsonElement) {
        viewModelScope.launch {
            val m = repo.mutate("PRODUCT", label, method, path, body)
            _ui.update { it.copy(message = m.text()) }
            if (m is Mutation.Confirmed) refresh() // la UI solo cambia con datos confirmados por el servidor
        }
    }

    fun toggleActive(p: Product) =
        mutate("${p.name}: ${if (p.active) "desactivar" else "activar"}", "PATCH", ApiRoutes.product(p.id), buildJsonObject { put("active", !p.active) })

    fun setPublished(p: Product, v: Boolean) =
        mutate("${p.name}: marketplace ${if (v) "sí" else "no"}", "PATCH", ApiRoutes.product(p.id), buildJsonObject { put("published", v) })

    fun save(existing: Product?, name: String, price: Double, currency: String) {
        val body = buildJsonObject { put("name", name); put("price", price); put("currency", currency) }
        if (existing == null) mutate("Crear $name", "POST", ApiRoutes.PRODUCTS, body)
        else mutate("Editar ${existing.name}", "PATCH", ApiRoutes.product(existing.id), body)
    }

    fun delete(p: Product) = mutate("Eliminar ${p.name}", "DELETE", ApiRoutes.product(p.id), JsonObject(emptyMap()))

    /** Entradas/salidas como DELTAS (no valores absolutos) y ajuste con `expected` para detectar concurrencia. */
    fun stock(p: Product, mode: StockMode, qty: Int) {
        val body = buildJsonObject {
            put("type", when (mode) { StockMode.IN -> "in"; StockMode.OUT -> "out"; StockMode.SET -> "set" })
            put("quantity", qty)
            if (mode == StockMode.SET) p.stock?.let { put("expected", it) }
        }
        mutate("${p.name}: ${mode.name.lowercase()} $qty", "POST", ApiRoutes.stockMove(p.id), body)
    }
}
