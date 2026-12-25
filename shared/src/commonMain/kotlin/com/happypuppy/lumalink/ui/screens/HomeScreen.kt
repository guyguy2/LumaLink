package com.happypuppy.lumalink.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.action_play
import com.happypuppy.lumalink.resources.app_name
import com.happypuppy.lumalink.resources.cd_open_settings
import com.happypuppy.lumalink.resources.cd_open_stats
import com.happypuppy.lumalink.resources.error_loading_puzzles
import com.happypuppy.lumalink.resources.home_continue_format
import com.happypuppy.lumalink.resources.home_daily_completed_today
import com.happypuppy.lumalink.resources.home_daily_ready
import com.happypuppy.lumalink.resources.home_daily_title
import com.happypuppy.lumalink.resources.home_packs_progress_format
import com.happypuppy.lumalink.resources.home_packs_title
import com.happypuppy.lumalink.resources.home_stars_format
import com.happypuppy.lumalink.resources.home_stats_title
import com.happypuppy.lumalink.resources.home_streak_format
import com.happypuppy.lumalink.resources.home_subtitle
import com.happypuppy.lumalink.resources.loading_puzzles
import com.happypuppy.lumalink.resources.luma_link_emblem
import com.happypuppy.lumalink.ui.components.packDisplayName
import com.happypuppy.lumalink.ui.shared.AppTopBar
import com.happypuppy.lumalink.ui.theme.AppSpacing
import com.happypuppy.lumalink.ui.theme.LocalLumaAccentColors
import com.happypuppy.lumalink.ui.theme.darkModeCardBorder
import com.happypuppy.lumalink.ui.theme.tabular
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkUiState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: LumaLinkUiState,
    onPlayContinue: (packId: String, levelIndex: Int) -> Unit,
    onOpenDaily: () -> Unit,
    onOpenPacks: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalLumaAccentColors.current

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = stringResource(Res.string.app_name),
                actions = {
                    val statsLabel = stringResource(Res.string.cd_open_stats)
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = { PlainTooltip { Text(statsLabel) } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = onOpenStats) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = statsLabel,
                            )
                        }
                    }
                    val settingsLabel = stringResource(Res.string.cd_open_settings)
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = { PlainTooltip { Text(settingsLabel) } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = settingsLabel,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (uiState.isLoading) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(AppSpacing.md))
                    Text(
                        text = stringResource(Res.string.loading_puzzles),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (uiState.loadError) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(AppSpacing.xl),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.error_loading_puzzles),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                val (nextPackId, nextLevelIndex) = uiState.nextUnsolvedTarget()
                val nextPackLabel = packDisplayName(nextPackId)

                BoxWithConstraints(
                    modifier = Modifier
                        .widthIn(max = AppSpacing.maxContentWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                ) {
                    val isWide = maxWidth >= 600.dp

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xl),
                            verticalAlignment = Alignment.Top,
                        ) {
                            HomeHeroColumn(
                                nextPackLabel = nextPackLabel,
                                nextLevelNumber = nextLevelIndex + 1,
                                hasProgress = uiState.totalSolvedPackLevels > 0,
                                onPlay = { onPlayContinue(nextPackId, nextLevelIndex) },
                                modifier = Modifier.weight(1f),
                            )
                            HomeCardsColumn(
                                uiState = uiState,
                                starTint = accents.starGold,
                                solvedTint = accents.solvedGreen,
                                streakTint = accents.streakFlame,
                                onOpenDaily = onOpenDaily,
                                onOpenPacks = onOpenPacks,
                                onOpenStats = onOpenStats,
                                modifier = Modifier.weight(1.1f),
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            HomeHeroColumn(
                                nextPackLabel = nextPackLabel,
                                nextLevelNumber = nextLevelIndex + 1,
                                hasProgress = uiState.totalSolvedPackLevels > 0,
                                onPlay = { onPlayContinue(nextPackId, nextLevelIndex) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            HomeCardsColumn(
                                uiState = uiState,
                                starTint = accents.starGold,
                                solvedTint = accents.solvedGreen,
                                streakTint = accents.streakFlame,
                                onOpenDaily = onOpenDaily,
                                onOpenPacks = onOpenPacks,
                                onOpenStats = onOpenStats,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(AppSpacing.lg))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeroColumn(
    nextPackLabel: String,
    nextLevelNumber: Int,
    hasProgress: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(vertical = AppSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(Res.drawable.luma_link_emblem),
            contentDescription = null,
            modifier = Modifier.size(88.dp),
        )
        Spacer(modifier = Modifier.height(AppSpacing.lg))
        Text(
            text = stringResource(Res.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AppSpacing.xs))
        Text(
            text = stringResource(Res.string.home_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AppSpacing.xl))
        Button(
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.large,
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(AppSpacing.sm))
            Text(
                text = if (hasProgress) {
                    stringResource(Res.string.home_continue_format, nextPackLabel, nextLevelNumber)
                } else {
                    stringResource(Res.string.action_play)
                },
                style = MaterialTheme.typography.titleMedium.tabular(),
            )
        }
    }
}

@Composable
private fun HomeCardsColumn(
    uiState: LumaLinkUiState,
    starTint: androidx.compose.ui.graphics.Color,
    solvedTint: androidx.compose.ui.graphics.Color,
    streakTint: androidx.compose.ui.graphics.Color,
    onOpenDaily: () -> Unit,
    onOpenPacks: () -> Unit,
    onOpenStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
    ) {
        // Daily Challenge Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpenDaily),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = darkModeCardBorder(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (uiState.isTodayDailySolved) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.CalendarMonth
                            },
                            contentDescription = null,
                            tint = if (uiState.isTodayDailySolved) {
                                solvedTint
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                        )
                    }
                }
                Spacer(modifier = Modifier.width(AppSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.home_daily_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (uiState.isTodayDailySolved) {
                            stringResource(Res.string.home_daily_completed_today)
                        } else {
                            stringResource(Res.string.home_daily_ready)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (uiState.currentDailyStreak > 0) {
                        Spacer(modifier = Modifier.height(AppSpacing.xs))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = streakTint,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(AppSpacing.xs))
                            Text(
                                text = stringResource(Res.string.home_streak_format, uiState.currentDailyStreak),
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = streakTint,
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Puzzle Packs Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpenPacks),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = darkModeCardBorder(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.GridView,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(AppSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.home_packs_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            Res.string.home_packs_progress_format,
                            uiState.totalSolvedPackLevels,
                            uiState.totalPackLevels,
                        ),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Statistics Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onOpenStats),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            border = darkModeCardBorder(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = starTint,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(AppSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.home_stats_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.home_stars_format, uiState.totalPerfectStars),
                        style = MaterialTheme.typography.bodyMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
