package com.example.sakuin.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class AuthRepository(
    private val baseUrl: String = ApiConfig.BASE_URL
) {
    suspend fun login(email: String, password: String): Result<UserSession> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }
            postAuth("/auth/login", payload)
        }

    suspend fun register(username: String, email: String, password: String): Result<UserSession> =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().apply {
                put("username", username.trim())
                put("email", email.trim())
                put("password", password)
            }
            postAuth("/auth/register", payload)
        }

    private fun postAuth(path: String, payload: JSONObject): Result<UserSession> {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL("$baseUrl$path")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = ApiConfig.CONNECT_TIMEOUT_MS
                readTimeout = ApiConfig.READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
            }

            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use(BufferedReader::readText).orEmpty()

            if (statusCode in 200..299) {
                val json = JSONObject(body)
                val token = json.optString("token")
                val userObj = json.getJSONObject("user")
                val session = UserSession(
                    id = userObj.getLong("id"),
                    username = userObj.getString("username"),
                    email = userObj.getString("email"),
                    token = token
                )
                Result.success(session)
            } else {
                val errorMsg = runCatching { JSONObject(body).optString("error") }
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: "Autentikasi gagal (HTTP $statusCode)"
                Result.failure(IllegalStateException(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    "Tidak dapat terhubung ke server (${e.localizedMessage ?: "network error"})",
                    e
                )
            )
        } finally {
            connection?.disconnect()
        }
    }
}
