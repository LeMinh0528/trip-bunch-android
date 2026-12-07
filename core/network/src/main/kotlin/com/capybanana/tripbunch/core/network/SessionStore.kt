package com.capybanana.tripbunch.core.network

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.capybanana.tripbunch.core.network.generated.infrastructure.Serializer
import com.capybanana.tripbunch.core.network.generated.models.AuthSession
import com.capybanana.tripbunch.core.network.generated.models.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Tokens of the current session plus the last profile the server returned (shown offline at start, ONB-01).
 * [expired]: the server rejected the refresh token of a Google account; local data and the outbox are kept until the
 * user signs in again (error-states §4.1).
 */
@Serializable
data class StoredSession(val accessToken: String, val refreshToken: String, val user: User, val expired: Boolean = false)

/**
 * The session in DataStore, encrypted with an Android Keystore key (MOBILE §3), plus the device id (`device_id` of
 * the auth requests; stays across sign-outs, gone on uninstall). Read once from disk, then served from memory so the
 * OkHttp interceptor and authenticator never wait on disk.
 */
class SessionStore(context: Context) {
    private val store = PreferenceDataStoreFactory.create { context.applicationContext.preferencesDataStoreFile("session") }
    private val state = MutableStateFlow<StoredSession?>(null)
    private val loadLock = Mutex()
    @Volatile private var loaded = false

    /** Emits after the stored session was read: null = signed out. */
    val session: Flow<StoredSession?> = flow {
        load()
        emitAll(state)
    }

    /** For OkHttp threads only (blocking first read). */
    fun currentBlocking(): StoredSession? {
        if (!loaded) runBlocking { load() }
        return state.value
    }

    suspend fun save(session: AuthSession) = save(StoredSession(session.accessToken, session.refreshToken, session.user))

    suspend fun saveUser(user: User) {
        load()
        state.value?.let { save(it.copy(user = user)) }
    }

    suspend fun clear() = save(null as StoredSession?)

    suspend fun markExpired() {
        load()
        state.value?.let { save(it.copy(expired = true)) }
    }

    suspend fun deviceId(): String {
        store.data.first()[DEVICE_ID]?.let { return it }
        val id = UUID.randomUUID().toString()
        store.edit { it[DEVICE_ID] = id }
        return id
    }

    private suspend fun save(session: StoredSession?) {
        load()
        store.edit { prefs ->
            if (session == null) prefs.remove(SESSION) else prefs[SESSION] = KeystoreCipher.encrypt(json.encodeToString(StoredSession.serializer(), session))
        }
        state.value = session
    }

    private suspend fun load() {
        if (loaded) return
        loadLock.withLock {
            if (loaded) return
            state.value = store.data.first()[SESSION]
                ?.let(KeystoreCipher::decrypt)
                ?.let { runCatching { json.decodeFromString(StoredSession.serializer(), it) }.getOrNull() }
            loaded = true
        }
    }

    private companion object {
        val SESSION = stringPreferencesKey("session")
        val DEVICE_ID = stringPreferencesKey("device_id")
        /** Generated Json: knows the contextual UUID adapter of [User]. */
        val json = Serializer.kotlinxSerializationJson
    }
}
