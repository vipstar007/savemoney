package com.savemoney.app.data.remote

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

/**
 * DataStore-backed implementation of [TokenProvider].
 *
 * Reads the JWT access token synchronously (via [runBlocking]) from
 * [DataStore] on every request. This is intentional — OkHttp interceptors
 * are called on a background thread, so blocking is acceptable here.
 *
 * To store the token after login, write to [TOKEN_KEY] via DataStore:
 * ```kotlin
 * dataStore.edit { it[DataStoreTokenProvider.TOKEN_KEY] = "eyJhbGci..." }
 * ```
 *
 * To clear the token on logout:
 * ```kotlin
 * dataStore.edit { it.remove(DataStoreTokenProvider.TOKEN_KEY) }
 * ```
 */
@Singleton
class DataStoreTokenProvider @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : TokenProvider {

    companion object {
        val TOKEN_KEY = stringPreferencesKey("access_token")
    }

    override fun getAccessToken(): String? = runBlocking {
        dataStore.data.first()[TOKEN_KEY]
    }
}
