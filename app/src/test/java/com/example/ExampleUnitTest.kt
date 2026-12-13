package com.example

import com.example.audio.VolumeState
import com.example.model.AudioStreamOption
import com.example.model.DockPosition
import com.example.model.OverlaySettings
import com.example.model.ThemePreference
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun volumeState_fraction_handlesMinAndMaxBounds() {
    val zero = VolumeState(AudioStreamOption.MEDIA, currentIndex = 0, minIndex = 0, maxIndex = 15, percentage = 0)
    val mid = VolumeState(AudioStreamOption.MEDIA, currentIndex = 8, minIndex = 0, maxIndex = 16, percentage = 50)
    val alarm = VolumeState(AudioStreamOption.ALARM, currentIndex = 1, minIndex = 1, maxIndex = 7, percentage = 0)

    assertEquals(0f, zero.fraction, 0.001f)
    assertEquals(0.5f, mid.fraction, 0.001f)
    assertEquals(0f, alarm.fraction, 0.001f)
  }

  @Test
  fun overlaySettings_defaults_matchExpectedConfiguration() {
    val defaults = OverlaySettings()
    assertEquals(false, defaults.overlayEnabled)
    assertEquals(52, defaults.iconSizeDp)
    assertEquals(0.88f, defaults.iconAlpha, 0.001f)
    assertEquals(DockPosition.BOTTOM_RIGHT, defaults.defaultPosition)
    assertEquals(true, defaults.snapToCorner)
    assertEquals(false, defaults.autoStartOnBoot)
    assertEquals(AudioStreamOption.MEDIA, defaults.selectedStream)
    assertEquals(ThemePreference.SYSTEM, defaults.themePreference)
  }
}
