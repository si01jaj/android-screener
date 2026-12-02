package com.jjapps.screener.data.storage

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jjapps.screener.data.model.AppPayloadDto
import com.jjapps.screener.data.model.ScreenerJson
import kotlinx.coroutines.flow.first

private val Context.screenerCacheDataStore by preferencesDataStore(name = "screener_cache")

data class CachedPayload(
    val payload: AppPayloadDto,
    val fetchedAt: String,
)

interface PayloadCacheStore {
    suspend fun read(): CachedPayload?
    suspend fun write(rawJson: String, fetchedAt: String)
    suspend fun clear()
}

class DataStorePayloadCacheStore(context: Context) : PayloadCacheStore {

    private val appContext = context.applicationContext

    override suspend fun read(): CachedPayload? {
        val prefs = appContext.screenerCacheDataStore.data.first()
        val rawJson = prefs[KEY_RAW_JSON] ?: return null
        val fetchedAt = prefs[KEY_FETCHED_AT].orEmpty()
        return runCatching {
            val payload = ScreenerJson.decodeFromString<AppPayloadDto>(rawJson)
            CachedPayload(payload = payload, fetchedAt = fetchedAt)
        }.getOrNull()
    }

    override suspend fun write(rawJson: String, fetchedAt: String) {
        appContext.screenerCacheDataStore.edit { prefs ->
            prefs[KEY_RAW_JSON] = rawJson
            prefs[KEY_FETCHED_AT] = fetchedAt
        }
    }

    override suspend fun clear() {
        appContext.screenerCacheDataStore.edit { prefs ->
            prefs.remove(KEY_RAW_JSON)
            prefs.remove(KEY_FETCHED_AT)
        }
    }

    private companion object {
        val KEY_RAW_JSON = stringPreferencesKey("app_raw_json")
        val KEY_FETCHED_AT = stringPreferencesKey("app_fetched_at")
    }
}
