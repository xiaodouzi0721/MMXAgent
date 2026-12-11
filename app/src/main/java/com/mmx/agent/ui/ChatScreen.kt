package com.mmx.agent.ui
import com.mmx.agent.core.T

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    title: String,
    messages: List<UiMessage>,
    model: String,
    effort: String,
    input: TextFieldValue,
    onInputChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onModelClick: () -> Unit,
    onAttach: () -> Unit,
    onMore: () -> Unit,
    onOpenSummary: (Long) -> Unit,
    busy: Boolean,
    onStop: () -> Unit,
    onVoice: () -> Unit,
) {
    val listState = rememberLazyListState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val imeOpen = WindowInsets.ime.getBottom(density) > 0
    LaunchedEffect(imeOpen) {
        if (imeOpen && messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    val scope = rememberCoroutineScope()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CirclePlainButton(icon = Icons.Filled.Menu, desc = com.mmx.agent.core.z("菜单"), onClick = onOpenDrawer)
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = Mmx.Ink,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            CirclePlainButton(icon = Icons.Filled.Add, desc = T.s("chat.newChat"), onClick = onNewChat)
            CirclePlainButton(icon = Icons.Filled.MoreVert, desc = T.s("chat.more"), onClick = onMore)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageItem(message, onOpenSummary)
                }
            }

            val atBottom by remember {
                derivedStateOf {
                    val info = listState.layoutInfo
                    val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                    messages.isNotEmpty() && last < messages.lastIndex
                }
            }
            if (atBottom) {
                Surface(
                    shape = CircleShape,
                    color = Mmx.Card,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                        .size(36.dp)
                        .clickable {
                            scope.launch {
                                if (messages.isNotEmpty()) {
                                    listState.animateScrollToItem(messages.lastIndex)
                                }
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = T.s("chat.toBottom"),
                            tint = Mmx.Ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
        ) {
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

@Composable
private fun MessageItem(message: UiMessage, onOpenSummary: (Long) -> Unit) {
    when (message.role) {
        Role.User -> Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Mmx.SurfaceMuted,
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                androidx.compose.foundation.text.selection.SelectionContainer {
                    Text(
                        text = message.text,
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = Mmx.Ink,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
            if (message.imageCount > 0) {
                Text(
                    text = com.mmx.agent.core.z("已附 ${message.imageCount} 张图片"),
                    fontSize = 11.sp,
                    color = Mmx.InkFaint,
                    modifier = Modifier.padding(top = 4.dp, end = 4.dp)
                )
            }
            Text(
                text = clock(message.ts),
                fontSize = 11.sp,
                color = Mmx.InkFaint,
                modifier = Modifier.padding(top = 4.dp, end = 4.dp)
            )
        }

        Role.Assistant -> Column(modifier = Modifier.fillMaxWidth()) {
            if (message.thinking.isNotBlank() || message.toolCalls.isNotEmpty()) {
                SummaryChip(
                    label = if (message.streaming) T.s("chat.thinking") + animatedDots() else summaryLabel(message),
                    running = message.streaming,
                    onClick = { onOpenSummary(message.id) }
                )
            }

            if (message.text.isNotBlank()) {
                SelectionContainer {
                    RichText(message.text)
                }
            }

            if (message.error != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Mmx.SurfaceMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = message.error,
                        fontSize = 13.sp,
                        color = Mmx.Danger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!message.streaming && (message.text.isNotBlank() || message.toolCalls.isNotEmpty())) {
                ActionRow(message.text, message.ts)
            }
        }
    }
}

private fun summaryLabel(message: UiMessage): String {
    val parts = mutableListOf<String>()
    if (message.thinking.isNotBlank()) parts.add(com.mmx.agent.core.z("思考 1 次"))
    if (message.toolCalls.isNotEmpty()) parts.add(com.mmx.agent.core.z("使用 ${message.toolCalls.size} 个工具"))
    return parts.joinToString(", ")
}

/** 折叠摘要行：点开「摘要」面板，跟 MiniMax Code 的行为一致。 */
@Composable
private fun SummaryChip(
    label: String,
    running: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = if (running) Mmx.Accent else Mmx.InkFaint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = Mmx.InkSoft
        )
        Spacer(Modifier.size(4.dp))
        Text(text = "›", fontSize = 12.sp, color = Mmx.InkFaint)
    }
}

@Composable
private fun ActionRow(text: String, ts: Long) {
    val clipboard = LocalClipboardManager.current
    Row(
        modifier = Modifier.padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = T.s("chat.copy"),
            tint = Mmx.InkFaint,
            modifier = Modifier
                .size(17.dp)
                .clickable { clipboard.setText(AnnotatedString(text)) }
        )
        Icon(
            imageVector = Icons.Filled.ThumbUp,
            contentDescription = T.s("chat.thumbsUp"),
            tint = Mmx.InkFaint,
            modifier = Modifier.size(17.dp)
        )
        Icon(
            imageVector = Icons.Outlined.ThumbDown,
            contentDescription = T.s("chat.thumbsDown"),
            tint = Mmx.InkFaint,
            modifier = Modifier.size(17.dp)
        )
        Text(text = clock(ts), fontSize = 11.sp, color = Mmx.InkFaint)
    }
}

private fun clock(ts: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(ts))

@Composable
fun RichText(text: String) {
    val blocks = remember(text) { splitFences(text) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEach { block ->
            if (block.code) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Mmx.SurfaceMuted,
                    border = BorderStroke(1.dp, Mmx.Line),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectionContainer {
                        Text(
                            text = block.text,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            fontFamily = FontFamily.Monospace,
                            color = Mmx.Ink,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                Text(
                    text = block.text,
                    fontSize = 16.sp,
                    lineHeight = 26.sp,
                    color = Mmx.Ink
                )
            }
        }
    }
}

private data class TextBlock(val code: Boolean, val text: String)

private fun splitFences(src: String): List<TextBlock> {
    val out = mutableListOf<TextBlock>()
    val buffer = StringBuilder()
    var inCode = false

    fun flush(asCode: Boolean) {
        val text = buffer.toString().trimEnd()
        if (text.isNotBlank()) out.add(TextBlock(asCode, text))
        buffer.clear()
    }

    src.split("\n").forEach { line ->
        if (line.trimStart().startsWith("```")) {
            flush(inCode)
            inCode = !inCode
        } else {
            buffer.append(line).append('\n')
        }
    }
    flush(inCode)
    return out
}


/** 思考中的动态省略号。 */
@androidx.compose.runtime.Composable
private fun animatedDots(): String {
    val infinite = rememberInfiniteTransition(label = "dots")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(animation = tween(900), repeatMode = RepeatMode.Restart),
        label = "dotsPhase"
    )
    return when (phase.toInt()) {
        0 -> ""
        1 -> "."
        2 -> ".."
        else -> "..."
    }
}
