package com.yemg.ubik2admin.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ds by preferencesDataStore("ubik_prefs")

/** Preferencias locales NO sensibles. */
class Prefs(private val ctx: Context) {
    private val theme = intPreferencesKey("theme")
    private val sync = longPreferencesKey("last_sync")
    val themeMode: Flow<Int> = ctx.ds.data.map { it[theme] ?: 0 } // 0 sistema, 1 claro, 2 oscuro
    val lastSync: Flow<Long?> = ctx.ds.data.map { it[sync] }
    suspend fun setTheme(v: Int) { ctx.ds.edit { it[theme] = v } }
    suspend fun setLastSync(v: Long) { ctx.ds.edit { it[sync] = v } }
}
