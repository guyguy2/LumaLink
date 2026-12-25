package com.happypuppy.lumalink.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.cd_level_tile_perfect
import com.happypuppy.lumalink.resources.cd_level_tile_solved
import com.happypuppy.lumalink.resources.cd_level_tile_unsolved
import com.happypuppy.lumalink.resources.level_grid_subtitle_format
import com.happypuppy.lumalink.resources.nav_back
import com.happypuppy.lumalink.ui.components.packDisplayName
import com.happypuppy.lumalink.ui.shared.AppTopBar
import com.happypuppy.lumalink.ui.theme.AppSpacing
import com.happypuppy.lumalink.ui.theme.LocalLumaAccentColors
import com.happypuppy.lumalink.ui.theme.tabular
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkUiState
import org.jetbrains.compose.resources.stringResource

@Composable
fun LevelGridScreen(
    packId: String,
    uiState: LumaLinkUiState,
    onSelectLevel: (Int) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val levels = uiState.catalog.levelsByPack[packId].orEmpty()
    val solvedCount = uiState.solvedCountForPack(packId)
    val perfectCount = uiState.perfectCountForPack(packId)
    val nextUnsolvedIdx = levels.indexOfFirst { !uiState.progress.solvedLevels.containsKey(it.id) }
    val accents = LocalLumaAccentColors.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = packDisplayName(packId),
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
            Column(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxSize(),
            ) {
                Text(
                    text = stringResource(Res.string.level_grid_subtitle_format, solvedCount, perfectCount),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.xs),
                )
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val columns = if (isLargeFont) {
                        when {
                            maxWidth >= 720.dp -> 5
                            maxWidth >= 520.dp -> 4
                            else -> 3
                        }
                    } else {
                        when {
                            maxWidth >= 720.dp -> 8
                            maxWidth >= 520.dp -> 6
                            else -> 5
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(AppSpacing.lg),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(levels, key = { _, level -> level.id }) { idx, level ->
                            val levelProgress = uiState.progress.solvedLevels[level.id]
                            val isSolved = levelProgress != null
                            val isPerfect = levelProgress?.isPerfect == true
                            val isNext = idx == nextUnsolvedIdx

                            val tileCd = when {
                                isPerfect -> stringResource(Res.string.cd_level_tile_perfect, idx + 1)
                                isSolved -> stringResource(Res.string.cd_level_tile_solved, idx + 1)
                                else -> stringResource(Res.string.cd_level_tile_unsolved, idx + 1)
                            }

                            val containerColor = when {
                                isPerfect -> MaterialTheme.colorScheme.secondaryContainer
                                isSolved -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val textColor = when {
                                isPerfect -> MaterialTheme.colorScheme.onSecondaryContainer
                                isSolved -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val border = if (isNext) {
                                BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                            } else {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            }

                            Surface(
                                modifier = Modifier
                                    .defaultMinSize(
                                        minWidth = AppSpacing.minTouchTarget,
                                        minHeight = AppSpacing.minTouchTarget,
                                    )
                                    .then(
                                        if (isLargeFont) {
                                            Modifier.heightIn(min = AppSpacing.minTouchTarget)
                                        } else {
                                            Modifier.aspectRatio(1f)
                                        },
                                    )
                                    .semantics { contentDescription = tileCd }
                                    .clickable(role = Role.Button) { onSelectLevel(idx) },
                                shape = MaterialTheme.shapes.medium,
                                color = containerColor,
                                border = border,
                            ) {
                                Column(
                                    modifier = if (isLargeFont) {
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = AppSpacing.xs, vertical = AppSpacing.sm)
                                    } else {
                                        Modifier
                                            .fillMaxSize()
                                            .padding(AppSpacing.xs)
                                    },
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = (idx + 1).toString(),
                                        style = MaterialTheme.typography.titleMedium.tabular(),
                                        color = textColor,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                    if (isLargeFont) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier.height(16.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (isPerfect || isSolved) {
                                                Icon(
                                                    imageVector = if (isPerfect) Icons.Filled.Star else Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = if (isPerfect) accents.starGold else accents.solvedGreen,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    } else if (isPerfect || isSolved) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (isPerfect) Icons.Filled.Star else Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = if (isPerfect) accents.starGold else accents.solvedGreen,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
