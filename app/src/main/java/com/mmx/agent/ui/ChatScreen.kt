package com.mmx.agent.ui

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
import androidx.compose.material.icons.filled.ArrowDownward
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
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
    busy: Boolean,
    onStop: () -> Unit,
    onVoice: () -> Unit,
    onMore: () -> Unit,
    ) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CirclePlainButton(icon = Icons.Filled.Menu, desc = "菜单", onClick = onOpenDrawer)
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
            CirclePlainButton(icon = Icons.Filled.Add, desc = "新对话", onClick = onNewChat)
            CirclePlainButton(icon = Icons.Filled.MoreVert, desc = "更多", onClick = onMore)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageItem(message)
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
                                if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ArrowDownward,
                            contentDescription = "回到底部",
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
                onAttach = onAttach,
                onModelClick = onModelClick,
                onVoice = onVoice,
                onStop = onStop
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
        Role.User -> Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End
) {
            Text(
                text = message.text,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = Mmx.Ink,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            if (message.imageCount > 0) {
                Text(
                    text = "已附 ${message.imageCount} 张图片",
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
            if (message.thinking.isNotBlank()) {
                SummaryChip(
                    label = if (message.streaming) "思考中…" else "已深度思考",
                    details = { Text(message.thinking, fontSize = 13.sp, lineHeight = 20.sp, color = Mmx.InkSoft) }
                )
            }
            if (message.toolCalls.isNotEmpty()) {
                SummaryChip(
                    label = toolLabel(message.toolCalls),
                    running = message.toolCalls.any { it.running },
                    details = {
                        message.toolCalls.forEach { call ->
                            Text(
                                text = "· ${call.name}  ${call.result?.take(60) ?: "执行中"}",
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (call.isError) Mmx.Danger else Mmx.InkSoft,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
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

            if (!message.streaming && message.text.isNotBlank()) {
                ActionRow(message.text, message.ts)
            }
        }
    }
}

private fun toolLabel(calls: List<UiToolCall>): String {
    val running = calls.count { it.running }
    return if (running > 0) "正在执行 $running 个工具…" else "执行了 ${calls.size} 个工具"
}

/** 折叠摘要条，形如原版的「思考 1 次」「抓取 4 个网页」。 */
@Composable
private fun SummaryChip(
    label: String,
    running: Boolean = false,
    details: @Composable () -> Unit,
) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(if (running) Mmx.Accent else Mmx.Ok, CircleShape)
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    color = Mmx.InkSoft,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (expanded) "收起" else "展开",
                    fontSize = 11.sp,
                    color = Mmx.InkFaint
                )
            }
            if (expanded) {
                Spacer(Modifier.height(6.dp))
                details()
            }
        }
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
