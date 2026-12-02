package com.jjapps.screener.data.storage

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.jjapps.screener.data.network.BasicCredentials

interface CredentialsStore {
    fun load(): BasicCredentials?
    fun save(credentials: BasicCredentials)
    fun clear()
    fun hasCredentials(): Boolean = load() != null
}

class EncryptedCredentialsStore(context: Context) : CredentialsStore {

    private val appContext = context.applicationContext

    private val prefs by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    override fun load(): BasicCredentials? {
        val user = prefs.getString(KEY_USERNAME, null)?.trim().orEmpty()
        val pass = prefs.getString(KEY_PASSWORD, null).orEmpty()
        return if (user.isNotEmpty() && pass.isNotEmpty()) {
            BasicCredentials(username = user, password = pass)
        } else {
            null
        }
    }

    override fun save(credentials: BasicCredentials) {
        prefs.edit()
            .putString(KEY_USERNAME, credentials.username.trim())
            .putString(KEY_PASSWORD, credentials.password)
            .apply()
    }

    override fun clear() {
        prefs.edit()
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "screen_usa_credentials"
        const val KEY_USERNAME = "username"
        const val KEY_PASSWORD = "password"
    }
}
