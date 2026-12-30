package com.krishna.assistant.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.krishna.assistant.ui.theme.Cyan
import com.krishna.assistant.ui.theme.Violet
import kotlin.math.cos
import kotlin.math.sin

/**
 * Jarvis-style orb: pulsing glow + do ghoomti rings + ek arc sweep.
 * speaking = true hone par tez aur bright.
 */
@Composable
fun KrishnaOrb(
    modifier: Modifier = Modifier,
    active: Boolean = false,
    speaking: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "orb")

    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (speaking) 900 else 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (speaking) 3200 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    val coreColor = if (speaking) Violet else Cyan
    val intensity = if (active || speaking) 1f else 0.65f

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f

        // Outer soft glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    coreColor.copy(alpha = 0.16f * intensity),
                    Color.Transparent
                ),
                center = center,
                radius = maxR
            ),
            radius = maxR,
            center = center
        )

        // Breathing halo
        drawCircle(
            color = coreColor.copy(alpha = (0.10f + 0.10f * pulse) * intensity),
            radius = maxR * (0.78f + 0.06f * pulse),
            center = center
        )

        // Ring 1 (static dashed feel via two arcs)
        drawArc(
            color = Cyan.copy(alpha = 0.55f * intensity),
            startAngle = rotation,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(center.x - maxR * 0.86f, center.y - maxR * 0.86f),
            size = Size(maxR * 1.72f, maxR * 1.72f),
            style = Stroke(width = maxR * 0.035f)
        )
        drawArc(
            color = Cyan.copy(alpha = 0.30f * intensity),
            startAngle = rotation + 180f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(center.x - maxR * 0.86f, center.y - maxR * 0.86f),
            size = Size(maxR * 1.72f, maxR * 1.72f),
            style = Stroke(width = maxR * 0.02f)
        )

        // Ring 2 (opposite direction)
        drawArc(
            color = Violet.copy(alpha = 0.45f * intensity),
            startAngle = -rotation * 1.4f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = Offset(center.x - maxR * 0.66f, center.y - maxR * 0.66f),
            size = Size(maxR * 1.32f, maxR * 1.32f),
            style = Stroke(width = maxR * 0.028f)
        )

        // Orbiting dot
        val orbitR = maxR * 0.86f
        val angle = Math.toRadians(rotation.toDouble())
        drawCircle(
            color = Cyan,
            radius = maxR * 0.045f,
            center = Offset(
                center.x + (orbitR * cos(angle)).toFloat(),
                center.y + (orbitR * sin(angle)).toFloat()
            )
        )

        // Core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.9f * intensity),
                    coreColor.copy(alpha = 0.55f * intensity),
                    Color.Transparent
                ),
                center = center,
                radius = maxR * 0.30f
            ),
            radius = maxR * 0.30f,
            center = center
        )
        drawCircle(
            color = coreColor.copy(alpha = 0.25f * intensity),
            radius = maxR * 0.20f,
            center = center
        )
    }
}
