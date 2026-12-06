package com.yemg.ubik2admin.core.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.yemg.ubik2admin.domain.Session

/** Token y datos de sesión cifrados (Keystore). Jamás se guardan contraseñas. */
class TokenStore(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context, "yemg_secure",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun load(): Session? {
        val t = prefs.getString("token", null) ?: return null
        return Session(t, prefs.getString("role", "") ?: "", prefs.getString("name", "") ?: "", prefs.getString("business", null))
    }

    fun save(s: Session) = prefs.edit()
        .putString("token", s.token).putString("role", s.role)
        .putString("name", s.userName).putString("business", s.businessName).apply()

    fun clear() = prefs.edit().clear().apply()
}
