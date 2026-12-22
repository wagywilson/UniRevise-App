package com.example.unirevise.data.local
import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "unirevise_prefs")
data class UserProfile(
    val userId: Int,
    val fullName: String,
    val regNumber: String?,
    val email: String
)
class SessionManager (private val context: Context){

    val userProfileFlow: Flow<UserProfile?> = context.dataStore.data.map { prefs ->
        val id = prefs[KEY_USER_ID] ?: return@map null
        UserProfile(
            userId = id,
            fullName = prefs[KEY_FULL_NAME] ?: "Student",
            regNumber = prefs[KEY_REG_NUMBER],
            email = prefs[KEY_EMAIL] ?: ""
        )
    }
    companion object {
        private val KEY_TOKEN = stringPreferencesKey("api_token")
        private val KEY_USER_ID = intPreferencesKey("user_id")
        private val KEY_FULL_NAME = stringPreferencesKey("full_name")
        private val KEY_REG_NUMBER = stringPreferencesKey("reg_number")
        private val KEY_EMAIL = stringPreferencesKey("email")
        private val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
    }
    val tokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_TOKEN] }
    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { it[KEY_DARK_MODE] ?: false }

    suspend fun getToken(): String? = context.dataStore.data.first()[KEY_TOKEN]

    suspend fun saveSession(
        token: String,
        userId: Int,
        fullName: String,
        regNumber: String?,
        email: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOKEN] = token
            prefs[KEY_USER_ID] = userId
            prefs[KEY_FULL_NAME] = fullName
            if (regNumber != null) prefs[KEY_REG_NUMBER] = regNumber else prefs.remove(KEY_REG_NUMBER)
            prefs[KEY_EMAIL] = email
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[KEY_DARK_MODE] = enabled }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_TOKEN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_FULL_NAME)
            prefs.remove(KEY_REG_NUMBER)
            prefs.remove(KEY_EMAIL)
        }
    }
}