package com.dosevault.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_preferences")

class UserPreferencesManager(private val context: Context) {

    companion object {
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val PEPTIDE_CALCULATOR_ENABLED = booleanPreferencesKey("peptide_calculator_enabled")
        val TIME_FORMAT = stringPreferencesKey("time_format") // "SYSTEM", "12H", "24H"
        val WARNING_SCREEN_ENABLED = booleanPreferencesKey("warning_screen_enabled")
        val SHOW_UPCOMING_CYCLES = booleanPreferencesKey("show_upcoming_cycles")
    }

    val termsAccepted: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[TERMS_ACCEPTED] ?: false
    }

    val peptideCalculatorEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PEPTIDE_CALCULATOR_ENABLED] ?: false
    }

    val timeFormat: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[TIME_FORMAT] ?: "SYSTEM"
    }

    val warningScreenEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[WARNING_SCREEN_ENABLED] ?: true
    }

    val showUpcomingCycles: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[SHOW_UPCOMING_CYCLES] ?: true
    }

    suspend fun setTermsAccepted(accepted: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[TERMS_ACCEPTED] = accepted
        }
    }

    suspend fun setPeptideCalculatorEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PEPTIDE_CALCULATOR_ENABLED] = enabled
        }
    }

    suspend fun setTimeFormat(format: String) {
        context.dataStore.edit { preferences ->
            preferences[TIME_FORMAT] = format
        }
    }

    suspend fun setWarningScreenEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[WARNING_SCREEN_ENABLED] = enabled
        }
    }

    suspend fun setShowUpcomingCycles(show: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[SHOW_UPCOMING_CYCLES] = show
        }
    }
}
