package com.example.sakuin.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject
import java.security.MessageDigest

data class UserSession(
    val id: Long,
    val username: String,
    val email: String,
    val token: String
)

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("sakuin_session", Context.MODE_PRIVATE)
    private val localAccountsPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("sakuin_local_accounts", Context.MODE_PRIVATE)

    fun saveSession(session: UserSession) {
        prefs.edit()
            .putLong(KEY_USER_ID, session.id)
            .putString(KEY_USERNAME, session.username)
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_TOKEN, session.token)
            .apply()
    }

    fun getSession(): UserSession? {
        val token = prefs.getString(KEY_TOKEN, null) ?: return null
        val username = prefs.getString(KEY_USERNAME, null) ?: return null
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        val id = prefs.getLong(KEY_USER_ID, -1L)
        if (token.isBlank() || id <= 0L) return null
        return UserSession(id = id, username = username, email = email, token = token)
    }

    fun isLoggedIn(): Boolean = getSession() != null

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    fun cacheAccount(id: Long, username: String, email: String, password: String) {
        val normalizedEmail = email.trim().lowercase()
        val obj = JSONObject().apply {
            put("id", id)
            put("username", username.trim())
            put("email", email.trim())
            put("password_hash", hashPassword(normalizedEmail, password))
        }
        localAccountsPrefs.edit().putString(normalizedEmail, obj.toString()).apply()
    }

    fun verifyLocalAccount(email: String, password: String): Result<UserSession>? {
        val normalizedEmail = email.trim().lowercase()
        val raw = localAccountsPrefs.getString(normalizedEmail, null) ?: return null
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val storedHash = obj.optString("password_hash")
        if (storedHash != hashPassword(normalizedEmail, password)) {
            return Result.failure(IllegalStateException("Email atau password salah"))
        }
        return Result.success(
            UserSession(
                id = obj.getLong("id"),
                username = obj.getString("username"),
                email = obj.getString("email"),
                token = OFFLINE_LOCAL_TOKEN
            )
        )
    }

    fun registerLocalAccount(username: String, email: String, password: String): Result<UserSession> {
        val normalizedEmail = email.trim().lowercase()
        if (localAccountsPrefs.contains(normalizedEmail)) {
            return Result.failure(IllegalStateException("Akun dengan email ini sudah terdaftar di perangkat"))
        }
        val nextId = localAccountsPrefs.getLong(KEY_NEXT_LOCAL_USER_ID, 10_000L)
        localAccountsPrefs.edit().putLong(KEY_NEXT_LOCAL_USER_ID, nextId + 1L).apply()
        cacheAccount(nextId, username, email, password)
        return Result.success(
            UserSession(
                id = nextId,
                username = username.trim(),
                email = email.trim(),
                token = OFFLINE_LOCAL_TOKEN
            )
        )
    }

    private fun hashPassword(normalizedEmail: String, password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$normalizedEmail:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val OFFLINE_LOCAL_TOKEN = "offline-local"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_EMAIL = "email"
        private const val KEY_TOKEN = "token"
        private const val KEY_NEXT_LOCAL_USER_ID = "_next_local_user_id"
    }
}
