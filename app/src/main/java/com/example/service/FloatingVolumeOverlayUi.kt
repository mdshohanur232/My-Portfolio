package com.example.service

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.VolumeState
import com.example.model.AudioStreamOption
import com.example.model.OverlaySettings
import kotlin.math.roundToInt

@Composable
fun FloatingIconBubble(
  settings: OverlaySettings,
  volumeState: VolumeState,
  isPanelOpen: Boolean,
  onClick: () -> Unit,
) {
  val sizeDp = settings.iconSizeDp.dp
  val animatedFraction by
    animateFloatAsState(
      targetValue = volumeState.fraction,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "bubbleVolumeArc",
    )
  val scale by
    animateFloatAsState(
      targetValue = if (isPanelOpen) 0.92f else 1f,
      animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
      label = "bubbleScale",
    )

  val surfaceColor = MaterialTheme.colorScheme.surface.copy(alpha = settings.iconAlpha)
  val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = (settings.iconAlpha * 0.7f).coerceAtLeast(0.25f))
  val trackRingColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
  val activeRingColor =
    if (volumeState.isMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
  val iconTint =
    if (volumeState.isMuted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface

  val bubbleDescription = stringResource(R.string.overlay_icon_description)
  val volumeIcon =
    when {
      volumeState.isMuted || volumeState.percentage == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
      volumeState.percentage < 35 -> Icons.AutoMirrored.Rounded.VolumeMute
      volumeState.percentage < 70 -> Icons.AutoMirrored.Rounded.VolumeDown
      else -> Icons.AutoMirrored.Rounded.VolumeUp
    }

  Box(
    modifier =
      Modifier
        .padding(4.dp)
        .size(sizeDp * scale)
        .shadow(elevation = 8.dp, shape = CircleShape, clip = false)
        .clip(CircleShape)
        .background(surfaceColor)
        .clickable(onClick = onClick)
        .semantics { contentDescription = bubbleDescription }
        .testTag("floating_icon_bubble"),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
      val strokeWidth = 3.dp.toPx()
      drawArc(
        color = trackRingColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
      )
      if (!volumeState.isMuted && animatedFraction > 0f) {
        drawArc(
          color = borderColor.copy(alpha = 0.25f),
          startAngle = -90f,
          sweepAngle = 360f,
          useCenter = false,
          style = Stroke(width = 1.dp.toPx()),
        )
        drawArc(
          color = activeRingColor,
          startAngle = -90f,
          sweepAngle = 360f * animatedFraction,
          useCenter = false,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
      }
    }

    Icon(
      imageVector = volumeIcon,
      contentDescription = null,
      tint = iconTint,
      modifier = Modifier.size((settings.iconSizeDp * 0.44f).dp),
    )
  }
}

@Composable
fun FloatingPanelOverlayHost(
  visible: Boolean,
  volumeState: VolumeState,
  panelOffsetX: Float,
  panelOffsetY: Float,
  onDragPanel: (dx: Float, dy: Float) -> Unit,
  onVolumeFractionChange: (Float) -> Unit,
  onVolumeUp: () -> Unit,
  onVolumeDown: () -> Unit,
  onToggleMute: () -> Unit,
  onDismiss: () -> Unit,
) {
  val panelDescription = stringResource(R.string.overlay_panel_description)

  Box(
    modifier =
      Modifier
        .fillMaxSize()
        .pointerInput(Unit) {
          detectTapGestures(onTap = { onDismiss() })
        }
        .testTag("overlay_dismiss_scrim")
  ) {
    AnimatedVisibility(
      visible = visible,
      enter =
        fadeIn(tween(180)) +
          scaleIn(
            initialScale = 0.86f,
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioLowBouncy,
              stiffness = Spring.StiffnessMedium,
            ),
          ),
      exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f, animationSpec = tween(150)),
      modifier =
        Modifier
          .offset { IntOffset(panelOffsetX.roundToInt(), panelOffsetY.roundToInt()) },
    ) {
      FloatingVolumePanelCard(
        volumeState = volumeState,
        panelDescription = panelDescription,
        onDragPanel = onDragPanel,
        onVolumeFractionChange = onVolumeFractionChange,
        onVolumeUp = onVolumeUp,
        onVolumeDown = onVolumeDown,
        onToggleMute = onToggleMute,
        onDismiss = onDismiss,
      )
    }
  }
}

@Composable
fun FloatingVolumePanelCard(
  volumeState: VolumeState,
  panelDescription: String,
  onDragPanel: (dx: Float, dy: Float) -> Unit,
  onVolumeFractionChange: (Float) -> Unit,
  onVolumeUp: () -> Unit,
  onVolumeDown: () -> Unit,
  onToggleMute: () -> Unit,
  onDismiss: () -> Unit,
) {
  val streamIcon =
    when (volumeState.stream) {
      AudioStreamOption.MEDIA -> Icons.Rounded.MusicNote
      AudioStreamOption.RINGTONE -> Icons.Rounded.NotificationsActive
      AudioStreamOption.ALARM -> Icons.Rounded.Alarm
    }

  val containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
  val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

  Surface(
    modifier =
      Modifier
        .width(124.dp)
        .shadow(elevation = 16.dp, shape = RoundedCornerShape(28.dp), clip = false)
        .pointerInput(Unit) {
          // Consume taps inside the panel so they don't bubble to the outside dismiss scrim.
          detectTapGestures(onTap = {})
        }
        .semantics { contentDescription = panelDescription }
        .testTag("floating_volume_panel"),
    shape = RoundedCornerShape(28.dp),
    color = containerColor,
    border = BorderStroke(1.dp, borderColor),
    tonalElevation = 6.dp,
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Draggable header with handle & close affordance
      Column(
        modifier =
          Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
              detectDragGestures { change, dragAmount ->
                change.consume()
                onDragPanel(dragAmount.x, dragAmount.y)
              }
            }
            .testTag("panel_drag_handle"),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier =
            Modifier
              .width(34.dp)
              .height(4.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = streamIcon,
              contentDescription = volumeState.stream.label,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = volumeState.stream.label,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Box(
            modifier =
              Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null,
                  onClick = onDismiss,
                )
                .testTag("panel_close_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = stringResource(R.string.close_panel),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      // Percentage Readout
      Text(
        text = "${volumeState.percentage}%",
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
        color =
          if (volumeState.isMuted) MaterialTheme.colorScheme.error
          else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("panel_volume_percentage"),
      )

      // Dedicated Volume Up (+) Button
      FilledTonalIconButton(
        onClick = onVolumeUp,
        modifier = Modifier.size(48.dp).testTag("panel_volume_up_button"),
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = stringResource(R.string.volume_up),
        )
      }

      // Vertical Volume Slider
      VerticalVolumeSlider(
        fraction = volumeState.fraction,
        isMuted = volumeState.isMuted,
        onFractionChange = onVolumeFractionChange,
        modifier = Modifier.width(56.dp).height(172.dp).testTag("panel_vertical_slider"),
      )

      // Dedicated Volume Down (-) Button
      FilledTonalIconButton(
        onClick = onVolumeDown,
        modifier = Modifier.size(48.dp).testTag("panel_volume_down_button"),
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.Remove,
          contentDescription = stringResource(R.string.volume_down),
        )
      }

      // Quick Mute Toggle
      val muteIcon =
        if (volumeState.isMuted || volumeState.percentage == 0) Icons.AutoMirrored.Rounded.VolumeOff
        else Icons.AutoMirrored.Rounded.VolumeUp
      FilledTonalIconButton(
        onClick = onToggleMute,
        modifier = Modifier.size(48.dp).testTag("panel_mute_button"),
        colors =
          IconButtonDefaults.filledTonalIconButtonColors(
            containerColor =
              if (volumeState.isMuted) MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            contentColor =
              if (volumeState.isMuted) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.onSurface,
          ),
      ) {
        Icon(
          imageVector = muteIcon,
          contentDescription = stringResource(R.string.mute_toggle),
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
fun VerticalVolumeSlider(
  fraction: Float,
  isMuted: Boolean,
  onFractionChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  var isDragging by remember { mutableStateOf(false) }
  var dragFraction by remember { mutableFloatStateOf(fraction) }

  val targetFraction = if (isDragging) dragFraction else fraction
  val animatedFraction by
    animateFloatAsState(
      targetValue = targetFraction.coerceIn(0f, 1f),
      animationSpec =
        if (isDragging) tween(durationMillis = 0)
        else spring(stiffness = Spring.StiffnessMediumLow),
      label = "verticalSliderFill",
    )

  val trackBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
  val activeColorTop =
    if (isMuted) MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
    else MaterialTheme.colorScheme.primary
  val activeColorBottom =
    if (isMuted) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.secondary
  val thumbColor = MaterialTheme.colorScheme.surface
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

  Box(
    modifier =
      modifier
        .pointerInput(Unit) {
          detectTapGestures { offset ->
            val height = size.height.toFloat().coerceAtLeast(1f)
            val newFraction = (1f - (offset.y / height)).coerceIn(0f, 1f)
            dragFraction = newFraction
            onFractionChange(newFraction)
          }
        }
        .pointerInput(Unit) {
          detectVerticalDragGestures(
            onDragStart = { offset ->
              isDragging = true
              val height = size.height.toFloat().coerceAtLeast(1f)
              val newFraction = (1f - (offset.y / height)).coerceIn(0f, 1f)
              dragFraction = newFraction
              onFractionChange(newFraction)
            },
            onDragEnd = { isDragging = false },
            onDragCancel = { isDragging = false },
            onVerticalDrag = { change, _ ->
              change.consume()
              val height = size.height.toFloat().coerceAtLeast(1f)
              val newFraction = (1f - (change.position.y / height)).coerceIn(0f, 1f)
              dragFraction = newFraction
              onFractionChange(newFraction)
            },
          )
        },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val trackWidth = 34.dp.toPx()
      val trackLeft = (size.width - trackWidth) / 2f
      val corner = CornerRadius(trackWidth / 2f, trackWidth / 2f)

      // Background track
      drawRoundRect(
        color = trackBg,
        topLeft = Offset(trackLeft, 0f),
        size = Size(trackWidth, size.height),
        cornerRadius = corner,
      )

      // Active fill from bottom
      val fillHeight = (size.height * animatedFraction).coerceIn(0f, size.height)
      if (fillHeight > 0f) {
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(activeColorTop, activeColorBottom)),
          topLeft = Offset(trackLeft, size.height - fillHeight),
          size = Size(trackWidth, fillHeight),
          cornerRadius = corner,
        )
      }

      // Subtle step tick marks
      for (i in 1..4) {
        val y = size.height * (i / 5f)
        drawLine(
          color = tickColor,
          start = Offset(trackLeft + trackWidth * 0.3f, y),
          end = Offset(trackLeft + trackWidth * 0.7f, y),
          strokeWidth = 1.5.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }

      // Pill thumb line inside active top
      val thumbY = (size.height - fillHeight).coerceIn(10.dp.toPx(), size.height - 10.dp.toPx())
      drawLine(
        color = if (animatedFraction > 0.08f) thumbColor else Color.Transparent,
        start = Offset(trackLeft + 9.dp.toPx(), thumbY + 6.dp.toPx()),
        end = Offset(trackLeft + trackWidth - 9.dp.toPx(), thumbY + 6.dp.toPx()),
        strokeWidth = 3.dp.toPx(),
        cap = StrokeCap.Round,
      )
    }
  }
}
