package com.xianmu.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "xianmu_prefs")

@Singleton
class TokenManager @Inject constructor(@ApplicationContext private val context: Context) {

    companion object {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USERNAME = stringPreferencesKey("username")
        val NICKNAME = stringPreferencesKey("nickname")
    }

    suspend fun saveTokens(accessToken: String, refreshToken: String, userId: String, username: String, nickname: String?) {
        context.dataStore.edit { prefs ->
            prefs[ACCESS_TOKEN] = accessToken
            prefs[REFRESH_TOKEN] = refreshToken
            prefs[USER_ID] = userId
            prefs[USERNAME] = username
            prefs[NICKNAME] = nickname ?: username
        }
    }

    suspend fun getAccessToken(): String? =
        context.dataStore.data.map { it[ACCESS_TOKEN] }.first()

    suspend fun isLoggedIn(): Boolean =
        context.dataStore.data.map { it[ACCESS_TOKEN] != null }.first()

    suspend fun getUsername(): String? =
        context.dataStore.data.map { it[USERNAME] }.first()

    suspend fun getNickname(): String? =
        context.dataStore.data.map { it[NICKNAME] }.first()

    suspend fun clear() {
        context.dataStore.edit { it.clear() }
    }
}
