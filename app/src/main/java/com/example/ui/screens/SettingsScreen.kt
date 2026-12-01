package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ControlMode
import com.example.domain.model.GameSettings
import com.example.domain.model.Vec2
import com.example.ui.components.CyberBackground
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonCard
import com.example.ui.components.TopScreenBar
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DimSlate
import com.example.ui.theme.ElevatedNavy
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: GameSettings,
    hasAccelerometer: Boolean,
    rawTilt: Vec2,
    calibrationFeedbackId: Long,
    onSensitivityChange: (Float) -> Unit,
    onCalibrateFlat: () -> Unit,
    onResetCalibration: () -> Unit,
    onSoundToggle: (Boolean) -> Unit,
    onHapticsToggle: (Boolean) -> Unit,
    onShakeToRestartToggle: (Boolean) -> Unit,
    onAutoPauseToggle: (Boolean) -> Unit,
    onKeepScreenAwakeToggle: (Boolean) -> Unit,
    onControlModeChange: (ControlMode) -> Unit,
    onResetProgress: () -> Unit,
    onBack: () -> Unit,
) {
    var showResetDialog by remember { mutableStateOf(false) }
    var showCalibrationBanner by remember { mutableStateOf(false) }

    LaunchedEffect(calibrationFeedbackId) {
        if (calibrationFeedbackId > 0L) {
            showCalibrationBanner = true
            delay(2200L)
            showCalibrationBanner = false
        }
    }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopScreenBar(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                backTestTag = "settings_back_button",
                modifier = Modifier.widthIn(max = 640.dp),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Sensitivity Slider Card
                NeonCard(accentColor = NeonCyan) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Tilt Sensitivity",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.2fx", settings.sensitivity),
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan,
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Slider(
                            value = settings.sensitivity,
                            onValueChange = onSensitivityChange,
                            valueRange = 0.5f..2.5f,
                            modifier = Modifier.testTag("settings_sensitivity_slider"),
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan,
                                inactiveTrackColor = BorderNavy,
                            ),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("0.5x Gentle", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                            Text("2.5x Rapid", style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                        }
                    }
                }

                // Calibrate Flat Card
                NeonCard(accentColor = NeonEmerald) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CenterFocusStrong,
                                        contentDescription = null,
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Flat Calibration",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (!hasAccelerometer) {
                                        "No accelerometer detected; touch joystick active."
                                    } else if (settings.isCalibrated) {
                                        String.format(
                                            Locale.US,
                                            "Active offset (%.2f, %.2f)",
                                            settings.calibrationOffsetX,
                                            settings.calibrationOffsetY,
                                        )
                                    } else {
                                        "Hold device at comfortable angle & tap Calibrate."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MutedSteel,
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            // Live tilt bubble level indicator
                            Canvas(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(DeepNavy),
                            ) {
                                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                                val r = size.minDimension * 0.45f
                                drawCircle(
                                    color = NeonEmerald.copy(alpha = 0.45f),
                                    radius = r,
                                    center = c,
                                    style = Stroke(width = 1.5.dp.toPx()),
                                )
                                drawCircle(
                                    color = NeonEmerald.copy(alpha = 0.25f),
                                    radius = r * 0.35f,
                                    center = c,
                                    style = Stroke(width = 1.dp.toPx()),
                                )
                                val dx = ((rawTilt.x - settings.calibrationOffsetX) / 5f).coerceIn(-1f, 1f)
                                val dy = ((rawTilt.y - settings.calibrationOffsetY) / 5f).coerceIn(-1f, 1f)
                                val dot = Offset(c.x + dx * r * 0.7f, c.y + dy * r * 0.7f)
                                drawCircle(color = NeonEmerald, radius = 6.dp.toPx(), center = dot)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NeonButton(
                                text = "CALIBRATE FLAT",
                                onClick = onCalibrateFlat,
                                accentColor = NeonEmerald,
                                filled = true,
                                modifier = Modifier.weight(1f),
                                testTag = "settings_calibrate_button",
                            )
                            if (settings.isCalibrated) {
                                NeonButton(
                                    text = "CLEAR",
                                    onClick = onResetCalibration,
                                    accentColor = MutedSteel,
                                    filled = false,
                                    testTag = "settings_clear_calibration_button",
                                )
                            }
                        }

                        AnimatedVisibility(visible = showCalibrationBanner) {
                            Text(
                                text = if (settings.isCalibrated) {
                                    "Flat baseline saved!"
                                } else {
                                    "Calibration cleared."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonEmerald,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }

                // Behavior & Feedback Toggles
                NeonCard(accentColor = NeonCyan) {
                    Column(
                        modifier = Modifier.padding(vertical = 4.dp),
                    ) {
                        SettingsToggleRow(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            title = "Sound Effects",
                            subtitle = "Procedural neon synth feedback",
                            checked = settings.soundEnabled,
                            onCheckedChange = onSoundToggle,
                            testTag = "settings_sound_toggle",
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Vibration,
                            title = "Vibration / Haptics",
                            subtitle = "Tactile impacts, holes & portal capture",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onHapticsToggle,
                            testTag = "settings_haptics_toggle",
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Refresh,
                            title = "Shake-to-Restart",
                            subtitle = "Shake device sharply to reset current level",
                            checked = settings.shakeToRestart,
                            onCheckedChange = onShakeToRestartToggle,
                            testTag = "settings_shake_toggle",
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.PauseCircle,
                            title = "Auto-Pause on Background",
                            subtitle = "Pause timer when leaving the app",
                            checked = settings.autoPauseOnBackground,
                            onCheckedChange = onAutoPauseToggle,
                            testTag = "settings_autopause_toggle",
                        )
                        SettingsDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.BrightnessHigh,
                            title = "Keep Screen Awake",
                            subtitle = "Prevent dimming while playing levels",
                            checked = settings.keepScreenAwake,
                            onCheckedChange = onKeepScreenAwakeToggle,
                            testTag = "settings_keep_awake_toggle",
                        )
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Gamepad,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Control Mode",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (hasAccelerometer) {
                                            "Choose on-screen buttons, thumbstick, or tilt"
                                        } else {
                                            "No accelerometer detected; using on-screen controls"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSteel,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ControlModeChip(
                                    label = "Buttons",
                                    icon = Icons.Filled.Gamepad,
                                    selected = settings.controlMode == ControlMode.BUTTONS,
                                    enabled = true,
                                    onClick = { onControlModeChange(ControlMode.BUTTONS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_mode_buttons"),
                                )
                                ControlModeChip(
                                    label = "Joystick",
                                    icon = Icons.Filled.RadioButtonChecked,
                                    selected = settings.controlMode == ControlMode.JOYSTICK,
                                    enabled = true,
                                    onClick = { onControlModeChange(ControlMode.JOYSTICK) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_mode_joystick"),
                                )
                                ControlModeChip(
                                    label = "Tilt",
                                    icon = Icons.Filled.ScreenRotation,
                                    selected = settings.controlMode == ControlMode.TILT && hasAccelerometer,
                                    enabled = hasAccelerometer,
                                    onClick = { onControlModeChange(ControlMode.TILT) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("settings_mode_tilt"),
                                )
                            }
                        }
                    }
                }

                // Reset Progress Button
                NeonButton(
                    text = "RESET PROGRESS",
                    onClick = { showResetDialog = true },
                    accentColor = NeonMagenta,
                    filled = false,
                    icon = Icons.Filled.DeleteForever,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "settings_reset_progress_button",
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = CardNavy,
            titleContentColor = PureWhite,
            textContentColor = MutedSteel,
            title = {
                Text("Reset All Progress?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    "This will lock Sectors 2\u20138 and clear all earned stars and best completion times. Your sensitivity and calibration settings will stay intact.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    },
                    modifier = Modifier.testTag("confirm_reset_progress_button"),
                ) {
                    Text("RESET", color = NeonMagenta, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.testTag("cancel_reset_progress_button"),
                ) {
                    Text("CANCEL", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                }
            },
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) NeonCyan else MutedSteel,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSteel,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = if (enabled) onCheckedChange else null,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = DeepNavy,
                checkedTrackColor = NeonCyan,
                uncheckedThumbColor = MutedSteel,
                uncheckedTrackColor = ElevatedNavy,
                uncheckedBorderColor = DimSlate,
            ),
        )
    }
}

@Composable
private fun ControlModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(shape)
            .background(if (selected) NeonCyan.copy(alpha = 0.22f) else ElevatedNavy)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) NeonCyan else BorderNavy,
                shape = shape,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) NeonCyan else MutedSteel,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) NeonCyan else MutedSteel,
        )
    }
}

@Composable
private fun SettingsDivider() {
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(BorderNavy.copy(alpha = 0.6f)),
    )
}
