package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.FloatingVolumeApp
import com.example.service.FloatingVolumeService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    if (
      action != Intent.ACTION_BOOT_COMPLETED &&
        action != "android.intent.action.QUICKBOOT_POWERON" &&
        action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      return
    }

    val pendingResult = goAsync()
    val app = context.applicationContext as? FloatingVolumeApp ?: run {
      pendingResult.finish()
      return
    }

    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val settings = app.settingsRepository.settingsFlow.first()
        val shouldStart =
          settings.autoStartOnBoot &&
            settings.overlayEnabled &&
            Settings.canDrawOverlays(context)
        if (shouldStart) {
          ContextCompat.startForegroundService(
            context,
            FloatingVolumeService.startIntent(context),
          )
        }
      } catch (_: Exception) {
        // Guard against OS background service restrictions if overlay permission was revoked.
      } finally {
        pendingResult.finish()
      }
    }
  }
}
