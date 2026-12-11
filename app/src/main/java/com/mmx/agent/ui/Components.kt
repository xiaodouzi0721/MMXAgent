package com.mmx.agent.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** White circle with a soft shadow, as used for menu / action buttons. */
@Composable
fun CircleGhostButton(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    size: Dp = 44.dp,
) {
    Surface(
        shape = CircleShape,
        color = Mmx.Card,
        shadowElevation = 2.dp,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                tint = Mmx.Ink,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** 应用 logo：白色圆底 + 用户提供的图案。 */
@androidx.compose.runtime.Composable
fun LogoImage(size: androidx.compose.ui.unit.Dp = 88.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Mmx.Card),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.mmx.agent.R.drawable.logo),
            contentDescription = "MiniMax Agent",
            modifier = Modifier.size(size * 0.76f)
        )
    }
}
