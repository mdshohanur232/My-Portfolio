package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainScreen
import com.example.ui.MainViewModel
import com.example.ui.theme.FloatingVolumeTheme

class MainActivity : ComponentActivity() {

  private val viewModel: MainViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      val overlayPermissionLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.StartActivityForResult()
        ) {
          viewModel.refreshPermissionsAndSyncService()
        }

      val notificationPermissionLauncher =
        rememberLauncherForActivityResult(
          contract = ActivityResultContracts.RequestPermission()
        ) {
          viewModel.refreshPermissionsAndSyncService()
        }

      LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshPermissionsAndSyncService()
      }

      FloatingVolumeTheme(themePreference = uiState.settings.themePreference) {
        MainScreen(
          uiState = uiState,
          onRequestOverlayPermission = {
            viewModel.markPendingEnableOnOverlayPermission()
            val intent =
              Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName"),
              )
            overlayPermissionLauncher.launch(intent)
          },
          onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
          },
          onToggleOverlay = { enabled ->
            if (enabled && !Settings.canDrawOverlays(this)) {
              viewModel.markPendingEnableOnOverlayPermission()
              val intent =
                Intent(
                  Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                  Uri.parse("package:$packageName"),
                )
              overlayPermissionLauncher.launch(intent)
            } else {
              viewModel.setOverlayEnabled(enabled)
            }
          },
          onTestPanel = { viewModel.toggleOverlayPanelPreview() },
          onSelectStream = { viewModel.setSelectedStream(it) },
          onVolumeFractionChange = { viewModel.setVolumeFraction(it) },
          onVolumeUp = { viewModel.stepVolumeUp() },
          onVolumeDown = { viewModel.stepVolumeDown() },
          onToggleMute = { viewModel.toggleMute() },
          onIconSizeChange = { viewModel.setIconSizeDp(it) },
          onIconAlphaChange = { viewModel.setIconAlpha(it) },
          onSelectDefaultPosition = { viewModel.setDefaultPosition(it) },
          onToggleSnapToCorner = { viewModel.setSnapToCorner(it) },
          onToggleAutoStartOnBoot = { viewModel.setAutoStartOnBoot(it) },
          onSelectTheme = { viewModel.setThemePreference(it) },
          onResetPosition = { viewModel.resetIconPosition() },
        )
      }
    }
  }
}
