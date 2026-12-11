package com.mmx.agent.ui
import com.mmx.agent.core.T

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mmx.agent.BuildConfig
import com.mmx.agent.capability.A11yEnabler
import com.mmx.agent.capability.ShellGateway
import com.mmx.agent.core.AgentRuntime
import com.mmx.agent.core.UpdateChecker
import com.mmx.agent.core.input.MmxImeService
import com.mmx.agent.data.AppPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 设置页：浅灰底 + 白色分组卡片，对齐 MiniMax Code 的结构。
 */
@Composable
fun SettingsScreen(
    prefs: AppPrefs,
    runtime: AgentRuntime,
    themeMode: String,
    onThemeChange: (String) -> Unit,
    onBack: () -> Unit,
    onAbout: () -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var baseUrl by remember { mutableStateOf(prefs.baseUrl) }
    var apiKey by remember { mutableStateOf(prefs.apiKey) }
    var keyVisible by remember { mutableStateOf(false) }
    var model by remember { mutableStateOf(prefs.model) }
    var maxTokens by remember { mutableStateOf(prefs.maxTokens.toString()) }
    var effort by remember { mutableStateOf(prefs.effort) }

    var rootReady by remember { mutableStateOf(ShellGateway.rootGranted()) }
    var rootBusy by remember { mutableStateOf(false) }
    var imeState by remember { mutableStateOf<String?>(null) }
    var a11yReady by remember { mutableStateOf(A11yEnabler.isReady()) }
    var confirmClear by remember { mutableStateOf(false) }
    var showEffort by remember { mutableStateOf(false) }

    val checker = remember { UpdateChecker(context) }
    var updateState by remember { mutableStateOf<UpdateChecker.State>(UpdateChecker.State.Idle) }
    var autoApproveState by remember { mutableStateOf(prefs.autoApprove) }


    var fadeIn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { fadeIn = true }
    val screenAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (fadeIn) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(170),
        label = "settingsFade"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Mmx.Page)
            .alpha(screenAlpha)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        // 顶栏
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(56.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Mmx.Card,
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.CenterStart)
                    .clickable { onBack() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = com.mmx.agent.core.z("返回"),
                        tint = Mmx.Ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = T.s("settings.title"),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = Mmx.Ink,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // ---------------- 模型服务
        GroupLabel(T.s("settings.modelService"))
        GroupCard {
            GroupTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it; prefs.baseUrl = it.trim() },
                label = "Base URL"
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Chip(com.mmx.agent.core.z("国际 api.minimax.io"), baseUrl.contains("minimax.io")) {
                    baseUrl = "https://api.minimax.io/anthropic"
                    prefs.baseUrl = baseUrl
                }
                Chip(com.mmx.agent.core.z("国内 api.minimaxi.com"), baseUrl.contains("minimaxi.com")) {
                    baseUrl = "https://api.minimaxi.com/anthropic"
                    prefs.baseUrl = baseUrl
                }
            }
            Divider()
            GroupTextField(
                value = apiKey,
                onValueChange = { apiKey = it; prefs.apiKey = it.trim() },
                label = "API Key",
                masked = !keyVisible,
                trailing = {
                    Text(
                        text = if (keyVisible) com.mmx.agent.core.z("隐藏") else com.mmx.agent.core.z("显示"),
                        fontSize = 12.sp,
                        color = Mmx.Accent,
                        modifier = Modifier.clickable { keyVisible = !keyVisible }
                    )
                }
            )
            Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(com.mmx.agent.core.z("模型"), fontSize = 15.sp, color = Mmx.Ink, modifier = Modifier.weight(1f))
                MODEL_CHOICES.forEach { choice ->
                    Chip(
                        label = choice.title,
                        selected = model == choice.id
                    ) {
                        model = choice.id
                        prefs.model = choice.id
                    }
                }
            }
            Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showEffort = true }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(T.s("settings.reasoning"), fontSize = 15.sp, color = Mmx.Ink, modifier = Modifier.weight(1f))
                Text(effort, fontSize = 13.sp, color = Mmx.InkSoft)
            }
            Divider()
            GroupTextField(
                value = maxTokens,
                onValueChange = {
                    maxTokens = it.filter(Char::isDigit)
                    prefs.maxTokens = it.toIntOrNull() ?: 8192
                },
                label = com.mmx.agent.core.z("单次最大输出 tokens")
            )
        }
        Hint(com.mmx.agent.core.z("改动会自动保存"))

        // ---------------- 外观
        GroupLabel(T.s("settings.appearance"))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ThemeCard(T.s("settings.light"), themeMode == "light", true) { onThemeChange("light") }
            ThemeCard(T.s("settings.dark"), themeMode == "dark", false) { onThemeChange("dark") }
            ThemeCard(T.s("settings.system"), themeMode == "system", null) { onThemeChange("system") }
        }

        // ---------------- 权限与能力
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(T.s("settings.language"), fontSize = 15.sp, color = Mmx.Ink, modifier = Modifier.weight(1f))
            Chip(com.mmx.agent.core.z("中文"), language == "zh") { onLanguageChange("zh") }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(T.s("settings.language"), fontSize = 15.sp, color = Mmx.Ink, modifier = Modifier.weight(1f))
            Chip(com.mmx.agent.core.z("中文"), language == "zh") { onLanguageChange("zh") }
            Spacer(Modifier.size(8.dp))
            Chip("English", language == "en") { onLanguageChange("en") }
        }

        GroupLabel(T.s("settings.permSection"))
        GroupCard {
            RowItem(
                icon = Icons.Outlined.Security,
                title = com.mmx.agent.core.z("无障碍服务"),
                value = if (a11yReady) com.mmx.agent.core.z("运行中") else com.mmx.agent.core.z("未启用"),
                valueColor = if (a11yReady) Mmx.Ok else Mmx.Danger,
                action = com.mmx.agent.core.z("启用")
            ) {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { A11yEnabler.enableViaRoot() }
                    Toast.makeText(context, if (ok) com.mmx.agent.core.z("无障碍已启用") else com.mmx.agent.core.z("需要在系统设置里手动开启"), Toast.LENGTH_SHORT).show()
                    a11yReady = ok
                    if (!ok) {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                }
            }
            Divider()
            RowItem(
                icon = Icons.Outlined.Keyboard,
                title = com.mmx.agent.core.z("中文输入 IME"),
                value = imeState ?: com.mmx.agent.core.z("按需自动切换"),
                action = com.mmx.agent.core.z("启用")
            ) {
                scope.launch {
                    imeState = withContext(Dispatchers.IO) {
                        ShellGateway.exec("ime enable ${MmxImeService.IME_ID}", 8000)
                        val list = ShellGateway.exec("ime list -s", 8000).output
                        if (list.contains(MmxImeService.IME_ID)) com.mmx.agent.core.z("已启用") else com.mmx.agent.core.z("启用失败（需要 root）")
                    }
                }
            }
            Divider()
            RowItem(
                icon = Icons.Outlined.SettingsBrightness,
                title = com.mmx.agent.core.z("root（可选）"),
                value = if (rootReady) com.mmx.agent.core.z("已授权") else com.mmx.agent.core.z("未授权也不影响无障碍"),
                valueColor = if (rootReady) Mmx.Ok else Mmx.InkSoft,
                action = if (rootBusy) com.mmx.agent.core.z("检测中") else com.mmx.agent.core.z("检测")
            ) {
                if (!rootBusy) {
                    rootBusy = true
                    scope.launch {
                        rootReady = withContext(Dispatchers.IO) { ShellGateway.checkRoot() }
                        Toast.makeText(context, if (rootReady) com.mmx.agent.core.z("root 已授权") else com.mmx.agent.core.z("没有 root 授权（不影响无障碍）"), Toast.LENGTH_SHORT).show()
                        rootBusy = false
                    }
                }
            }
        }

        // ---------------- 更新
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { prefs.autoApprove = !prefs.autoApprove; autoApproveState = prefs.autoApprove }
                .padding(horizontal = 18.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("自动同意工具执行", fontSize = 15.sp, color = Mmx.Ink, modifier = Modifier.weight(1f))
            Text(
                text = if (autoApproveState) "已开启" else "关闭（每次询问）",
                fontSize = 12.sp,
                color = if (autoApproveState) Mmx.Ok else Mmx.InkFaint
            )
        }
        Divider()
        GroupLabel(T.s("settings.update"))
        GroupCard {
            RowItem(
                icon = Icons.Outlined.SystemUpdate,
                title = com.mmx.agent.core.z("应用内更新"),
                value = when (val state = updateState) {
                    is UpdateChecker.State.Idle -> com.mmx.agent.core.z("未检查")
                    is UpdateChecker.State.Checking -> com.mmx.agent.core.z("检查中…")
                    is UpdateChecker.State.Available -> com.mmx.agent.core.z("有新版本 v${state.info.version}")
                    is UpdateChecker.State.Downloading -> com.mmx.agent.core.z("下载中 ${state.percent}%")
                    is UpdateChecker.State.Installing -> com.mmx.agent.core.z("安装中…")
                    is UpdateChecker.State.Done -> com.mmx.agent.core.z("已安装")
                    is UpdateChecker.State.Failed -> state.message
                },
                action = when (updateState) {
                    is UpdateChecker.State.Available -> com.mmx.agent.core.z("立即更新")
                    is UpdateChecker.State.Checking,
                    is UpdateChecker.State.Downloading,
                    is UpdateChecker.State.Installing -> null

                    else -> com.mmx.agent.core.z("检查")
                }
            ) {
                when (val state = updateState) {
                    is UpdateChecker.State.Available -> scope.launch {
                        updateState = checker.downloadAndInstall(state.info) { progress ->
                            updateState = progress
                        }
                    }

                    else -> scope.launch {
                        updateState = UpdateChecker.State.Checking
                        updateState = checker.check()
                    }
                }
            }
        }

        // ---------------- 用量
        GroupLabel(T.s("settings.usage"))
        GroupCard {
            RowItem(
                icon = Icons.Outlined.Bolt,
                title = com.mmx.agent.core.z("本次会话"),
                value = T.s("usage.inout").format(runtime.inputTokens, runtime.outputTokens)
            )
            Divider()
            RowItem(
                icon = Icons.Outlined.Style,
                title = com.mmx.agent.core.z("会话数"),
                value = com.mmx.agent.core.z("${runtime.sessionList.size} 个")
            )
        }

        // ---------------- 关于
        GroupLabel(T.s("settings.about"))
        GroupCard {
            RowItem(
                icon = Icons.Outlined.Info,
                title = "MiniMax Agent",
                value = "v${BuildConfig.VERSION_NAME}"
            ) { onAbout() }
            Divider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Text(
                    text = com.mmx.agent.core.z("界面参考 MiniMax Code · 非官方客户端 · github.com/xiaodouzi0721/MMXAgent"),
                    fontSize = 12.sp,
                    color = Mmx.InkFaint
                )
            }
        }

        // ---------------- 数据
        GroupLabel(T.s("settings.data"))
        GroupCard {
            RowItem(
                icon = Icons.Outlined.Palette,
                title = T.s("settings.deleteAll"),
                value = com.mmx.agent.core.z("不可恢复"),
                valueColor = Mmx.Danger,
                action = com.mmx.agent.core.z("删除")
            ) { confirmClear = true }
        }

        Spacer(Modifier.height(30.dp))
    }


    if (showEffort) {
        EffortSheet(
            current = effort,
            onSelect = {
                effort = it
                prefs.effort = it
                showEffort = false
            },
            onDismiss = { showEffort = false }
        )
    }

    if (confirmClear) {

        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(T.s("settings.deleteAll"), fontSize = 17.sp, color = Mmx.Ink) },
            text = { Text(com.mmx.agent.core.z("本机保存的所有会话都会被删掉，不可恢复。"), fontSize = 14.sp, color = Mmx.InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    runtime.sessionList.toList().forEach { runtime.deleteSession(it.id) }
                    confirmClear = false
                }) { Text(com.mmx.agent.core.z("全部删除"), color = Mmx.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(T.s("dialog.cancel"), color = Mmx.InkSoft)
                }
            }
        )
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        color = Mmx.InkFaint,
        modifier = Modifier.padding(start = 30.dp, top = 20.dp, bottom = 8.dp)
    )
}

@Composable
private fun GroupCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(Mmx.CardRadius),
        color = Mmx.Card,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column { content() }
    }
}

@Composable
private fun Divider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp)
            .height(1.dp)
            .background(Mmx.Line)
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text = text,
        fontSize = 11.sp,
        color = Mmx.InkFaint,
        modifier = Modifier.padding(start = 30.dp, top = 6.dp)
    )
}

@Composable
private fun GroupTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    masked: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 12.sp, color = Mmx.InkFaint)
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 14.sp,
                    color = Mmx.Ink
                ),
                visualTransformation = if (masked) {
                    androidx.compose.ui.text.input.PasswordVisualTransformation()
                } else {
                    androidx.compose.ui.text.input.VisualTransformation.None
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailing != null) {
            Spacer(Modifier.size(10.dp))
            trailing()
        }
    }
}

@Composable
private fun RowItem(
    icon: ImageVector,
    title: String,
    value: String,
    valueColor: Color? = null,
    action: String? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null) { onClick?.invoke() }
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Mmx.Ink,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.size(12.dp))
        Text(text = title, fontSize = 15.sp, color = Mmx.Ink, modifier = Modifier.weight(1f))
        Text(
            text = value,
            fontSize = 12.sp,
            color = valueColor ?: Mmx.InkSoft,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1.2f, fill = false)
        )
        if (action != null) {
            Spacer(Modifier.size(8.dp))
            Text(
                text = action,
                fontSize = 12.sp,
                color = Mmx.Accent
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = Mmx.InkFaint,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(16.dp)
            )
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (selected) Mmx.Ink else Mmx.SurfaceMuted,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) Mmx.Surface else Mmx.Ink,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/** 外观预览卡：三张，选中的那张有蓝色描边（对齐原版）。 */
@Composable
private fun RowScope.ThemeCard(
    label: String,
    selected: Boolean,
    lightPreview: Boolean?,
    onClick: () -> Unit,
) {
    val previewBg = when (lightPreview) {
        true -> Color(0xFFF7F7F8)
        false -> Color(0xFF17171A)
        null -> null
    }
    Column(
        modifier = Modifier
            .weight(1f)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Mmx.Card,
            border = androidx.compose.foundation.BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Mmx.Accent else Mmx.Line
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            if (previewBg != null) {
                Box(modifier = Modifier.fillMaxSize().background(previewBg)) {
                    Box(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(0.6f)
                            .height(8.dp)
                            .background(
                                if (lightPreview == true) Color(0xFFD9D9DE) else Color(0xFF3A3A40),
                                RoundedCornerShape(4.dp)
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(12.dp)
                            .background(
                                if (lightPreview == true) Color(0xFF0B0B0C) else Color(0xFFF3F3F5),
                                CircleShape
                            )
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(Color(0xFFF7F7F8))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(Color(0xFF17171A))
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) Mmx.Accent else Mmx.InkSoft
        )
    }
}
