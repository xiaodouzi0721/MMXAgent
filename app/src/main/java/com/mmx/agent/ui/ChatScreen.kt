package com.mmx.agent.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
    busy: Boolean,
    onStop: () -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CirclePlainButton(icon = Icons.Filled.Menu, desc = "菜单", onClick = onOpenDrawer)
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = Mmx.Ink,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            CirclePlainButton(icon = Icons.Filled.Add, desc = "新会话", onClick = onNewChat)
            CirclePlainButton(icon = Icons.Filled.MoreVert, desc = "更多", onClick = {})
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 8.dp,
                bottom = 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(messages, key = { it.id }) { message ->
                MessageItem(message)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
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
                onAttach = {},
                onModelClick = {},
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

@Composable
private fun MessageItem(message: UiMessage) {
    when (message.role) {
        Role.User -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Mmx.SurfaceMuted,
                modifier = Modifier.widthIn(max = 300.dp)
            ) {
                Text(
                    text = message.text,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = Mmx.Ink,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        Role.Assistant -> Column(modifier = Modifier.fillMaxWidth()) {
            if (message.thinking.isNotBlank()) {
                ThinkingSection(message.thinking, message.streaming)
            }
            if (message.text.isNotBlank()) {
                SelectionContainer {
                    RichText(message.text)
                }
            }
            message.toolCalls.forEach { ToolCallCard(it) }
            if (message.error != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF1F0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(
                        text = message.error,
                        fontSize = 13.sp,
                        color = Color(0xFFC0392B),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            if (!message.streaming && message.text.isNotBlank()) {
                ActionRow(message.text)
            }
        }
    }
}

@Composable
private fun ThinkingSection(thinking: String, streaming: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Mmx.SurfaceMuted,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clickable { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = if (streaming) "思考中…" else "已深度思考",
                fontSize = 12.sp,
                color = Mmx.InkSoft
            )
            if (expanded) {
                Text(
                    text = thinking,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = Mmx.InkSoft,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ToolCallCard(call: UiToolCall) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Mmx.SurfaceMuted,
        border = BorderStroke(1.dp, Mmx.Line),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(
                            when {
                                call.running -> Mmx.Accent
                                call.isError -> Color(0xFFE5484D)
                                else -> Color(0xFF30A46C)
                            },
                            CircleShape
                        )
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = call.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    color = Mmx.Ink
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = when {
                        call.running -> "执行中"
                        call.isError -> "失败"
                        else -> "完成"
                    },
                    fontSize = 11.sp,
                    color = Mmx.InkFaint
                )
            }
            if (call.args.isNotBlank()) {
                Text(
                    text = call.args,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Mmx.InkSoft,
                    maxLines = 3,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            if (call.result != null) {
                Text(
                    text = call.result,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = Mmx.InkSoft,
                    maxLines = 6,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ActionRow(text: String) {
    val clipboard = LocalClipboardManager.current
    Row(
        modifier = Modifier.padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "复制",
            tint = Mmx.InkFaint,
            modifier = Modifier
                .size(17.dp)
                .clickable { clipboard.setText(AnnotatedString(text)) }
        )
        Icon(
            imageVector = Icons.Filled.ThumbUp,
            contentDescription = "赞",
            tint = Mmx.InkFaint,
            modifier = Modifier.size(17.dp)
        )
        Icon(
            imageVector = Icons.Outlined.ThumbDown,
            contentDescription = "踩",
            tint = Mmx.InkFaint,
            modifier = Modifier.size(17.dp)
        )
        Icon(
            imageVector = Icons.Filled.ArrowUpward,
            contentDescription = "跳到最新",
            tint = Mmx.InkFaint,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
fun RichText(text: String) {
    val blocks = remember(text) { splitFences(text) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEach { block ->
            if (block.code) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Mmx.SurfaceMuted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = block.text,
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Mmx.Ink,
                        modifier = Modifier.padding(12.dp)
                    )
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
