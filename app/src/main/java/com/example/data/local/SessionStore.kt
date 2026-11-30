package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.sessionDataStore by preferencesDataStore(name = "mihogo_session_prefs")

data class StoredSession(
    val userId: Long?,
    val sessionToken: String?
)

class SessionStore(private val context: Context) {
    private val keyUserId = longPreferencesKey("active_user_id")
    private val keyToken = stringPreferencesKey("session_token")

    val sessionFlow: Flow<StoredSession> = context.sessionDataStore.data.map { prefs ->
        StoredSession(
            userId = prefs[keyUserId],
            sessionToken = prefs[keyToken]
        )
    }

    suspend fun saveSession(userId: Long): String {
        val token = UUID.randomUUID().toString()
        context.sessionDataStore.edit { prefs ->
            prefs[keyUserId] = userId
            prefs[keyToken] = token
        }
        return token
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(keyUserId)
            prefs.remove(keyToken)
        }
    }
}
