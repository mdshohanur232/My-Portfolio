package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioStreamOption
import com.example.model.DockPosition
import com.example.model.OverlaySettings
import com.example.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

private val Context.overlayDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "floating_volume_settings")

class SettingsRepository(private val context: Context) {

  private object Keys {
    val OVERLAY_ENABLED = booleanPreferencesKey("overlay_enabled")
    val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
    val ICON_ALPHA = floatPreferencesKey("icon_alpha")
    val DEFAULT_POSITION = stringPreferencesKey("default_position")
    val SNAP_TO_CORNER = booleanPreferencesKey("snap_to_corner")
    val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
    val SELECTED_STREAM = stringPreferencesKey("selected_stream")
    val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
    val ICON_X_FRACTION = floatPreferencesKey("icon_x_fraction")
    val ICON_Y_FRACTION = floatPreferencesKey("icon_y_fraction")
  }

  private val _serviceRunningFlow = MutableStateFlow(false)
  val serviceRunningFlow: StateFlow<Boolean> = _serviceRunningFlow.asStateFlow()

  fun setServiceRunning(running: Boolean) {
    _serviceRunningFlow.value = running
  }

  val settingsFlow: Flow<OverlaySettings> =
    context.overlayDataStore.data.map { prefs ->
      OverlaySettings(
        overlayEnabled = prefs[Keys.OVERLAY_ENABLED] ?: false,
        iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 52).coerceIn(40, 72),
        iconAlpha = (prefs[Keys.ICON_ALPHA] ?: 0.88f).coerceIn(0.25f, 1.0f),
        defaultPosition =
          prefs[Keys.DEFAULT_POSITION]?.let { name ->
            DockPosition.entries.firstOrNull { it.name == name }
          } ?: DockPosition.BOTTOM_RIGHT,
        snapToCorner = prefs[Keys.SNAP_TO_CORNER] ?: true,
        autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
        selectedStream =
          prefs[Keys.SELECTED_STREAM]?.let { name ->
            AudioStreamOption.entries.firstOrNull { it.name == name }
          } ?: AudioStreamOption.MEDIA,
        themePreference =
          prefs[Keys.THEME_PREFERENCE]?.let { name ->
            ThemePreference.entries.firstOrNull { it.name == name }
          } ?: ThemePreference.SYSTEM,
        iconXFraction = prefs[Keys.ICON_X_FRACTION],
        iconYFraction = prefs[Keys.ICON_Y_FRACTION],
      )
    }

  suspend fun setOverlayEnabled(enabled: Boolean) {
    context.overlayDataStore.edit { it[Keys.OVERLAY_ENABLED] = enabled }
  }

  suspend fun setIconSizeDp(sizeDp: Int) {
    context.overlayDataStore.edit { it[Keys.ICON_SIZE_DP] = sizeDp.coerceIn(40, 72) }
  }

  suspend fun setIconAlpha(alpha: Float) {
    context.overlayDataStore.edit { it[Keys.ICON_ALPHA] = alpha.coerceIn(0.25f, 1.0f) }
  }

  suspend fun setDefaultPosition(position: DockPosition, resetSavedPosition: Boolean = true) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.DEFAULT_POSITION] = position.name
      if (resetSavedPosition) {
        prefs.remove(Keys.ICON_X_FRACTION)
        prefs.remove(Keys.ICON_Y_FRACTION)
      }
    }
  }

  suspend fun setSnapToCorner(enabled: Boolean) {
    context.overlayDataStore.edit { it[Keys.SNAP_TO_CORNER] = enabled }
  }

  suspend fun setAutoStartOnBoot(enabled: Boolean) {
    context.overlayDataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
  }

  suspend fun setSelectedStream(stream: AudioStreamOption) {
    context.overlayDataStore.edit { it[Keys.SELECTED_STREAM] = stream.name }
  }

  suspend fun setThemePreference(theme: ThemePreference) {
    context.overlayDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
  }

  suspend fun saveIconPositionFraction(xFraction: Float, yFraction: Float) {
    context.overlayDataStore.edit { prefs ->
      prefs[Keys.ICON_X_FRACTION] = xFraction.coerceIn(0f, 1f)
      prefs[Keys.ICON_Y_FRACTION] = yFraction.coerceIn(0f, 1f)
    }
  }

  suspend fun clearSavedIconPosition() {
    context.overlayDataStore.edit { prefs ->
      prefs.remove(Keys.ICON_X_FRACTION)
      prefs.remove(Keys.ICON_Y_FRACTION)
    }
  }
}
