package com.yemg.ubik2admin.local

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CatalogViewModel(private val app: Application) : AndroidViewModel(app) {
    private val lc = LocalCatalog.get(app)
    val prefs = lc.prefs
    private val repo = lc.repo
    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(init: T) =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), init)

    val products = repo.products.state(emptyList())
    val categories = repo.categories.state(emptyList())
    val pending = repo.pending.state(0)
    val failed = repo.failed.state(0)

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun clearMessage() { _message.value = null }

    fun save(id: String?, n: String, p: String, s: String, c: String?, a: Boolean, done: (String?) -> Unit) =
        viewModelScope.launch { done(repo.save(id, n, p, s, c, a)) }
    fun toggle(p: LProduct) = viewModelScope.launch { repo.setActive(p, !p.active) }
    fun addCategory(n: String) = viewModelScope.launch { repo.addCategory(n) }
    fun renameCategory(o: String, n: String) = viewModelScope.launch { repo.renameCategory(o, n) }
    fun saveConfig(business: String, currency: String) { prefs.businessName = business; prefs.currency = currency }

    fun exportBackup(uri: Uri) = viewModelScope.launch {
        _message.value = try {
            val json = repo.exportJson()
            withContext(Dispatchers.IO) { app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(json.toByteArray()) } }
            "Respaldo guardado"
        } catch (e: Exception) { "No se pudo guardar el respaldo" }
    }

    fun importBackup(uri: Uri) = viewModelScope.launch {
        _message.value = try {
            val text = withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri)!!.use { String(it.readBytes()) } }
            "Productos importados: ${repo.importJson(text)}"
        } catch (e: Exception) { "Archivo de respaldo inválido" }
    }
}
