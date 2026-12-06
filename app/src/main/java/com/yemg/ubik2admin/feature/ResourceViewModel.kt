package com.yemg.ubik2admin.feature

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yemg.ubik2admin.core.common.items
import com.yemg.ubik2admin.data.Mutation
import com.yemg.ubik2admin.data.Repository
import com.yemg.ubik2admin.data.text
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

data class ResUi(
    val root: JsonElement? = null,
    val loading: Boolean = true,
    val error: String? = null,
    val fromCache: Boolean = false,
    val lastSync: Long? = null,
    val message: String? = null,
) { val items: List<JsonObject> get() = root.items() }

/** ViewModel genérico para recursos de solo lectura con caché (pedidos, campañas, estadísticas, canales). */
class ResourceViewModel(private val repo: Repository, private val path: String, private val key: String) : ViewModel() {
    private val _ui = MutableStateFlow(ResUi())
    val ui: StateFlow<ResUi> = _ui.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _ui.update { it.copy(loading = true) }
            val l = repo.list(path, key)
            _ui.update { it.copy(root = l.root, loading = false, error = l.error, fromCache = l.fromCache, lastSync = l.lastSync) }
        }
    }

    fun mutate(kind: String, label: String, method: String, p: String, body: JsonElement) {
        viewModelScope.launch {
            val m = repo.mutate(kind, label, method, p, body)
            _ui.update { it.copy(message = m.text()) }
            if (m is Mutation.Confirmed) refresh()
        }
    }

    fun clearMessage() = _ui.update { it.copy(message = null) }
}
