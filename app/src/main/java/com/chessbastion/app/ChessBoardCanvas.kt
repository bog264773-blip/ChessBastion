package com.chessbastion.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

val LightSquareColor = Color(0xFFEEEED2)
val DarkSquareColor = Color(0xFF769656)
val LastMoveHighlight = Color(0x88F6F669)
val SelectedHighlight = Color(0x99BACA2B)
val PremoveHighlight = Color(0x9938BDF8)

@Composable
fun ChessBoardCanvas(
    boardState: BoardState,
    flipped: Boolean = false,
    selectedSquare: Square? = null,
    legalTargets: List<Square> = emptyList(),
    premoveFrom: Square? = null,
    premoveTo: Square? = null,
    arrows: List<BoardArrow> = emptyList(),
    onSquareClick: (Square) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val lastMove = boardState.moveHistory.lastOrNull()
    val animProgress = remember { Animatable(1f) }

    LaunchedEffect(boardState.moveHistory.size) {
        if (boardState.moveHistory.isNotEmpty()) {
            val isCapture = lastMove?.capturedPiece != null || lastMove?.isEnPassant == true
            haptic.performHapticFeedback(if (isCapture) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove)
            animProgress.snapTo(0f)
            animProgress.animateTo(1f, animationSpec = tween(durationMillis = 150))
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(flipped) {
                detectTapGestures { offset ->
                    val cellSize = size.width / 8f
                    val visCol = (offset.x / cellSize).toInt().coerceIn(0, 7)
                    val visRow = (offset.y / cellSize).toInt().coerceIn(0, 7)
                    val realRow = if (flipped) 7 - visRow else visRow
                    val realCol = if (flipped) 7 - visCol else visCol
                    onSquareClick(Square(realRow, realCol))
                }
            }
    ) {
        val cell = size.width / 8f

        for (r in 0..7) {
            for (c in 0..7) {
                val visR = if (flipped) 7 - r else r
                val visC = if (flipped) 7 - c else c
                val topLeft = Offset(visC * cell, visR * cell)
                val isLight = (r + c) % 2 == 0
                drawRect(
                    color = if (isLight) LightSquareColor else DarkSquareColor,
                    topLeft = topLeft,
                    size = Size(cell, cell)
                )

                val sq = Square(r, c)
                if (lastMove != null && (lastMove.from == sq || lastMove.to == sq)) {
                    drawRect(LastMoveHighlight, topLeft = topLeft, size = Size(cell, cell))
                }
                if (selectedSquare == sq) {
                    drawRect(SelectedHighlight, topLeft = topLeft, size = Size(cell, cell))
                }
                if (premoveFrom == sq || premoveTo == sq) {
                    drawRect(PremoveHighlight, topLeft = topLeft, size = Size(cell, cell))
                }
            }
        }

        for (r in 0..7) {
            for (c in 0..7) {
                val piece = boardState.board[r][c] ?: continue
                val sq = Square(r, c)
                var visR = (if (flipped) 7 - r else r).toFloat()
                var visC = (if (flipped) 7 - c else c).toFloat()

                if (lastMove != null && lastMove.to == sq && animProgress.value < 1f) {
                    val fromVisR = (if (flipped) 7 - lastMove.from.row else lastMove.from.row).toFloat()
                    val fromVisC = (if (flipped) 7 - lastMove.from.col else lastMove.from.col).toFloat()
                    visR = fromVisR + (visR - fromVisR) * animProgress.value
                    visC = fromVisC + (visC - fromVisC) * animProgress.value
                }
                drawNeoPiece(piece, Offset(visC * cell, visR * cell), cell)
            }
        }

        for (target in legalTargets) {
            val visR = if (flipped) 7 - target.row else target.row
            val visC = if (flipped) 7 - target.col else target.col
            val center = Offset((visC + 0.5f) * cell, (visR + 0.5f) * cell)
            val hasEnemy = boardState.pieceAt(target) != null
            if (hasEnemy) {
                drawCircle(Color(0x55000000), radius = cell * 0.44f, center = center, style = Stroke(width = cell * 0.09f))
            } else {
                drawCircle(Color(0x44000000), radius = cell * 0.16f, center = center)
            }
        }

        for (arrow in arrows) {
            drawBoardArrow(arrow, cell, flipped)
        }
    }
}
private fun DrawScope.drawBoardArrow(arrow: BoardArrow, cell: Float, flipped: Boolean) {
    val fR = if (flipped) 7 - arrow.from.row else arrow.from.row
    val fC = if (flipped) 7 - arrow.from.col else arrow.from.col
    val tR = if (flipped) 7 - arrow.to.row else arrow.to.row
    val tC = if (flipped) 7 - arrow.to.col else arrow.to.col

    val start = Offset((fC + 0.5f) * cell, (fR + 0.5f) * cell)
    val end = Offset((tC + 0.5f) * cell, (tR + 0.5f) * cell)
    val angle = atan2(end.y - start.y, end.x - start.x)
    val headLen = cell * 0.34f
    val shortenEnd = Offset(end.x - cos(angle) * (headLen * 0.6f), end.y - sin(angle) * (headLen * 0.6f))
    val col = arrow.style.color.copy(alpha = 0.85f)

    drawLine(color = col, start = start, end = shortenEnd, strokeWidth = cell * 0.14f, cap = StrokeCap.Round)

    val p1 = Offset(end.x - headLen * cos(angle - 0.52f), end.y - headLen * sin(angle - 0.52f))
    val p2 = Offset(end.x - headLen * cos(angle + 0.52f), end.y - headLen * sin(angle + 0.52f))
    val headPath = Path().apply {
        moveTo(end.x, end.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(headPath, color = col)
}

private fun DrawScope.drawNeoPiece(piece: Piece, topLeft: Offset, cell: Float) {
    val fill = if (piece.color == PieceColor.WHITE) Color(0xFFFDFDFD) else Color(0xFF23221F)
    val stroke = if (piece.color == PieceColor.WHITE) Color(0xFF1F1E1B) else Color(0xFFD8D6CE)
    val sw = cell * 0.045f

    fun px(x: Float) = topLeft.x + x * cell
    fun py(y: Float) = topLeft.y + y * cell

    val path = Path()
    when (piece.type) {
        PieceType.PAWN -> {
            drawCircle(fill, radius = cell * 0.14f, center = Offset(px(0.50f), py(0.30f)))
            drawCircle(stroke, radius = cell * 0.14f, center = Offset(px(0.50f), py(0.30f)), style = Stroke(sw))
            path.apply {
                moveTo(px(0.36f), py(0.46f))
                lineTo(px(0.64f), py(0.46f))
                lineTo(px(0.58f), py(0.56f))
                lineTo(px(0.72f), py(0.78f))
                lineTo(px(0.76f), py(0.86f))
                lineTo(px(0.24f), py(0.86f))
                lineTo(px(0.28f), py(0.78f))
                lineTo(px(0.42f), py(0.56f))
                close()
            }
        }
        PieceType.ROOK -> {
            path.apply {
                moveTo(px(0.26f), py(0.20f))
                lineTo(px(0.36f), py(0.20f)); lineTo(px(0.36f), py(0.28f))
                lineTo(px(0.45f), py(0.28f)); lineTo(px(0.45f), py(0.20f))
                lineTo(px(0.55f), py(0.20f)); lineTo(px(0.55f), py(0.28f))
                lineTo(px(0.64f), py(0.28f)); lineTo(px(0.64f), py(0.20f))
                lineTo(px(0.74f), py(0.20f)); lineTo(px(0.72f), py(0.36f))
                lineTo(px(0.64f), py(0.42f)); lineTo(px(0.66f), py(0.76f))
                lineTo(px(0.76f), py(0.86f)); lineTo(px(0.24f), py(0.86f))
                lineTo(px(0.34f), py(0.76f)); lineTo(px(0.36f), py(0.42f))
                lineTo(px(0.28f), py(0.36f))
                close()
            }
        }
        PieceType.KNIGHT -> {
            path.apply {
                moveTo(px(0.26f), py(0.86f))
                lineTo(px(0.76f), py(0.86f))
                lineTo(px(0.70f), py(0.58f))
                quadraticTo(px(0.72f), py(0.26f), px(0.48f), py(0.18f))
                lineTo(px(0.42f), py(0.24f))
                lineTo(px(0.26f), py(0.44f))
                lineTo(px(0.32f), py(0.54f))
                lineTo(px(0.48f), py(0.48f))
                lineTo(px(0.36f), py(0.74f))
                close()
            }
        }
        PieceType.BISHOP -> {
            drawCircle(fill, radius = cell * 0.06f, center = Offset(px(0.50f), py(0.16f)))
            drawCircle(stroke, radius = cell * 0.06f, center = Offset(px(0.50f), py(0.16f)), style = Stroke(sw))
            path.apply {
                moveTo(px(0.50f), py(0.22f))
                quadraticTo(px(0.70f), py(0.42f), px(0.60f), py(0.68f))
                lineTo(px(0.74f), py(0.86f))
                lineTo(px(0.26f), py(0.86f))
                lineTo(px(0.40f), py(0.68f))
                quadraticTo(px(0.30f), py(0.42f), px(0.50f), py(0.22f))
                close()
            }
        }
        PieceType.QUEEN -> {
            path.apply {
                moveTo(px(0.26f), py(0.86f))
                lineTo(px(0.74f), py(0.86f))
                lineTo(px(0.82f), py(0.32f))
                lineTo(px(0.64f), py(0.52f))
                lineTo(px(0.50f), py(0.24f))
                lineTo(px(0.36f), py(0.52f))
                lineTo(px(0.18f), py(0.32f))
                close()
            }
        }
        PieceType.KING -> {
            drawLine(stroke, Offset(px(0.50f), py(0.10f)), Offset(px(0.50f), py(0.26f)), strokeWidth = sw * 1.3f)
            drawLine(stroke, Offset(px(0.42f), py(0.17f)), Offset(px(0.58f), py(0.17f)), strokeWidth = sw * 1.3f)
            path.apply {
                moveTo(px(0.26f), py(0.86f))
                lineTo(px(0.74f), py(0.86f))
                lineTo(px(0.78f), py(0.44f))
                quadraticTo(px(0.64f), py(0.26f), px(0.50f), py(0.34f))
                quadraticTo(px(0.36f), py(0.26f), px(0.22f), py(0.44f))
                close()
            }
        }
    }
    drawPath(path, color = fill)
    drawPath(path, color = stroke, style = Stroke(width = sw))
}
