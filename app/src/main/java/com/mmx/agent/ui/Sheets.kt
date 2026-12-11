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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mmx.agent.BuildConfig

/** 面板统一头部：左关闭 + 居中标题。 */
@Composable
private fun SheetHeader(title: String, onDismiss: () -> Unit) {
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
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Mmx.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(end = 44.dp)
        )
    }
}

/** 推理等级选择。 */
@Composable
fun EffortSheet(
    current: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = listOf(
        "default" to com.mmx.agent.core.z("由模型自己决定"),
        "low" to com.mmx.agent.core.z("快一点，少想一些"),
        "medium" to com.mmx.agent.core.z("平衡"),
        "high" to com.mmx.agent.core.z("想得更久，适合复杂任务"),
    )
    MmxSheet(onDismiss = onDismiss) {
        SheetHeader(com.mmx.agent.core.z("推理等级"), onDismiss)
        options.forEach { (id, desc) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(id) }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(width = 26.dp, height = 20.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (id == current) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Mmx.Ink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = id,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Mmx.Ink
                    )
                    Text(text = desc, fontSize = 12.sp, color = Mmx.InkFaint)
                }
            }
        }
    }
}

/** 会话搜索。 */
@Composable
fun SearchSheet(
    sessions: List<SessionItem>,
    onSelect: (SessionItem) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = sessions.filter { it.title.contains(query, ignoreCase = true) }

    MmxSheet(onDismiss = onDismiss) {
        SheetHeader(T.s("sheet.searchChat"), onDismiss)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(com.mmx.agent.core.z("输入标题关键词"), fontSize = 14.sp, color = Mmx.InkFaint) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = Mmx.InkFaint,
                    modifier = Modifier.size(18.dp)
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )
        Column(
            modifier = Modifier
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (filtered.isEmpty()) {
                Text(
                    text = T.s("sheet.noMatch"),
                    fontSize = 13.sp,
                    color = Mmx.InkFaint,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
            filtered.forEach { item ->
                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    color = Mmx.Ink,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(item) }
                        .padding(vertical = 14.dp)
                )
            }
        }
    }
}

/** 最近活动：把这一轮里执行过的工具列出来。 */
@Composable
fun ActivitySheet(
    messages: List<UiMessage>,
    onDismiss: () -> Unit,
) {
    val calls = messages.flatMap { it.toolCalls }.takeLast(30).reversed()
    MmxSheet(onDismiss = onDismiss) {
        SheetHeader(T.s("sheet.activity"), onDismiss)
        Column(
            modifier = Modifier
                .heightIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (calls.isEmpty()) {
                Text(
                    text = T.s("sheet.noActivity"),
                    fontSize = 13.sp,
                    color = Mmx.InkFaint,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
            calls.forEach { call ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = iconFor(call.name),
                        contentDescription = null,
                        tint = if (call.isError) Mmx.Danger else Mmx.InkSoft,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(17.dp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Column {
                        Text(
                            text = stepLabel(call),
                            fontSize = 13.sp,
                            color = Mmx.Ink
                        )
                        if (!call.result.isNullOrBlank()) {
                            Text(
                                text = call.result.take(120).replace("\n", " "),
                                fontSize = 11.sp,
                                color = Mmx.InkFaint,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 关于。 */
@Composable
fun AboutSheet(onDismiss: () -> Unit) {
    MmxSheet(onDismiss = onDismiss) {
        SheetHeader(T.s("sheet.about"), onDismiss)
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Mmx.Surface),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = com.mmx.agent.R.drawable.logo),
                        contentDescription = null,
                        modifier = Modifier.size(48.dp)
                    )
                }
                Spacer(Modifier.size(14.dp))
                Column {
                    Text(
                        "MiniMax Agent",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Mmx.Ink
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        fontSize = 12.sp,
                        color = Mmx.InkFaint
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = T.s("about.desc"),
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = Mmx.InkSoft
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "作者 / Author: 1377188017@qq.com",
                fontSize = 12.sp,
                color = Mmx.InkFaint
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "UI inspired by MiniMax Code (unofficial) · github.com/xiaodouzi0721/MMXAgent",
                fontSize = 12.sp,
                color = Mmx.InkFaint
            )
        }
    }
}

/** 「摘要」面板：一条回复里的思考与工具步骤合并成时间线。 */
@Composable
fun SummarySheet(
    message: UiMessage?,
    onDismiss: () -> Unit,
) {
    var thinkingOpen by remember { mutableStateOf(false) }
    MmxSheet(onDismiss = onDismiss) {
        SheetHeader(T.s("sheet.summary"), onDismiss)
        Column(
            modifier = Modifier
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (message == null) {
                Text(com.mmx.agent.core.z("没有可显示的步骤"), fontSize = 13.sp, color = Mmx.InkFaint)
                return@Column
            }

            if (message.thinking.isNotBlank()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { thinkingOpen = !thinkingOpen },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = Mmx.InkSoft,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            T.s("sheet.thinkingProcess"),
                            fontSize = 14.sp,
                            color = Mmx.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (thinkingOpen) T.s("sheet.collapse") else T.s("sheet.expand"),
                            fontSize = 12.sp,
                            color = Mmx.InkFaint
                        )
                    }
                    if (thinkingOpen) {
                        Row(modifier = Modifier.padding(top = 8.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .heightIn(min = 40.dp)
                                    .background(Mmx.Line)
                            )
                            Text(
                                text = message.thinking,
                                fontSize = 13.sp,
                                lineHeight = 21.sp,
                                color = Mmx.InkSoft,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }
                    }
                }
            }

            message.toolCalls.forEach { call ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = iconFor(call.name),
                        contentDescription = null,
                        tint = if (call.isError) Mmx.Danger else Mmx.InkSoft,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Spacer(Modifier.size(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stepLabel(call),
                            fontSize = 13.sp,
                            color = Mmx.Ink,
                            maxLines = 2
                        )
                        if (!call.result.isNullOrBlank()) {
                            Text(
                                text = call.result.take(80).replace("\n", " "),
                                fontSize = 11.sp,
                                color = Mmx.InkFaint,
                                maxLines = 1,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }

            if (message.toolCalls.isEmpty() && message.thinking.isBlank()) {
                Text(com.mmx.agent.core.z("这条回复没有思考或工具调用"), fontSize = 13.sp, color = Mmx.InkFaint)
            }
        }
    }
}

/** 权限与能力面板：跟设置页分开，避免侧边栏多个入口跳到同一个窗口。 */
@Composable
fun PermissionsSheet(
    a11yReady: Boolean,
    adbReady: Boolean,
    onRequestAdb: () -> Unit,
    rootReady: Boolean,
    imeReady: Boolean,
    onEnableA11y: () -> Unit,
    onEnableIme: () -> Unit,
    onCheckRoot: () -> Unit,
    onDismiss: () -> Unit,
) {
    MmxSheet(onDismiss = onDismiss) {
        SheetHeader(T.s("sheet.permissions"), onDismiss)
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            PermissionRow(
                title = T.s("perm.a11y"),
                desc = com.mmx.agent.core.z("读屏、点击、输入的基础权限（必需）"),
                ready = a11yReady,
                onEnable = onEnableA11y
            )
            Spacer(Modifier.height(10.dp))
            PermissionRow(
                title = T.s("perm.ime"),
                desc = com.mmx.agent.core.z("输入中文时自动切换，不用 root"),
                ready = imeReady,
                onEnable = onEnableIme
            )
            Spacer(Modifier.height(10.dp))
            PermissionRow(
                title = T.s("perm.root"),
                desc = com.mmx.agent.core.z("有的话能执行系统命令；没有也能用无障碍"),
                ready = rootReady,
                onEnable = onCheckRoot
            )
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    desc: String,
    ready: Boolean,
    onEnable: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Mmx.SurfaceMuted,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, color = Mmx.Ink)
                Text(
                    desc,
                    fontSize = 12.sp,
                    color = Mmx.InkFaint,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Text(
                text = if (ready) T.s("perm.on") else T.s("perm.enable"),
                fontSize = 13.sp,
                color = if (ready) Mmx.Ok else Mmx.Accent,
                modifier = Modifier.clickable { if (!ready) onEnable() }
            )
        }
    }
}

private fun iconFor(name: String): ImageVector = when {
    name.contains("screen") -> Icons.Outlined.Search
    name.contains("shell") -> Icons.Outlined.Terminal
    else -> Icons.Outlined.Build
}

private fun stepLabel(call: UiToolCall): String = when (call.name) {
    "screen_dump" -> com.mmx.agent.core.z("已读取屏幕")
    "screen_shot" -> com.mmx.agent.core.z("已截图")
    "screen_tap" -> com.mmx.agent.core.z("已点击")
    "screen_swipe" -> com.mmx.agent.core.z("已滑动")
    "screen_text" -> com.mmx.agent.core.z("已输入文字")
    "app_launch" -> com.mmx.agent.core.z("已启动 App")
    "app_list" -> com.mmx.agent.core.z("已列出应用")
    "device_shell" -> com.mmx.agent.core.z("已执行 ") + call.args.replace("\n", " ").trim().take(60)
    "device_info" -> com.mmx.agent.core.z("已查看设备状态")
    "device_settings" -> com.mmx.agent.core.z("已读取系统设置")
    "device_clipboard" -> com.mmx.agent.core.z("已操作剪贴板")
    "device_files" -> com.mmx.agent.core.z("已查看文件")
    "open_url" -> com.mmx.agent.core.z("已打开链接")
    else -> com.mmx.agent.core.z("已调用 ") + call.name
}
