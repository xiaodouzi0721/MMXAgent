#!/usr/bin/env python3
"""一次性修 6 个问题：
1) 设置页转场不再卡（瞬时切换 + 自身淡入）
2) 返回链：对话 → 侧边栏 → 首页（不再出现“假新会话”）
3) 开侧边栏时收起键盘并清焦点
4) 工具审批默认同意（可关）
5) 无障碍已开启时不再误弹提示
6) 待发送附件浮窗跟随键盘上移
"""
import pathlib
import re

base = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent")
app = base / "ui/App.kt"
s = app.read_text(encoding="utf-8")

# ---------- 5) 无障碍：系统已开启就算可用，不误弹 ----------
a11y = base / "core/a11y/MmxA11yService.kt"
t = a11y.read_text(encoding="utf-8")
t = t.replace("        fun isReady(): Boolean = instance != null",
"""        fun isReady(): Boolean {
            if (instance != null) return true
            // 实例还没绑上但系统已经启用：也算可用，避免误弹“去开权限”
            return runCatching {
                val enabled = android.provider.Settings.Secure.getString(
                    appContext.contentResolver,
                    android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ) ?: ""
                enabled.contains(appContext.packageName + "/")
            }.getOrDefault(false)
        }""")
a11y.write_text(t, encoding="utf-8")

# ---------- 4) 审批默认同意 ----------
prefs = base / "data/AppPrefs.kt"
p = prefs.read_text(encoding="utf-8")
if "autoApprove" not in p:
    p = p.replace("    var language: String",
"""    /** 工具审批默认同意（默认开启，可在设置里关掉）。 */
    var autoApprove: Boolean
        get() = sp.getBoolean("auto_approve", true)
        set(value) = sp.edit().putBoolean("auto_approve", value).apply()

    var language: String""", 1)
prefs.write_text(p, encoding="utf-8")

rt = base / "core/AgentRuntime.kt"
r = rt.read_text(encoding="utf-8")
r = r.replace("""    private suspend fun awaitApproval(call: Block.ToolUse): Boolean {
        val deferred = CompletableDeferred<Boolean>()""",
"""    private suspend fun awaitApproval(call: Block.ToolUse): Boolean {
        if (prefs.autoApprove) return true
        val deferred = CompletableDeferred<Boolean>()""")
rt.write_text(r, encoding="utf-8")

# ---------- 2) 返回链 + 3) 键盘 + 5) 提示 ----------
s = s.replace("""            drawerState.isOpen -> {
                scope.launch { drawerState.close() }
                true
            }
            chatOpen -> { showHome = true; true }""",
"""            drawerState.isOpen -> {
                scope.launch { drawerState.close() }
                showHome = true
                true
            }
            chatOpen -> {
                // 对话里返回先去会话列表，而不是一个看起来像新会话的空首页
                scope.launch { drawerState.open() }
                true
            }""")

# 3) 开抽屉时清焦点 + 收键盘
s = s.replace("onOpenDrawer = { keyboard?.hide(); scope.launch { drawerState.open() } }",
              "onOpenDrawer = { focusManager.clearFocus(); keyboard?.hide(); scope.launch { drawerState.open() } }")
if "val focusManager" not in s:
    s = s.replace("    val keyboard = LocalSoftwareKeyboardController.current",
                  "    val keyboard = LocalSoftwareKeyboardController.current\n    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current")

# 5) 弹权限提示前再确认一次
s = s.replace("""    LaunchedEffect(runtime.permissionNeeded) {
        if (runtime.permissionNeeded) {
            showPermPrompt = true""",
"""    LaunchedEffect(runtime.permissionNeeded) {
        if (runtime.permissionNeeded) {
            a11yReady = MmxA11yService.isReady()
            if (!a11yReady) showPermPrompt = true""")

# 6) 待发送附件浮窗跟随键盘
s = s.replace("""                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 186.dp)""",
"""                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .imePadding()
                    .padding(start = 20.dp, bottom = 186.dp)""")

# 1) 设置页瞬时切换（避免两屏同时组合导致卡顿）
s = s.replace("fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(120))",
              "androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None")
app.write_text(s, encoding="utf-8")

# 设置页自身淡入
st = base / "ui/SettingsScreen.kt"
c = st.read_text(encoding="utf-8")
if "settingsFadeIn" not in c:
    c = c.replace(") {\n    var showEffort", """) {
    var settingsFadeIn by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) { settingsFadeIn = true }
    val screenAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (settingsFadeIn) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "settingsFade"
    )
    var showEffort""", 1)
st.write_text(c, encoding="utf-8")
print("done")
