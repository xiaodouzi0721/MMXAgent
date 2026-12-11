package com.mmx.agent.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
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

    var themeMode by remember { mutableStateOf(prefs.theme) }
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    MmxTheme(darkTheme = dark) {
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window
            if (window != null) {
                android.util.Log.d("MMXTheme", "dark=$dark")
                androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
                androidx.core.view.WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !dark
            }
        }
        AppBody(
            app = app,
            themeMode = themeMode,
            onThemeChange = {
                themeMode = it
                prefs.theme = it
            }
        )
    }
}

@Composable
private fun AppBody(
    app: MmxApp,
    themeMode: String,
    onThemeChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = app.prefs
    val runtime = app.runtime

    var model by remember { mutableStateOf(prefs.model) }
    var input by remember { mutableStateOf(TextFieldValue("")) }
    var showSettings by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var showAttach by remember { mutableStateOf(false) }
    var showSkills by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showActivity by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var pendingImage by remember { mutableStateOf<String?>(null) }
    var pendingImageType by remember { mutableStateOf("image/jpeg") }
    var pendingFile by remember { mutableStateOf<Pair<String, String>?>(null) }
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
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
                        .getOrNull()
                }
                if (bytes != null && bytes.isNotEmpty()) {
                    pendingImage = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    pendingImageType = runCatching { context.contentResolver.getType(uri) }
                        .getOrNull() ?: "image/jpeg"
                    Toast.makeText(context, "图片已附加", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "读取图片失败", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val bytes = stream.readBytes()
                            String(bytes, Charsets.UTF_8).take(20_000)
                        }
                    }.getOrNull()
                }
                val name = runCatching {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(cursor.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME))
                        } else null
                    }
                }.getOrNull() ?: "文件"
                if (text != null) {
                    pendingFile = name to text
                    Toast.makeText(context, "已附加文件：$name", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "只能读取文本类文件", Toast.LENGTH_SHORT).show()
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
        val typed = input.text.trim()
        val file = pendingFile
        val composed = buildString {
            append(typed)
            if (file != null) {
                if (typed.isNotEmpty()) append("\n\n")
                append("【附件 ${file.first}】\n")
                append(file.second)
            }
        }.trim()

        if (composed.isEmpty() && pendingImage == null) return
        input = TextFieldValue("")
        runtime.send(scope, composed, pendingImage, pendingImageType)
        pendingImage = null
        pendingFile = null
    }

    if (showSettings) {
        SettingsScreen(
            prefs = prefs,
            runtime = runtime,
            themeMode = themeMode,
            onThemeChange = onThemeChange,
            onBack = {
                showSettings = false
                model = prefs.model
            }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(Mmx.Surface)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                ModalDrawerSheet(
                    drawerShape = RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp),
                    drawerContainerColor = Mmx.Card,
                    drawerTonalElevation = 0.dp
                ) {
                    DrawerContent(
                        sessions = runtime.sessionList.map { SessionItem(it.id, it.title, it.turns) },
                        activeId = if (chatOpen) runtime.sessionId else null,
                        onSelect = { item ->
                            runtime.openSession(item.id)
                            input = TextFieldValue("")
                            pendingImage = null
                            scope.launch { drawerState.close() }
                        },
                        onDelete = { item -> pendingDelete = item },
                        onNewChat = {
                            runtime.newSession()
                            input = TextFieldValue("")
                            pendingImage = null
                            pendingFile = null
                            scope.launch { drawerState.close() }
                        },
                        onSettings = {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        },
                        onSearch = {
                            scope.launch { drawerState.close() }
                            showSearch = true
                        },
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
                            showAbout = true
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
                        pendingFile = null
                    },
                    onModelClick = { showModelSheet = true },
                    onAttach = { showAttach = true },
                    onMore = { showActivity = true },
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

        // 待发送的附件提示
        if (pendingImage != null || pendingFile != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Mmx.SurfaceMuted,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 186.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when {
                            pendingImage != null && pendingFile != null -> "图片 + 文件待发送"
                            pendingImage != null -> "图片待发送"
                            else -> "文件待发送：${pendingFile?.first}"
                        },
                        fontSize = 12.sp,
                        color = Mmx.Ink
                    )
                    Text(
                        text = "移除",
                        fontSize = 12.sp,
                        color = Mmx.Accent,
                        modifier = Modifier.clickable {
                            pendingImage = null
                            pendingFile = null
                        }
                    )
                }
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
            onPickFile = {
                showAttach = false
                runCatching { filePicker.launch(arrayOf("*/*")) }
            },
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

    if (showSearch) {
        SearchSheet(
            sessions = runtime.sessionList.map { SessionItem(it.id, it.title, it.turns) },
            onSelect = { item ->
                runtime.openSession(item.id)
                showSearch = false
                input = TextFieldValue("")
            },
            onDismiss = { showSearch = false }
        )
    }

    if (showActivity) {
        ActivitySheet(
            messages = messages,
            onDismiss = { showActivity = false }
        )
    }

    if (showAbout) {
        AboutSheet(onDismiss = { showAbout = false })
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
                    Text("拒绝", color = Mmx.Danger)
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
                }) { Text("删除", color = Mmx.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("取消", color = Mmx.InkSoft) }
            }
        )
    }
}
