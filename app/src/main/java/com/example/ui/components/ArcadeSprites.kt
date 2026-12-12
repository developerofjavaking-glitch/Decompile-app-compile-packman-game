package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.example.game.FruitType
import com.example.game.GhostType
import com.example.ui.theme.BlinkyRed
import com.example.ui.theme.BonusCherryRed
import com.example.ui.theme.BonusGold
import com.example.ui.theme.BonusGreenLeaf
import com.example.ui.theme.ClydeOrange
import com.example.ui.theme.GhostEyeWhite
import com.example.ui.theme.GhostPupilBlue
import com.example.ui.theme.InkyCyan
import com.example.ui.theme.PacYellow
import com.example.ui.theme.PinkyPink

fun ghostColorFor(type: GhostType): Color = when (type) {
    GhostType.BLINKY -> BlinkyRed
    GhostType.PINKY -> PinkyPink
    GhostType.INKY -> InkyCyan
    GhostType.CLYDE -> ClydeOrange
}

@Composable
fun MiniGhostSprite(
    ghostType: GhostType,
    modifier: Modifier = Modifier
) {
    val bodyColor = ghostColorFor(ghostType)
    Canvas(modifier = modifier) {
        val r = minOf(size.width, size.height) * 0.44f
        val cx = size.width / 2f
        val cy = size.height / 2f
        val left = cx - r
        val right = cx + r
        val top = cy - r
        val bottom = cy + r

        val path = Path().apply {
            moveTo(left, cy)
            arcTo(
                rect = Rect(left, top, right, top + r * 2f),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false
            )
            lineTo(right, bottom - r * 0.14f)
            val segW = (right - left) / 3f
            for (i in 2 downTo 0) {
                val xEnd = left + i * segW
                val xMid = xEnd + segW * 0.5f
                quadraticTo(xMid, bottom + r * 0.18f, xEnd, bottom - r * 0.14f)
            }
            close()
        }
        drawPath(path = path, color = bodyColor)

        val eyeRX = r * 0.23f
        val eyeRY = r * 0.28f
        val eyeY = cy - r * 0.14f
        drawOval(
            color = GhostEyeWhite,
            topLeft = Offset(cx - r * 0.34f - eyeRX, eyeY - eyeRY),
            size = Size(eyeRX * 2f, eyeRY * 2f)
        )
        drawOval(
            color = GhostEyeWhite,
            topLeft = Offset(cx + r * 0.34f - eyeRX, eyeY - eyeRY),
            size = Size(eyeRX * 2f, eyeRY * 2f)
        )
        drawCircle(
            color = GhostPupilBlue,
            radius = r * 0.12f,
            center = Offset(cx - r * 0.28f, eyeY)
        )
        drawCircle(
            color = GhostPupilBlue,
            radius = r * 0.12f,
            center = Offset(cx + r * 0.40f, eyeY)
        )
    }
}

@Composable
fun MiniPacLifeSprite(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawArc(
            color = PacYellow,
            startAngle = 34f,
            sweepAngle = 292f,
            useCenter = true,
            topLeft = Offset.Zero,
            size = Size(size.width, size.height)
        )
    }
}

@Composable
fun MiniFruitSprite(
    fruitType: FruitType,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawFruitVector(
            fruitType = fruitType,
            cx = size.width / 2f,
            cy = size.height / 2f,
            radius = minOf(size.width, size.height) * 0.44f
        )
    }
}

fun DrawScope.drawFruitVector(
    fruitType: FruitType,
    cx: Float,
    cy: Float,
    radius: Float
) {
    when (fruitType) {
        FruitType.CHERRY -> {
            drawLine(
                color = BonusGreenLeaf,
                start = Offset(cx - radius * 0.25f, cy + radius * 0.15f),
                end = Offset(cx + radius * 0.15f, cy - radius * 0.7f),
                strokeWidth = (radius * 0.18f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = BonusGreenLeaf,
                start = Offset(cx + radius * 0.35f, cy + radius * 0.2f),
                end = Offset(cx + radius * 0.15f, cy - radius * 0.7f),
                strokeWidth = (radius * 0.18f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = BonusCherryRed,
                radius = radius * 0.42f,
                center = Offset(cx - radius * 0.3f, cy + radius * 0.28f)
            )
            drawCircle(
                color = BonusCherryRed,
                radius = radius * 0.42f,
                center = Offset(cx + radius * 0.35f, cy + radius * 0.32f)
            )
        }
        FruitType.STRAWBERRY, FruitType.APPLE -> {
            drawCircle(
                color = BonusCherryRed,
                radius = radius * 0.68f,
                center = Offset(cx, cy + radius * 0.08f)
            )
            drawRoundRect(
                color = BonusGreenLeaf,
                topLeft = Offset(cx - radius * 0.35f, cy - radius * 0.7f),
                size = Size(radius * 0.7f, radius * 0.28f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }
        FruitType.ORANGE -> {
            drawCircle(
                color = ClydeOrange,
                radius = radius * 0.68f,
                center = Offset(cx, cy + radius * 0.05f)
            )
            drawCircle(
                color = BonusGreenLeaf,
                radius = radius * 0.22f,
                center = Offset(cx + radius * 0.1f, cy - radius * 0.62f)
            )
        }
        FruitType.MELON -> {
            drawCircle(color = BonusGreenLeaf, radius = radius * 0.72f, center = Offset(cx, cy))
        }
        else -> {
            drawCircle(color = BonusGold, radius = radius * 0.65f, center = Offset(cx, cy))
            drawCircle(color = InkyCyan, radius = radius * 0.28f, center = Offset(cx, cy))
        }
    }
}
