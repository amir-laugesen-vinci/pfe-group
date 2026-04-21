package be.vinci.pfe.service.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureStorageService(context: Context) {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        // Fallback de robustesse si la crypto keystore n'est pas disponible sur l'appareil.
        context.getSharedPreferences("secure_prefs", Context.MODE_PRIVATE)
    }

    fun saveCredentials(uid: Int, login: String, password: String) {
        prefs.edit()
            .putInt("uid", uid)
            .putString("login", login)
            .putString("password", password)
            .apply()
    }

    fun getUid(): Int? {
        val value = prefs.getInt("uid", -1)
        return if (value == -1) null else value
    }

    fun getLogin(): String? = prefs.getString("login", null)

    fun getPassword(): String? = prefs.getString("password", null)

    fun saveIsManager(isManager: Boolean) {
        prefs.edit().putBoolean("isManager", isManager).apply()
    }

    fun getIsManager(): Boolean {
        return prefs.getBoolean("isManager", false)
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}
