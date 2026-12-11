package com.mmx.agent.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.mmx.agent.MmxApp
import com.mmx.agent.core.Skills
import com.mmx.agent.core.a11y.MmxA11yService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun App() {
    val context = LocalContext.current
    val app = context.applicationContext as MmxApp
    val prefs = app.prefs
    val runtime = app.runtime

    var model by remember { mutableStateOf(prefs.model) }
    var input by remember { mutableStateOf(TextFieldValue("")) }
    var showSettings by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var showAttach by remember { mutableStateOf(false) }
    var showSkills by remember { mutableStateOf(false) }
    var pendingImage by remember { mutableStateOf<String?>(null) }
    var pendingImageType by remember { mutableStateOf("image/jpeg") }
    var pendingDelete by remember { mutableStateOf<SessionItem?>(null) }
    var a11yReady by remember { mutableStateOf(MmxA11yService.isReady()) }

    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val messages = runtime.messages
    val chatOpen = messages.isNotEmpty()

    val voice = remember { VoiceController(context) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    }.getOrNull()
                }
                if (bytes != null && bytes.isNotEmpty()) {
                    pendingImage = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    pendingImageType = runCatching {
                        context.contentResolver.getType(uri)
                    }.getOrNull() ?: "image/jpeg"
                    Toast.makeText(context, "图片已附加，发送时一起发出", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "读取图片失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val audioPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "需要麦克风权限才能语音输入", Toast.LENGTH_SHORT).show()
        }
    }

    fun startVoice() {
        if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            audioPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        voice.start(
            onPartial = { input = TextFieldValue(it) },
            onFinal = { input = TextFieldValue(it) },
            onError = { message -> Toast.makeText(context, message, Toast.LENGTH_SHORT).show() }
        )
    }

    LaunchedEffect(messages.size) {
        a11yReady = MmxA11yService.isReady()
        model = prefs.model
    }

    fun send() {
        val text = input.text.trim()
        if (text.isEmpty() && pendingImage == null) return
        input = TextFieldValue("")
        runtime.send(scope, text, pendingImage, pendingImageType)
        pendingImage = null
    }

    if (showSettings) {
        SettingsScreen(
            prefs = prefs,
            runtime = runtime,
            onBack = {
                showSettings = false
                model = prefs.model
            }
        )
        return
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
                        sessions = runtime.sessionList.map { SessionItem(it.id, it.title, it.turns) },
                        activeId = if (chatOpen) runtime.sessionId else null,
                        onSelect = { item ->
                            runtime.openSession(item.id)
                            scope.launch { drawerState.close() }
                        },
                        onDelete = { item -> pendingDelete = item },
                        onNewChat = {
                            runtime.newSession()
                            input = TextFieldValue("")
                            pendingImage = null
                            scope.launch { drawerState.close() }
                        },
                        onSettings = {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        },
                        onSearch = { scope.launch { drawerState.close() } },
                        onModels = {
                            scope.launch { drawerState.close() }
                            showModelSheet = true
                        },
                        onPermissions = {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        },
                        onAbout = {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        }
                    )
                }
            }
        ) {
            if (chatOpen) {
                ChatScreen(
                    title = runtime.title,
                    messages = messages,
                    model = model,
                    effort = prefs.effort,
                    input = input,
                    onInputChange = { input = it },
                    onSend = { send() },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onNewChat = {
                        runtime.newSession()
                        input = TextFieldValue("")
                        pendingImage = null
                    },
                    onModelClick = { showModelSheet = true },
                    onAttach = { showAttach = true },
                    busy = runtime.busy,
                    onStop = { runtime.stop() },
                    onVoice = { startVoice() }
                )
            } else {
                HomeScreen(
                    model = model,
                    effort = prefs.effort,
                    input = input,
                    onInputChange = { input = it },
                    onSend = { send() },
                    onAttach = { showAttach = true },
                    onModelClick = { showModelSheet = true },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    busy = runtime.busy,
                    onStop = { runtime.stop() },
                    onVoice = { startVoice() }
                )
            }
        }

        if (!a11yReady) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Mmx.SurfaceMuted,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 64.dp)
            ) {
                Text(
                    text = "点此启用无障碍 · 让 Agent 能读屏和点击",
                    fontSize = 12.sp,
                    color = Mmx.InkSoft,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .clickable { showSettings = true }
                )
            }
        }
    }

    if (showModelSheet) {
        ModelSheet(
            current = model,
            reasoning = prefs.effort,
            onSelect = { id ->
                model = id
                prefs.model = id
                showModelSheet = false
            },
            onReasoning = {
                showModelSheet = false
                showSettings = true
            },
            onDismiss = { showModelSheet = false }
        )
    }

    if (showAttach) {
        AttachSheet(
            onPickImage = {
                showAttach = false
                imagePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickFile = { showAttach = false },
            onSkills = {
                showAttach = false
                showSkills = true
            },
            onDismiss = { showAttach = false }
        )
    }

    if (showSkills) {
        SkillSheet(
            skills = Skills.presets,
            onSelect = { skill ->
                input = TextFieldValue(skill.prompt)
                showSkills = false
            },
            onDismiss = { showSkills = false }
        )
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

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("删除会话", fontSize = 17.sp, color = Mmx.Ink) },
            text = { Text("「${item.title}」将被永久删除。", fontSize = 14.sp, color = Mmx.InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    runtime.deleteSession(item.id)
                    pendingDelete = null
                }) { Text("删除", color = Color(0xFFC0392B)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消", color = Mmx.InkSoft) }
            }
        )
    }
}
