package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.model.AudioStreamOption
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VolumeState(
  val stream: AudioStreamOption = AudioStreamOption.MEDIA,
  val currentIndex: Int = 0,
  val minIndex: Int = 0,
  val maxIndex: Int = 15,
  val percentage: Int = 0,
  val isMuted: Boolean = false,
) {
  val fraction: Float
    get() =
      if (maxIndex <= minIndex) 0f
      else ((currentIndex - minIndex).toFloat() / (maxIndex - minIndex)).coerceIn(0f, 1f)
}

class SystemAudioController(private val context: Context) {

  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  private var activeStream: AudioStreamOption = AudioStreamOption.MEDIA
  private val lastNonZeroByStream = mutableMapOf<AudioStreamOption, Int>()

  private val _volumeState = MutableStateFlow(readVolumeState(AudioStreamOption.MEDIA))
  val volumeState: StateFlow<VolumeState> = _volumeState.asStateFlow()

  private var observersRegistered = false

  private val volumeContentObserver =
    object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        refresh()
      }
    }

  private val volumeBroadcastReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        refresh()
      }
    }

  fun startObserving() {
    if (observersRegistered) return
    observersRegistered = true

    context.contentResolver.registerContentObserver(
      Settings.System.CONTENT_URI,
      true,
      volumeContentObserver,
    )

    val filter =
      IntentFilter().apply {
        addAction("android.media.VOLUME_CHANGED_ACTION")
        addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
      }
    try {
      ContextCompat.registerReceiver(
        context,
        volumeBroadcastReceiver,
        filter,
        ContextCompat.RECEIVER_EXPORTED,
      )
    } catch (_: Exception) {
      // ContentObserver remains active as primary fallback if receiver registration fails.
    }

    refresh()
  }

  fun stopObserving() {
    if (!observersRegistered) return
    observersRegistered = false
    try {
      context.contentResolver.unregisterContentObserver(volumeContentObserver)
    } catch (_: Exception) {}
    try {
      context.unregisterReceiver(volumeBroadcastReceiver)
    } catch (_: Exception) {}
  }

  fun setActiveStream(stream: AudioStreamOption) {
    if (activeStream != stream) {
      activeStream = stream
    }
    refresh()
  }

  fun refresh() {
    _volumeState.value = readVolumeState(activeStream)
  }

  fun setVolumeFraction(fraction: Float, stream: AudioStreamOption = activeStream) {
    val clamped = fraction.coerceIn(0f, 1f)
    val state = readVolumeState(stream)
    val range = (state.maxIndex - state.minIndex).coerceAtLeast(1)
    val targetIndex = (state.minIndex + (clamped * range).roundToInt()).coerceIn(state.minIndex, state.maxIndex)

    if (targetIndex != state.currentIndex) {
      try {
        audioManager.setStreamVolume(stream.streamType, targetIndex, 0)
      } catch (_: SecurityException) {
        // Ignore if device Do Not Disturb restricts ringtone modification.
      }
    }
    if (targetIndex > state.minIndex) {
      lastNonZeroByStream[stream] = targetIndex
    }
    if (stream == activeStream) {
      _volumeState.value = readVolumeState(stream)
    }
  }

  fun stepUp(stream: AudioStreamOption = activeStream) {
    try {
      audioManager.adjustStreamVolume(stream.streamType, AudioManager.ADJUST_RAISE, 0)
    } catch (_: SecurityException) {}
    if (stream == activeStream) {
      _volumeState.value = readVolumeState(stream)
    }
  }

  fun stepDown(stream: AudioStreamOption = activeStream) {
    try {
      audioManager.adjustStreamVolume(stream.streamType, AudioManager.ADJUST_LOWER, 0)
    } catch (_: SecurityException) {}
    if (stream == activeStream) {
      _volumeState.value = readVolumeState(stream)
    }
  }

  fun toggleMute(stream: AudioStreamOption = activeStream) {
    val state = readVolumeState(stream)
    val currentlyMuted = state.isMuted || state.currentIndex <= state.minIndex
    try {
      if (currentlyMuted) {
        val fallback = ((state.maxIndex - state.minIndex) * 0.4f).roundToInt() + state.minIndex
        val restoreIndex = (lastNonZeroByStream[stream] ?: fallback).coerceIn(
          (state.minIndex + 1).coerceAtMost(state.maxIndex),
          state.maxIndex,
        )
        audioManager.setStreamVolume(stream.streamType, restoreIndex, 0)
      } else {
        if (state.currentIndex > state.minIndex) {
          lastNonZeroByStream[stream] = state.currentIndex
        }
        audioManager.setStreamVolume(stream.streamType, state.minIndex, 0)
      }
    } catch (_: SecurityException) {}

    if (stream == activeStream) {
      _volumeState.value = readVolumeState(stream)
    }
  }

  fun readVolumeState(stream: AudioStreamOption): VolumeState {
    val maxIndex = audioManager.getStreamMaxVolume(stream.streamType).coerceAtLeast(1)
    val minIndex =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        audioManager.getStreamMinVolume(stream.streamType).coerceIn(0, maxIndex - 1)
      } else {
        0
      }
    val currentIndex = audioManager.getStreamVolume(stream.streamType).coerceIn(minIndex, maxIndex)
    if (currentIndex > minIndex) {
      lastNonZeroByStream[stream] = currentIndex
    }
    val isMuted =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        audioManager.isStreamMute(stream.streamType) || currentIndex <= minIndex
      } else {
        currentIndex <= minIndex
      }
    val range = (maxIndex - minIndex).coerceAtLeast(1)
    val percentage = (((currentIndex - minIndex).toFloat() / range) * 100f).roundToInt().coerceIn(0, 100)
    return VolumeState(
      stream = stream,
      currentIndex = currentIndex,
      minIndex = minIndex,
      maxIndex = maxIndex,
      percentage = percentage,
      isMuted = isMuted,
    )
  }
}
