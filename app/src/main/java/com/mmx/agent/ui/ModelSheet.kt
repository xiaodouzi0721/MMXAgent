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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
    ModelChoice("MiniMax-M4", "M4"),
    ModelChoice("MiniMax-M3.1-Flash", "M3.1-Flash"),
    ModelChoice("MiniMax-M3", "M3"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelSheet(
    current: String,
    reasoning: String,
    onSelect: (String) -> Unit,
    onReasoning: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Mmx.Card,
        scrimColor = Color(0x66000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 28.dp)) {
            MODEL_CHOICES.forEach { choice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(choice.id) }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.width(26.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (choice.id == current) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = com.mmx.agent.core.z("已选"),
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
                    .padding(vertical = 4.dp)
                    .height(1.dp)
                    .background(Mmx.Line)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onReasoning() }
                    .padding(top = 16.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = T.s("sheet.reasoning"), fontSize = 15.sp, color = Mmx.Ink)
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
