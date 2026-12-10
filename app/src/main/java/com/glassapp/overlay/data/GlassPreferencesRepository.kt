package com.glassapp.overlay.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.glassDataStore: DataStore<Preferences> by preferencesDataStore(name = "glass_app_prefs")

class GlassPreferencesRepository(private val context: Context) {

    private object Keys {
        val LAUNCHER_BUBBLE = booleanPreferencesKey("launcher_bubble_enabled")
        val CHAT_BUBBLES = booleanPreferencesKey("chat_bubbles_enabled")
        val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
        val ENABLE_WINDOW_BLUR = booleanPreferencesKey("enable_window_blur")
        val SIDEBAR_ON_LEFT = booleanPreferencesKey("sidebar_on_left")
        val PREFER_NATIVE_FREEFORM = booleanPreferencesKey("prefer_native_freeform")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val SAVED_QUICK_NOTE = stringPreferencesKey("saved_quick_note")
        val RECENT_PACKAGES = stringPreferencesKey("recent_packages_csv")
    }

    val preferencesFlow: Flow<OverlayPreferences> = context.glassDataStore.data.map { prefs ->
        OverlayPreferences(
            launcherBubbleEnabled = prefs[Keys.LAUNCHER_BUBBLE] ?: true,
            chatBubblesEnabled = prefs[Keys.CHAT_BUBBLES] ?: true,
            reduceAnimations = prefs[Keys.REDUCE_ANIMATIONS] ?: false,
            enableWindowBlur = prefs[Keys.ENABLE_WINDOW_BLUR] ?: true,
            sidebarOnLeft = prefs[Keys.SIDEBAR_ON_LEFT] ?: false,
            preferNativeFreeform = prefs[Keys.PREFER_NATIVE_FREEFORM] ?: false,
            glassOpacity = prefs[Keys.GLASS_OPACITY] ?: 0.18f,
            savedQuickNote = prefs[Keys.SAVED_QUICK_NOTE] ?: "",
            recentPackages = prefs[Keys.RECENT_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() }
                ?: emptyList()
        )
    }

    suspend fun setLauncherBubbleEnabled(enabled: Boolean) {
        context.glassDataStore.edit { it[Keys.LAUNCHER_BUBBLE] = enabled }
    }

    suspend fun setChatBubblesEnabled(enabled: Boolean) {
        context.glassDataStore.edit { it[Keys.CHAT_BUBBLES] = enabled }
    }

    suspend fun setReduceAnimations(reduce: Boolean) {
        context.glassDataStore.edit { it[Keys.REDUCE_ANIMATIONS] = reduce }
    }

    suspend fun setEnableWindowBlur(enabled: Boolean) {
        context.glassDataStore.edit { it[Keys.ENABLE_WINDOW_BLUR] = enabled }
    }

    suspend fun setSidebarOnLeft(onLeft: Boolean) {
        context.glassDataStore.edit { it[Keys.SIDEBAR_ON_LEFT] = onLeft }
    }

    suspend fun setPreferNativeFreeform(prefer: Boolean) {
        context.glassDataStore.edit { it[Keys.PREFER_NATIVE_FREEFORM] = prefer }
    }

    suspend fun setGlassOpacity(opacity: Float) {
        context.glassDataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.08f, 0.72f) }
    }

    suspend fun saveQuickNote(note: String) {
        context.glassDataStore.edit { it[Keys.SAVED_QUICK_NOTE] = note }
    }

    suspend fun recordRecentPackage(packageName: String) {
        context.glassDataStore.edit { prefs ->
            val current = prefs[Keys.RECENT_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() && it != packageName }
                ?: emptyList()
            val updated = (listOf(packageName) + current).take(6)
            prefs[Keys.RECENT_PACKAGES] = updated.joinToString("|")
        }
    }
}
