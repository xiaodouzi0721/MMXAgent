package com.mmx.agent.ui
import com.mmx.agent.core.T

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** 「添加到对话」面板，布局对齐 MiniMax Code。 */
@Composable
fun AttachSheet(
    onPickImage: () -> Unit,
    onPickFile: () -> Unit,
    onSkills: () -> Unit,
    onDismiss: () -> Unit,
) {
    MmxSheet(onDismiss = onDismiss) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = CircleShape, color = Mmx.SurfaceMuted) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = com.mmx.agent.core.z("关闭"),
                        tint = Mmx.Ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = T.s("sheet.attach"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Mmx.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 44.dp)
            )
            Text(
                text = T.s("sheet.image"),
                fontSize = 14.sp,
                color = Mmx.Accent,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .clickable { onPickImage() }
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Mmx.SurfaceMuted,
                modifier = Modifier
                    .size(78.dp)
                    .clickable { onPickImage() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = com.mmx.agent.core.z("拍照或选图"),
                        tint = Mmx.Ink,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Mmx.SurfaceMuted,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column {
                AttachRow(Icons.Outlined.Description, T.s("sheet.addFile"), onPickFile)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp)
                        .height(1.dp)
                        .background(Mmx.Line)
                )
                AttachRow(Icons.Outlined.Style, T.s("sheet.skills"), onSkills)
            }
        }
    }
}

@Composable
private fun AttachRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Mmx.Ink,
            modifier = Modifier.size(22.dp)
        )
        Text(text = label, fontSize = 15.sp, color = Mmx.Ink)
    }
}
