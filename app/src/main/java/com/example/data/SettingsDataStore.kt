package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "whatsapp_classic_prefs")

enum class FontSizeTier(val label: String, val deltaSp: Float) {
  SMALL("Мелкий", -1.5f),
  MEDIUM("Обычный", 0f),
  LARGE("Крупный", 2.5f);

  companion object {
    fun fromRaw(raw: String?): FontSizeTier =
      entries.firstOrNull { it.name == raw } ?: MEDIUM
  }
}

data class ClientSettings(
  val showDoodleWallpaper: Boolean = true,
  val enterIsSend: Boolean = false,
  val fontSizeTier: FontSizeTier = FontSizeTier.MEDIUM,
  val classicSoundsEnabled: Boolean = true,
)

class SettingsDataStore(context: Context) {
  private val appContext = context.applicationContext

  private object Keys {
    val SHOW_DOODLE = booleanPreferencesKey("show_doodle_wallpaper")
    val ENTER_IS_SEND = booleanPreferencesKey("enter_is_send")
    val FONT_SIZE_TIER = stringPreferencesKey("font_size_tier")
    val CLASSIC_SOUNDS = booleanPreferencesKey("classic_sounds_enabled")
  }

  val settingsFlow: Flow<ClientSettings> =
    appContext.settingsDataStore.data.map { prefs ->
      ClientSettings(
        showDoodleWallpaper = prefs[Keys.SHOW_DOODLE] ?: true,
        enterIsSend = prefs[Keys.ENTER_IS_SEND] ?: false,
        fontSizeTier = FontSizeTier.fromRaw(prefs[Keys.FONT_SIZE_TIER]),
        classicSoundsEnabled = prefs[Keys.CLASSIC_SOUNDS] ?: true,
      )
    }

  suspend fun setShowDoodleWallpaper(enabled: Boolean) {
    appContext.settingsDataStore.edit { it[Keys.SHOW_DOODLE] = enabled }
  }

  suspend fun setEnterIsSend(enabled: Boolean) {
    appContext.settingsDataStore.edit { it[Keys.ENTER_IS_SEND] = enabled }
  }

  suspend fun setFontSizeTier(tier: FontSizeTier) {
    appContext.settingsDataStore.edit { it[Keys.FONT_SIZE_TIER] = tier.name }
  }

  suspend fun setClassicSoundsEnabled(enabled: Boolean) {
    appContext.settingsDataStore.edit { it[Keys.CLASSIC_SOUNDS] = enabled }
  }
}
