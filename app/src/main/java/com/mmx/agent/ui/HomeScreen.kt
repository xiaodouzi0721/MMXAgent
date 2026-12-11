package com.mmx.agent.ui

import androidx.compose.foundation.clickable
import com.mmx.agent.core.T

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
    busy: Boolean,
    onStop: () -> Unit,
    onVoice: () -> Unit,
    hasSession: Boolean,
    onResumeSession: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        0.0f to Mmx.Glow.copy(alpha = 0f),
                        0.55f to Mmx.Glow.copy(alpha = 0.28f),
                        1.0f to Mmx.Glow.copy(alpha = 0.85f)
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
                CircleGhostButton(icon = Icons.Filled.Menu, desc = com.mmx.agent.core.z("菜单"), onClick = onOpenDrawer)
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = T.s("home.greeting"),
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Normal,
                    color = Mmx.Ink
                )
            }

            Spacer(Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp)
            ) {
                if (hasSession) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Mmx.SurfaceMuted,
                        modifier = Modifier
                            .clickable { onResumeSession() }
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = T.s("home.resume"),
                            fontSize = 12.sp,
                            color = Mmx.InkSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                Composer(
                    value = input,
                    onValueChange = onInputChange,
                    model = model,
                    effort = effort,
                    busy = busy,
                    onSend = onSend,
                    onAttach = onAttach,
                    onModelClick = onModelClick,
                    onVoice = onVoice,
                    onStop = onStop
                )
                Text(
                    text = T.s("composer.disclaimer"),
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
