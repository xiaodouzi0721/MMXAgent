package com.mmx.agent.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mmx.agent.core.AgentRuntime
import com.mmx.agent.data.AppPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun App() {
    val context = LocalContext.current
    val prefs = remember { AppPrefs(context) }
    val runtime = remember { AgentRuntime(context, prefs) }

    var baseUrl by remember { mutableStateOf(prefs.baseUrl) }
    var apiKey by remember { mutableStateOf(prefs.apiKey) }
    var model by remember { mutableStateOf(prefs.model) }
    var effort by remember { mutableStateOf(prefs.effort) }

    var input by remember { mutableStateOf(TextFieldValue("")) }
    var title by remember { mutableStateOf("新会话") }
    var sessions by remember { mutableStateOf(listOf("手机操控")) }
    var showSettings by remember { mutableStateOf(false) }
    var shellReady by remember { mutableStateOf(runtime.shellReady()) }

    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val messages = runtime.messages
    val chatOpen = messages.isNotEmpty()

    LaunchedEffect(messages.size) {
        shellReady = runtime.shellReady()
    }

    fun send() {
        val text = input.text.trim()
        if (text.isEmpty()) return
        input = TextFieldValue("")
        if (title == "新会话") {
            title = if (text.length > 16) text.take(16) else text
            sessions = listOf(title) + sessions.filter { it != title }
        }
        runtime.send(scope, text)
    }

    fun newChat() {
        runtime.clear()
        title = "新会话"
        input = TextFieldValue("")
        scope.launch { drawerState.close() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                ModalDrawerSheet(
                    drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
                    drawerContainerColor = Color.White,
                    drawerTonalElevation = 0.dp
                ) {
                    DrawerContent(
                        sessions = sessions,
                        activeSession = if (chatOpen) title else null,
                        onSelect = { selected ->
                            title = selected
                            scope.launch { drawerState.close() }
                        },
                        onNewChat = { newChat() },
                        onSettings = {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        },
                        onSearch = { scope.launch { drawerState.close() } },
                        onConnectPc = { scope.launch { drawerState.close() } }
                    )
                }
            }
        ) {
            if (chatOpen) {
                ChatScreen(
                    title = title,
                    messages = messages,
                    model = model,
                    effort = effort,
                    input = input,
                    onInputChange = { input = it },
                    onSend = { send() },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onNewChat = { newChat() },
                    busy = runtime.busy
                )
            } else {
                HomeScreen(
                    model = model,
                    effort = effort,
                    input = input,
                    onInputChange = { input = it },
                    onSend = { send() },
                    onAttach = {},
                    onModelClick = { showSettings = true },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onConnectPc = {},
                    busy = runtime.busy
                )
            }
        }

        if (!shellReady) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFF6E5),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable {
                        scope.launch {
                            shellReady = withContext(Dispatchers.IO) { runtime.requestShellPermission() }
                        }
                    }
            ) {
                Text(
                    text = "设备控制未启用 · 点此授予 root",
                    fontSize = 12.sp,
                    color = Color(0xFF8A5A00),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }

    runtime.approval?.let { request ->
        AlertDialog(
            onDismissRequest = { runtime.resolveApproval(false) },
            title = { Text("需要确认", fontSize = 17.sp, color = Mmx.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("模型想执行：${request.tool}", fontSize = 14.sp, color = Mmx.Ink)
                    Text(
                        text = request.args,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = Mmx.InkSoft
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { runtime.resolveApproval(true) }) {
                    Text("允许", color = Mmx.Ink)
                }
            },
            dismissButton = {
                TextButton(onClick = { runtime.resolveApproval(false) }) {
                    Text("拒绝", color = Color(0xFFC0392B))
                }
            }
        )
    }

    if (showSettings) {
        SettingsDialog(
            baseUrl = baseUrl,
            apiKey = apiKey,
            model = model,
            onDismiss = { showSettings = false },
            onSave = { b, k, m ->
                baseUrl = b
                apiKey = k
                model = m
                prefs.baseUrl = b
                prefs.apiKey = k
                prefs.model = m
                showSettings = false
            }
        )
    }
}

@Composable
private fun SettingsDialog(
    baseUrl: String,
    apiKey: String,
    model: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var b by remember { mutableStateOf(baseUrl) }
    var k by remember { mutableStateOf(apiKey) }
    var m by remember { mutableStateOf(model) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onSave(b.trim(), k.trim(), m.trim()) }) {
                Text("保存", color = Mmx.Ink)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = Mmx.InkSoft)
            }
        },
        title = { Text("模型服务", fontSize = 18.sp, color = Mmx.Ink) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = b,
                    onValueChange = { b = it },
                    label = { Text("Base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = k,
                    onValueChange = { k = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = m,
                    onValueChange = { m = it },
                    label = { Text("模型") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "默认 Anthropic 兼容端点：https://api.minimax.io/anthropic\n模型：MiniMax-M4 / MiniMax-M3.1-Flash",
                    fontSize = 11.sp,
                    color = Mmx.InkFaint
                )
            }
        }
    )
}
