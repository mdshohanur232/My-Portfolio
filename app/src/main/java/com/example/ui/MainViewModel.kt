package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FloatingVolumeApp
import com.example.audio.VolumeState
import com.example.model.AudioStreamOption
import com.example.model.DockPosition
import com.example.model.OverlaySettings
import com.example.model.ThemePreference
import com.example.service.FloatingVolumeService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
  val canDrawOverlays: Boolean = false,
  val hasNotificationPermission: Boolean = true,
)

data class MainUiState(
  val settings: OverlaySettings = OverlaySettings(),
  val volumeState: VolumeState = VolumeState(),
  val permissions: PermissionStatus = PermissionStatus(),
  val isServiceRunning: Boolean = false,
  val pendingEnableAfterPermission: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as FloatingVolumeApp
  private val settingsRepository = app.settingsRepository
  private val audioController = app.audioController

  private val permissionsFlow = MutableStateFlow(readPermissions())
  private val pendingEnableFlow = MutableStateFlow(false)

  val uiState: StateFlow<MainUiState> =
    combine(
        settingsRepository.settingsFlow,
        audioController.volumeState,
        permissionsFlow,
        settingsRepository.serviceRunningFlow,
        pendingEnableFlow,
      ) { settings, volume, perms, serviceRunning, pendingEnable ->
        MainUiState(
          settings = settings,
          volumeState = volume,
          permissions = perms,
          isServiceRunning = serviceRunning,
          pendingEnableAfterPermission = pendingEnable,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(permissions = readPermissions()),
      )

  init {
    audioController.startObserving()
    viewModelScope.launch {
      settingsRepository.settingsFlow.collect { settings ->
        audioController.setActiveStream(settings.selectedStream)
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    if (!settingsRepository.serviceRunningFlow.value) {
      audioController.stopObserving()
    }
  }

  fun refreshPermissionsAndSyncService() {
    val perms = readPermissions()
    permissionsFlow.value = perms

    viewModelScope.launch {
      val currentState = uiState.value
      if (pendingEnableFlow.value && perms.canDrawOverlays) {
        pendingEnableFlow.value = false
        setOverlayEnabled(true)
      } else if (currentState.settings.overlayEnabled && perms.canDrawOverlays && !currentState.isServiceRunning) {
        startOverlayService()
      } else if (currentState.settings.overlayEnabled && !perms.canDrawOverlays) {
        settingsRepository.setOverlayEnabled(false)
        stopOverlayService()
      }
    }
  }

  fun markPendingEnableOnOverlayPermission() {
    pendingEnableFlow.value = true
  }

  fun setOverlayEnabled(enabled: Boolean) {
    val perms = readPermissions()
    permissionsFlow.value = perms
    if (enabled && !perms.canDrawOverlays) {
      pendingEnableFlow.value = true
      return
    }
    viewModelScope.launch {
      settingsRepository.setOverlayEnabled(enabled)
      if (enabled) {
        startOverlayService()
      } else {
        stopOverlayService()
      }
    }
  }

  fun toggleOverlayPanelPreview() {
    if (!readPermissions().canDrawOverlays) return
    val intent =
      android.content.Intent(app, FloatingVolumeService::class.java).apply {
        action = FloatingVolumeService.ACTION_TOGGLE_PANEL
      }
    try {
      ContextCompat.startForegroundService(app, intent)
    } catch (_: Exception) {}
  }

  fun setIconSizeDp(sizeDp: Int) {
    viewModelScope.launch { settingsRepository.setIconSizeDp(sizeDp) }
  }

  fun setIconAlpha(alpha: Float) {
    viewModelScope.launch { settingsRepository.setIconAlpha(alpha) }
  }

  fun setDefaultPosition(position: DockPosition) {
    viewModelScope.launch { settingsRepository.setDefaultPosition(position, resetSavedPosition = true) }
  }

  fun setSnapToCorner(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setSnapToCorner(enabled) }
  }

  fun setAutoStartOnBoot(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setAutoStartOnBoot(enabled) }
  }

  fun setSelectedStream(stream: AudioStreamOption) {
    audioController.setActiveStream(stream)
    viewModelScope.launch { settingsRepository.setSelectedStream(stream) }
  }

  fun setThemePreference(theme: ThemePreference) {
    viewModelScope.launch { settingsRepository.setThemePreference(theme) }
  }

  fun resetIconPosition() {
    viewModelScope.launch { settingsRepository.clearSavedIconPosition() }
  }

  fun setVolumeFraction(fraction: Float) {
    audioController.setVolumeFraction(fraction, uiState.value.settings.selectedStream)
  }

  fun stepVolumeUp() {
    audioController.stepUp(uiState.value.settings.selectedStream)
  }

  fun stepVolumeDown() {
    audioController.stepDown(uiState.value.settings.selectedStream)
  }

  fun toggleMute() {
    audioController.toggleMute(uiState.value.settings.selectedStream)
  }

  private fun startOverlayService() {
    try {
      ContextCompat.startForegroundService(app, FloatingVolumeService.startIntent(app))
    } catch (_: Exception) {}
  }

  private fun stopOverlayService() {
    try {
      app.stopService(FloatingVolumeService.startIntent(app))
    } catch (_: Exception) {}
  }

  private fun readPermissions(): PermissionStatus {
    val canDrawOverlays = Settings.canDrawOverlays(app)
    val hasNotifications =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    return PermissionStatus(
      canDrawOverlays = canDrawOverlays,
      hasNotificationPermission = hasNotifications,
    )
  }
}
