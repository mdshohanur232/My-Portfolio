package com.example.model

import android.media.AudioManager

enum class AudioStreamOption(val streamType: Int, val label: String, val subtitle: String) {
  MEDIA(
    streamType = AudioManager.STREAM_MUSIC,
    label = "Media",
    subtitle = "Music, videos, games, and browser audio",
  ),
  RINGTONE(
    streamType = AudioManager.STREAM_RING,
    label = "Ringtone",
    subtitle = "Incoming call ringer volume",
  ),
  ALARM(
    streamType = AudioManager.STREAM_ALARM,
    label = "Alarm",
    subtitle = "Clock and timer alarm alerts",
  ),
}

enum class DockPosition(val label: String) {
  TOP_LEFT("Top Left"),
  TOP_RIGHT("Top Right"),
  BOTTOM_LEFT("Bottom Left"),
  BOTTOM_RIGHT("Bottom Right"),
}

enum class ThemePreference(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

data class OverlaySettings(
  val overlayEnabled: Boolean = false,
  val iconSizeDp: Int = 52,
  val iconAlpha: Float = 0.88f,
  val defaultPosition: DockPosition = DockPosition.BOTTOM_RIGHT,
  val snapToCorner: Boolean = true,
  val autoStartOnBoot: Boolean = false,
  val selectedStream: AudioStreamOption = AudioStreamOption.MEDIA,
  val themePreference: ThemePreference = ThemePreference.SYSTEM,
  val iconXFraction: Float? = null,
  val iconYFraction: Float? = null,
)
