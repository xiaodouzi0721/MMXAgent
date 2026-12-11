package com.mmx.agent.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Base64
import android.widget.Toast

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mmx.agent.MmxApp
import com.mmx.agent.core.Skills
import com.mmx.agent.capability.A11yEnabler
import com.mmx.agent.capability.ShellGateway
import com.mmx.agent.core.T
import com.mmx.agent.core.a11y.MmxA11yService
import com.mmx.agent.core.input.MmxImeService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Screen { Home, Chat, Settings }

@Composable
fun App() {
    val context = LocalContext.current
    val app = context.applicationContext as MmxApp
    val prefs = app.prefs

    var language by remember { mutableStateOf(prefs.language) }
    if (language.isNotBlank()) T.lang = language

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
                androidx.core.view.WindowCompat.getInsetsController(window, view)
                    .isAppearanceLightStatusBars = !dark
                androidx.core.view.WindowCompat.getInsetsController(window, view)
                    .isAppearanceLightNavigationBars = !dark
            }
        }
        if (language.isBlank()) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text(com.mmx.agent.core.z("选择语言 / Choose language"), fontSize = 17.sp, color = Mmx.Ink) },
                text = {
                    Text(
                        text = com.mmx.agent.core.z("选择界面语言，之后可以在设置里随时切换。\nPick the interface language. You can change it later in Settings."),
                        fontSize = 14.sp,
                        color = Mmx.InkSoft
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        language = "zh"
                        prefs.language = "zh"
                        T.lang = "zh"
                    }) { Text(com.mmx.agent.core.z("中文"), color = Mmx.Ink) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        language = "en"
                        prefs.language = "en"
                        T.lang = "en"
                    }) { Text("English", color = Mmx.Ink) }
                }
            )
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

@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun AppBody(
    app: MmxApp,
    themeMode: String,
    onThemeChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val prefs = app.prefs

    var language by remember { mutableStateOf(prefs.language) }
    if (language.isNotBlank()) T.lang = language
    val runtime = app.runtime


    var model by remember { mutableStateOf(prefs.model) }
    var input by remember { mutableStateOf(TextFieldValue("")) }
    var showHome by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showModelSheet by remember { mutableStateOf(false) }
    var showAttach by remember { mutableStateOf(false) }
    var showSkills by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showActivity by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showPermissions by remember { mutableStateOf(false) }
    var summaryMessageId by remember { mutableStateOf<Long?>(null) }
    var rootReady by remember { mutableStateOf(ShellGateway.rootGranted()) }
    var adbReady by remember { mutableStateOf(ShellGateway.shizukuGranted()) }
    var imeReady by remember { mutableStateOf(false) }
    var showEffortGlobal by remember { mutableStateOf(false) }
    var pendingImage by remember { mutableStateOf<String?>(null) }
    var pendingImageType by remember { mutableStateOf("image/jpeg") }
    var pendingFile by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingDelete by remember { mutableStateOf<SessionItem?>(null) }
    var sessionMenu by remember { mutableStateOf<SessionItem?>(null) }
    var renaming by remember { mutableStateOf<SessionItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var a11yReady by remember { mutableStateOf(MmxA11yService.isReady()) }
    var showPermPrompt by remember { mutableStateOf(false) }
    var allowChatOnly by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val messages = runtime.messages
    val chatOpen = messages.isNotEmpty() && !showHome
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    val screen = when {
        showSettings -> Screen.Settings
        chatOpen -> Screen.Chat
        else -> Screen.Home
    }

    // 返回层级：面板 → 页面 → 首页 → 桌面
    val backAction = rememberUpdatedState(newValue = {
        when {
            showModelSheet -> { showModelSheet = false; true }
            showAttach -> { showAttach = false; true }
            showSkills -> { showSkills = false; true }
            showSearch -> { showSearch = false; true }
            showActivity -> { showActivity = false; true }
            showAbout -> { showAbout = false; true }
            showPermissions -> { showPermissions = false; true }
            summaryMessageId != null -> { summaryMessageId = null; true }
            runtime.approval != null -> { runtime.resolveApproval(false); true }
            showPermPrompt -> { showPermPrompt = false; true }
            pendingDelete != null -> { pendingDelete = null; true }
            showSettings -> {
                showSettings = false
                model = prefs.model
                scope.launch { drawerState.open() }
                true
            }
            drawerState.isOpen -> {
                scope.launch { drawerState.close() }
                showHome = true
                true
            }
            chatOpen -> {
                // 对话里返回先去会话列表，而不是一个看起来像新会话的空首页
                scope.launch { drawerState.open() }
                true
            }
            else -> false
        }
    })

    DisposableEffect(Unit) {
        app.backHandler = { backAction.value() }
        onDispose { app.backHandler = null }
    }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bytes = withContext(Dispatchers.IO) {
                    runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }
                        .getOrNull()
                }
                if (bytes != null && bytes.size > 8 * 1024 * 1024) {
                    Toast.makeText(context, com.mmx.agent.core.z("图片太大（上限 8MB）"), Toast.LENGTH_SHORT).show()
                } else if (bytes != null && bytes.isNotEmpty()) {
                    pendingImage = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    pendingImageType = runCatching { context.contentResolver.getType(uri) }
                        .getOrNull() ?: "image/jpeg"
                    Toast.makeText(context, com.mmx.agent.core.z("图片已附加"), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, com.mmx.agent.core.z("读取图片失败"), Toast.LENGTH_SHORT).show()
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
                            String(stream.readBytes(), Charsets.UTF_8).take(20_000)
                        }
                    }.getOrNull()
                }
                val name = runCatching {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getString(
                                cursor.getColumnIndexOrThrow(android.provider.OpenableColumns.DISPLAY_NAME)
                            )
                        } else null
                    }
                }.getOrNull() ?: com.mmx.agent.core.z("文件")
                if (text != null) {
                    pendingFile = name to text
                    Toast.makeText(context, com.mmx.agent.core.z("已附加文件：$name"), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, com.mmx.agent.core.z("只能读取文本类文件"), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    val startVoice: () -> Unit = { }

    LaunchedEffect(runtime.permissionNeeded) {
        if (runtime.permissionNeeded) {
            a11yReady = MmxA11yService.isReady()
            if (!a11yReady) showPermPrompt = true
            runtime.clearPermissionNeeded()
        }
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
                append(com.mmx.agent.core.z("【附件 ${file.first}】\n"))
                append(file.second)
            }
        }.trim()

        if (composed.isEmpty() && pendingImage == null) return
        input = TextFieldValue("")
        showHome = false
        runtime.send(scope, composed, pendingImage, pendingImageType)
        pendingImage = null
        pendingFile = null
    }

    Box(modifier = Modifier.fillMaxSize().background(Mmx.Surface)) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = screen != Screen.Settings,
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
                            pendingFile = null
                            showHome = false
                            scope.launch { drawerState.close() }
                        },
                        onDelete = { item -> sessionMenu = item },
                        onNewChat = {
                            runtime.newSession()
                            input = TextFieldValue("")
                            pendingImage = null
                            pendingFile = null
                            showHome = false
                            scope.launch { drawerState.close() }
                        },
                        onSettings = {
                            showSettings = true
                            scope.launch { drawerState.close() }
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
                            showPermissions = true
                        },
                        onActivity = { showActivity = true },
                        onAbout = {
                            scope.launch { drawerState.close() }
                            showAbout = true
                        }
                    )
                }
            }
        ) {
            AnimatedContent(
                targetState = if (screen == Screen.Settings) Screen.Home else screen,
                transitionSpec = {
                    if (targetState == Screen.Settings || initialState == Screen.Settings) {
                        androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    } else {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val dir = if (forward) 1 else -1
                    (slideInHorizontally(animationSpec = tween(240)) { w -> dir * w / 8 } +
                        fadeIn(animationSpec = tween(220))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(200)) { w -> -dir * w / 12 } +
                            fadeOut(animationSpec = tween(160)))
                    }
                },
                label = "screen"
            ) { target ->
                when (target) {
                    Screen.Chat -> ChatScreen(
                        title = runtime.title,
                        messages = messages,
                        model = model,
                        effort = prefs.effort,
                        input = input,
                        onInputChange = { input = it },
                        onSend = { send() },
                        onOpenDrawer = { focusManager.clearFocus(); keyboard?.hide(); scope.launch { drawerState.open() } },
                        onNewChat = {
                            runtime.newSession()
                            input = TextFieldValue("")
                            pendingImage = null
                            pendingFile = null
                            showHome = false
                        },
                        onModelClick = { keyboard?.hide(); showModelSheet = true },
                        onAttach = { keyboard?.hide(); showAttach = true },
                        onMore = { showActivity = true },
                        onOpenSummary = { id -> summaryMessageId = id },
                        busy = runtime.busy,
                        onStop = { runtime.stop() },
                        onVoice = { }
                    )

                    else -> HomeScreen(
                        model = model,
                        effort = prefs.effort,
                        input = input,
                        onInputChange = { input = it },
                        onSend = { send() },
                        onAttach = { keyboard?.hide(); showAttach = true },
                        onModelClick = { keyboard?.hide(); showModelSheet = true },
                        onOpenDrawer = { focusManager.clearFocus(); keyboard?.hide(); scope.launch { drawerState.open() } },
                        busy = runtime.busy,
                        onStop = { runtime.stop() },
                        onVoice = { },
                    hasSession = messages.isNotEmpty(),
                    onResumeSession = { showHome = false }
                    )
                }
            }
        }

        if (pendingImage != null || pendingFile != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Mmx.SurfaceMuted,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .imePadding()
                    .padding(start = 20.dp, bottom = 186.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when {
                            pendingImage != null && pendingFile != null -> com.mmx.agent.core.z("图片 + 文件待发送")
                            pendingImage != null -> com.mmx.agent.core.z("图片待发送")
                            else -> com.mmx.agent.core.z("文件待发送：${pendingFile?.first}")
                        },
                        fontSize = 12.sp,
                        color = Mmx.Ink
                    )
                    Text(
                        text = com.mmx.agent.core.z("移除"),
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

    }

    // 设置页常驻组合，切透明度出现，避免每次打开重新组合导致卡顿
    val settingsAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (showSettings) 1f else 0f,
        animationSpec = tween(150),
        label = "settingsAlpha"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (showSettings) 3f else -1f)
            .graphicsLayer { alpha = settingsAlpha }
    ) {
        SettingsScreen(
            prefs = prefs,
            runtime = runtime,
            themeMode = themeMode,
            onAbout = { showAbout = true },
            language = language,
            onLanguageChange = { picked ->
                language = picked
                prefs.language = picked
                T.lang = picked
            },
            onThemeChange = onThemeChange,
            onBack = {
                showSettings = false
                model = prefs.model
            }
        )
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
                showEffortGlobal = true
                showModelSheet = false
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
                showHome = false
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

    if (showEffortGlobal) {
        EffortSheet(
            current = prefs.effort,
            onSelect = {
                prefs.effort = it
                showEffortGlobal = false
            },
            onDismiss = { showEffortGlobal = false }
        )
    }

    if (showPermissions) {
        allowChatOnly = false
        PermissionsSheet(
            a11yReady = a11yReady,
            adbReady = adbReady,
            onRequestAdb = {
                ShellGateway.requestShizuku()
                adbReady = ShellGateway.shizukuGranted()
            },
            rootReady = rootReady,
            imeReady = imeReady,
            onEnableA11y = {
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
            },
            onEnableIme = {
                scope.launch {
                    imeReady = withContext(Dispatchers.IO) {
                        ShellGateway.exec("ime enable ${MmxImeService.IME_ID}", 8000)
                        val list = ShellGateway.exec("ime list -s", 8000).output
                        list.contains(MmxImeService.IME_ID)
                    }
                }
            },
            onCheckRoot = {
                scope.launch {
                    rootReady = withContext(Dispatchers.IO) { ShellGateway.checkRoot() }
                }
            },
            onDismiss = { showPermissions = false }
        )
    }

    if (summaryMessageId != null) {
        SummarySheet(
            message = messages.firstOrNull { it.id == summaryMessageId },
            onDismiss = { summaryMessageId = null }
        )
    }

    runtime.approval?.let { request ->
        AlertDialog(
            onDismissRequest = { runtime.resolveApproval(false) },
            title = { Text(com.mmx.agent.core.z("需要确认"), fontSize = 17.sp, color = Mmx.Ink) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(com.mmx.agent.core.z("模型想执行：${request.tool}"), fontSize = 14.sp, color = Mmx.Ink)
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
                    Text(com.mmx.agent.core.z("允许"), color = Mmx.Ink)
                }
            },
            dismissButton = {
                TextButton(onClick = { runtime.resolveApproval(false) }) {
                    Text(com.mmx.agent.core.z("拒绝"), color = Mmx.Danger)
                }
            }
        )
    }

    if (showPermPrompt) {
        AlertDialog(
            onDismissRequest = { showPermPrompt = false },
            title = { Text(com.mmx.agent.core.z("需要开启手机操作权限"), fontSize = 17.sp, color = Mmx.Ink) },
            text = {
                Text(
                    text = com.mmx.agent.core.z("读屏、点击、输入这些操作需要无障碍权限。开了之后我才能替你在手机上动手；不开也能聊天。"),
                    fontSize = 14.sp,
                    color = Mmx.InkSoft
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showPermPrompt = false
                    showSettings = true
                }) { Text(com.mmx.agent.core.z("去开启"), color = Mmx.Ink) }
            },
            dismissButton = {
                TextButton(onClick = {
                    allowChatOnly = true
                    showPermPrompt = false
                }) {
                    Text(com.mmx.agent.core.z("先聊天"), color = Mmx.InkSoft)
                }
            }
        )
    }

    sessionMenu?.let { item ->
        AlertDialog(
            onDismissRequest = { sessionMenu = null },
            title = { Text(com.mmx.agent.core.z("会话操作"), fontSize = 17.sp, color = Mmx.Ink) },
            text = { Text("「${item.title}」", fontSize = 14.sp, color = Mmx.InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    renameText = item.title
                    renaming = item
                    sessionMenu = null
                }) { Text(com.mmx.agent.core.z("重命名"), color = Mmx.Ink) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        pendingDelete = item
                        sessionMenu = null
                    }) { Text(com.mmx.agent.core.z("删除"), color = Mmx.Danger) }
                    TextButton(onClick = { sessionMenu = null }) {
                        Text(com.mmx.agent.core.z("取消"), color = Mmx.InkSoft)
                    }
                }
            }
        )
    }

    renaming?.let { item ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(com.mmx.agent.core.z("重命名会话"), fontSize = 17.sp, color = Mmx.Ink) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runtime.renameSession(item.id, renameText)
                    renaming = null
                }) { Text(com.mmx.agent.core.z("保存"), color = Mmx.Ink) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) {
                    Text(com.mmx.agent.core.z("取消"), color = Mmx.InkSoft)
                }
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(com.mmx.agent.core.z("删除会话"), fontSize = 17.sp, color = Mmx.Ink) },
            text = { Text(com.mmx.agent.core.z("「${item.title}」将被永久删除。"), fontSize = 14.sp, color = Mmx.InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    runtime.deleteSession(item.id)
                    pendingDelete = null
                }) { Text(com.mmx.agent.core.z("删除"), color = Mmx.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(com.mmx.agent.core.z("取消"), color = Mmx.InkSoft) }
            }
        )
    }
}

/** 从任意 Context 往上找到宿主 Activity。 */
private fun android.content.Context.findActivity(): android.app.Activity? {
    var ctx: android.content.Context? = this
    while (ctx is android.content.ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
