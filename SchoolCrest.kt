package com.proca.mdm.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SchoolShieldCrest(
    schoolName: String,
    size: Dp = 118.dp,
    showBadgePill: Boolean = true,
    watermarkAlpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.alpha(watermarkAlpha)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(size)) {
            Canvas(modifier = Modifier.size(size)) {
                val w = this.size.width
                val h = this.size.height
                val cx = w / 2f

                // Silver wings on left & right
                for (i in 0..3) {
                    val yOff = h * (0.28f + i * 0.09f)
                    val spread = w * (0.46f - i * 0.05f)
                    drawLine(
                        color = Color(0xFFCBD5E1),
                        start = Offset(cx - w * 0.20f, yOff + h * 0.06f),
                        end = Offset(cx - spread, yOff - h * 0.05f),
                        strokeWidth = w * 0.032f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFCBD5E1),
                        start = Offset(cx + w * 0.20f, yOff + h * 0.06f),
                        end = Offset(cx + spread, yOff - h * 0.05f),
                        strokeWidth = w * 0.032f,
                        cap = StrokeCap.Round
                    )
                }

                // Shield body
                val shield = Path().apply {
                    moveTo(cx, h * 0.14f)
                    lineTo(cx + w * 0.25f, h * 0.22f)
                    lineTo(cx + w * 0.23f, h * 0.56f)
                    quadraticTo(cx + w * 0.19f, h * 0.78f, cx, h * 0.87f)
                    quadraticTo(cx - w * 0.19f, h * 0.78f, cx - w * 0.23f, h * 0.56f)
                    lineTo(cx - w * 0.25f, h * 0.22f)
                    close()
                }
                drawPath(
                    path = shield,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF1E3A8A), Color(0xFF0A2248))
                    )
                )
                drawPath(
                    path = shield,
                    color = Color(0xFFE2E8F0),
                    style = Stroke(width = w * 0.025f)
                )

                // Golden torch flame at center-top
                val flame = Path().apply {
                    moveTo(cx, h * 0.24f)
                    quadraticTo(cx + w * 0.06f, h * 0.33f, cx, h * 0.40f)
                    quadraticTo(cx - w * 0.06f, h * 0.33f, cx, h * 0.24f)
                    close()
                }
                drawPath(path = flame, color = Color(0xFFF59E0B))

                // Open book inside shield
                drawLine(
                    color = Color(0xFFF8FAFC),
                    start = Offset(cx - w * 0.13f, h * 0.52f),
                    end = Offset(cx, h * 0.56f),
                    strokeWidth = w * 0.03f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFF8FAFC),
                    start = Offset(cx + w * 0.13f, h * 0.52f),
                    end = Offset(cx, h * 0.56f),
                    strokeWidth = w * 0.03f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFBBF24),
                    start = Offset(cx - w * 0.12f, h * 0.62f),
                    end = Offset(cx, h * 0.66f),
                    strokeWidth = w * 0.024f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFFBBF24),
                    start = Offset(cx + w * 0.12f, h * 0.62f),
                    end = Offset(cx, h * 0.66f),
                    strokeWidth = w * 0.024f,
                    cap = StrokeCap.Round
                )
            }
        }

        if (showBadgePill) {
            Box(
                modifier = Modifier
                    .background(Color(0xFF081B38), RoundedCornerShape(12.dp))
                    .border(1.5.dp, Color(0xFFE2E8F0), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 5.dp)
            ) {
                Text(
                    text = schoolName,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
