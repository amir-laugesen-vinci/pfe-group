package be.vinci.pfe.service.local

import android.content.Context
import android.content.SharedPreferences

class SecureStorageService(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("secure_prefs", Context.MODE_PRIVATE)
    // Pour un vrai projet prod : EncryptedSharedPreferences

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