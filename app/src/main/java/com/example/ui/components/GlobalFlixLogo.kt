package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedDark
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PitchBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.YellowGold

@Composable
fun GlobalFlixLogo(
    modifier: Modifier = Modifier,
    emblemSize: Dp = 32.dp,
    fontSize: TextUnit = 17.sp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // Minimalistic single movie-niche cinema film-frame & play mark
        Canvas(
            modifier = Modifier.size(emblemSize),
        ) {
            val w = size.width
            val h = size.height
            val padX = w * 0.06f
            val padY = h * 0.12f
            val frameW = w - padX * 2f
            val frameH = h - padY * 2f
            val corner = CornerRadius(w * 0.16f, w * 0.16f)

            // Outer solid cinema film-frame body
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(CrimsonRed, CrimsonRedDark),
                    start = Offset(padX, padY),
                    end = Offset(padX + frameW, padY + frameH),
                ),
                topLeft = Offset(padX, padY),
                size = Size(frameW, frameH),
                cornerRadius = corner,
            )

            // Crisp thin gold top-right cinema edge accent
            drawRoundRect(
                color = YellowGold.copy(alpha = 0.7f),
                topLeft = Offset(padX, padY),
                size = Size(frameW, frameH),
                cornerRadius = corner,
                style = Stroke(width = (w * 0.035f).coerceAtLeast(1f)),
            )

            // Top and bottom minimalist film-strip sprocket cutouts
            val holeW = frameW * 0.14f
            val holeH = frameH * 0.11f
            val holeCorner = CornerRadius(holeH * 0.35f, holeH * 0.35f)
            val topHoleY = padY + frameH * 0.10f
            val bottomHoleY = padY + frameH - frameH * 0.10f - holeH
            val holePositions = listOf(0.16f, 0.43f, 0.70f)
            holePositions.forEach { frac ->
                val hx = padX + frameW * frac
                drawRoundRect(
                    color = PitchBlack,
                    topLeft = Offset(hx, topHoleY),
                    size = Size(holeW, holeH),
                    cornerRadius = holeCorner,
                )
                drawRoundRect(
                    color = PitchBlack,
                    topLeft = Offset(hx, bottomHoleY),
                    size = Size(holeW, holeH),
                    cornerRadius = holeCorner,
                )
            }

            // Inner cinema screen cut with negative-space play triangle
            val screenPadX = padX + frameW * 0.16f
            val screenPadY = padY + frameH * 0.28f
            val screenW = frameW * 0.68f
            val screenH = frameH * 0.44f
            drawRoundRect(
                color = PitchBlack,
                topLeft = Offset(screenPadX, screenPadY),
                size = Size(screenW, screenH),
                cornerRadius = CornerRadius(w * 0.07f, w * 0.07f),
            )

            val cx = screenPadX + screenW * 0.52f
            val cy = screenPadY + screenH * 0.5f
            val playR = screenH * 0.32f
            val playPath = Path().apply {
                moveTo(cx - playR * 0.55f, cy - playR * 0.85f)
                lineTo(cx + playR * 0.95f, cy)
                lineTo(cx - playR * 0.55f, cy + playR * 0.85f)
                close()
            }
            drawPath(
                path = playPath,
                color = PureWhite,
            )
            drawPath(
                path = playPath,
                color = PureWhite,
                style = Stroke(width = 1.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = "GLOBALFLIX",
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize,
                letterSpacing = 0.8.sp,
                color = PureWhite,
                maxLines = 1,
            )
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(5.dp),
                        ambientColor = CrimsonRed,
                        spotColor = CrimsonRed,
                    )
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(CrimsonRed, CrimsonRedDark),
                        ),
                        shape = RoundedCornerShape(5.dp),
                    )
                    .border(
                        width = 0.75.dp,
                        color = YellowGold.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(5.dp),
                    )
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "HD",
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (fontSize.value * 0.65f).sp,
                    color = YellowGold,
                    letterSpacing = 0.6.sp,
                )
            }
        }
    }
}
