package com.happypuppy.lumalink.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.domain.model.BoardState
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.action_back_to_packs
import com.happypuppy.lumalink.resources.action_next_level
import com.happypuppy.lumalink.resources.action_replay
import com.happypuppy.lumalink.resources.action_restart
import com.happypuppy.lumalink.resources.action_resume
import com.happypuppy.lumalink.resources.cd_hint
import com.happypuppy.lumalink.resources.cd_next_level
import com.happypuppy.lumalink.resources.cd_open_settings
import com.happypuppy.lumalink.resources.cd_pause
import com.happypuppy.lumalink.resources.cd_prev_level
import com.happypuppy.lumalink.resources.cd_reset_board
import com.happypuppy.lumalink.resources.cd_sound_toggle_mute
import com.happypuppy.lumalink.resources.cd_sound_toggle_unmute
import com.happypuppy.lumalink.resources.cd_undo
import com.happypuppy.lumalink.resources.complete_daily_subtitle
import com.happypuppy.lumalink.resources.complete_moves_summary_format
import com.happypuppy.lumalink.resources.complete_perfect_badge
import com.happypuppy.lumalink.resources.complete_title_perfect
import com.happypuppy.lumalink.resources.complete_title_solved
import com.happypuppy.lumalink.resources.game_daily_title_format
import com.happypuppy.lumalink.resources.game_fill_all_hint
import com.happypuppy.lumalink.resources.game_level_title_format
import com.happypuppy.lumalink.resources.hud_best_label
import com.happypuppy.lumalink.resources.hud_dash
import com.happypuppy.lumalink.resources.hud_fill_label
import com.happypuppy.lumalink.resources.hud_flows_label
import com.happypuppy.lumalink.resources.hud_moves_label
import com.happypuppy.lumalink.resources.hud_percent_format
import com.happypuppy.lumalink.resources.hud_ratio_format
import com.happypuppy.lumalink.resources.nav_back
import com.happypuppy.lumalink.resources.pause_subtitle
import com.happypuppy.lumalink.resources.pause_title
import com.happypuppy.lumalink.ui.components.GameBoardCanvas
import com.happypuppy.lumalink.ui.components.packDisplayName
import com.happypuppy.lumalink.ui.shared.AppTopBar
import com.happypuppy.lumalink.ui.theme.AppSpacing
import com.happypuppy.lumalink.ui.theme.LocalLumaAccentColors
import com.happypuppy.lumalink.ui.theme.darkModeCardBorder
import com.happypuppy.lumalink.ui.theme.tabular
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkUiState
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    uiState: LumaLinkUiState,
    onStartDrag: (GridPos) -> Unit,
    onDragTo: (GridPos) -> Unit,
    onEndDrag: () -> Unit,
    onTapCell: (GridPos) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onHint: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onPrevLevel: () -> Unit,
    onNextLevel: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateBack: () -> Unit,
    onDismissComplete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val board = uiState.activeBoard ?: return
    val accents = LocalLumaAccentColors.current

    val title = if (uiState.isDailyActive) {
        stringResource(Res.string.game_daily_title_format, uiState.activeDailyDateIso)
    } else {
        stringResource(
            Res.string.game_level_title_format,
            packDisplayName(board.level.packId),
            board.level.index + 1,
        )
    }

    val bestMoves: Int? = if (uiState.isDailyActive) {
        uiState.progress.dailyResults[uiState.activeDailyDateIso]?.moves
    } else {
        uiState.progress.solvedLevels[board.level.id]?.bestMoves
    }

    val hasPrev = uiState.previousPackTarget() != null
    val hasNext = uiState.nextPackTarget() != null

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = title,
                onNavigateBack = onNavigateBack,
                backContentDescription = stringResource(Res.string.nav_back),
                actions = {
                    val soundLabel = if (uiState.settings.soundEnabled) {
                        stringResource(Res.string.cd_sound_toggle_mute)
                    } else {
                        stringResource(Res.string.cd_sound_toggle_unmute)
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = { PlainTooltip { Text(soundLabel) } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = onToggleSound) {
                            Icon(
                                imageVector = if (uiState.settings.soundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = soundLabel,
                            )
                        }
                    }
                    val pauseLabel = stringResource(Res.string.cd_pause)
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                            TooltipAnchorPosition.Below,
                        ),
                        tooltip = { PlainTooltip { Text(pauseLabel) } },
                        state = rememberTooltipState(),
                    ) {
                        IconButton(onClick = onPause) {
                            Icon(
                                imageVector = Icons.Filled.Pause,
                                contentDescription = pauseLabel,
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
        ) {
            val isLandscapeOrTablet = maxWidth >= 600.dp && maxWidth > maxHeight

            if (isLandscapeOrTablet) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xl, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                            .padding(AppSpacing.sm),
                        contentAlignment = Alignment.Center,
                    ) {
                        GameBoardCanvas(
                            boardState = board,
                            colorBlindMode = uiState.settings.colorBlindMode,
                            onStartDrag = onStartDrag,
                            onDragTo = onDragTo,
                            onEndDrag = onEndDrag,
                            onTapCell = onTapCell,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.9f)
                            .widthIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        GameStatsStrip(board = board, bestMoves = bestMoves)
                        if (board.connectedCount == board.level.pairCount && !board.isSolved) {
                            Text(
                                text = stringResource(Res.string.game_fill_all_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        GameControlBar(
                            canUndo = board.canUndo,
                            hasPrev = hasPrev,
                            hasNext = hasNext,
                            showLevelArrows = !uiState.isDailyActive,
                            onUndo = onUndo,
                            onReset = onReset,
                            onHint = onHint,
                            onPrev = onPrevLevel,
                            onNext = onNextLevel,
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    GameStatsStrip(
                        board = board,
                        bestMoves = bestMoves,
                        modifier = Modifier.widthIn(max = 520.dp),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(vertical = AppSpacing.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .widthIn(max = 520.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                GameBoardCanvas(
                                    boardState = board,
                                    colorBlindMode = uiState.settings.colorBlindMode,
                                    onStartDrag = onStartDrag,
                                    onDragTo = onDragTo,
                                    onEndDrag = onEndDrag,
                                    onTapCell = onTapCell,
                                )
                            }
                            if (board.connectedCount == board.level.pairCount && !board.isSolved) {
                                Spacer(modifier = Modifier.height(AppSpacing.sm))
                                Text(
                                    text = stringResource(Res.string.game_fill_all_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    GameControlBar(
                        canUndo = board.canUndo,
                        hasPrev = hasPrev,
                        hasNext = hasNext,
                        showLevelArrows = !uiState.isDailyActive,
                        onUndo = onUndo,
                        onReset = onReset,
                        onHint = onHint,
                        onPrev = onPrevLevel,
                        onNext = onNextLevel,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .padding(bottom = AppSpacing.sm),
                    )
                }
            }
        }
    }

    if (uiState.isPaused) {
        AlertDialog(
            onDismissRequest = onResume,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = stringResource(Res.string.pause_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            },
            text = {
                Text(
                    text = stringResource(Res.string.pause_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(onClick = onReset) {
                    Text(text = stringResource(Res.string.action_restart))
                }
            },
            confirmButton = {
                Button(onClick = onResume) {
                    Text(text = stringResource(Res.string.action_resume))
                }
            },
        )
    }

    if (uiState.showCompletionModal) {
        AlertDialog(
            onDismissRequest = onDismissComplete,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = {
                Surface(
                    shape = CircleShape,
                    color = if (board.isPerfect) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (board.isPerfect) accents.starGold else accents.solvedGreen,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
            },
            title = {
                Text(
                    text = if (board.isPerfect) {
                        stringResource(Res.string.complete_title_perfect)
                    } else {
                        stringResource(Res.string.complete_title_solved)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    if (board.isPerfect) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = stringResource(Res.string.complete_perfect_badge, board.level.pairCount),
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.xs),
                            )
                        }
                    }
                    Text(
                        text = stringResource(
                            Res.string.complete_moves_summary_format,
                            board.moveCount,
                            board.level.pairCount,
                        ),
                        style = MaterialTheme.typography.bodyLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    if (uiState.isDailyActive) {
                        Text(
                            text = stringResource(Res.string.complete_daily_subtitle, uiState.activeDailyDateIso),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget),
                ) {
                    Text(text = stringResource(Res.string.action_replay))
                }
            },
            confirmButton = {
                if (hasNext) {
                    Button(
                        onClick = onNextLevel,
                        modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget),
                    ) {
                        Text(text = stringResource(Res.string.action_next_level))
                    }
                } else {
                    Button(
                        onClick = {
                            onDismissComplete()
                            onNavigateBack()
                        },
                        modifier = Modifier.heightIn(min = AppSpacing.minTouchTarget),
                    ) {
                        Text(text = stringResource(Res.string.action_back_to_packs))
                    }
                }
            },
        )
    }
}

@Composable
private fun GameStatsStrip(
    board: BoardState,
    bestMoves: Int?,
    modifier: Modifier = Modifier,
) {
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
    val flowsLabel = stringResource(Res.string.hud_flows_label)
    val flowsValue = stringResource(Res.string.hud_ratio_format, board.connectedCount, board.level.pairCount)
    val movesLabel = stringResource(Res.string.hud_moves_label)
    val movesValue = "${board.moveCount}"
    val fillLabel = stringResource(Res.string.hud_fill_label)
    val fillValue = stringResource(Res.string.hud_percent_format, board.fillPercentage)
    val bestLabel = stringResource(Res.string.hud_best_label)
    val bestValue = bestMoves?.toString() ?: stringResource(Res.string.hud_dash)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = darkModeCardBorder(),
    ) {
        if (isLargeFont) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    HudMetric(
                        label = flowsLabel,
                        value = flowsValue,
                        modifier = Modifier.weight(1f),
                    )
                    HudMetric(
                        label = movesLabel,
                        value = movesValue,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    HudMetric(
                        label = fillLabel,
                        value = fillValue,
                        modifier = Modifier.weight(1f),
                    )
                    HudMetric(
                        label = bestLabel,
                        value = bestValue,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.md, vertical = AppSpacing.md),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                HudMetric(label = flowsLabel, value = flowsValue)
                HudMetric(label = movesLabel, value = movesValue)
                HudMetric(label = fillLabel, value = fillValue)
                HudMetric(label = bestLabel, value = bestValue)
            }
        }
    }
}

@Composable
private fun HudMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameControlBar(
    canUndo: Boolean,
    hasPrev: Boolean,
    hasNext: Boolean,
    showLevelArrows: Boolean,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onHint: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showLevelArrows) {
            val prevLabel = stringResource(Res.string.cd_prev_level)
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = { PlainTooltip { Text(prevLabel) } },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onPrev,
                    enabled = hasPrev,
                    modifier = Modifier.size(AppSpacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = prevLabel,
                    )
                }
            }
        }
        val undoLabel = stringResource(Res.string.cd_undo)
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                TooltipAnchorPosition.Above,
            ),
            tooltip = { PlainTooltip { Text(undoLabel) } },
            state = rememberTooltipState(),
        ) {
            FilledTonalIconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = undoLabel,
                )
            }
        }
        val resetLabel = stringResource(Res.string.cd_reset_board)
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                TooltipAnchorPosition.Above,
            ),
            tooltip = { PlainTooltip { Text(resetLabel) } },
            state = rememberTooltipState(),
        ) {
            FilledTonalIconButton(
                onClick = onReset,
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = resetLabel,
                )
            }
        }
        val hintLabel = stringResource(Res.string.cd_hint)
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                TooltipAnchorPosition.Above,
            ),
            tooltip = { PlainTooltip { Text(hintLabel) } },
            state = rememberTooltipState(),
        ) {
            FilledTonalIconButton(
                onClick = onHint,
                modifier = Modifier.size(52.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lightbulb,
                    contentDescription = hintLabel,
                )
            }
        }
        if (showLevelArrows) {
            val nextLabel = stringResource(Res.string.cd_next_level)
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                    TooltipAnchorPosition.Above,
                ),
                tooltip = { PlainTooltip { Text(nextLabel) } },
                state = rememberTooltipState(),
            ) {
                IconButton(
                    onClick = onNext,
                    enabled = hasNext,
                    modifier = Modifier.size(AppSpacing.minTouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = nextLabel,
                    )
                }
            }
        }
    }
}
