package com.mmx.agent.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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

@Composable
fun SettingsScreen(
    prefs: AppPrefs,
    runtime: AgentRuntime,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var baseUrl by remember { mutableStateOf(prefs.baseUrl) }
    var apiKey by remember { mutableStateOf(prefs.apiKey) }
    var model by remember { mutableStateOf(prefs.model) }
    var maxTokens by remember { mutableStateOf(prefs.maxTokens.toString()) }
    var keyVisible by remember { mutableStateOf(false) }

    var rootReady by remember { mutableStateOf(ShellGateway.rootGranted()) }
    var rootBusy by remember { mutableStateOf(false) }
    var imeState by remember { mutableStateOf<String?>(null) }
    var a11yReady by remember { mutableStateOf(A11yEnabler.isReady()) }
    var confirmClear by remember { mutableStateOf(false) }

    val checker = remember { UpdateChecker(context) }
    var updateState by remember { mutableStateOf<UpdateChecker.State>(UpdateChecker.State.Idle) }

    fun saveModel() {
        prefs.baseUrl = baseUrl.trim()
        prefs.apiKey = apiKey.trim()
        prefs.model = model.trim()
        prefs.maxTokens = maxTokens.toIntOrNull() ?: 8192
    }

    BackHandler {
        saveModel()
        onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clickable {
                        saveModel()
                        onBack()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Mmx.Ink,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = "设置",
                fontSize = 20.sp,
                color = Mmx.Ink,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        SectionTitle("模型服务")

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it; prefs.baseUrl = it.trim() },
            label = { Text("Base URL") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it; prefs.apiKey = it.trim() },
            label = { Text("API Key") },
            singleLine = true,
            visualTransformation = if (keyVisible) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation(),
            trailingIcon = {
                Text(
                    text = if (keyVisible) "隐藏" else "显示",
                    fontSize = 12.sp,
                    color = Mmx.InkSoft,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .clickable { keyVisible = !keyVisible }
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModelChip("MiniMax-M4", selected = model == "MiniMax-M4") {
                model = "MiniMax-M4"
                saveModel()
            }
            ModelChip("MiniMax-M3.1-Flash", selected = model == "MiniMax-M3.1-Flash") {
                model = "MiniMax-M3.1-Flash"
                saveModel()
            }
        }
        OutlinedTextField(
            value = maxTokens,
            onValueChange = { maxTokens = it.filter(Char::isDigit); prefs.maxTokens = it.toIntOrNull() ?: 8192 },
            label = { Text("单次最大输出 tokens") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        Text(
            text = "改动会自动保存",
            fontSize = 11.sp,
            color = Mmx.InkFaint,
            modifier = Modifier.padding(start = 18.dp, top = 6.dp)
        )

        SectionTitle("权限与能力")

        SettingRow(
            title = "root（可选）",
            value = if (rootReady) "已授权" else "未授权（不影响无障碍）",
            valueColor = if (rootReady) Color(0xFF30A46C) else Color(0xFFC0392B),
            actionLabel = if (rootBusy) "检测中…" else "重新检测",
            onAction = {
                if (!rootBusy) {
                    rootBusy = true
                    scope.launch {
                        rootReady = withContext(Dispatchers.IO) { ShellGateway.checkRoot() }
                        rootBusy = false
                    }
                }
            }
        )

        SettingRow(
            title = "中文输入 IME",
            value = imeState ?: "未检查",
            actionLabel = "启用",
            onAction = {
                scope.launch {
                    imeState = withContext(Dispatchers.IO) {
                        ShellGateway.exec("ime enable ${MmxImeService.IME_ID}", 8000)
                        val list = ShellGateway.exec("ime list -s", 8000).output
                        if (list.contains(MmxImeService.IME_ID)) "已启用（按需切换）" else "启用失败，需要 root"
                    }
                }
            }
        )

        SettingRow(
            title = "无障碍服务",
            value = if (a11yReady) "运行中" else "未启用",
            valueColor = if (a11yReady) Color(0xFF30A46C) else Color(0xFFC0392B),
            actionLabel = "启用",
            onAction = {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { A11yEnabler.enableViaRoot() }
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
        )

        SectionTitle("更新")

        SettingRow(
            title = "应用内更新",
            value = when (val state = updateState) {
                is UpdateChecker.State.Idle -> "未检查"
                is UpdateChecker.State.Checking -> "检查中…"
                is UpdateChecker.State.Available -> "有新版本 v${state.info.version}"
                is UpdateChecker.State.Downloading -> "下载中 ${state.percent}%"
                is UpdateChecker.State.Installing -> "安装中…"
                is UpdateChecker.State.Done -> "已安装，重启生效"
                is UpdateChecker.State.Failed -> state.message
            },
            actionLabel = when (updateState) {
                is UpdateChecker.State.Available -> "立即更新"
                is UpdateChecker.State.Checking,
                is UpdateChecker.State.Downloading,
                is UpdateChecker.State.Installing -> null

                else -> "检查"
            },
            onAction = {
                when (val state = updateState) {
                    is UpdateChecker.State.Available -> {
                        scope.launch {
                            val result = checker.downloadAndInstall(state.info) { progress ->
                                updateState = progress
                            }
                            updateState = result
                        }
                    }

                    else -> {
                        scope.launch {
                            updateState = UpdateChecker.State.Checking
                            updateState = checker.check()
                        }
                    }
                }
            }
        )

        SectionTitle("用量")

        SettingRow(
            title = "本次会话",
            value = "输入 ${runtime.inputTokens} · 输出 ${runtime.outputTokens} tokens"
        )
        SettingRow(
            title = "会话数",
            value = "${runtime.sessionList.size} 个"
        )

        SectionTitle("关于")

        SettingRow(
            title = "版本",
            value = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
        )
        SettingRow(
            title = "仓库",
            value = "github.com/xiaodouzi0721/MMXAgent"
        )
        SettingRow(
            title = "引擎",
            value = "自研 Kotlin loop · Anthropic 协议"
        )

        SectionTitle("数据")

        SettingRow(
            title = "删除全部会话",
            value = "不可恢复",
            valueColor = Color(0xFFC0392B),
            actionLabel = "删除",
            onAction = { confirmClear = true }
        )

        Spacer(Modifier.height(28.dp))
        Text(
            text = "MMX Agent · 界面参考 MiniMax Code，非官方客户端",
            fontSize = 11.sp,
            color = Mmx.InkFaint,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )
        Spacer(Modifier.height(24.dp))
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("删除全部会话", fontSize = 17.sp, color = Mmx.Ink) },
            text = { Text("本机保存的所有会话都会被删掉，不可恢复。", fontSize = 14.sp, color = Mmx.InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    runtime.sessionList.toList().forEach { runtime.deleteSession(it.id) }
                    confirmClear = false
                }) { Text("全部删除", color = Color(0xFFC0392B)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text("取消", color = Mmx.InkSoft)
                }
            }
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        color = Mmx.InkFaint,
        modifier = Modifier.padding(start = 18.dp, top = 22.dp, bottom = 6.dp)
    )
}

@Composable
private fun SettingRow(
    title: String,
    value: String,
    valueColor: Color = Mmx.InkSoft,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, fontSize = 15.sp, color = Mmx.Ink, modifier = Modifier.weight(1f))
        Text(
            text = value,
            fontSize = 13.sp,
            color = valueColor,
            modifier = Modifier.weight(1.4f)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.size(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Mmx.SurfaceMuted,
                modifier = Modifier.clickable { onAction() }
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 12.sp,
                    color = Mmx.Ink,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ModelChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) Mmx.Ink else Mmx.SurfaceMuted,
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (selected) Color.White else Mmx.Ink,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
