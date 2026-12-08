package com.yemg.ubik2admin.local

import androidx.room.withTransaction
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class LocalCatalogRepository(private val db: CatalogDb) {
    private val d = db.dao()
    val products = d.observeProducts()
    val categories = d.observeCategories().map { l -> l.map { it.name } }
    val pending = d.observePending()
    val failed = d.observeFailed()

    /** Valida, guarda y encola en UNA transacción. Devuelve error o null. */
    suspend fun save(id: String?, name: String, priceText: String, stockText: String,
                     category: String?, active: Boolean): String? {
        if (name.isBlank()) return "El nombre no puede estar vacío"
        val price = priceText.trim().replace(',', '.').toDoubleOrNull()
        if (price == null || price < 0 || price.isNaN() || price.isInfinite()) return "Precio inválido"
        val stock = stockText.trim().toIntOrNull()
        if (stock == null || stock < 0) return "La existencia debe ser un entero no negativo"
        val cat = category?.trim()?.ifBlank { null }
        val now = System.currentTimeMillis()
        db.withTransaction {
            val old = id?.let { d.product(it) }
            val p = LProduct(old?.id ?: UUID.randomUUID().toString(), name.trim(), price, stock, cat, active,
                (old?.version ?: 0) + 1, now)
            cat?.let { d.insertCategory(LCategory(it)) }
            d.upsert(p)
            enqueue(p, typeFor(old, p), now)
        }
        return null
    }

    suspend fun setActive(p: LProduct, active: Boolean) =
        save(p.id, p.name, p.price.toString(), p.stock.toString(), p.category, active)

    suspend fun addCategory(name: String) { if (name.isNotBlank()) d.insertCategory(LCategory(name.trim())) }

    suspend fun renameCategory(old: String, new: String) {
        val n = new.trim(); if (n.isBlank() || n == old) return
        val now = System.currentTimeMillis()
        db.withTransaction {
            d.insertCategory(LCategory(n))
            d.byCategory(old).forEach { p ->
                val u = p.copy(category = n, version = p.version + 1, updatedAt = now)
                d.upsert(u); enqueue(u, OpType.CATEGORY, now)
            }
            d.deleteCategory(old)
        }
    }

    suspend fun pendingFor(id: String) = d.pendingFor(id)

    // ---- Respaldo manual (sin servidor, protege contra desinstalación) ----
    suspend fun exportJson(): String {
        val arr = JSONArray()
        d.allProducts().forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("price", it.price)
                .put("stock", it.stock).put("category", it.category ?: JSONObject.NULL)
                .put("active", it.active).put("version", it.version).put("updatedAt", it.updatedAt))
        }
        return JSONObject().put("format", FORMAT).put("v", 1).put("products", arr)
            .put("categories", JSONArray(d.allCategories().map { it.name })).toString()
    }

    /** Fusiona sin borrar: un producto local más reciente (o igual) nunca se sobrescribe. */
    suspend fun importJson(text: String): Int {
        val root = JSONObject(text)
        require(root.optString("format") == FORMAT) { "Formato no reconocido" }
        val arr = root.getJSONArray("products")
        var n = 0
        db.withTransaction {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = o.optString("id"); val name = o.optString("name")
                val price = o.optDouble("price", -1.0); val stock = o.optInt("stock", -1)
                if (id.isBlank() || name.isBlank() || price < 0 || stock < 0) continue
                val at = o.optLong("updatedAt", 0L)
                val local = d.product(id)
                if (local != null && local.updatedAt >= at) continue
                val cat = if (o.isNull("category")) null else o.optString("category").ifBlank { null }
                val p = LProduct(id, name, price, stock, cat, o.optBoolean("active", true),
                    (local?.version ?: 0) + 1, at.takeIf { it > 0 } ?: System.currentTimeMillis())
                cat?.let { d.insertCategory(LCategory(it)) }
                d.upsert(p); enqueue(p, if (local == null) OpType.CREATE else OpType.EDIT, System.currentTimeMillis()); n++
            }
            val cats = root.optJSONArray("categories")
            if (cats != null) for (i in 0 until cats.length()) cats.optString(i).takeIf { it.isNotBlank() }?.let { d.insertCategory(LCategory(it)) }
        }
        return n
    }

    private suspend fun enqueue(p: LProduct, type: String, now: Long) = d.insertOp(
        LOp(UUID.randomUUID().toString(), p.id, type,
            JSONObject().put("id", p.id).put("name", p.name).put("price", p.price).put("stock", p.stock)
                .put("category", p.category ?: "").put("active", p.active).put("version", p.version).toString(), now)
    )

    companion object {
        const val FORMAT = "ubik-local-catalog"
        fun typeFor(o: LProduct?, p: LProduct): String {
            if (o == null) return OpType.CREATE
            val sameName = o.name == p.name; val samePrice = o.price == p.price; val sameStock = o.stock == p.stock
            val sameCat = o.category == p.category; val sameActive = o.active == p.active
            return when {
                sameName && samePrice && sameStock && sameCat && !sameActive -> if (p.active) OpType.ACTIVATE else OpType.DEACTIVATE
                sameName && !samePrice && sameStock && sameCat && sameActive -> OpType.PRICE
                sameName && samePrice && !sameStock && sameCat && sameActive -> OpType.STOCK
                sameName && samePrice && sameStock && !sameCat && sameActive -> OpType.CATEGORY
                else -> OpType.EDIT
            }
        }
    }
}
