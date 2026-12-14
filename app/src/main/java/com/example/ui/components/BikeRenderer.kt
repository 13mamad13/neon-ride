package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.example.model.ChassisStyle
import com.example.model.NeonSkin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawNeonMotorcycle(
    center: Offset,
    angleRad: Float,
    wheelRotRad: Float,
    chassisStyle: ChassisStyle,
    skin: NeonSkin,
    scale: Float = 1f,
    boostActive: Boolean = false
) {
    val deg = angleRad * (180f / PI.toFloat())
    val wheelBase = 19f * scale
    val wheelR = 10.5f * scale

    rotate(degrees = deg, pivot = center) {
        val rearWheel = Offset(center.x - wheelBase, center.y + 8f * scale)
        val frontWheel = Offset(center.x + wheelBase, center.y + 8f * scale)

        // Underglow aura
        drawCircle(
            color = (if (boostActive) Color(0xFFFFD600) else skin.primary).copy(alpha = 0.22f),
            radius = 28f * scale,
            center = center
        )

        // Wheels (glowing neon rings + rotating spokes)
        listOf(rearWheel, frontWheel).forEach { w ->
            drawCircle(color = Color(0xFF0A0F20), radius = wheelR, center = w)
            drawCircle(
                color = skin.primary.copy(alpha = 0.35f),
                radius = wheelR + 2.5f * scale,
                center = w,
                style = Stroke(width = 4f * scale)
            )
            drawCircle(
                color = skin.primary,
                radius = wheelR,
                center = w,
                style = Stroke(width = 2.6f * scale)
            )
            // Spokes
            for (s in 0 until 3) {
                val a = wheelRotRad + s * (PI.toFloat() / 3f)
                drawLine(
                    color = skin.secondary,
                    start = Offset(w.x + cos(a) * (wheelR - 2f * scale), w.y + sin(a) * (wheelR - 2f * scale)),
                    end = Offset(w.x - cos(a) * (wheelR - 2f * scale), w.y - sin(a) * (wheelR - 2f * scale)),
                    strokeWidth = 1.6f * scale
                )
            }
            drawCircle(color = Color.White, radius = 2.5f * scale, center = w)
        }

        // Chassis geometry tailored per style
        val framePath = Path().apply {
            when (chassisStyle) {
                ChassisStyle.SPORT -> {
                    moveTo(rearWheel.x, rearWheel.y)
                    lineTo(center.x - 14f * scale, center.y - 4f * scale)
                    lineTo(center.x + 8f * scale, center.y - 6f * scale)
                    lineTo(center.x + 20f * scale, center.y - 10f * scale)
                    lineTo(frontWheel.x, frontWheel.y)
                    lineTo(center.x + 2f * scale, center.y + 5f * scale)
                    close()
                }
                ChassisStyle.BLADE -> {
                    moveTo(rearWheel.x, rearWheel.y)
                    lineTo(center.x - 18f * scale, center.y - 8f * scale)
                    lineTo(center.x + 12f * scale, center.y - 4f * scale)
                    lineTo(center.x + 23f * scale, center.y - 11f * scale)
                    lineTo(frontWheel.x, frontWheel.y)
                    lineTo(center.x, center.y + 6f * scale)
                    close()
                }
                ChassisStyle.CRUISER -> {
                    moveTo(rearWheel.x, rearWheel.y)
                    lineTo(center.x - 15f * scale, center.y - 2f * scale)
                    lineTo(center.x + 4f * scale, center.y - 2f * scale)
                    lineTo(center.x + 15f * scale, center.y - 12f * scale)
                    lineTo(frontWheel.x, frontWheel.y)
                    lineTo(center.x, center.y + 8f * scale)
                    close()
                }
                ChassisStyle.HYPER -> {
                    moveTo(rearWheel.x, rearWheel.y)
                    lineTo(center.x - 20f * scale, center.y - 6f * scale)
                    lineTo(center.x + 10f * scale, center.y - 8f * scale)
                    lineTo(center.x + 25f * scale, center.y - 4f * scale)
                    lineTo(frontWheel.x, frontWheel.y)
                    lineTo(center.x + 4f * scale, center.y + 4f * scale)
                    close()
                }
                ChassisStyle.TITAN -> {
                    moveTo(rearWheel.x, rearWheel.y)
                    lineTo(center.x - 16f * scale, center.y - 9f * scale)
                    lineTo(center.x + 14f * scale, center.y - 10f * scale)
                    lineTo(center.x + 21f * scale, center.y - 5f * scale)
                    lineTo(frontWheel.x, frontWheel.y)
                    lineTo(center.x - 2f * scale, center.y + 7f * scale)
                    close()
                }
                ChassisStyle.SINGULARITY -> {
                    moveTo(rearWheel.x, rearWheel.y)
                    lineTo(center.x - 21f * scale, center.y - 10f * scale)
                    lineTo(center.x, center.y - 5f * scale)
                    lineTo(center.x + 24f * scale, center.y - 12f * scale)
                    lineTo(frontWheel.x, frontWheel.y)
                    lineTo(center.x + 3f * scale, center.y + 5f * scale)
                    close()
                }
            }
        }

        // Fill + outer glow + crisp highlight
        drawPath(framePath, color = Color(0xFF101833))
        drawPath(
            framePath,
            color = skin.secondary.copy(alpha = 0.45f),
            style = Stroke(width = 5f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            framePath,
            color = skin.secondary,
            style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Glowing engine core
        drawCircle(
            color = if (boostActive) Color(0xFFFFD600) else skin.primary,
            radius = 4f * scale,
            center = Offset(center.x + 1f * scale, center.y + 1f * scale)
        )

        // Rider silhouette + glowing helmet visor
        val hip = Offset(center.x - 6f * scale, center.y - 6f * scale)
        val shoulder = Offset(center.x + 2f * scale, center.y - 16f * scale)
        val hand = Offset(center.x + 13f * scale, center.y - 9f * scale)
        val helmet = Offset(center.x + 3f * scale, center.y - 23f * scale)

        // Trailing neon scarf
        drawLine(
            color = skin.primary.copy(alpha = 0.75f),
            start = shoulder,
            end = Offset(center.x - 18f * scale, center.y - 17f * scale),
            strokeWidth = 2.5f * scale,
            cap = StrokeCap.Round
        )
        // Torso & arms
        drawLine(color = Color.White, start = hip, end = shoulder, strokeWidth = 4.2f * scale, cap = StrokeCap.Round)
        drawLine(color = skin.primary, start = shoulder, end = hand, strokeWidth = 3f * scale, cap = StrokeCap.Round)
        // Helmet + Visor
        drawCircle(color = Color(0xFF131B36), radius = 6.2f * scale, center = helmet)
        drawCircle(color = Color.White, radius = 6.2f * scale, center = helmet, style = Stroke(width = 1.8f * scale))
        drawLine(
            color = skin.primary,
            start = Offset(helmet.x + 1f * scale, helmet.y - 1f * scale),
            end = Offset(helmet.x + 5.8f * scale, helmet.y - 0.5f * scale),
            strokeWidth = 2.4f * scale,
            cap = StrokeCap.Round
        )
    }
}
