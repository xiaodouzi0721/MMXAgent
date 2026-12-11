#!/usr/bin/env python3
"""安全组修复：shell 引用/白名单、密码框跳过、剪贴板审批、设置页动画。"""
import pathlib

base = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent")
dt = base / "capability/DeviceTools.kt"
s = dt.read_text(encoding="utf-8")

helper = '''
    /** POSIX 单引号安全引用。 */
    private fun shq(value: String): String {
        val q = "'"
        return q + value.replace(q, q + "\\\\" + q + q) + q
    }

    private val pkgRegex = Regex("^[A-Za-z0-9_][A-Za-z0-9_.]*$")
    private val keyRegex = Regex("^[A-Za-z0-9_.]+$")
    private val allowedNamespaces = setOf("system", "secure", "global")
    private val allowedFileRoots = listOfNotNull(
        "/sdcard", "/storage/emulated/0", "/data/local/tmp",
        context.filesDir.absolutePath, context.cacheDir.absolutePath,
        context.getExternalFilesDir(null)?.absolutePath,
    )
    private val allowedUrlSchemes = listOf(
        "http://", "https://", "tel:", "mailto:", "sms:", "geo:",
        "weixin://", "alipays://", "taobao://", "bilibili://", "intent:",
    )

'''
s = s.replace("    // ------------------------------------------------------------- screen",
              helper + "    // ------------------------------------------------------------- screen", 1)

s = s.replace('if (pkg.isBlank()) return ToolOutput("缺少包名")',
              'if (!pkgRegex.matches(pkg)) return ToolOutput("包名不合法：$pkg")')
s = s.replace('"monkey -p $pkg -c android.intent.category.LAUNCHER 1 2>&1"',
              '"monkey -p ${shq(pkg)} -c android.intent.category.LAUNCHER 1 2>&1"')

s = s.replace('val namespace = input.optString("namespace", "system")',
              'val namespace = input.optString("namespace", "system")\n'
              '        if (namespace !in allowedNamespaces) return ToolOutput("namespace 只能是 system / secure / global")\n'
              '        if (!keyRegex.matches(key)) return ToolOutput("key 不合法：$key")')

s = s.replace('if (path.contains("..")) return ToolOutput("路径里不允许 ..")',
              'if (path.contains("..")) return ToolOutput("路径里不允许 ..")\n'
              '        if (allowedFileRoots.none { path.startsWith(it) }) {\n'
              '            return ToolOutput("只能访问 /sdcard、/data/local/tmp 或应用自己的目录")\n'
              '        }')

s = s.replace("if (url.isBlank()) return ToolOutput(\"缺少 url\")",
              "if (url.isBlank()) return ToolOutput(\"缺少 url\")\n"
              "        if (allowedUrlSchemes.none { url.startsWith(it, ignoreCase = true) }) {\n"
              "            return ToolOutput(\"不支持的链接协议\")\n"
              "        }")

s = s.replace('"device_settings" -> input.optString("action") == "put"',
              '"device_settings" -> input.optString("action") == "put"\n'
              '        "device_clipboard" -> input.optString("action") == "get"')

dt.write_text(s, encoding="utf-8")

# 密码框不读
a11y = base / "core/a11y/MmxA11yService.kt"
t = a11y.read_text(encoding="utf-8")
t = t.replace("        if (node.isVisibleToUser) {",
              "        if (node.isPassword) {\n"
              "            // 密码/验证码输入框一律不读\n"
              "        } else if (node.isVisibleToUser) {")
a11y.write_text(t, encoding="utf-8")

# 设置页恢复 220ms 淡入
app = base / "ui/App.kt"
u = app.read_text(encoding="utf-8")
u = u.replace("fadeIn(animationSpec = tween(0)) togetherWith fadeOut(animationSpec = tween(0))",
              "fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(120))")
app.write_text(u, encoding="utf-8")

print("security patch applied")
