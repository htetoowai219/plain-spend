package com.plainsuite.plainspend.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "plain_spend_prefs")

enum class SmartEntryMode(val storageKey: String, val label: String) {
    OFF("off", "Off"),
    ON_DEVICE("on_device", "On-Device"),
    GEMINI("gemini", "Gemini");

    companion object {
        fun fromStorageKey(raw: String?): SmartEntryMode? =
            entries.firstOrNull { it.storageKey.equals(raw?.trim(), ignoreCase = true) }
    }
}

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val CURRENCY_UNIT = stringPreferencesKey("currency_unit")
        val MONTHLY_LIMIT = doublePreferencesKey("monthly_limit")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val SMART_ENTRY_MODE = stringPreferencesKey("smart_entry_mode")
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_DARK_THEME] ?: true
    }

    val currencyUnit: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.CURRENCY_UNIT]?.takeIf { it.isNotBlank() } ?: DEFAULT_CURRENCY
    }

    val monthlyLimit: Flow<Double?> = context.dataStore.data.map { prefs ->
        prefs[Keys.MONTHLY_LIMIT]?.takeIf { it > 0.0 }
    }

    val geminiModel: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.GEMINI_MODEL]?.takeIf { it.isNotBlank() } ?: DEFAULT_GEMINI_MODEL
    }

    val storedSmartEntryMode: Flow<SmartEntryMode?> = context.dataStore.data.map { prefs ->
        SmartEntryMode.fromStorageKey(prefs[Keys.SMART_ENTRY_MODE])
    }

    suspend fun getIsDarkThemeSnapshot(): Boolean = isDarkTheme.first()

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }

    suspend fun setCurrencyUnit(unit: String) {
        val sanitized = unit.trim().uppercase().take(8).ifBlank { DEFAULT_CURRENCY }
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENCY_UNIT] = sanitized
        }
    }

    suspend fun setMonthlyLimit(limit: Double?) {
        context.dataStore.edit { prefs ->
            if (limit == null || limit <= 0.0) {
                prefs.remove(Keys.MONTHLY_LIMIT)
            } else {
                prefs[Keys.MONTHLY_LIMIT] = limit
            }
        }
    }

    suspend fun setGeminiModel(model: String) {
        val sanitized = model.trim().ifBlank { DEFAULT_GEMINI_MODEL }
        context.dataStore.edit { prefs ->
            prefs[Keys.GEMINI_MODEL] = sanitized
        }
    }

    suspend fun setSmartEntryMode(mode: SmartEntryMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SMART_ENTRY_MODE] = mode.storageKey
        }
    }

    companion object {
        const val DEFAULT_CURRENCY = "MMK"
        val COMMON_CURRENCIES = listOf("MMK", "USD", "JPY", "EUR", "GBP", "SGD", "THB")
        const val DEFAULT_GEMINI_MODEL = "gemini-3.8-flash"
        val GEMINI_MODELS = listOf(
            "gemini-3.8-flash",
            "gemini-3.7-flash",
            "gemini-flash-latest"
        )

        fun resolveEffectiveSmartEntryMode(
            storedMode: SmartEntryMode?,
            hasSavedApiKey: Boolean
        ): SmartEntryMode = storedMode ?: if (hasSavedApiKey) SmartEntryMode.GEMINI else SmartEntryMode.OFF
    }
}
