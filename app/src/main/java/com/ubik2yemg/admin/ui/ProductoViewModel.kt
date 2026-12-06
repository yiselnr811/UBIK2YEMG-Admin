package com.ubik2yemg.admin.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ubik2yemg.admin.data.Producto
import com.ubik2yemg.admin.data.Repository
import com.ubik2yemg.admin.util.Preferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProductoViewModel(app: Application) : AndroidViewModel(app) {
    val preferences = Preferences(app)
    private val repository = Repository(preferences)
    private val _productos = MutableStateFlow<List<Producto>>(emptyList())
    val productos = _productos.asStateFlow()
    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    fun config(url: String, key: String) {
        preferences.baseUrl = url
        preferences.apiKey = key
        _message.value = "Configuración guardada"
    }
    fun load() = viewModelScope.launch {
        runCatching { repository.listar() }
            .onSuccess { _productos.value = it; _message.value = "Catálogo actualizado" }
            .onFailure { _message.value = it.message ?: "Error consultando productos" }
    }
    fun save(p: Producto) = viewModelScope.launch {
        runCatching { repository.crear(p) }
            .onSuccess { _message.value = "Producto guardado"; load() }
            .onFailure { _message.value = it.message ?: "Error guardando producto" }
    }
    fun delete(p: Producto) = viewModelScope.launch {
        val id = p.id ?: run { _message.value = "El producto no contiene id"; return@launch }
        runCatching { repository.borrar(id) }
            .onSuccess { _message.value = "Producto eliminado"; load() }
            .onFailure { _message.value = it.message ?: "Error eliminando producto" }
    }
    fun clearMessage() { _message.value = null }
}
