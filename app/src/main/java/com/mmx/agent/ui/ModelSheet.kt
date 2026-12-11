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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Model picker card, styled after MiniMax Code's bottom sheet. */
data class ModelChoice(
    val id: String,
    val title: String,
    val subtitle: String? = null,
)

val MODEL_CHOICES = listOf(
    ModelChoice("MiniMax-M4", "M4", "订阅或购买积分后可用"),
    ModelChoice("MiniMax-M3.1-Flash", "M3.1-Flash"),
    ModelChoice("MiniMax-M3", "M3"),
)

@Composable
fun ModelSheet(
    current: String,
    reasoning: String,
    onSelect: (String) -> Unit,
    onReasoning: () -> Unit,
    onDismiss: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x14000000))
                .clickable { onDismiss() }
        )
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 132.dp)
                .fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                MODEL_CHOICES.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(choice.id) }
                            .padding(horizontal = 22.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.width(26.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (choice.id == current) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "已选",
                                    tint = Mmx.Ink,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = choice.title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Mmx.Ink
                            )
                            if (choice.subtitle != null) {
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = choice.subtitle,
                                    fontSize = 13.sp,
                                    color = Mmx.InkFaint
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 4.dp)
                        .height(1.dp)
                        .background(Mmx.Line)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onReasoning() }
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "推理等级", fontSize = 15.sp, color = Mmx.Ink)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = reasoning, fontSize = 15.sp, color = Mmx.InkFaint)
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Mmx.InkFaint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
