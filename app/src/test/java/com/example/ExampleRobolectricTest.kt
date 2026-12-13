package com.example

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.example.audio.SystemAudioController
import com.example.model.AudioStreamOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Floating Volume Controller", appName)
  }

  @Test
  fun `audio controller updates media volume without modifying ringtone or alarm`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val controller = SystemAudioController(context)

    val initialRing = audioManager.getStreamVolume(AudioManager.STREAM_RING)
    val initialAlarm = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)

    controller.setActiveStream(AudioStreamOption.MEDIA)
    controller.setVolumeFraction(0.6f, AudioStreamOption.MEDIA)

    val state = controller.volumeState.value
    assertEquals(AudioStreamOption.MEDIA, state.stream)
    assertTrue(state.percentage in 50..70)
    assertEquals(initialRing, audioManager.getStreamVolume(AudioManager.STREAM_RING))
    assertEquals(initialAlarm, audioManager.getStreamVolume(AudioManager.STREAM_ALARM))
  }

  @Test
  fun `audio controller step up and down adjust active stream`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val controller = SystemAudioController(context)

    controller.setActiveStream(AudioStreamOption.MEDIA)
    controller.setVolumeFraction(0.5f, AudioStreamOption.MEDIA)
    val midIndex = controller.volumeState.value.currentIndex

    controller.stepUp(AudioStreamOption.MEDIA)
    assertTrue(controller.volumeState.value.currentIndex >= midIndex)

    controller.stepDown(AudioStreamOption.MEDIA)
    assertEquals(midIndex, controller.volumeState.value.currentIndex)
  }
}
