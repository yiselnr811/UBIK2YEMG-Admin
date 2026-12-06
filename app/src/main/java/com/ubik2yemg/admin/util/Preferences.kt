package com.ubik2yemg.admin.util

import android.content.Context

class Preferences(context: Context) {
    private val prefs = context.getSharedPreferences("ubik_admin_settings", Context.MODE_PRIVATE)
    var baseUrl: String
        get() = prefs.getString("base_url", "") ?: ""
        set(value) { prefs.edit().putString("base_url", value.trim()).apply() }
    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(value) { prefs.edit().putString("api_key", value).apply() }
}
