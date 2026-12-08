package com.ultracode.app.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore("ultracode_settings")

data class AppSettings(
    val animations: Boolean = true,
    val autoScroll: Boolean = true,
    val terminalFontSize: Float = 13f,
    val activeAgentId: String = "opencode",
    val acceptThirdParty: Boolean = false
)

/** Persisted user preferences (DataStore) exposed as a cold StateFlow. */
object Settings {

    private object Keys {
        val ANIMATIONS = booleanPreferencesKey("animations")
        val AUTO_SCROLL = booleanPreferencesKey("auto_scroll")
        val FONT = floatPreferencesKey("terminal_font")
        val AGENT = stringPreferencesKey("active_agent")
        val THIRD_PARTY = booleanPreferencesKey("third_party")
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(AppSettings())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    private lateinit var store: DataStore<Preferences>

    fun init(context: Context) {
        store = context.settingsStore
        scope.launch {
            store.data.collect { prefs ->
                _state.value = AppSettings(
                    animations = prefs[Keys.ANIMATIONS] ?: true,
                    autoScroll = prefs[Keys.AUTO_SCROLL] ?: true,
                    terminalFontSize = prefs[Keys.FONT] ?: 13f,
                    activeAgentId = prefs[Keys.AGENT] ?: "opencode",
                    acceptThirdParty = prefs[Keys.THIRD_PARTY] ?: false
                )
            }
        }
    }

    fun setAnimations(value: Boolean) = scope.launch {
        store.edit { it[Keys.ANIMATIONS] = value }
    }

    fun setAutoScroll(value: Boolean) = scope.launch {
        store.edit { it[Keys.AUTO_SCROLL] = value }
    }

    fun setTerminalFontSize(value: Float) = scope.launch {
        store.edit { it[Keys.FONT] = value.coerceIn(10f, 20f) }
    }

    fun setActiveAgent(id: String) = scope.launch {
        store.edit { it[Keys.AGENT] = id }
    }

    fun setThirdParty(value: Boolean) = scope.launch {
        store.edit { it[Keys.THIRD_PARTY] = value }
    }
}
