package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LevelRepository
import com.example.domain.model.LevelDefinition
import com.example.domain.model.LevelProgress
import com.example.domain.model.TOTAL_LEVELS
import com.example.ui.components.CyberBackground
import com.example.ui.components.StarsRow
import com.example.ui.components.TopScreenBar
import com.example.ui.theme.BorderNavy
import com.example.ui.theme.CardNavy
import com.example.ui.theme.DimSlate
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonMagenta
import java.util.Locale

@Composable
fun LevelSelectScreen(
    levelProgress: List<LevelProgress>,
    totalStarsEarned: Int,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val levels = LevelRepository.levels
    val progressById = levelProgress.associateBy { it.levelId }

    CyberBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TopScreenBar(
                title = stringResource(R.string.levels_title),
                onBack = onBack,
                backTestTag = "level_select_back_button",
                modifier = Modifier.widthIn(max = 720.dp),
                trailingContent = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CardNavy.copy(alpha = 0.85f))
                            .border(1.dp, NeonGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "$totalStarsEarned / ${TOTAL_LEVELS * 3}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonGold,
                        )
                    }
                },
            )

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 165.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(levels, key = { it.id }) { level ->
                    val progress = progressById[level.id] ?: LevelProgress(
                        levelId = level.id,
                        unlocked = level.id == 1,
                        bestStars = 0,
                        bestTimeSeconds = null,
                    )
                    LevelCard(
                        level = level,
                        progress = progress,
                        onClick = {
                            if (progress.unlocked) onSelectLevel(level.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LevelCard(
    level: LevelDefinition,
    progress: LevelProgress,
    onClick: () -> Unit,
) {
    val unlocked = progress.unlocked
    val accent = when {
        !unlocked -> DimSlate
        level.oneWayGates.isNotEmpty() && level.movingObstacles.isNotEmpty() -> NeonGold
        level.oneWayGates.isNotEmpty() -> NeonEmerald
        level.movingObstacles.isNotEmpty() -> NeonMagenta
        else -> NeonCyan
    }

    Surface(
        modifier = Modifier
            .testTag("level_card_${level.id}")
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.58f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = unlocked, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = CardNavy.copy(alpha = 0.9f),
        border = BorderStroke(
            width = if (unlocked) 1.25.dp else 1.dp,
            color = if (unlocked) accent.copy(alpha = 0.6f) else BorderNavy,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = String.format(Locale.US, "%02d", level.id),
                    style = MaterialTheme.typography.displaySmall,
                    color = accent,
                )

                if (unlocked) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Play level ${level.id}",
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.cd_locked_level),
                        tint = MutedSteel,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = level.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (level.mechanicBadge != null) {
                Text(
                    text = level.mechanicBadge.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            } else {
                Text(
                    text = "CORE MAZE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSteel,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(BorderNavy.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StarsRow(
                    earnedStars = progress.bestStars,
                    starSize = 18.dp,
                    spacing = 3.dp,
                )

                val bestTime = progress.bestTimeSeconds
                if (bestTime != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Timer,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1fs", bestTime),
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                        )
                    }
                } else {
                    Text(
                        text = "${level.timeLimitSeconds}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedSteel,
                    )
                }
            }
        }
    }
}
