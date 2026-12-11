#!/usr/bin/env python3
"""第 8-14 项：密钥加密、持久化移出主线程、提示重置、移除语音残留、附件上限。"""
import pathlib
import re

base = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent")

# ---------- 8. API Key / 管理密钥加密 ----------
prefs = base / "data/AppPrefs.kt"
s = prefs.read_text(encoding="utf-8")
s = re.sub(r'get\(\) = sp\.getString\("api_key", ""\) \?: ""',
           'get() = SecretStore.decrypt(sp.getString("api_key", "") ?: "")', s)
s = re.sub(r'set\(value\) = sp\.edit\(\)\.putString\("api_key", value\)\.apply\(\)',
           'set(value) = sp.edit().putString("api_key", SecretStore.encrypt(value)).apply()', s)
s = re.sub(r'get\(\) = sp\.getString\("admin_key", ""\) \?: ""',
           'get() = SecretStore.decrypt(sp.getString("admin_key", "") ?: "")', s)
s = re.sub(r'set\(value\) = sp\.edit\(\)\.putString\("admin_key", value\)\.apply\(\)',
           'set(value) = sp.edit().putString("admin_key", SecretStore.encrypt(value)).apply()', s)
if "import com.mmx.agent.core.SecretStore" not in s:
    s = s.replace("package com.mmx.agent.data", "package com.mmx.agent.data\n\nimport com.mmx.agent.core.SecretStore", 1)
prefs.write_text(s, encoding="utf-8")

# ---------- 10. persist 挪到 IO 线程 ----------
rt = base / "core/AgentRuntime.kt"
s = rt.read_text(encoding="utf-8")
if "private fun persistNow()" not in s:
    s = s.replace("    fun persist() {", "    private fun persistNow() {", 1)
    s = s.replace("    private fun persistNow() {",
                  """    private val ioScope = CoroutineScope(Dispatchers.IO)

    /** 写盘放后台线程，避免主线程 IO 掉帧。 */
    fun persist() {
        if (messages.isEmpty()) return
        ioScope.launch { runCatching { persistNow() } }
    }

    private fun persistNow() {""", 1)
    if "import kotlinx.coroutines.CoroutineScope" not in s:
        s = s.replace("import kotlinx.coroutines.Dispatchers",
                      "import kotlinx.coroutines.CoroutineScope\nimport kotlinx.coroutines.Dispatchers", 1)
    if "import kotlinx.coroutines.launch" not in s:
        s = s.replace("import kotlinx.coroutines.Dispatchers",
                      "import kotlinx.coroutines.Dispatchers\nimport kotlinx.coroutines.launch", 1)
rt.write_text(s, encoding="utf-8")

# ---------- 13. 移除无用 VoiceController + 11. 打开权限面板时重置提示 ----------
app = base / "ui/App.kt"
s = app.read_text(encoding="utf-8")
s = re.sub(r'\n    val voice = remember \{ VoiceController\(context\) \}', '', s)
s = re.sub(r'    val voiceStarter = remember \{ mutableStateOf<\(\) -> Unit>\(\{\}\) \}\n', '', s)
s = re.sub(r'    val audioPermission = rememberLauncherForActivityResult\(\n'
           r'.*?\n    \)\n', '', s, flags=re.S)
s = re.sub(r'    val startVoice: \(\) -> Unit = \{.*?\n    \}\n    LaunchedEffect\(Unit\) \{ voiceStarter\.value = \{ startVoice\(\) \} \}\n',
           '    val startVoice: () -> Unit = { }\n', s, flags=re.S)
s = s.replace("onVoice = { startVoice() },", "onVoice = { },")
s = s.replace("onVoice = { startVoice() }", "onVoice = { }")
# 打开权限面板时允许再次提示
s = s.replace("PermissionsSheet(", "allowChatOnly = false\n        PermissionsSheet(", 1)
app.write_text(s, encoding="utf-8")

print("patched 8/10/11/13")
