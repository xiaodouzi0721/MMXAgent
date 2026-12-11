package com.mmx.agent.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeScreen(
    model: String,
    effort: String,
    input: TextFieldValue,
    onInputChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    onModelClick: () -> Unit,
    onOpenDrawer: () -> Unit,
    onConnectPc: () -> Unit,
    busy: Boolean,
    onStop: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // bottom blue glow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        1.0f to Mmx.Glow
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleGhostButton(icon = Icons.Filled.Menu, desc = "菜单", onClick = onOpenDrawer)
            }

            Spacer(Modifier.weight(1f))

            // hero
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Mascot(modifier = Modifier.size(74.dp))
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "有什么可以帮忙的",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = Mmx.Ink
                )
                Spacer(Modifier.height(16.dp))
                UpgradePill()
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp)
            ) {
                ConnectPcChip(onClick = onConnectPc)
                Spacer(Modifier.height(10.dp))
                Composer(
                    value = input,
                    onValueChange = onInputChange,
                    model = model,
                    effort = effort,
                    busy = busy,
                    onSend = onSend,
                    onAttach = onAttach,
                    onModelClick = onModelClick,
                    onVoice = onStop
                )
                Text(
                    text = "内容由AI生成，重要信息请务必核查",
                    fontSize = 11.sp,
                    color = Mmx.InkFaint,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 8.dp, bottom = 6.dp)
                )
            }
        }
    }
}

@Composable
fun UpgradePill() {
    Surface(
        shape = RoundedCornerShape(Mmx.PillRadius),
        color = Mmx.SurfaceMuted,
        modifier = Modifier.clickable { }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Mmx.Accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "升级计划",
                color = Mmx.Accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun ConnectPcChip(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.92f),
        shadowElevation = 1.dp,
        modifier = Modifier.clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Computer,
                contentDescription = null,
                tint = Mmx.Ink,
                modifier = Modifier.size(16.dp)
            )
            Text(text = "连接电脑", fontSize = 14.sp, color = Mmx.Ink)
            Spacer(Modifier.size(2.dp))
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "移除",
                tint = Mmx.InkFaint,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/** White circle with a soft shadow, as used for the menu / action buttons. */
@Composable
fun CircleGhostButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 44.dp,
) {
    Surface(
        shape = CircleShape,
        color = Color.White,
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
