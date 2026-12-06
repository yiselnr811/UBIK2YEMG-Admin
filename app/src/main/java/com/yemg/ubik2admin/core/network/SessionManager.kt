package com.yemg.ubik2admin.core.network

import com.yemg.ubik2admin.core.security.TokenStore
import com.yemg.ubik2admin.domain.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class SessionManager(private val store: TokenStore) {
    private val _session = MutableStateFlow(store.load())
    val session: StateFlow<Session?> = _session
    val token: String? get() = _session.value?.token
    fun save(s: Session) { store.save(s); _session.value = s }
    fun clear() { store.clear(); _session.value = null }
}
