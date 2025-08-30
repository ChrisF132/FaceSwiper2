package com.example.cameraxpractice

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.example.cameraxpractice.models.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

class SessionManager(context: Context) {

    private val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

    private val sharedPreferences = EncryptedSharedPreferences.create(
        "session",
        masterKeyAlias,
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveSession(session: Session) {
        val editor = sharedPreferences.edit()
        editor.putString("accessToken", session.accessToken)
        editor.putString("refreshToken", session.refreshToken)
        editor.putString("expiresAt", session.expiresAt)
        editor.apply()
    }

    fun getSession(): Session? {
        val accessToken = sharedPreferences.getString("accessToken", null)
        val refreshToken = sharedPreferences.getString("refreshToken", null)
        val expiresAt = sharedPreferences.getString("expiresAt", null)

        return if (accessToken != null && refreshToken != null && expiresAt != null) {
            Session(accessToken, refreshToken, expiresAt)
        } else {
            null
        }
    }

    fun clearSession() {
        val editor = sharedPreferences.edit()
        editor.clear()
        editor.apply()
    }

    fun isSessionValid(): Boolean {
        val session = getSession() ?: return false
        return try {
            val expiresAtMillis = parseISOTimestamp(session.expiresAt)
            val currentTime = System.currentTimeMillis()
            expiresAtMillis > currentTime
        } catch (e: Exception) {
            Log.e("SessionManager", "Error parsing expiration date: ${e.message}")
            false
        }
    }
    
    private fun parseISOTimestamp(isoString: String): Long {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.parse(isoString)?.time ?: 0L
    }

    suspend fun validateSessionWithBackend(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val session = getSession() ?: return@withContext false
                val response = ApiClient.instance.validateToken("Bearer ${session.accessToken}")
                response.isSuccessful
            } catch (e: Exception) {
                Log.e("SessionManager", "Error validating session: ${e.message}")
                false
            }
        }
    }

    suspend fun refreshSession(): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                val session = getSession() ?: return@withContext false
                val response = ApiClient.instance.refreshToken("Bearer ${session.refreshToken}")
                if (response.isSuccessful) {
                    response.body()?.data?.let { newSession ->
                        saveSession(newSession)
                        return@withContext true
                    }
                }
                false
            } catch (e: Exception) {
                Log.e("SessionManager", "Error refreshing session: ${e.message}")
                false
            }
        }
    }

    suspend fun ensureValidSession(): Boolean {
        if (!isSessionValid()) {
            return refreshSession()
        }
        return true
    }
}