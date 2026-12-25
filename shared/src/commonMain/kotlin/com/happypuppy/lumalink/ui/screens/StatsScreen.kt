package com.happypuppy.lumalink.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.action_play
import com.happypuppy.lumalink.resources.nav_back
import com.happypuppy.lumalink.resources.pack_progress_format
import com.happypuppy.lumalink.resources.stats_daily_streak
import com.happypuppy.lumalink.resources.stats_empty_subtitle
import com.happypuppy.lumalink.resources.stats_empty_title
import com.happypuppy.lumalink.resources.stats_overview_heading
import com.happypuppy.lumalink.resources.stats_packs_heading
import com.happypuppy.lumalink.resources.stats_perfect_stars
import com.happypuppy.lumalink.resources.stats_puzzles_solved
import com.happypuppy.lumalink.resources.stats_title
import com.happypuppy.lumalink.resources.stats_total_moves
import com.happypuppy.lumalink.ui.components.packDisplayName
import com.happypuppy.lumalink.ui.shared.AppEmptyState
import com.happypuppy.lumalink.ui.shared.AppTopBar
import com.happypuppy.lumalink.ui.shared.SettingsDivider
import com.happypuppy.lumalink.ui.shared.SettingsSection
import com.happypuppy.lumalink.ui.theme.AppSpacing
import com.happypuppy.lumalink.ui.theme.LocalLumaAccentColors
import com.happypuppy.lumalink.ui.theme.darkModeCardBorder
import com.happypuppy.lumalink.ui.theme.tabular
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkUiState
import org.jetbrains.compose.resources.stringResource

@Composable
fun StatsScreen(
    uiState: LumaLinkUiState,
    onPlayNow: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalLumaAccentColors.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
    val totalSolved = uiState.totalSolvedPackLevels + uiState.progress.dailyResults.size

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = stringResource(Res.string.stats_title),
                onNavigateBack = onNavigateBack,
                backContentDescription = stringResource(Res.string.nav_back),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (totalSolved == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    AppEmptyState(
                        icon = Icons.Filled.GridView,
                        title = stringResource(Res.string.stats_empty_title),
                        subtitle = stringResource(Res.string.stats_empty_subtitle),
                        primaryActionLabel = stringResource(Res.string.action_play),
                        onPrimaryAction = onPlayNow,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = AppSpacing.maxContentWidth)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
                ) {
                    Text(
                        text = stringResource(Res.string.stats_overview_heading),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(horizontal = AppSpacing.xs)
                            .semantics { heading() },
                    )

                    if (isLargeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            StatTileCard(
                                label = stringResource(Res.string.stats_puzzles_solved),
                                value = "$totalSolved",
                                valueColor = accents.solvedGreen,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            StatTileCard(
                                label = stringResource(Res.string.stats_perfect_stars),
                                value = "${uiState.totalPerfectStars}",
                                valueColor = accents.starGold,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            StatTileCard(
                                label = stringResource(Res.string.stats_daily_streak),
                                value = "${uiState.currentDailyStreak}",
                                valueColor = accents.streakFlame,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            StatTileCard(
                                label = stringResource(Res.string.stats_total_moves),
                                value = "${uiState.progress.totalMoves}",
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            StatTileCard(
                                label = stringResource(Res.string.stats_puzzles_solved),
                                value = "$totalSolved",
                                valueColor = accents.solvedGreen,
                                modifier = Modifier.weight(1f),
                            )
                            StatTileCard(
                                label = stringResource(Res.string.stats_perfect_stars),
                                value = "${uiState.totalPerfectStars}",
                                valueColor = accents.starGold,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            StatTileCard(
                                label = stringResource(Res.string.stats_daily_streak),
                                value = "${uiState.currentDailyStreak}",
                                valueColor = accents.streakFlame,
                                modifier = Modifier.weight(1f),
                            )
                            StatTileCard(
                                label = stringResource(Res.string.stats_total_moves),
                                value = "${uiState.progress.totalMoves}",
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    SettingsSection(title = stringResource(Res.string.stats_packs_heading)) {
                        uiState.catalog.packs.forEachIndexed { index, pack ->
                            if (index > 0) SettingsDivider()
                            val solved = uiState.solvedCountForPack(pack.id)
                            val fraction = if (pack.levelCount > 0) {
                                solved.toFloat() / pack.levelCount.toFloat()
                            } else {
                                0f
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            ) {
                                if (isLargeFont) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                                    ) {
                                        Text(
                                            text = packDisplayName(pack.id),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = stringResource(Res.string.pack_progress_format, solved, pack.levelCount),
                                            style = MaterialTheme.typography.bodyMedium.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = packDisplayName(pack.id),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = stringResource(Res.string.pack_progress_format, solved, pack.levelCount),
                                            style = MaterialTheme.typography.bodyMedium.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.xl))
                }
            }
        }
    }
}

@Composable
private fun StatTileCard(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = darkModeCardBorder(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.tabular(),
                color = valueColor,
            )
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
