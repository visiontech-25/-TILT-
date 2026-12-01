package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.GameOverReason
import com.example.domain.model.LevelDefinition
import com.example.domain.model.TOTAL_LEVELS
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonCard
import com.example.ui.components.StarsRow
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import java.util.Locale

@Composable
fun PauseOverlay(
    level: LevelDefinition,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onExitToLevels: () -> Unit,
) {
    OverlayBackdrop {
        NeonCard(
            accentColor = NeonCyan,
            modifier = Modifier
                .testTag("pause_overlay")
                .fillMaxWidth()
                .widthIn(max = 380.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = NeonCyan,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "SECTOR ${String.format(Locale.US, "%02d", level.id)} · ${level.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSteel,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                NeonButton(
                    text = stringResource(R.string.pause_resume),
                    onClick = onResume,
                    accentColor = NeonCyan,
                    filled = true,
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_resume_button",
                )
                NeonButton(
                    text = stringResource(R.string.pause_restart),
                    onClick = onRestart,
                    accentColor = NeonMagenta,
                    filled = false,
                    icon = Icons.Filled.Refresh,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_restart_button",
                )
                NeonButton(
                    text = stringResource(R.string.pause_settings),
                    onClick = onSettings,
                    accentColor = NeonCyan,
                    filled = false,
                    icon = Icons.Filled.Settings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_settings_button",
                )
                NeonButton(
                    text = stringResource(R.string.pause_exit),
                    onClick = onExitToLevels,
                    accentColor = MutedSteel,
                    filled = false,
                    icon = Icons.Filled.GridView,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_exit_button",
                )
            }
        }
    }
}

@Composable
fun LevelCompleteOverlay(
    level: LevelDefinition,
    earnedStars: Int,
    completionTimeSeconds: Float,
    isNewRecord: Boolean,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onLevelSelect: () -> Unit,
) {
    val isFinalLevel = level.id >= TOTAL_LEVELS
    OverlayBackdrop {
        NeonCard(
            accentColor = NeonGold,
            modifier = Modifier
                .testTag("level_complete_overlay")
                .fillMaxWidth()
                .widthIn(max = 390.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (isFinalLevel) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = NeonGold,
                        modifier = Modifier.size(44.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Text(
                    text = stringResource(
                        if (isFinalLevel) R.string.complete_campaign_title else R.string.complete_title,
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = NeonEmerald,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isFinalLevel) {
                        "All 8 cyber sectors conquered!"
                    } else {
                        "SECTOR ${String.format(Locale.US, "%02d", level.id)} · ${level.name}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSteel,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(20.dp))

                StarsRow(
                    earnedStars = earnedStars,
                    starSize = 42.dp,
                    spacing = 12.dp,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = String.format(Locale.US, "TIME: %.2fs", completionTimeSeconds),
                        style = MaterialTheme.typography.titleLarge,
                        color = NeonCyan,
                    )
                    if (isNewRecord) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.complete_new_record),
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonGold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeonGold.copy(alpha = 0.16f))
                                .border(1.dp, NeonGold.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!isFinalLevel) {
                        NeonButton(
                            text = stringResource(R.string.complete_next_level),
                            onClick = onNextLevel,
                            accentColor = NeonEmerald,
                            filled = true,
                            icon = Icons.Filled.PlayArrow,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "complete_next_button",
                        )
                    }
                    NeonButton(
                        text = stringResource(R.string.complete_replay),
                        onClick = onReplay,
                        accentColor = NeonCyan,
                        filled = isFinalLevel,
                        icon = Icons.Filled.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "complete_replay_button",
                    )
                    NeonButton(
                        text = stringResource(R.string.pause_exit),
                        onClick = onLevelSelect,
                        accentColor = MutedSteel,
                        filled = false,
                        icon = Icons.Filled.GridView,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "complete_levels_button",
                    )
                }
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    level: LevelDefinition,
    reason: GameOverReason,
    onTryAgain: () -> Unit,
    onLevelSelect: () -> Unit,
) {
    OverlayBackdrop {
        NeonCard(
            accentColor = NeonMagenta,
            modifier = Modifier
                .testTag("game_over_overlay")
                .fillMaxWidth()
                .widthIn(max = 380.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = NeonMagenta,
                    modifier = Modifier.size(44.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.gameover_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = NeonMagenta,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        when (reason) {
                            GameOverReason.OUT_OF_HEARTS -> R.string.gameover_out_of_hearts
                            GameOverReason.TIME_UP -> R.string.gameover_times_up
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "SECTOR ${String.format(Locale.US, "%02d", level.id)} · ${level.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSteel,
                )

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    NeonButton(
                        text = stringResource(R.string.gameover_try_again),
                        onClick = onTryAgain,
                        accentColor = NeonMagenta,
                        filled = true,
                        icon = Icons.Filled.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "gameover_retry_button",
                    )
                    NeonButton(
                        text = stringResource(R.string.pause_exit),
                        onClick = onLevelSelect,
                        accentColor = NeonCyan,
                        filled = false,
                        icon = Icons.Filled.GridView,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "gameover_levels_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun OverlayBackdrop(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepNavy.copy(alpha = 0.82f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
