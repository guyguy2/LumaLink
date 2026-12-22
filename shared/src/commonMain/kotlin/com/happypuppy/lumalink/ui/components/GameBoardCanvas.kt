package com.happypuppy.lumalink.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.happypuppy.lumalink.domain.model.BoardState
import com.happypuppy.lumalink.domain.model.FlowColor
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.resources.Res
import com.happypuppy.lumalink.resources.cd_board_summary_format
import com.happypuppy.lumalink.ui.theme.LocalLumaAccentColors
import com.happypuppy.lumalink.ui.theme.LocalPipePalette
import com.happypuppy.lumalink.ui.theme.LocalReducedMotion
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val GAME_BOARD_TEST_TAG = "game_board_canvas"

@Composable
fun GameBoardCanvas(
    boardState: BoardState,
    colorBlindMode: Boolean,
    onStartDrag: (GridPos) -> Unit,
    onDragTo: (GridPos) -> Unit,
    onEndDrag: () -> Unit,
    onTapCell: (GridPos) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accents = LocalLumaAccentColors.current
    val pipePalette = LocalPipePalette.current
    val reducedMotion = LocalReducedMotion.current
    val textMeasurer = rememberTextMeasurer()

    val latestState by rememberUpdatedState(boardState)
    val latestStartDrag by rememberUpdatedState(onStartDrag)
    val latestDragTo by rememberUpdatedState(onDragTo)
    val latestEndDrag by rememberUpdatedState(onEndDrag)
    val latestTapCell by rememberUpdatedState(onTapCell)

    val rippleProgress = remember { Animatable(0f) }
    val connectPulse = remember { Animatable(0f) }
    val cutFlash = remember { Animatable(0f) }

    LaunchedEffect(boardState.isSolved, reducedMotion) {
        if (boardState.isSolved && !reducedMotion) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(560, easing = FastOutSlowInEasing))
        } else {
            rippleProgress.snapTo(0f)
        }
    }

    LaunchedEffect(boardState.lastConnectedColorId, boardState.connectedCount, reducedMotion) {
        if (boardState.lastConnectedColorId != null && !reducedMotion) {
            connectPulse.snapTo(1f)
            connectPulse.animateTo(0f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        } else {
            connectPulse.snapTo(0f)
        }
    }

    LaunchedEffect(boardState.lastCutCells, reducedMotion) {
        if (boardState.lastCutCells.isNotEmpty() && !reducedMotion) {
            cutFlash.snapTo(1f)
            cutFlash.animateTo(0f, animationSpec = tween(260, easing = FastOutSlowInEasing))
        } else {
            cutFlash.snapTo(0f)
        }
    }

    val boardSummary = stringResource(
        Res.string.cd_board_summary_format,
        boardState.level.size,
        boardState.connectedCount,
        boardState.level.pairCount,
        boardState.fillPercentage,
    )

    val labelBaseStyle = androidx.compose.material3.MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.Bold,
    )

    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .fillMaxSize()
            .testTag(GAME_BOARD_TEST_TAG)
            .semantics { contentDescription = boardSummary }
            .pointerInput(boardState.level.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val gridSize = latestState.level.size
                    val cellPx = min(size.width, size.height).toFloat() / gridSize
                    fun offsetToCell(offset: Offset): GridPos? {
                        if (cellPx <= 0f) return null
                        val col = (offset.x / cellPx).toInt()
                        val row = (offset.y / cellPx).toInt()
                        if (row !in 0 until gridSize || col !in 0 until gridSize) return null
                        return GridPos(row, col)
                    }

                    val startCell = offsetToCell(down.position)
                    if (startCell != null) {
                        latestStartDrag(startCell)
                    }
                    var lastCell = startCell
                    var movedToAnotherCell = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                        val nextCell = offsetToCell(change.position)
                        if (nextCell != null && nextCell != lastCell) {
                            movedToAnotherCell = true
                            lastCell = nextCell
                            latestDragTo(nextCell)
                        }
                        change.consume()
                    }

                    latestEndDrag()
                    if (!movedToAnotherCell && startCell != null) {
                        latestTapCell(startCell)
                    }
                }
            },
    ) {
        val n = boardState.level.size
        val boardSide = min(size.width, size.height)
        val cellSize = boardSide / n
        val cornerRadius = 18.dp.toPx()

        // 1. Board Surface Background
        drawRoundRect(
            color = accents.boardBackground,
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
        )

        // 2. Subtle Cell Fill Backdrops for Covered Cells
        val fillAlpha = if (accents.isGlowing) 0.16f else 0.11f
        boardState.paths.forEach { (colorId, cells) ->
            if (cells.size >= 2) {
                val style = pipePalette.forColorId(colorId)
                cells.forEach { pos ->
                    drawRect(
                        color = style.fill.copy(alpha = fillAlpha),
                        topLeft = Offset(pos.col * cellSize, pos.row * cellSize),
                        size = Size(cellSize, cellSize),
                    )
                }
            }
        }

        // 3. Cut-Through Visual Flash
        if (cutFlash.value > 0.01f && boardState.lastCutCells.isNotEmpty()) {
            val flashColor = accents.streakFlame.copy(alpha = 0.28f * cutFlash.value)
            boardState.lastCutCells.forEach { pos ->
                drawRect(
                    color = flashColor,
                    topLeft = Offset(pos.col * cellSize, pos.row * cellSize),
                    size = Size(cellSize, cellSize),
                )
            }
        }

        // 4. Crisp Grid Lines
        val gridStroke = 1.dp.toPx()
        for (i in 1 until n) {
            val offset = i * cellSize
            drawLine(
                color = accents.boardGridLine,
                start = Offset(offset, 0f),
                end = Offset(offset, boardSide),
                strokeWidth = gridStroke,
            )
            drawLine(
                color = accents.boardGridLine,
                start = Offset(0f, offset),
                end = Offset(boardSide, offset),
                strokeWidth = gridStroke,
            )
        }

        // 5. Outer Board Frame
        drawRoundRect(
            color = accents.boardBorder,
            topLeft = Offset(gridStroke / 2f, gridStroke / 2f),
            size = Size(boardSide - gridStroke, boardSide - gridStroke),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // 6. Luminous / Satin Pipes
        val pipeWidth = cellSize * 0.36f
        val glowWidth = cellSize * 0.56f
        val highlightWidth = cellSize * 0.11f

        boardState.paths.forEach { (colorId, cells) ->
            if (cells.size >= 2) {
                val style = pipePalette.forColorId(colorId)
                val path = Path().apply {
                    cells.forEachIndexed { idx, pos ->
                        val cx = (pos.col + 0.5f) * cellSize
                        val cy = (pos.row + 0.5f) * cellSize
                        if (idx == 0) moveTo(cx, cy) else lineTo(cx, cy)
                    }
                }
                val isPulsing = boardState.lastConnectedColorId == colorId && connectPulse.value > 0.01f
                val pulseBoost = if (isPulsing) 1f + 0.18f * connectPulse.value else 1f

                if (accents.isGlowing && !reducedMotion) {
                    drawPath(
                        path = path,
                        color = style.glow,
                        style = Stroke(
                            width = glowWidth * pulseBoost,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                drawPath(
                    path = path,
                    color = style.fill,
                    style = Stroke(
                        width = pipeWidth * pulseBoost,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Satin inner highlight line
                drawPath(
                    path = path,
                    color = accents.pipeHighlight,
                    style = Stroke(
                        width = highlightWidth,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )

                // Subtle pipe pattern markers in Colorblind mode
                if (colorBlindMode) {
                    cells.forEachIndexed { idx, pos ->
                        if (idx > 0 && idx < cells.lastIndex && idx % 2 == 1) {
                            val center = Offset(
                                (pos.col + 0.5f) * cellSize,
                                (pos.row + 0.5f) * cellSize,
                            )
                            drawColorBlindPipeMark(
                                colorId = colorId,
                                center = center,
                                radius = pipeWidth * 0.28f,
                                color = style.symbolColor.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }

        // 7. Endpoint Nodes (+ Glow Halo + Colorblind Symbol)
        val dotRadius = cellSize * 0.34f
        boardState.level.pairs.forEach { pair ->
            val style = pipePalette.forColorId(pair.colorId)
            val isActive = boardState.activeColorId == pair.colorId
            val isPulsing = boardState.lastConnectedColorId == pair.colorId && connectPulse.value > 0.01f
            val scale = when {
                isActive && !reducedMotion -> 1.09f
                isPulsing -> 1f + 0.14f * connectPulse.value
                else -> 1f
            }
            val flowColor = FlowColor.fromId(pair.colorId)

            listOf(pair.start, pair.end).forEach { pos ->
                val center = Offset(
                    (pos.col + 0.5f) * cellSize,
                    (pos.row + 0.5f) * cellSize,
                )
                if (accents.isGlowing && !reducedMotion) {
                    drawCircle(
                        color = style.glow,
                        radius = dotRadius * 1.38f * scale,
                        center = center,
                    )
                }
                drawCircle(
                    color = style.fill,
                    radius = dotRadius * scale,
                    center = center,
                )
                if (!colorBlindMode) {
                    // Subtle specular bead inside endpoint node
                    drawCircle(
                        color = accents.pipeHighlight,
                        radius = dotRadius * 0.34f * scale,
                        center = Offset(
                            center.x - dotRadius * 0.22f,
                            center.y - dotRadius * 0.22f,
                        ),
                    )
                } else {
                    // High-contrast letter + subtle outer ring for colorblind accessibility
                    drawCircle(
                        color = style.symbolColor.copy(alpha = 0.7f),
                        radius = dotRadius * 0.84f * scale,
                        center = center,
                        style = Stroke(width = 1.4.dp.toPx()),
                    )
                    val measured = textMeasurer.measure(
                        text = flowColor.symbol,
                        style = labelBaseStyle.copy(color = style.symbolColor),
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = center.x - measured.size.width / 2f,
                            y = center.y - measured.size.height / 2f,
                        ),
                    )
                }
            }
        }

        // 8. Completion Ripple (skipped under Reduced Motion)
        if (rippleProgress.value > 0.01f && rippleProgress.value < 0.99f && !reducedMotion) {
            val p = rippleProgress.value
            val maxR = boardSide * 0.75f
            drawCircle(
                color = accents.starGold.copy(alpha = (1f - p) * 0.55f),
                radius = maxR * p,
                center = Offset(boardSide / 2f, boardSide / 2f),
                style = Stroke(width = (8.dp.toPx() * (1f - p)).coerceAtLeast(1.5f)),
            )
        }
    }
}

private fun DrawScope.drawColorBlindPipeMark(
    colorId: Int,
    center: Offset,
    radius: Float,
    color: Color,
) {
    when (colorId % 4) {
        0 -> drawCircle(color = color, radius = radius, center = center)
        1 -> drawRect(
            color = color,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
        )
        2 -> {
            val diamond = Path().apply {
                moveTo(center.x, center.y - radius * 1.25f)
                lineTo(center.x + radius * 1.25f, center.y)
                lineTo(center.x, center.y + radius * 1.25f)
                lineTo(center.x - radius * 1.25f, center.y)
                close()
            }
            drawPath(diamond, color = color)
        }
        else -> {
            val tri = Path().apply {
                for (i in 0 until 3) {
                    val angle = -PI / 2.0 + i * 2.0 * PI / 3.0
                    val px = center.x + (radius * 1.3f * cos(angle)).toFloat()
                    val py = center.y + (radius * 1.3f * sin(angle)).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(tri, color = color)
        }
    }
}
