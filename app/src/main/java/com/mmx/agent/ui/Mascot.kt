package com.mmx.agent.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

/**
 * Placeholder mascot: a friendly black blob with two small ears and two feet.
 * Drawn instead of shipping the original logo asset (trademark-safe).
 */
@Composable
fun Mascot(modifier: Modifier = Modifier, color: Color = Mmx.Ink) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // body: wide, slightly flattened
        drawOval(
            color = color,
            topLeft = Offset(w * 0.05f, h * 0.24f),
            size = Size(w * 0.90f, h * 0.58f)
        )
        // ears: small bumps at the top corners
        drawCircle(color = color, radius = w * 0.085f, center = Offset(w * 0.265f, h * 0.255f))
        drawCircle(color = color, radius = w * 0.085f, center = Offset(w * 0.735f, h * 0.255f))
        // feet: small, tucked under the body
        drawCircle(color = color, radius = w * 0.095f, center = Offset(w * 0.335f, h * 0.815f))
        drawCircle(color = color, radius = w * 0.095f, center = Offset(w * 0.665f, h * 0.815f))
    }
}
