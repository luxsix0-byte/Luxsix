package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.DiceSymbol
import com.example.ui.theme.CardWhiteCheck
import com.example.ui.theme.CardWhiteLight
import com.example.ui.theme.SuitBlack
import com.example.ui.theme.SuitGreen
import com.example.ui.theme.SuitOrange
import com.example.ui.theme.SuitRed

fun symbolColor(symbol: DiceSymbol): Color = when (symbol) {
    DiceSymbol.HEART -> SuitRed
    DiceSymbol.FLAGS -> SuitGreen
    DiceSymbol.DIAMOND -> SuitRed
    DiceSymbol.CLUB -> SuitBlack
    DiceSymbol.JAFA -> SuitOrange
    DiceSymbol.SPADE -> SuitBlack
}

@Composable
fun DiceSymbolGlyph(
    symbol: DiceSymbol,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Canvas(modifier = modifier.size(size)) {
        drawDiceSymbol(symbol, this.size)
    }
}

fun DrawScope.drawCheckerboardBackground(
    lightColor: Color = CardWhiteLight,
    checkColor: Color = CardWhiteCheck,
    cellsPerRow: Int = 7
) {
    drawRect(color = lightColor)
    val cellW = size.width / cellsPerRow
    val rows = (size.height / cellW).toInt() + 1
    for (r in 0..rows) {
        for (c in 0 until cellsPerRow) {
            if ((r + c) % 2 == 1) {
                drawRect(
                    color = checkColor,
                    topLeft = Offset(c * cellW, r * cellW),
                    size = Size(cellW + 0.5f, cellW + 0.5f)
                )
            }
        }
    }
}

fun DrawScope.drawDiceSymbol(symbol: DiceSymbol, canvasSize: Size) {
    val w = canvasSize.width
    val h = canvasSize.height
    val color = symbolColor(symbol)

    when (symbol) {
        DiceSymbol.HEART -> {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.88f)
                cubicTo(w * 0.14f, h * 0.62f, w * 0.04f, h * 0.34f, w * 0.24f, h * 0.18f)
                cubicTo(w * 0.36f, h * 0.08f, w * 0.47f, h * 0.18f, w * 0.5f, h * 0.27f)
                cubicTo(w * 0.53f, h * 0.18f, w * 0.64f, h * 0.08f, w * 0.76f, h * 0.18f)
                cubicTo(w * 0.96f, h * 0.34f, w * 0.86f, h * 0.62f, w * 0.5f, h * 0.88f)
                close()
            }
            drawPath(path = path, color = color)
        }

        DiceSymbol.FLAGS -> {
            // Bold vertical flagpole + rounded banner flag
            drawRoundRect(
                color = color,
                topLeft = Offset(w * 0.21f, h * 0.14f),
                size = Size(w * 0.11f, h * 0.74f),
                cornerRadius = CornerRadius(w * 0.055f, w * 0.055f)
            )
            val flag = Path().apply {
                moveTo(w * 0.30f, h * 0.19f)
                lineTo(w * 0.79f, h * 0.19f)
                quadraticTo(w * 0.86f, h * 0.19f, w * 0.86f, h * 0.26f)
                lineTo(w * 0.86f, h * 0.54f)
                quadraticTo(w * 0.86f, h * 0.61f, w * 0.79f, h * 0.61f)
                lineTo(w * 0.30f, h * 0.61f)
                close()
            }
            drawPath(path = flag, color = color)
        }

        DiceSymbol.DIAMOND -> {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.09f)
                lineTo(w * 0.87f, h * 0.5f)
                lineTo(w * 0.5f, h * 0.91f)
                lineTo(w * 0.13f, h * 0.5f)
                close()
            }
            drawPath(path = path, color = color)
        }

        DiceSymbol.CLUB -> {
            val lobeR = w * 0.205f
            drawCircle(color = color, radius = lobeR, center = Offset(w * 0.5f, h * 0.30f))
            drawCircle(color = color, radius = lobeR, center = Offset(w * 0.29f, h * 0.54f))
            drawCircle(color = color, radius = lobeR, center = Offset(w * 0.71f, h * 0.54f))
            // Center fill bridge + crisp stem
            drawCircle(color = color, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.50f))
            val stem = Path().apply {
                moveTo(w * 0.44f, h * 0.54f)
                lineTo(w * 0.56f, h * 0.54f)
                lineTo(w * 0.63f, h * 0.88f)
                lineTo(w * 0.37f, h * 0.88f)
                close()
            }
            drawPath(path = stem, color = color)
        }

        DiceSymbol.JAFA -> {
            // Crisp geometric Ж (Jafa) matching the orange luxury emblem in the screenshots
            val strokeW = w * 0.145f
            val cap = Stroke(width = strokeW, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
            // Center vertical pillar
            drawLine(
                color = color,
                start = Offset(w * 0.5f, h * 0.16f),
                end = Offset(w * 0.5f, h * 0.84f),
                strokeWidth = strokeW,
                cap = StrokeCap.Butt
            )
            // Left wing >
            val leftWing = Path().apply {
                moveTo(w * 0.13f, h * 0.21f)
                lineTo(w * 0.24f, h * 0.21f)
                lineTo(w * 0.38f, h * 0.50f)
                lineTo(w * 0.24f, h * 0.79f)
                lineTo(w * 0.13f, h * 0.79f)
            }
            drawPath(path = leftWing, color = color, style = cap)
            // Right wing <
            val rightWing = Path().apply {
                moveTo(w * 0.87f, h * 0.21f)
                lineTo(w * 0.76f, h * 0.21f)
                lineTo(w * 0.62f, h * 0.50f)
                lineTo(w * 0.76f, h * 0.79f)
                lineTo(w * 0.87f, h * 0.79f)
            }
            drawPath(path = rightWing, color = color, style = cap)
            // Horizontal crossbar connecting wings through pillar
            drawLine(
                color = color,
                start = Offset(w * 0.31f, h * 0.50f),
                end = Offset(w * 0.69f, h * 0.50f),
                strokeWidth = strokeW * 0.86f
            )
        }

        DiceSymbol.SPADE -> {
            // Bold, unmistakable black spade (Mishka / ইস্কাবন)
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.10f)
                cubicTo(w * 0.82f, h * 0.38f, w * 0.90f, h * 0.58f, w * 0.72f, h * 0.70f)
                cubicTo(w * 0.60f, h * 0.77f, w * 0.53f, h * 0.69f, w * 0.51f, h * 0.64f)
                lineTo(w * 0.51f, h * 0.68f)
                lineTo(w * 0.62f, h * 0.90f)
                lineTo(w * 0.38f, h * 0.90f)
                lineTo(w * 0.49f, h * 0.68f)
                lineTo(w * 0.49f, h * 0.64f)
                cubicTo(w * 0.47f, h * 0.69f, w * 0.40f, h * 0.77f, w * 0.28f, h * 0.70f)
                cubicTo(w * 0.10f, h * 0.58f, w * 0.18f, h * 0.38f, w * 0.5f, h * 0.10f)
                close()
            }
            drawPath(path = path, color = color)
        }
    }
}
