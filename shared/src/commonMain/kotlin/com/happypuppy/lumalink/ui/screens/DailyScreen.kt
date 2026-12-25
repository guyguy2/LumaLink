package com.happypuppy.lumalink.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.cd_daily_day_future
import com.happypuppy.lumalink.resources.cd_daily_day_open
import com.happypuppy.lumalink.resources.cd_daily_day_perfect
import com.happypuppy.lumalink.resources.cd_daily_day_solved
import com.happypuppy.lumalink.resources.cd_next_month
import com.happypuppy.lumalink.resources.cd_prev_month
import com.happypuppy.lumalink.resources.daily_best_streak_label
import com.happypuppy.lumalink.resources.daily_calendar_heading
import com.happypuppy.lumalink.resources.daily_current_streak_label
import com.happypuppy.lumalink.resources.daily_play_today
import com.happypuppy.lumalink.resources.daily_replay_today
import com.happypuppy.lumalink.resources.daily_title
import com.happypuppy.lumalink.resources.daily_total_solved_label
import com.happypuppy.lumalink.resources.nav_back
import com.happypuppy.lumalink.resources.weekday_fri
import com.happypuppy.lumalink.resources.weekday_mon
import com.happypuppy.lumalink.resources.weekday_sat
import com.happypuppy.lumalink.resources.weekday_sun
import com.happypuppy.lumalink.resources.weekday_thu
import com.happypuppy.lumalink.resources.weekday_tue
import com.happypuppy.lumalink.resources.weekday_wed
import com.happypuppy.lumalink.ui.shared.AppTopBar
import com.happypuppy.lumalink.ui.theme.AppSpacing
import com.happypuppy.lumalink.ui.theme.LocalLumaAccentColors
import com.happypuppy.lumalink.ui.theme.darkModeCardBorder
import com.happypuppy.lumalink.ui.theme.tabular
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkUiState
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource

@Composable
fun DailyScreen(
    uiState: LumaLinkUiState,
    onPlayDailyDate: (LocalDate) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = uiState.today
    val accents = LocalLumaAccentColors.current
    val isLargeFont = LocalDensity.current.fontScale >= 1.5f
    var displayYear by rememberSaveable(today.year) { mutableIntStateOf(today.year) }
    var displayMonth by rememberSaveable(today.month.number) { mutableIntStateOf(today.month.number) }

    val canAdvanceMonth = displayYear < today.year || (displayYear == today.year && displayMonth < today.month.number)

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AppTopBar(
                title = stringResource(Res.string.daily_title),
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
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
            ) {
                // Streak Summary Row
                Card(
                    modifier = Modifier.fillMaxWidth(),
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
                                .padding(AppSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                        ) {
                            DailyMetricRow(
                                label = stringResource(Res.string.daily_current_streak_label),
                                value = "${uiState.currentDailyStreak}",
                                tint = accents.streakFlame,
                            )
                            DailyMetricRow(
                                label = stringResource(Res.string.daily_best_streak_label),
                                value = "${uiState.longestDailyStreak}",
                                tint = accents.starGold,
                            )
                            DailyMetricRow(
                                label = stringResource(Res.string.daily_total_solved_label),
                                value = "${uiState.progress.dailyResults.size}",
                                tint = accents.solvedGreen,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(AppSpacing.lg),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            DailyMetricColumn(
                                label = stringResource(Res.string.daily_current_streak_label),
                                value = "${uiState.currentDailyStreak}",
                                tint = accents.streakFlame,
                                modifier = Modifier.weight(1f),
                            )
                            DailyMetricColumn(
                                label = stringResource(Res.string.daily_best_streak_label),
                                value = "${uiState.longestDailyStreak}",
                                tint = accents.starGold,
                                modifier = Modifier.weight(1f),
                            )
                            DailyMetricColumn(
                                label = stringResource(Res.string.daily_total_solved_label),
                                value = "${uiState.progress.dailyResults.size}",
                                tint = accents.solvedGreen,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Today's CTA Button
                Button(
                    onClick = { onPlayDailyDate(today) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Icon(
                        imageVector = if (uiState.isTodayDailySolved) Icons.Filled.LocalFireDepartment else Icons.Filled.PlayArrow,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.size(AppSpacing.sm))
                    Text(
                        text = if (uiState.isTodayDailySolved) {
                            stringResource(Res.string.daily_replay_today)
                        } else {
                            stringResource(Res.string.daily_play_today)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                // Calendar History Card
                Text(
                    text = stringResource(Res.string.daily_calendar_heading),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = AppSpacing.xs)
                        .semantics { heading() },
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = darkModeCardBorder(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = if (isLargeFont) AppSpacing.sm else AppSpacing.md,
                                vertical = AppSpacing.md,
                            ),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    ) {
                        val monthLabel = formatYearMonth(displayYear, displayMonth)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IconButton(
                                onClick = {
                                    if (displayMonth == 1) {
                                        displayMonth = 12
                                        displayYear -= 1
                                    } else {
                                        displayMonth -= 1
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = stringResource(Res.string.cd_prev_month),
                                )
                            }
                            Text(
                                text = monthLabel,
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            IconButton(
                                enabled = canAdvanceMonth,
                                onClick = {
                                    if (displayMonth == 12) {
                                        displayMonth = 1
                                        displayYear += 1
                                    } else {
                                        displayMonth += 1
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = stringResource(Res.string.cd_next_month),
                                )
                            }
                        }

                        // Weekday headers (Sun..Sat)
                        val weekdays = listOf(
                            stringResource(Res.string.weekday_sun),
                            stringResource(Res.string.weekday_mon),
                            stringResource(Res.string.weekday_tue),
                            stringResource(Res.string.weekday_wed),
                            stringResource(Res.string.weekday_thu),
                            stringResource(Res.string.weekday_fri),
                            stringResource(Res.string.weekday_sat),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        ) {
                            weekdays.forEach { day ->
                                Text(
                                    text = day,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        val firstOfMonth = LocalDate(displayYear, displayMonth, 1)
                        val leadingBlanks = sundayIndex(firstOfMonth.dayOfWeek)
                        val daysCount = daysInMonth(displayYear, displayMonth)
                        val totalSlots = leadingBlanks + daysCount
                        val rowCount = (totalSlots + 6) / 7

                        for (week in 0 until rowCount) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(if (isLargeFont) Modifier.height(IntrinsicSize.Min) else Modifier),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                            ) {
                                for (col in 0 until 7) {
                                    val dayNum = week * 7 + col - leadingBlanks + 1
                                    if (dayNum !in 1..daysCount) {
                                        Spacer(
                                            modifier = Modifier
                                                .weight(1f)
                                                .then(
                                                    if (isLargeFont) {
                                                        Modifier
                                                            .fillMaxHeight()
                                                            .heightIn(min = AppSpacing.minTouchTarget)
                                                    } else {
                                                        Modifier.aspectRatio(1f)
                                                    },
                                                ),
                                        )
                                    } else {
                                        val date = LocalDate(displayYear, displayMonth, dayNum)
                                        val isFuture = date > today
                                        val isToday = date == today
                                        val result = uiState.progress.dailyResults[date.toString()]
                                        val isSolved = result != null
                                        val isPerfect = result?.isPerfect == true

                                        val dayCd = when {
                                            isFuture -> stringResource(Res.string.cd_daily_day_future, dayNum)
                                            isPerfect -> stringResource(Res.string.cd_daily_day_perfect, dayNum)
                                            isSolved -> stringResource(Res.string.cd_daily_day_solved, dayNum)
                                            else -> stringResource(Res.string.cd_daily_day_open, dayNum)
                                        }

                                        val bg = when {
                                            isPerfect -> MaterialTheme.colorScheme.secondaryContainer
                                            isSolved -> MaterialTheme.colorScheme.primaryContainer
                                            isFuture -> MaterialTheme.colorScheme.surfaceContainerLow
                                            else -> MaterialTheme.colorScheme.surface
                                        }
                                        val fg = when {
                                            isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            isPerfect -> MaterialTheme.colorScheme.onSecondaryContainer
                                            isSolved -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                        val border = when {
                                            isToday -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                                            !isFuture -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                            else -> null
                                        }

                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .then(
                                                    if (isLargeFont) {
                                                        Modifier
                                                            .fillMaxHeight()
                                                            .heightIn(min = AppSpacing.minTouchTarget)
                                                    } else {
                                                        Modifier
                                                            .defaultMinSize(minHeight = AppSpacing.minTouchTarget)
                                                            .aspectRatio(1f)
                                                    },
                                                )
                                                .semantics { contentDescription = dayCd }
                                                .then(
                                                    if (!isFuture) {
                                                        Modifier.clickable(role = Role.Button) {
                                                            onPlayDailyDate(date)
                                                        }
                                                    } else {
                                                        Modifier
                                                    },
                                                ),
                                            shape = MaterialTheme.shapes.small,
                                            color = bg,
                                            border = border,
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(
                                                        horizontal = 2.dp,
                                                        vertical = if (isLargeFont) AppSpacing.xs else 0.dp,
                                                    ),
                                                verticalArrangement = Arrangement.Center,
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Text(
                                                    text = dayNum.toString(),
                                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                                    color = fg,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                                if (isPerfect || isSolved) {
                                                    Icon(
                                                        imageVector = if (isPerfect) Icons.Filled.Star else Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = if (isPerfect) accents.starGold else accents.solvedGreen,
                                                        modifier = Modifier.size(12.dp),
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
                Spacer(modifier = Modifier.height(AppSpacing.xl))
            }
        }
    }
}

@Composable
private fun DailyMetricColumn(
    label: String,
    value: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.tabular(),
            color = tint,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DailyMetricRow(
    label: String,
    value: String,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(AppSpacing.md))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.tabular(),
            color = tint,
        )
    }
}

private fun sundayIndex(dayOfWeek: DayOfWeek): Int = when (dayOfWeek) {
    DayOfWeek.SUNDAY -> 0
    DayOfWeek.MONDAY -> 1
    DayOfWeek.TUESDAY -> 2
    DayOfWeek.WEDNESDAY -> 3
    DayOfWeek.THURSDAY -> 4
    DayOfWeek.FRIDAY -> 5
    DayOfWeek.SATURDAY -> 6
}

private fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
    else -> 30
}

private fun formatYearMonth(year: Int, month: Int): String {
    val mm = if (month < 10) "0$month" else "$month"
    return "$year-$mm"
}
