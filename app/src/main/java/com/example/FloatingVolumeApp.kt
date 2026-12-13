package com.example

import android.app.Application
import com.example.audio.SystemAudioController
import com.example.data.SettingsRepository

class FloatingVolumeApp : Application() {
  lateinit var settingsRepository: SettingsRepository
    private set

  lateinit var audioController: SystemAudioController
    private set

  override fun onCreate() {
    super.onCreate()
    settingsRepository = SettingsRepository(applicationContext)
    audioController = SystemAudioController(applicationContext)
  }
}
