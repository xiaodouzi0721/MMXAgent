package com.mmx.agent.capability

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.mmx.agent.core.ToolOutput
import com.mmx.agent.core.ToolSpec
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Device tools exposed to the model. Everything runs through [ShellGateway],
 * i.e. a root shell on this device.
 */
class DeviceTools(private val context: Context) {

    private data class Node(
        val index: Int,
        val label: String,
        val clickable: Boolean,
        val bounds: IntArray,
    )

    private var lastNodes: List<Node> = emptyList()

    private val jsonStr = { JSONObject().put("type", "string") }

    val specs: List<ToolSpec> = listOf(
        ToolSpec(
            name = "screen_dump",
            description = "读取当前屏幕的界面元素树，返回带 [eN] 编号的可见元素、文字和中心坐标。" +
                "每次操作后界面可能变化，编号会失效，需要重新调用本工具。",
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject())
                .put("required", org.json.JSONArray())
        ),
        ToolSpec(
            name = "screen_shot",
            description = "截取当前屏幕图片给你自己看（用于界面元素树读不出来、或被自定义绘制的界面）。",
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject())
                .put("required", org.json.JSONArray())
        ),
        ToolSpec(
            name = "screen_tap",
            description = "点击屏幕。优先传 index（来自 screen_dump 的编号），也可以直接传 x、y 坐标。",
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject()
                    .put("index", JSONObject().put("type", "integer").put("description", "screen_dump 返回的元素编号，例如 3"))
                    .put("x", JSONObject().put("type", "integer"))
                    .put("y", JSONObject().put("type", "integer")))
                .put("required", org.json.JSONArray())
        ),
        ToolSpec(
            name = "screen_swipe",
            description = "滑动屏幕，用于滚动列表、切换页面。",
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject()
                    .put("x1", JSONObject().put("type", "integer"))
                    .put("y1", JSONObject().put("type", "integer"))
                    .put("x2", JSONObject().put("type", "integer"))
                    .put("y2", JSONObject().put("type", "integer"))
                    .put("duration_ms", JSONObject().put("type", "integer").put("description", "默认 300")))
                .put("required", org.json.JSONArray().put("x1").put("y1").put("x2").put("y2"))
        ),
        ToolSpec(
            name = "screen_text",
            description = "向当前聚焦的输入框输入文字（中文、英文、表情都支持）。使用前先点击输入框让它获得焦点。",
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject().put("text", jsonStr()))
                .put("required", org.json.JSONArray().put("text"))
        ),
        ToolSpec(
            name = "app_launch",
            description = "通过包名启动一个 App。",
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject().put("package", jsonStr()))
                .put("required", org.json.JSONArray().put("package"))
        ),
        ToolSpec(
            name = "device_shell",
            description = "以 root 权限执行一条 shell 命令，用于读文件、改系统设置、查看状态等。" +
                "高风险：每条命令都会先请用户确认。",
            inputSchema = JSONObject()
                .put("type", "object")
                .put("properties", JSONObject().put("command", jsonStr()))
                .put("required", org.json.JSONArray().put("command"))
        ),
    )

    /** Tools that must be confirmed by the user before running. */
    fun requiresApproval(name: String): Boolean = name == "device_shell"

    fun execute(name: String, input: JSONObject): ToolOutput = when (name) {
        "screen_dump" -> dumpScreen()
        "screen_shot" -> screenshot()
        "screen_tap" -> tap(input)
        "screen_swipe" -> swipe(input)
        "screen_text" -> typeText(input.optString("text"))
        "app_launch" -> launch(input.optString("package"))
        "device_shell" -> shell(input.optString("command"))
        else -> ToolOutput("未知工具: $name")
    }

    // ---------------------------------------------------------------- tools

    private fun dumpScreen(): ToolOutput {
        ShellGateway.exec("uiautomator dump /data/local/tmp/mmx_ui.xml 2>&1", 20000)
        val read = ShellGateway.exec("cat /data/local/tmp/mmx_ui.xml", 8000)
        val xml = read.output
        if (!xml.contains("<hierarchy")) {
            return ToolOutput("读屏失败：${read.joined(600)}")
        }
        val size = ShellGateway.exec("wm size", 5000).output.trim()
        parseNodes(xml)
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
            "截图 ${bitmap.width}x${bitmap.height}（已缩放，便于节省 token）",
            imageBase64 = base64,
            imageMediaType = "image/jpeg"
        )
    }

    private fun tap(input: JSONObject): ToolOutput {
        if (input.has("index")) {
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
        val x1 = input.optInt("x1"); val y1 = input.optInt("y1")
        val x2 = input.optInt("x2"); val y2 = input.optInt("y2")
        val duration = input.optInt("duration_ms", 300)
        val result = ShellGateway.exec("input swipe $x1 $y1 $x2 $y2 $duration")
        return ToolOutput(if (result.ok) "已滑动 ($x1,$y1) → ($x2,$y2)" else "滑动失败：${result.joined(300)}")
    }

    private fun typeText(text: String): ToolOutput {
        if (text.isBlank()) return ToolOutput("没有要输入的文字")
        val ascii = text.all { it.code in 32..126 }
        if (ascii) {
            val escaped = text.replace("\\", "\\\\").replace("'", "'\\''").replace(" ", "%s")
            val result = ShellGateway.exec("input text '$escaped'")
            return ToolOutput(if (result.ok) "已输入：$text" else "输入失败：${result.joined(300)}")
        }
        // Non-ASCII: hand the text to the system clipboard, then paste.
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("mmx", text))
        }.onFailure { return ToolOutput("写入剪贴板失败：${it.message}") }
        val result = ShellGateway.exec("input keyevent 279")
        return ToolOutput(
            if (result.ok) "已通过剪贴板粘贴：$text" else "粘贴失败：${result.joined(300)}"
        )
    }

    private fun launch(pkg: String): ToolOutput {
        if (pkg.isBlank()) return ToolOutput("缺少包名")
        val result = ShellGateway.exec(
            "monkey -p $pkg -c android.intent.category.LAUNCHER 1 2>&1",
            20000
        )
        val ok = result.output.contains("Events injected: 1") || result.output.contains(":Sending")
        return ToolOutput(
            if (ok) "已启动 $pkg" else "启动失败：${result.joined(400)}"
        )
    }

    private fun shell(command: String): ToolOutput {
        if (command.isBlank()) return ToolOutput("缺少命令")
        val result = ShellGateway.exec(command, 25000)
        return ToolOutput("exit=${result.code}\n${result.joined(6000)}")
    }

    // --------------------------------------------------------------- helpers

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
            val bounds = attrs["bounds"].orEmpty()
            if (label.isBlank() && !clickable) return@forEach
            if (label.isBlank() && clickable && attrs["class"].orEmpty().contains("Layout")) {
                // bare clickable containers carry no information for the model
                return@forEach
            }
            val numbers = Regex("-?\\d+").findAll(bounds).map { it.value.toInt() }.toList()
            if (numbers.size < 4) return@forEach
            val centerX = (numbers[0] + numbers[2]) / 2
            val centerY = (numbers[1] + numbers[3]) / 2
            index++
            nodes.add(
                Node(
                    index = index,
                    label = label.ifBlank { "(可点击区域)" }.take(60),
                    clickable = clickable,
                    bounds = intArrayOf(centerX, centerY, numbers[0], numbers[1], numbers[2], numbers[3])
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
}
