package com.mmx.agent.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Placeholder mascot: a friendly black blob with two ears and two feet.
 * Drawn instead of shipping the original logo asset (trademark-safe).
 */
@Composable
fun Mascot(modifier: Modifier = Modifier, color: Color = Mmx.Ink) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawOval(
            color = color,
            topLeft = Offset(w * 0.07f, h * 0.19f),
            size = Size(w * 0.86f, h * 0.66f)
        )
        drawCircle(color = color, radius = w * 0.105f, center = Offset(w * 0.245f, h * 0.205f))
        drawCircle(color = color, radius = w * 0.105f, center = Offset(w * 0.755f, h * 0.205f))
        drawCircle(color = color, radius = w * 0.115f, center = Offset(w * 0.325f, h * 0.845f))
        drawCircle(color = color, radius = w * 0.115f, center = Offset(w * 0.675f, h * 0.845f))
    }
}
