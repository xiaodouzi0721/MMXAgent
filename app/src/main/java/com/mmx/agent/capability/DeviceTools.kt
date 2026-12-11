package com.mmx.agent.capability

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.mmx.agent.core.ToolOutput
import com.mmx.agent.core.ToolSpec
import com.mmx.agent.core.a11y.MmxA11yService
import com.mmx.agent.core.input.MmxImeService
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * Device tools exposed to the model. Everything privileged goes through
 * [ShellGateway] (root via KernelSU).
 */
class DeviceTools(private val context: Context) {

    private data class Node(
        val index: Int,
        val label: String,
        val clickable: Boolean,
        val bounds: IntArray,
    )

    private var lastNodes: List<Node> = emptyList()

    private val str = { JSONObject().put("type", "string") }
    private val int = { JSONObject().put("type", "integer") }

    val specs: List<ToolSpec> = listOf(
        spec(
            name = "screen_dump",
            description = "读取当前屏幕的元素树：返回带 [eN] 编号的可见元素、文字和中心坐标。" +
                "每次操作后界面可能变化，编号会失效，需要重新调用。",
            inputSchema = obj(),
        ),
        spec(
            name = "screen_shot",
            description = "截一张当前屏幕的图给你自己看，适合元素树读不出来或自定义绘制的界面。",
            inputSchema = obj(),
        ),
        spec(
            name = "screen_tap",
            description = "点击屏幕。优先传 index（screen_dump 的编号），也可以直接传 x、y。",
            inputSchema = obj(
                "index" to int().put("description", "元素编号，例如 3"),
                "x" to int(),
                "y" to int(),
            ),
        ),
        spec(
            name = "screen_swipe",
            description = "滑动屏幕：滚动列表、翻页、下拉刷新。从下往上滑 = 往下翻。",
            inputSchema = obj(
                "x1" to int(), "y1" to int(), "x2" to int(), "y2" to int(),
                "duration_ms" to int().put("description", "默认 300"),
            ),
            required = listOf("x1", "y1", "x2", "y2"),
        ),
        spec(
            name = "screen_text",
            description = "往当前聚焦的输入框输入文字（中文、英文、emoji 都行）。先点一下输入框再调用。",
            inputSchema = obj("text" to str()),
            required = listOf("text"),
        ),
        spec(
            name = "app_launch",
            description = "按包名启动 App。不知道包名时先用 app_list 查。",
            inputSchema = obj("package" to str()),
            required = listOf("package"),
        ),
        spec(
            name = "app_list",
            description = "列出手机上已安装的第三方 App（名称 + 包名），用于找包名。",
            inputSchema = obj(),
        ),
        spec(
            name = "device_info",
            description = "查看设备状态：电量/充电、屏幕状态、当前前台 App、存储空间、网络。",
            inputSchema = obj(),
        ),
        spec(
            name = "device_key",
            description = "按一个系统按键。可用：back、home、recents、enter、delete、power、" +
                "volume_up、volume_down、media_play_pause、media_next、media_prev。",
            inputSchema = obj("key" to str()),
            required = listOf("key"),
        ),
        spec(
            name = "device_settings",
            description = "读写系统设置。action=get 读取；action=put 修改（修改会让用户确认）。" +
                "namespace 取 system / secure / global。",
            inputSchema = obj(
                "action" to str().put("description", "get 或 put"),
                "namespace" to str(),
                "key" to str(),
                "value" to str(),
            ),
            required = listOf("action", "namespace", "key"),
        ),
        spec(
            name = "device_clipboard",
            description = "读写剪贴板。action=get 读当前内容，action=set 写入（需要 text）。",
            inputSchema = obj("action" to str(), "text" to str()),
            required = listOf("action"),
        ),
        spec(
            name = "device_files",
            description = "以 root 权限看文件。action=list 列目录，action=read 读文本文件（最多 20KB）。",
            inputSchema = obj(
                "action" to str(),
                "path" to str().put("description", "例如 /sdcard/Download"),
            ),
            required = listOf("action", "path"),
        ),
        spec(
            name = "open_url",
            description = "用系统默认方式打开一个链接或深链，例如 https://… 或 weixin://…。",
            inputSchema = obj("url" to str()),
            required = listOf("url"),
        ),
        spec(
            name = "device_shell",
            description = "以 root 权限执行一条 shell 命令。用于上面工具覆盖不到的场景。每条命令都会先请用户确认。",
            inputSchema = obj("command" to str()),
            required = listOf("command"),
        ),
    )

    fun requiresApproval(name: String, input: JSONObject): Boolean = when (name) {
        "device_shell" -> true
        "device_settings" -> input.optString("action") == "put"
        "device_clipboard" -> input.optString("action") == "get"
        else -> false
    }

    fun execute(name: String, input: JSONObject): ToolOutput {
        if (name != "device_clipboard" &&
            MmxA11yService.instance == null &&
            !ShellGateway.rootGranted()
        ) {
            return ToolOutput("需要无障碍权限：请在设置里启用无障碍服务，或授权 root。")
        }
        return executeInner(name, input)
    }

    private fun executeInner(name: String, input: JSONObject): ToolOutput = when (name) {
        "screen_dump" -> dumpScreen()
        "screen_shot" -> screenshot()
        "screen_tap" -> tap(input)
        "screen_swipe" -> swipe(input)
        "screen_text" -> typeText(input.optString("text"))
        "app_launch" -> launch(input.optString("package"))
        "app_list" -> listApps()
        "device_info" -> deviceInfo()
        "device_key" -> pressKey(input.optString("key"))
        "device_settings" -> handleSettings(input)
        "device_clipboard" -> handleClipboard(input)
        "device_files" -> handleFiles(input)
        "open_url" -> openUrl(input.optString("url"))
        "device_shell" -> shell(input.optString("command"))
        else -> ToolOutput("未知工具: $name")
    }


    /** POSIX 单引号安全引用。 */
    private fun shq(value: String): String {
        val q = "'"
        return q + value.replace(q, q + "\\" + q + q) + q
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

    // ------------------------------------------------------------- screen

    private fun dumpScreen(): ToolOutput {
        MmxA11yService.instance?.let { service ->
            val elements = service.dump()
            if (elements.isNotEmpty()) {
                val body = elements.joinToString("\n") { e ->
                    val flags = buildString {
                        if (e.clickable) append(" (可点击)")
                        if (e.editable) append(" (可输入)")
                        if (e.scrollable) append(" (可滚动)")
                    }
                    "[e${e.index}] ${e.text.ifBlank { e.className }}$flags @${e.centerX},${e.centerY}"
                }
                return ToolOutput("无障碍树，共 ${elements.size} 个元素：\n$body")
            }
        }
        ShellGateway.exec("uiautomator dump /data/local/tmp/mmx_ui.xml 2>&1", 20000)
        val read = ShellGateway.exec("cat /data/local/tmp/mmx_ui.xml", 8000)
        if (!read.output.contains("<hierarchy")) {
            return ToolOutput("读屏失败：${read.joined(600)}")
        }
        val size = ShellGateway.exec("wm size", 5000).output.trim()
        parseNodes(read.output)
        if (lastNodes.isEmpty()) {
            return ToolOutput("$size\n当前界面没有可识别的元素，可以试试 screen_shot。")
        }
        val body = lastNodes.joinToString("\n") { node ->
            val flags = if (node.clickable) " (可点击)" else ""
            "[e${node.index}] ${node.label}$flags @${node.bounds[0]},${node.bounds[1]}"
        }
        return ToolOutput("$size\n共 ${lastNodes.size} 个元素：\n$body")
    }

    private fun screenshot(): ToolOutput {
        val path = "/data/local/tmp/mmx_shot.png"
        val shot = ShellGateway.exec("screencap -p $path && echo OK", 15000)
        if (!shot.output.contains("OK")) return ToolOutput("截图失败：${shot.joined(400)}")
        val bitmap = loadScaled(path, 720) ?: return ToolOutput("截图解码失败")
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 72, stream)
        val base64 = Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
        return ToolOutput(
            "截图 ${bitmap.width}x${bitmap.height}（已缩放）",
            imageBase64 = base64,
            imageMediaType = "image/jpeg"
        )
    }

    private fun tap(input: JSONObject): ToolOutput {
        if (input.has("index")) {
            MmxA11yService.instance?.let { service ->
                if (service.click(input.optInt("index"))) {
                    return ToolOutput("已点击 e${input.optInt("index")}（无障碍节点）")
                }
            }
            val index = input.optInt("index")
            val node = lastNodes.firstOrNull { it.index == index }
                ?: return ToolOutput("编号 e$index 不存在，请重新调用 screen_dump")
            val result = ShellGateway.exec("input tap ${node.bounds[0]} ${node.bounds[1]}")
            return ToolOutput(
                if (result.ok) "已点击 e$index「${node.label}」" else "点击失败：${result.joined(300)}"
            )
        }
        val x = input.optInt("x", -1)
        val y = input.optInt("y", -1)
        if (x < 0 || y < 0) return ToolOutput("需要 index，或者 x 和 y")
        val result = ShellGateway.exec("input tap $x $y")
        return ToolOutput(if (result.ok) "已点击 ($x, $y)" else "点击失败：${result.joined(300)}")
    }

    private fun swipe(input: JSONObject): ToolOutput {
        val x1 = input.optInt("x1")
        val y1 = input.optInt("y1")
        val x2 = input.optInt("x2")
        val y2 = input.optInt("y2")
        val duration = input.optInt("duration_ms", 300)
        MmxA11yService.instance?.let { service ->
            if (service.swipe(x1.toFloat(), y1.toFloat(), x2.toFloat(), y2.toFloat(), duration.toLong())) {
                return ToolOutput("已滑动（无障碍手势）($x1,$y1) → ($x2,$y2)")
            }
        }
        val result = ShellGateway.exec("input swipe $x1 $y1 $x2 $y2 $duration")
        return ToolOutput(if (result.ok) "已滑动 ($x1,$y1) → ($x2,$y2)" else "滑动失败：${result.joined(300)}")
    }

    // --------------------------------------------------------------- text

    private fun typeText(text: String): ToolOutput {
        if (text.isBlank()) return ToolOutput("没有要输入的文字")

        MmxA11yService.instance?.let { service ->
            if (service.setTextOnFocused(text)) {
                return ToolOutput("已输入（无障碍直写）：$text")
            }
        }

        if (text.all { it.code in 32..126 }) {
            val escaped = text.replace("\\", "\\\\").replace("'", "'\\''").replace(" ", "%s")
            val result = ShellGateway.exec("input text '$escaped'", 8000)
            if (result.ok) return ToolOutput("已输入：$text")
        }

        typeViaIme(text)?.let { return it }

        return pasteViaClipboard(text)
    }

    /** Switches to our IME, commits the text, then switches the IME back. */
    private fun typeViaIme(text: String): ToolOutput? {
        if (MmxImeService.commit(text)) {
            return ToolOutput("已输入（IME 通道）：$text")
        }

        val previous = ShellGateway.exec("settings get secure default_input_method", 5000)
            .output.trim().ifBlank { "" }
        ShellGateway.exec("ime enable ${MmxImeService.IME_ID}", 8000)
        ShellGateway.exec("ime set ${MmxImeService.IME_ID}", 8000)

        var connected = false
        repeat(25) {
            if (MmxImeService.isConnected()) {
                connected = true
                return@repeat
            }
            Thread.sleep(120)
        }
        if (!connected) {
            if (previous.isNotBlank() && previous != MmxImeService.IME_ID) {
                ShellGateway.exec("ime set $previous", 8000)
            }
            return null
        }

        val ok = MmxImeService.commit(text)
        if (previous.isNotBlank() && previous != MmxImeService.IME_ID) {
            ShellGateway.exec("ime set $previous", 8000)
        }
        return if (ok) ToolOutput("已输入（IME 通道）：$text") else null
    }

    private fun pasteViaClipboard(text: String): ToolOutput {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("mmx", text))
        }.onFailure { return ToolOutput("输入失败，写入剪贴板也失败：${it.message}") }
        val result = ShellGateway.exec("input keyevent 279")
        return ToolOutput(
            if (result.ok) "已通过剪贴板粘贴：$text" else "粘贴失败：${result.joined(300)}"
        )
    }

    // ---------------------------------------------------------------- apps

    private fun launch(pkg: String): ToolOutput {
        if (!pkgRegex.matches(pkg)) return ToolOutput("包名不合法：$pkg")
        val result = ShellGateway.exec(
            "monkey -p ${shq(pkg)} -c android.intent.category.LAUNCHER 1 2>&1",
            20000
        )
        val ok = result.output.contains("Events injected: 1") || result.output.contains(":Sending")
        return ToolOutput(if (ok) "已启动 $pkg" else "启动失败：${result.joined(400)}")
    }

    private fun listApps(): ToolOutput {
        val packages = ShellGateway.exec("pm list packages -3", 15000).output
            .lineSequence()
            .mapNotNull { it.removePrefix("package:").trim().takeIf { p -> p.isNotBlank() } }
            .toList()
        if (packages.isEmpty()) return ToolOutput("没读到已安装应用列表")
        val pm = context.packageManager
        val lines = packages.mapNotNull { pkg ->
            val label = runCatching {
                pm.getApplicationInfo(pkg, 0).loadLabel(pm).toString()
            }.getOrDefault(pkg)
            "$label — $pkg"
        }.sorted()
        return ToolOutput("已安装第三方 App ${lines.size} 个：\n" + lines.joinToString("\n"))
    }

    // -------------------------------------------------------------- device

    private fun deviceInfo(): ToolOutput {
        val battery = ShellGateway.exec("dumpsys battery | grep -E 'level|status|temperature'", 8000).output
        val power = ShellGateway.exec("dumpsys power | grep -E 'mWakefulness='", 8000).output
        val focus = ShellGateway.exec("dumpsys window | grep mCurrentFocus", 8000).output
        val storage = ShellGateway.exec("df -h /sdcard | tail -1", 8000).output
        val net = ShellGateway.exec("dumpsys connectivity | grep -E 'Active default network|NetworkAgentInfo' | head -3", 8000).output
        return ToolOutput(
            buildString {
                appendLine("电量：${battery.trim()}")
                appendLine("屏幕：${power.trim()}")
                appendLine("前台：${focus.trim()}")
                appendLine("存储：${storage.trim()}")
                append("网络：${net.trim()}")
            }.trim()
        )
    }

    private fun pressKey(key: String): ToolOutput {
        val code = KEYCODES[key.lowercase()]
            ?: return ToolOutput("不认识的按键：$key。可用：${KEYCODES.keys.joinToString(", ")}")
        val result = ShellGateway.exec("input keyevent $code")
        return ToolOutput(if (result.ok) "已按下 $key" else "按键失败：${result.joined(300)}")
    }

    private fun handleSettings(input: JSONObject): ToolOutput {
        val action = input.optString("action")
        val namespace = input.optString("namespace", "system")
        if (namespace !in allowedNamespaces) return ToolOutput("namespace 只能是 system / secure / global")
        val key = input.optString("key")
        if (key.isBlank()) return ToolOutput("缺少 key")
        if (!keyRegex.matches(key)) return ToolOutput("key 不合法：$key")
        return when (action) {
            "get" -> {
                val result = ShellGateway.exec("settings get $namespace $key", 8000)
                ToolOutput("$namespace/$key = ${result.output.trim().ifBlank { "(空)" }}")
            }

            "put" -> {
                val value = input.optString("value")
                val result = ShellGateway.exec("settings put $namespace $key '$value'", 8000)
                ToolOutput(if (result.ok) "已设置 $namespace/$key = $value" else "设置失败：${result.joined(300)}")
            }

            else -> ToolOutput("action 只能是 get 或 put")
        }
    }

    private fun handleClipboard(input: JSONObject): ToolOutput {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return when (input.optString("action")) {
            "get" -> {
                val clip = runCatching { cm.primaryClip }.getOrNull()
                val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                ToolOutput(if (text.isNullOrBlank()) "剪贴板是空的（或没有读取权限）" else "剪贴板内容：\n$text")
            }

            "set" -> {
                val text = input.optString("text")
                if (text.isBlank()) return ToolOutput("缺少 text")
                runCatching { cm.setPrimaryClip(ClipData.newPlainText("mmx", text)) }
                    .getOrElse { return ToolOutput("写入剪贴板失败：${it.message}") }
                ToolOutput("已写入剪贴板")
            }

            else -> ToolOutput("action 只能是 get 或 set")
        }
    }

    private fun handleFiles(input: JSONObject): ToolOutput {
        val path = input.optString("path")
        if (path.isBlank()) return ToolOutput("缺少 path")
        if (path.contains("..")) return ToolOutput("路径里不允许 ..")
        if (allowedFileRoots.none { path.startsWith(it) }) {
            return ToolOutput("只能访问 /sdcard、/data/local/tmp 或应用自己的目录")
        }
        return when (input.optString("action")) {
            "list" -> {
                val result = ShellGateway.exec("ls -la '$path' 2>&1 | head -80", 10000)
                ToolOutput(result.joined(4000))
            }

            "read" -> {
                val result = ShellGateway.exec("head -c 20000 '$path' 2>&1", 12000)
                ToolOutput(result.joined(8000))
            }

            else -> ToolOutput("action 只能是 list 或 read")
        }
    }

    private fun openUrl(url: String): ToolOutput {
        if (url.isBlank()) return ToolOutput("缺少 url")
        if (allowedUrlSchemes.none { url.startsWith(it, ignoreCase = true) }) {
            return ToolOutput("不支持的链接协议")
        }
        val result = ShellGateway.exec("am start -a android.intent.action.VIEW -d '$url' 2>&1", 15000)
        return ToolOutput(if (result.ok) "已打开 $url" else "打开失败：${result.joined(400)}")
    }

    private fun shell(command: String): ToolOutput {
        if (command.isBlank()) return ToolOutput("缺少命令")
        val result = ShellGateway.exec(command, 25000)
        return ToolOutput("exit=${result.code}\n${result.joined(6000)}")
    }

    // ------------------------------------------------------------- helpers

    private fun obj(vararg pairs: Pair<String, JSONObject>): JSONObject {
        val props = JSONObject()
        pairs.forEach { (k, v) -> props.put(k, v) }
        return JSONObject()
            .put("type", "object")
            .put("properties", props)
            .put("required", JSONArray())
    }

    private fun obj(): JSONObject = JSONObject()
        .put("type", "object")
        .put("properties", JSONObject())
        .put("required", JSONArray())

    private fun spec(
        name: String,
        description: String,
        inputSchema: JSONObject,
        required: List<String> = emptyList(),
    ): ToolSpec {
        if (required.isNotEmpty()) {
            inputSchema.put("required", JSONArray(required))
        }
        return ToolSpec(name, description, inputSchema)
    }

    private fun parseNodes(xml: String) {
        val nodes = mutableListOf<Node>()
        val nodeRegex = Regex("<node[^>]*>")
        val attrRegex = Regex("([a-zA-Z:_-]+)=\"([^\"]*)\"")
        var index = 0

        nodeRegex.findAll(xml).forEach { match ->
            val attrs = attrRegex.findAll(match.value).associate { it.groupValues[1] to it.groupValues[2] }
            val text = attrs["text"].orEmpty()
            val desc = attrs["content-desc"].orEmpty()
            val label = text.ifBlank { desc }
            val clickable = attrs["clickable"] == "true"
            if (label.isBlank() && !clickable) return@forEach
            if (label.isBlank() && clickable && attrs["class"].orEmpty().contains("Layout")) return@forEach
            val numbers = Regex("-?\\d+").findAll(attrs["bounds"].orEmpty()).map { it.value.toInt() }.toList()
            if (numbers.size < 4) return@forEach
            index++
            nodes.add(
                Node(
                    index = index,
                    label = label.ifBlank { "(可点击区域)" }.take(60),
                    clickable = clickable,
                    bounds = intArrayOf(
                        (numbers[0] + numbers[2]) / 2,
                        (numbers[1] + numbers[3]) / 2,
                        numbers[0], numbers[1], numbers[2], numbers[3]
                    )
                )
            )
        }
        lastNodes = nodes.take(140)
    }

    private fun loadScaled(path: String, maxWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = BitmapFactory.decodeFile(path, options) ?: return null
        val scale = maxWidth.toFloat() / bitmap.width
        return if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, maxWidth, (bitmap.height * scale).toInt(), true)
        } else {
            bitmap
        }
    }

    fun clearScreenCache() {
        lastNodes = emptyList()
    }

    companion object {
        private val KEYCODES = mapOf(
            "back" to 4,
            "home" to 3,
            "recents" to 187,
            "enter" to 66,
            "delete" to 67,
            "power" to 26,
            "volume_up" to 24,
            "volume_down" to 25,
            "media_play_pause" to 85,
            "media_next" to 87,
            "media_prev" to 88,
        )
    }
}
