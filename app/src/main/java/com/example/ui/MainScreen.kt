package com.example.ui

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoSizeSelectSmall
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioStreamOption
import com.example.model.DockPosition
import com.example.model.ThemePreference
import com.example.service.FloatingIconBubble
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
  uiState: MainUiState,
  onRequestOverlayPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onToggleOverlay: (Boolean) -> Unit,
  onTestPanel: () -> Unit,
  onSelectStream: (AudioStreamOption) -> Unit,
  onVolumeFractionChange: (Float) -> Unit,
  onVolumeUp: () -> Unit,
  onVolumeDown: () -> Unit,
  onToggleMute: () -> Unit,
  onIconSizeChange: (Int) -> Unit,
  onIconAlphaChange: (Float) -> Unit,
  onSelectDefaultPosition: (DockPosition) -> Unit,
  onToggleSnapToCorner: (Boolean) -> Unit,
  onToggleAutoStartOnBoot: (Boolean) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onResetPosition: () -> Unit,
) {
  Scaffold(
    modifier = Modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = "Floating Volume",
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text =
                if (uiState.isServiceRunning) "Overlay active above all apps"
                else "System-wide audio widget",
              style = MaterialTheme.typography.bodyMedium,
              color =
                if (uiState.isServiceRunning) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item {
          HeroOverlayCard(
            uiState = uiState,
            onToggleOverlay = { checked ->
              if (checked && !uiState.permissions.canDrawOverlays) {
                onRequestOverlayPermission()
              } else {
                onToggleOverlay(checked)
              }
            },
            onTestPanel = onTestPanel,
          )
        }

        item {
          PermissionsCard(
            permissions = uiState.permissions,
            onRequestOverlayPermission = onRequestOverlayPermission,
            onRequestNotificationPermission = onRequestNotificationPermission,
          )
        }

        item {
          AudioControlCard(
            uiState = uiState,
            onSelectStream = onSelectStream,
            onVolumeFractionChange = onVolumeFractionChange,
            onVolumeUp = onVolumeUp,
            onVolumeDown = onVolumeDown,
            onToggleMute = onToggleMute,
          )
        }

        item {
          AppearanceSettingsCard(
            uiState = uiState,
            onIconSizeChange = onIconSizeChange,
            onIconAlphaChange = onIconAlphaChange,
            onSelectDefaultPosition = onSelectDefaultPosition,
            onToggleSnapToCorner = onToggleSnapToCorner,
            onSelectTheme = onSelectTheme,
            onResetPosition = onResetPosition,
          )
        }

        item {
          StartupBehaviorCard(
            autoStartOnBoot = uiState.settings.autoStartOnBoot,
            onToggleAutoStartOnBoot = onToggleAutoStartOnBoot,
          )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun HeroOverlayCard(
  uiState: MainUiState,
  onToggleOverlay: (Boolean) -> Unit,
  onTestPanel: () -> Unit,
) {
  val gradientBrush =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          MaterialTheme.colorScheme.surface,
        )
    )

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(28.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().background(gradientBrush).padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          StatusBadge(isRunning = uiState.isServiceRunning)
          Text(
            text = "Floating Widget",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (uiState.isServiceRunning) {
                "Drag the bubble anywhere or tap it to adjust ${uiState.settings.selectedStream.label.lowercase()} volume."
              } else {
                "Keep a compact circular volume button on top of games, videos, and browsers."
              },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Live preview of the user's floating icon bubble
        Box(
          modifier =
            Modifier
              .size(88.dp)
              .clip(RoundedCornerShape(22.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
          contentAlignment = Alignment.Center,
        ) {
          FloatingIconBubble(
            settings = uiState.settings,
            volumeState = uiState.volumeState,
            isPanelOpen = false,
            onClick = {
              if (uiState.isServiceRunning) onTestPanel()
              else onToggleOverlay(true)
            },
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Enable Floating Icon",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text =
              if (uiState.permissions.canDrawOverlays) "Foreground service keeps overlay responsive"
              else "Overlay permission required first",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Switch(
          checked = uiState.settings.overlayEnabled && uiState.permissions.canDrawOverlays,
          onCheckedChange = onToggleOverlay,
          modifier = Modifier.testTag("overlay_master_switch"),
        )
      }

      AnimatedVisibility(visible = uiState.isServiceRunning) {
        FilledTonalButton(
          onClick = onTestPanel,
          modifier = Modifier.fillMaxWidth().height(48.dp).testTag("toggle_panel_preview_button"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Toggle Floating Volume Panel")
        }
      }
    }
  }
}

@Composable
private fun StatusBadge(isRunning: Boolean) {
  val dotColor =
    if (isRunning) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
  val bgColor =
    if (isRunning) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
    else MaterialTheme.colorScheme.surfaceVariant

  Surface(
    shape = RoundedCornerShape(50),
    color = bgColor,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
      Text(
        text = if (isRunning) "ACTIVE" else "INACTIVE",
        style = MaterialTheme.typography.labelSmall,
        color = dotColor,
      )
    }
  }
}

@Composable
private fun PermissionsCard(
  permissions: PermissionStatus,
  onRequestOverlayPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
) {
  val needsNotification = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Permissions",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      PermissionRow(
        icon = Icons.Rounded.Layers,
        title = stringResource(R.string.permission_overlay_title),
        description = stringResource(R.string.permission_overlay_desc),
        granted = permissions.canDrawOverlays,
        buttonTag = "grant_overlay_button",
        onGrantClick = onRequestOverlayPermission,
      )

      if (needsNotification) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        PermissionRow(
          icon = Icons.Rounded.Notifications,
          title = stringResource(R.string.permission_notifications_title),
          description = stringResource(R.string.permission_notifications_desc),
          granted = permissions.hasNotificationPermission,
          buttonTag = "grant_notification_button",
          onGrantClick = onRequestNotificationPermission,
        )
      }
    }
  }
}

@Composable
private fun PermissionRow(
  icon: ImageVector,
  title: String,
  description: String,
  granted: Boolean,
  buttonTag: String,
  onGrantClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(14.dp),
      color =
        if (granted) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
      modifier = Modifier.size(44.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint =
            if (granted) MaterialTheme.colorScheme.tertiary
            else MaterialTheme.colorScheme.primary,
        )
      }
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (granted) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CheckCircle,
          contentDescription = stringResource(R.string.permission_granted),
          tint = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.permission_granted),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }
    } else {
      Button(
        onClick = onGrantClick,
        modifier = Modifier.height(48.dp).testTag(buttonTag),
        contentPadding = PaddingValues(horizontal = 14.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.WarningAmber,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Allow")
      }
    }
  }
}

@Composable
private fun AudioControlCard(
  uiState: MainUiState,
  onSelectStream: (AudioStreamOption) -> Unit,
  onVolumeFractionChange: (Float) -> Unit,
  onVolumeUp: () -> Unit,
  onVolumeDown: () -> Unit,
  onToggleMute: () -> Unit,
) {
  val volumeState = uiState.volumeState

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Audio Stream",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = uiState.settings.selectedStream.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "${volumeState.percentage}%",
          style = MaterialTheme.typography.headlineSmall,
          color =
            if (volumeState.isMuted) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
        )
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        AudioStreamOption.entries.forEachIndexed { index, option ->
          SegmentedButton(
            selected = uiState.settings.selectedStream == option,
            onClick = { onSelectStream(option) },
            shape = SegmentedButtonDefaults.itemShape(index = index, count = AudioStreamOption.entries.size),
            modifier = Modifier.testTag("stream_selector_${option.name.lowercase()}"),
          ) {
            Text(
              text = option.label,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalIconButton(
          onClick = onVolumeDown,
          modifier = Modifier.size(48.dp).testTag("app_volume_down_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = stringResource(R.string.volume_down),
          )
        }

        Slider(
          value = volumeState.fraction,
          onValueChange = onVolumeFractionChange,
          modifier = Modifier.weight(1f).testTag("app_volume_slider"),
          colors =
            SliderDefaults.colors(
              thumbColor = MaterialTheme.colorScheme.primary,
              activeTrackColor = MaterialTheme.colorScheme.primary,
            ),
        )

        FilledTonalIconButton(
          onClick = onVolumeUp,
          modifier = Modifier.size(48.dp).testTag("app_volume_up_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.volume_up),
          )
        }

        FilledTonalIconButton(
          onClick = onToggleMute,
          modifier = Modifier.size(48.dp).testTag("app_mute_button"),
        ) {
          Icon(
            imageVector =
              if (volumeState.isMuted) Icons.AutoMirrored.Rounded.VolumeOff
              else Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = stringResource(R.string.mute_toggle),
            tint =
              if (volumeState.isMuted) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
private fun AppearanceSettingsCard(
  uiState: MainUiState,
  onIconSizeChange: (Int) -> Unit,
  onIconAlphaChange: (Float) -> Unit,
  onSelectDefaultPosition: (DockPosition) -> Unit,
  onToggleSnapToCorner: (Boolean) -> Unit,
  onSelectTheme: (ThemePreference) -> Unit,
  onResetPosition: () -> Unit,
) {
  val settings = uiState.settings

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = "Widget Appearance & Docking",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      // Floating Icon Size
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PhotoSizeSelectSmall,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Floating Icon Size",
              style = MaterialTheme.typography.titleSmall,
            )
          }
          Text(
            text = "${settings.iconSizeDp} dp",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = settings.iconSizeDp.toFloat(),
          onValueChange = { onIconSizeChange(it.roundToInt()) },
          valueRange = 40f..72f,
          modifier = Modifier.testTag("icon_size_slider"),
        )
      }

      // Icon Transparency
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Opacity,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Icon Opacity",
              style = MaterialTheme.typography.titleSmall,
            )
          }
          Text(
            text = "${(settings.iconAlpha * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = settings.iconAlpha,
          onValueChange = onIconAlphaChange,
          valueRange = 0.25f..1.0f,
          modifier = Modifier.testTag("icon_alpha_slider"),
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

      // Default Corner Position Grid
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Default Corner Position",
          style = MaterialTheme.typography.titleSmall,
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CornerChoiceChip(
              position = DockPosition.TOP_LEFT,
              selected = settings.defaultPosition == DockPosition.TOP_LEFT,
              onClick = { onSelectDefaultPosition(DockPosition.TOP_LEFT) },
              modifier = Modifier.weight(1f),
            )
            CornerChoiceChip(
              position = DockPosition.TOP_RIGHT,
              selected = settings.defaultPosition == DockPosition.TOP_RIGHT,
              onClick = { onSelectDefaultPosition(DockPosition.TOP_RIGHT) },
              modifier = Modifier.weight(1f),
            )
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            CornerChoiceChip(
              position = DockPosition.BOTTOM_LEFT,
              selected = settings.defaultPosition == DockPosition.BOTTOM_LEFT,
              onClick = { onSelectDefaultPosition(DockPosition.BOTTOM_LEFT) },
              modifier = Modifier.weight(1f),
            )
            CornerChoiceChip(
              position = DockPosition.BOTTOM_RIGHT,
              selected = settings.defaultPosition == DockPosition.BOTTOM_RIGHT,
              onClick = { onSelectDefaultPosition(DockPosition.BOTTOM_RIGHT) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // Snap to nearest corner switch
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Auto-Dock to Nearest Corner",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = "Snap icon neatly to closest screen corner after dragging",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
          checked = settings.snapToCorner,
          onCheckedChange = onToggleSnapToCorner,
          modifier = Modifier.testTag("snap_to_corner_switch"),
        )
      }

      OutlinedButton(
        onClick = onResetPosition,
        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("reset_position_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Reset to Default Corner")
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))

      // Theme selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Palette,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Theme",
            style = MaterialTheme.typography.titleSmall,
          )
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ThemePreference.entries.forEachIndexed { index, theme ->
            SegmentedButton(
              selected = settings.themePreference == theme,
              onClick = { onSelectTheme(theme) },
              shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemePreference.entries.size),
              modifier = Modifier.testTag("theme_selector_${theme.name.lowercase()}"),
            ) {
              Text(theme.label)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CornerChoiceChip(
  position: DockPosition,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg =
    if (selected) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
  val border =
    if (selected) MaterialTheme.colorScheme.primary
    else Color.Transparent
  val contentColor =
    if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant

  Surface(
    modifier =
      modifier
        .height(48.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(onClick = onClick)
        .testTag("dock_position_${position.name.lowercase()}"),
    shape = RoundedCornerShape(14.dp),
    color = bg,
    border = BorderStroke(1.5.dp, border),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Text(
        text = position.label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
        color = contentColor,
      )
    }
  }
}

@Composable
private fun StartupBehaviorCard(
  autoStartOnBoot: Boolean,
  onToggleAutoStartOnBoot: (Boolean) -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.PowerSettingsNew,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Auto-Start After Reboot",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Restore the floating controller automatically when your phone restarts",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Switch(
        checked = autoStartOnBoot,
        onCheckedChange = onToggleAutoStartOnBoot,
        modifier = Modifier.testTag("auto_start_switch"),
      )
    }
  }
}
