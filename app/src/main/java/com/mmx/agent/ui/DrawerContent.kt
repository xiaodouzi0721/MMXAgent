package com.mmx.agent.ui
import com.mmx.agent.core.T

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class SessionItem(
    val id: String,
    val title: String,
    val turns: Int = 0,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerContent(
    sessions: List<SessionItem>,
    activeId: String?,
    onSelect: (SessionItem) -> Unit,
    onDelete: (SessionItem) -> Unit,
    onNewChat: () -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onModels: () -> Unit,
    onPermissions: () -> Unit,
    onAbout: () -> Unit,
    onActivity: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MiniMax Agent",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Mmx.Ink,
                letterSpacing = (-0.6).sp
            )
            Spacer(Modifier.weight(1f))
            Box(
                contentAlignment = Alignment.TopEnd,
                modifier = Modifier.clickable { onActivity() }
            ) {
                Surface(shape = CircleShape, color = Mmx.Card, shadowElevation = 2.dp) {
                    Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Notifications,
                            contentDescription = T.s("drawer.notify"),
                            tint = Mmx.Ink,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, end = 11.dp)
                        .size(7.dp)
                        .background(Color(0xFFE5484D), CircleShape)
                )
            }
        }

        Spacer(Modifier.height(26.dp))
        DrawerRow(Icons.Outlined.AutoAwesome, T.s("drawer.models"), onModels)
        DrawerRow(Icons.Outlined.Shield, T.s("drawer.permissions"), onPermissions)
        DrawerRow(Icons.Outlined.Info, T.s("drawer.about"), onAbout)

        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = T.s("drawer.recent"), fontSize = 13.sp, color = Mmx.InkFaint)
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = T.s("drawer.new"),
                tint = Mmx.InkFaint,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onNewChat() }
            )
        }

        Spacer(Modifier.height(6.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            if (sessions.isEmpty()) {
                Text(
                    text = T.s("drawer.noSessions"),
                    fontSize = 14.sp,
                    color = Mmx.InkFaint,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
            sessions.forEach { session ->
                Text(
                    text = session.title,
                    fontSize = 16.sp,
                    fontWeight = if (session.id == activeId) FontWeight.Bold else FontWeight.SemiBold,
                    color = Mmx.Ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onSelect(session) },
                            onLongClick = { onDelete(session) }
                        )
                        .padding(vertical = 13.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = T.s("drawer.sessionHint"),
                fontSize = 12.sp,
                color = Mmx.InkFaint
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 22.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircleGhostButton(Icons.Filled.Settings, T.s("drawer.settings"), onSettings, 44.dp)
            CircleGhostButton(Icons.Filled.Search, T.s("drawer.search"), onSearch, 44.dp)
            Spacer(Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Mmx.Ink,
                modifier = Modifier.clickable { onNewChat() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = Mmx.Surface,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(text = T.s("drawer.chat"), fontSize = 15.sp, color = Mmx.Surface, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun DrawerRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Mmx.Ink,
            modifier = Modifier.size(21.dp)
        )
        Text(text = label, fontSize = 15.sp, color = Mmx.Ink)
    }
}
