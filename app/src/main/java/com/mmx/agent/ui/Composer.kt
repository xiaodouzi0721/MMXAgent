package com.mmx.agent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Bottom composer card, mirroring MiniMax Code: rounded 28dp white card with
 * attach button, model selector and voice / send action.
 */
@Composable
fun Composer(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    model: String,
    effort: String,
    busy: Boolean,
    onSend: () -> Unit,
    onAttach: () -> Unit,
    onModelClick: () -> Unit,
    onVoice: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Mmx.InputRadius),
        color = Mmx.Surface,
        shadowElevation = 6.dp,
        border = BorderStroke(1.dp, Color(0x11000000))
    ) {
        Column(modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = "发消息或按住说话",
                            color = Mmx.InkFaint,
                            fontSize = 16.sp
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        enabled = enabled,
                        textStyle = TextStyle(fontSize = 16.sp, color = Mmx.Ink),
                        cursorBrush = SolidColor(Mmx.Ink),
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            Spacer(Modifier.size(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CirclePlainButton(icon = Icons.Filled.Add, desc = "附件", onClick = onAttach)
                Spacer(Modifier.weight(1f))
                ModelPill(model = model, effort = effort, onClick = onModelClick)
                Spacer(Modifier.width(6.dp))
                if (busy) {
                    Surface(
                        shape = CircleShape,
                        color = Mmx.Ink,
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onStop() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                Modifier
                                    .size(12.dp)
                                    .background(Color.White, RoundedCornerShape(3.dp))
                            )
                        }
                    }
                } else {
                    if (value.text.isBlank()) {
                        CirclePlainButton(icon = Icons.Outlined.Mic, desc = "语音", onClick = onVoice)
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = Mmx.Ink,
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { onSend() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.ArrowUpward,
                                    contentDescription = "发送",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CirclePlainButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 40.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = Mmx.Ink,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun ModelPill(model: String, effort: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = if (model.length > 10) model.take(9) + "…" else model,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Mmx.Ink
        )
        Text(text = effort, fontSize = 14.sp, color = Mmx.InkFaint)
    }
}
