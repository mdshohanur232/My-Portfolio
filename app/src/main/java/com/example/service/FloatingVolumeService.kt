package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.FloatingVolumeApp
import com.example.MainActivity
import com.example.R
import com.example.model.DockPosition
import com.example.model.OverlaySettings
import com.example.ui.theme.FloatingVolumeTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FloatingVolumeService : Service() {

  companion object {
    const val ACTION_START = "com.example.action.START_FLOATING_VOLUME"
    const val ACTION_STOP = "com.example.action.STOP_FLOATING_VOLUME"
    const val ACTION_TOGGLE_PANEL = "com.example.action.TOGGLE_VOLUME_PANEL"

    private const val CHANNEL_ID = "floating_volume_service_channel"
    private const val NOTIFICATION_ID = 4101

    fun startIntent(context: Context): Intent =
      Intent(context, FloatingVolumeService::class.java).apply { action = ACTION_START }

    fun stopIntent(context: Context): Intent =
      Intent(context, FloatingVolumeService::class.java).apply { action = ACTION_STOP }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private lateinit var windowManager: WindowManager
  private val app by lazy { application as FloatingVolumeApp }
  private val settingsRepository by lazy { app.settingsRepository }
  private val audioController by lazy { app.audioController }

  private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
  private var iconContainer: DraggableIconContainer? = null
  private var iconLayoutParams: WindowManager.LayoutParams? = null
  private var panelOverlayView: ComposeView? = null
  private var panelLayoutParams: WindowManager.LayoutParams? = null

  private var currentSettings by mutableStateOf(OverlaySettings())
  private var isPanelOpen by mutableStateOf(false)
  private var isPanelVisibleAnimated by mutableStateOf(false)
  private var panelOffsetX by mutableFloatStateOf(0f)
  private var panelOffsetY by mutableFloatStateOf(0f)

  private var dockAnimator: ValueAnimator? = null
  private var lastKnownXFraction: Float? = null
  private var lastKnownYFraction: Float? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    createNotificationChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        serviceScope.launch {
          settingsRepository.setOverlayEnabled(false)
          stopSelf()
        }
        return START_NOT_STICKY
      }
      ACTION_TOGGLE_PANEL -> {
        if (isPanelOpen) closePanel() else openPanel()
        return START_STICKY
      }
    }

    if (!Settings.canDrawOverlays(this)) {
      settingsRepository.setServiceRunning(false)
      stopSelf()
      return START_NOT_STICKY
    }

    startForegroundNotification()
    settingsRepository.setServiceRunning(true)
    audioController.startObserving()

    if (iconContainer == null) {
      setupFloatingIconOverlay()
      observeSettings()
    }

    return START_STICKY
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    applySavedOrDefaultIconPosition(currentSettings)
    clampPanelOffset()
  }

  override fun onDestroy() {
    dockAnimator?.cancel()
    removePanelImmediately()
    removeFloatingIcon()
    overlayLifecycleOwner?.onDestroy()
    overlayLifecycleOwner = null
    audioController.stopObserving()
    settingsRepository.setServiceRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun startForegroundNotification() {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopPendingIntent =
      PendingIntent.getService(
        this,
        1,
        stopIntent(this),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val notification: Notification =
      NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(getString(R.string.notification_title))
        .setContentText(getString(R.string.notification_text))
        .setContentIntent(openAppIntent)
        .setOngoing(true)
        .setSilent(true)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .addAction(0, getString(R.string.notification_action_stop), stopPendingIntent)
        .build()

    val fgsType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      } else {
        0
      }

    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
          }
      manager.createNotificationChannel(channel)
    }
  }

  private fun overlayWindowType(): Int =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    } else {
      @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
    }

  private fun setupFloatingIconOverlay() {
    val lifecycleOwner = OverlayLifecycleOwner().also { it.onCreate() }
    overlayLifecycleOwner = lifecycleOwner

    val container =
      DraggableIconContainer(
        context = this,
        onDragMove = { newX, newY ->
          dockAnimator?.cancel()
          val params = iconLayoutParams ?: return@DraggableIconContainer
          val bounds = computeDragBounds(currentSettings.iconSizeDp)
          params.x = newX.coerceIn(bounds.minX, bounds.maxX)
          params.y = newY.coerceIn(bounds.minY, bounds.maxY)
          updateIconLayoutSafe()
        },
        onDragComplete = { finishIconDrag() },
      )

    val composeView =
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setViewTreeLifecycleOwner(lifecycleOwner)
        setViewTreeViewModelStoreOwner(lifecycleOwner)
        setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        setContent {
          val volumeState by audioController.volumeState.collectAsStateWithLifecycle()
          FloatingVolumeTheme(themePreference = currentSettings.themePreference) {
            FloatingIconBubble(
              settings = currentSettings,
              volumeState = volumeState,
              isPanelOpen = isPanelOpen,
              onClick = { if (isPanelOpen) closePanel() else openPanel() },
            )
          }
        }
      }

    container.setViewTreeLifecycleOwner(lifecycleOwner)
    container.setViewTreeViewModelStoreOwner(lifecycleOwner)
    container.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
    container.addView(composeView)

    val params =
      WindowManager.LayoutParams(
          WindowManager.LayoutParams.WRAP_CONTENT,
          WindowManager.LayoutParams.WRAP_CONTENT,
          overlayWindowType(),
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
          PixelFormat.TRANSLUCENT,
        )
        .apply {
          gravity = Gravity.TOP or Gravity.START
          x = 24
          y = 240
        }

    iconContainer = container
    iconLayoutParams = params

    try {
      windowManager.addView(container, params)
    } catch (_: Exception) {
      stopSelf()
    }
  }

  private fun observeSettings() {
    serviceScope.launch {
      settingsRepository.settingsFlow.collectLatest { settings ->
        val sizeChanged = currentSettings.iconSizeDp != settings.iconSizeDp
        val defaultChanged = currentSettings.defaultPosition != settings.defaultPosition
        val savedCleared =
          (settings.iconXFraction == null || settings.iconYFraction == null) &&
            (lastKnownXFraction != null || lastKnownYFraction != null)

        currentSettings = settings
        audioController.setActiveStream(settings.selectedStream)

        if (!settings.overlayEnabled) {
          stopSelf()
          return@collectLatest
        }

        if (
          lastKnownXFraction == null ||
            sizeChanged ||
            savedCleared ||
            (defaultChanged && settings.iconXFraction == null)
        ) {
          lastKnownXFraction = settings.iconXFraction
          lastKnownYFraction = settings.iconYFraction
          applySavedOrDefaultIconPosition(settings)
        }
      }
    }
  }

  private fun openPanel() {
    if (isPanelOpen) return
    isPanelOpen = true

    val lifecycleOwner = overlayLifecycleOwner ?: return
    val iconParams = iconLayoutParams ?: return
    val (screenW, screenH) = getScreenSizePx()
    val panelW = dpToPx(128)
    val panelH = dpToPx(380)
    val iconPx = dpToPx(currentSettings.iconSizeDp + 8)
    val edgeMargin = dpToPx(12)

    val initialX =
      if (iconParams.x + iconPx / 2 > screenW / 2) {
        (iconParams.x - panelW - dpToPx(10)).coerceIn(edgeMargin, (screenW - panelW - edgeMargin).coerceAtLeast(edgeMargin))
      } else {
        (iconParams.x + iconPx + dpToPx(10)).coerceIn(edgeMargin, (screenW - panelW - edgeMargin).coerceAtLeast(edgeMargin))
      }

    val initialY =
      (iconParams.y - panelH / 3).coerceIn(dpToPx(40), (screenH - panelH - dpToPx(48)).coerceAtLeast(dpToPx(40)))

    panelOffsetX = initialX.toFloat()
    panelOffsetY = initialY.toFloat()

    val panelView =
      ComposeView(this).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setViewTreeLifecycleOwner(lifecycleOwner)
        setViewTreeViewModelStoreOwner(lifecycleOwner)
        setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        setContent {
          val volumeState by audioController.volumeState.collectAsStateWithLifecycle()
          FloatingVolumeTheme(themePreference = currentSettings.themePreference) {
            FloatingPanelOverlayHost(
              visible = isPanelVisibleAnimated,
              volumeState = volumeState,
              panelOffsetX = panelOffsetX,
              panelOffsetY = panelOffsetY,
              onDragPanel = { dx, dy ->
                val (sw, sh) = getScreenSizePx()
                val maxX = (sw - panelW - edgeMargin).coerceAtLeast(edgeMargin).toFloat()
                val maxY = (sh - panelH - dpToPx(32)).coerceAtLeast(dpToPx(32)).toFloat()
                panelOffsetX = (panelOffsetX + dx).coerceIn(edgeMargin.toFloat(), maxX)
                panelOffsetY = (panelOffsetY + dy).coerceIn(dpToPx(32).toFloat(), maxY)
              },
              onVolumeFractionChange = { fraction ->
                audioController.setVolumeFraction(fraction, currentSettings.selectedStream)
              },
              onVolumeUp = { audioController.stepUp(currentSettings.selectedStream) },
              onVolumeDown = { audioController.stepDown(currentSettings.selectedStream) },
              onToggleMute = { audioController.toggleMute(currentSettings.selectedStream) },
              onDismiss = { closePanel() },
            )
          }
        }
      }

    val params =
      WindowManager.LayoutParams(
          WindowManager.LayoutParams.MATCH_PARENT,
          WindowManager.LayoutParams.MATCH_PARENT,
          overlayWindowType(),
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
          PixelFormat.TRANSLUCENT,
        )
        .apply { gravity = Gravity.TOP or Gravity.START }

    panelOverlayView = panelView
    panelLayoutParams = params

    try {
      windowManager.addView(panelView, params)
      isPanelVisibleAnimated = true
    } catch (_: Exception) {
      isPanelOpen = false
      isPanelVisibleAnimated = false
      panelOverlayView = null
    }
  }

  private fun closePanel() {
    if (!isPanelOpen) return
    isPanelVisibleAnimated = false
    serviceScope.launch {
      delay(170)
      if (!isPanelVisibleAnimated) {
        removePanelImmediately()
        isPanelOpen = false
      }
    }
  }

  private fun removePanelImmediately() {
    panelOverlayView?.let { view ->
      try {
        windowManager.removeViewImmediate(view)
      } catch (_: Exception) {
        try {
          windowManager.removeView(view)
        } catch (_: Exception) {}
      }
    }
    panelOverlayView = null
    panelLayoutParams = null
  }

  private fun removeFloatingIcon() {
    iconContainer?.let { view ->
      try {
        windowManager.removeViewImmediate(view)
      } catch (_: Exception) {
        try {
          windowManager.removeView(view)
        } catch (_: Exception) {}
      }
    }
    iconContainer = null
    iconLayoutParams = null
  }

  private fun finishIconDrag() {
    val params = iconLayoutParams ?: return
    val bounds = computeDragBounds(currentSettings.iconSizeDp)

    val targetX: Int
    val targetY: Int

    if (currentSettings.snapToCorner) {
      val midX = (bounds.minX + bounds.maxX) / 2
      val midY = (bounds.minY + bounds.maxY) / 2
      targetX = if (params.x <= midX) bounds.minX else bounds.maxX
      targetY = if (params.y <= midY) bounds.minY else bounds.maxY
      animateIconTo(targetX, targetY) {
        persistPosition(targetX, targetY, bounds)
      }
    } else {
      targetX = params.x.coerceIn(bounds.minX, bounds.maxX)
      targetY = params.y.coerceIn(bounds.minY, bounds.maxY)
      persistPosition(targetX, targetY, bounds)
    }
  }

  private fun animateIconTo(targetX: Int, targetY: Int, onEnd: () -> Unit) {
    val params = iconLayoutParams ?: return
    val startX = params.x
    val startY = params.y
    dockAnimator?.cancel()
    dockAnimator =
      ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 220L
        interpolator = DecelerateInterpolator()
        addUpdateListener { anim ->
          val t = anim.animatedValue as Float
          params.x = (startX + (targetX - startX) * t).roundToInt()
          params.y = (startY + (targetY - startY) * t).roundToInt()
          updateIconLayoutSafe()
        }
        addListener(
          object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
              onEnd()
            }
          }
        )
        start()
      }
  }

  private fun persistPosition(x: Int, y: Int, bounds: DragBounds) {
    val spanX = (bounds.maxX - bounds.minX).coerceAtLeast(1)
    val spanY = (bounds.maxY - bounds.minY).coerceAtLeast(1)
    val xFrac = ((x - bounds.minX).toFloat() / spanX).coerceIn(0f, 1f)
    val yFrac = ((y - bounds.minY).toFloat() / spanY).coerceIn(0f, 1f)
    lastKnownXFraction = xFrac
    lastKnownYFraction = yFrac
    serviceScope.launch { settingsRepository.saveIconPositionFraction(xFrac, yFrac) }
  }

  private fun applySavedOrDefaultIconPosition(settings: OverlaySettings) {
    val params = iconLayoutParams ?: return
    val bounds = computeDragBounds(settings.iconSizeDp)

    val xFrac = settings.iconXFraction
    val yFrac = settings.iconYFraction

    if (xFrac != null && yFrac != null) {
      params.x = (bounds.minX + (bounds.maxX - bounds.minX) * xFrac).roundToInt().coerceIn(bounds.minX, bounds.maxX)
      params.y = (bounds.minY + (bounds.maxY - bounds.minY) * yFrac).roundToInt().coerceIn(bounds.minY, bounds.maxY)
    } else {
      when (settings.defaultPosition) {
        DockPosition.TOP_LEFT -> {
          params.x = bounds.minX
          params.y = bounds.minY
        }
        DockPosition.TOP_RIGHT -> {
          params.x = bounds.maxX
          params.y = bounds.minY
        }
        DockPosition.BOTTOM_LEFT -> {
          params.x = bounds.minX
          params.y = bounds.maxY
        }
        DockPosition.BOTTOM_RIGHT -> {
          params.x = bounds.maxX
          params.y = bounds.maxY
        }
      }
    }
    updateIconLayoutSafe()
  }

  private fun clampPanelOffset() {
    val (sw, sh) = getScreenSizePx()
    val panelW = dpToPx(128)
    val panelH = dpToPx(380)
    val margin = dpToPx(12)
    panelOffsetX = panelOffsetX.coerceIn(margin.toFloat(), (sw - panelW - margin).coerceAtLeast(margin).toFloat())
    panelOffsetY = panelOffsetY.coerceIn(dpToPx(32).toFloat(), (sh - panelH - dpToPx(32)).coerceAtLeast(dpToPx(32)).toFloat())
  }

  private fun updateIconLayoutSafe() {
    val container = iconContainer ?: return
    val params = iconLayoutParams ?: return
    try {
      windowManager.updateViewLayout(container, params)
    } catch (_: Exception) {}
  }

  private data class DragBounds(val minX: Int, val maxX: Int, val minY: Int, val maxY: Int)

  private fun computeDragBounds(iconSizeDp: Int): DragBounds {
    val (sw, sh) = getScreenSizePx()
    val iconPx = dpToPx(iconSizeDp + 8)
    val sideMargin = dpToPx(12)
    val topMargin = dpToPx(44)
    val bottomMargin = dpToPx(56)
    return DragBounds(
      minX = sideMargin,
      maxX = (sw - iconPx - sideMargin).coerceAtLeast(sideMargin),
      minY = topMargin,
      maxY = (sh - iconPx - bottomMargin).coerceAtLeast(topMargin),
    )
  }

  private fun getScreenSizePx(): Pair<Int, Int> {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      bounds.width() to bounds.height()
    } else {
      val point = Point()
      @Suppress("DEPRECATION") windowManager.defaultDisplay.getSize(point)
      point.x to point.y
    }
  }

  private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).roundToInt()

  private inner class DraggableIconContainer(
    context: Context,
    private val onDragMove: (newX: Int, newY: Int) -> Unit,
    private val onDragComplete: () -> Unit,
  ) : FrameLayout(context) {

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var startWindowX = 0
    private var startWindowY = 0
    private var startRawX = 0f
    private var startRawY = 0f
    private var isDragging = false

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
      when (ev.actionMasked) {
        MotionEvent.ACTION_DOWN -> {
          val params = iconLayoutParams ?: return false
          startWindowX = params.x
          startWindowY = params.y
          startRawX = ev.rawX
          startRawY = ev.rawY
          isDragging = false
          return false
        }
        MotionEvent.ACTION_MOVE -> {
          val dx = ev.rawX - startRawX
          val dy = ev.rawY - startRawY
          if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
            isDragging = true
            return true
          }
        }
      }
      return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
      when (event.actionMasked) {
        MotionEvent.ACTION_MOVE -> {
          if (isDragging) {
            val newX = (startWindowX + (event.rawX - startRawX)).roundToInt()
            val newY = (startWindowY + (event.rawY - startRawY)).roundToInt()
            onDragMove(newX, newY)
            return true
          }
        }
        MotionEvent.ACTION_UP,
        MotionEvent.ACTION_CANCEL -> {
          if (isDragging) {
            isDragging = false
            onDragComplete()
            return true
          }
        }
      }
      return super.onTouchEvent(event)
    }
  }
}
