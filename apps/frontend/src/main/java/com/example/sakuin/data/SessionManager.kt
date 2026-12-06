package com.example.sakuin.data

import android.content.Context
import android.content.SharedPreferences

data class UserSession(
    val id: Long,
    val username: String,
    val email: String,
    val token: String
)

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("sakuin_session", Context.MODE_PRIVATE)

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

    private companion object {
        const val KEY_USER_ID = "user_id"
        const val KEY_USERNAME = "username"
        const val KEY_EMAIL = "email"
        const val KEY_TOKEN = "token"
    }
}
