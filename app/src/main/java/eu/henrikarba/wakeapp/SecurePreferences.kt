package eu.henrikarba.wakeapp

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecurePreferences(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val KEY_IP = "ip_address"
        private const val KEY_PORT = "port"
        private const val KEY_TOKEN = "bearer_token"
    }

    fun saveIp(ip: String) {
        sharedPreferences.edit().putString(KEY_IP, ip).apply()
    }

    fun getIp(): String {
        return sharedPreferences.getString(KEY_IP, "") ?: ""
    }

    fun savePort(port: String) {
        sharedPreferences.edit().putString(KEY_PORT, port).apply()
    }

    fun getPort(): String {
        return sharedPreferences.getString(KEY_PORT, "") ?: ""
    }

    fun saveToken(token: String) {
        sharedPreferences.edit().putString(KEY_TOKEN, token).apply()
    }

    fun getToken(): String {
        return sharedPreferences.getString(KEY_TOKEN, "") ?: ""
    }
}