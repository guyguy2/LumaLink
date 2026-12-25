package com.happypuppy.lumalink.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.domain.model.PackInfo
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.nav_back
import com.happypuppy.lumalink.resources.pack_progress_format
import com.happypuppy.lumalink.resources.pack_size_format
import com.happypuppy.lumalink.resources.pack_stars_format
import com.happypuppy.lumalink.resources.packs_title
import com.happypuppy.lumalink.ui.components.packDisplayName
import com.happypuppy.lumalink.ui.shared.AppTopBar
import com.happypuppy.lumalink.ui.theme.AppSpacing
import com.happypuppy.lumalink.ui.theme.LocalLumaAccentColors
import com.happypuppy.lumalink.ui.theme.darkModeCardBorder
import com.happypuppy.lumalink.ui.theme.tabular
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkUiState
import org.jetbrains.compose.resources.stringResource

@Composable
fun PacksScreen(
    uiState: LumaLinkUiState,
    onSelectPack: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = stringResource(Res.string.packs_title),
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
            BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .fillMaxSize(),
            ) {
                val isLargeFont = LocalDensity.current.fontScale >= 1.5f
                val columns = if (maxWidth >= 600.dp && !isLargeFont) 2 else 1
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(AppSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uiState.catalog.packs, key = { it.id }) { pack ->
                        PackCard(
                            pack = pack,
                            solvedCount = uiState.solvedCountForPack(pack.id),
                            perfectCount = uiState.perfectCountForPack(pack.id),
                            onClick = { onSelectPack(pack.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PackCard(
    pack: PackInfo,
    solvedCount: Int,
    perfectCount: Int,
    onClick: () -> Unit,
) {
    val accents = LocalLumaAccentColors.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
    val fraction = if (pack.levelCount > 0) {
        solvedCount.toFloat() / pack.levelCount.toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick),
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
            if (isLargeFont) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(Res.string.pack_size_format, pack.gridSize),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                Text(
                    text = packDisplayName(pack.id),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.pack_progress_format, solvedCount, pack.levelCount),
                    style = MaterialTheme.typography.bodyMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (perfectCount > 0) {
                    Spacer(modifier = Modifier.height(AppSpacing.xs))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = accents.starGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.xs))
                        Text(
                            text = stringResource(Res.string.pack_stars_format, perfectCount),
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            color = accents.starGold,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = stringResource(Res.string.pack_size_format, pack.gridSize),
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
                        )
                    }
                    Spacer(modifier = Modifier.width(AppSpacing.md))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = packDisplayName(pack.id),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(Res.string.pack_progress_format, solvedCount, pack.levelCount),
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (perfectCount > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = accents.starGold,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(AppSpacing.xs))
                            Text(
                                text = stringResource(Res.string.pack_stars_format, perfectCount),
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = accents.starGold,
                            )
                        }
                        Spacer(modifier = Modifier.width(AppSpacing.xs))
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(AppSpacing.md))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
