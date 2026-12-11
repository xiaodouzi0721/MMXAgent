#!/usr/bin/env python3
"""收尾：标语换掉、首页显示“继续当前会话”、聊天模式提示可重置。"""
import pathlib

base = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent")

# 1) 标语：换成自己的，不再用原版措辞
lang = base / "core/Lang.kt"
t = lang.read_text(encoding="utf-8")
t = t.replace('"home.greeting" to "有什么可以帮忙的",', '"home.greeting" to "想做点什么？",')
t = t.replace('"home.greeting" to "What can I help with?",', '"home.greeting" to "What should we get done?",')
lang.write_text(t, encoding="utf-8")

# 2) 首页：有进行中的会话时给一个“继续”入口，避免看起来像新建了会话
home = base / "ui/HomeScreen.kt"
h = home.read_text(encoding="utf-8")
h = h.replace("""    busy: Boolean,
    onStop: () -> Unit,
    onVoice: () -> Unit,
) {""", """    busy: Boolean,
    onStop: () -> Unit,
    onVoice: () -> Unit,
    hasSession: Boolean,
    onResumeSession: () -> Unit,
) {""")
h = h.replace("""            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()""", """            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()""")
# 在输入卡上方插入“继续当前会话”胶囊
h = h.replace("""                Composer(
                    value = input,""", """                if (hasSession) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Mmx.SurfaceMuted,
                        modifier = Modifier
                            .clickable { onResumeSession() }
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = T.s("home.resume"),
                            fontSize = 12.sp,
                            color = Mmx.InkSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
                Composer(
                    value = input,""")
if "import androidx.compose.foundation.clickable" not in h:
    h = h.replace("package com.mmx.agent.ui\n", "package com.mmx.agent.ui\n\nimport androidx.compose.foundation.clickable\n", 1)
if "RoundedCornerShape" not in h.split("fun HomeScreen")[0]:
    h = h.replace("import androidx.compose.ui.graphics.Color",
                  "import androidx.compose.foundation.shape.RoundedCornerShape\nimport androidx.compose.material3.Surface\nimport androidx.compose.ui.graphics.Color", 1)
home.write_text(h, encoding="utf-8")

# 3) 语言表补 resume
t = lang.read_text(encoding="utf-8")
t = t.replace('"home.greeting" to "想做点什么？",',
              '"home.greeting" to "想做点什么？",\n        "home.resume" to "继续当前会话",')
t = t.replace('"home.greeting" to "What should we get done?",',
              '"home.greeting" to "What should we get done?",\n        "home.resume" to "Resume current chat",')
lang.write_text(t, encoding="utf-8")

# 4) App：传参
app = base / "ui/App.kt"
a = app.read_text(encoding="utf-8")
a = a.replace("""                    onStop = { runtime.stop() },
                    onVoice = { startVoice() }
                )
            }
        }""", """                    onStop = { runtime.stop() },
                    onVoice = { startVoice() },
                    hasSession = messages.isNotEmpty(),
                    onResumeSession = { showHome = false }
                )
            }
        }""")
app.write_text(a, encoding="utf-8")

print("done")
