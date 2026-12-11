package com.mmx.agent.core

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mmx.agent.capability.DeviceTools
import com.mmx.agent.capability.ShellGateway
import com.mmx.agent.core.a11y.MmxA11yService
import com.mmx.agent.data.AppPrefs
import com.mmx.agent.ui.Role
import com.mmx.agent.ui.UiMessage
import com.mmx.agent.ui.UiToolCall
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class ApprovalRequest(
    val tool: String,
    val args: String,
    val deferred: CompletableDeferred<Boolean>,
)

/**
 * The agent loop plus session state. One user turn = up to [MAX_STEPS]
 * model/tool round-trips. Everything the UI renders lives in [messages].
 */
class AgentRuntime(
    private val context: Context,
    private val prefs: AppPrefs,
    private val sessions: SessionStore,
) {
    val messages = mutableStateListOf<UiMessage>()

    var busy by mutableStateOf(false)
        private set

    var approval by mutableStateOf<ApprovalRequest?>(null)
        private set

    var sessionId by mutableStateOf(sessions.newId())
        private set

    var title by mutableStateOf("新会话")
        private set

    var sessionList by mutableStateOf(sessions.list())
        private set

    var inputTokens by mutableStateOf(0)
        private set

    var outputTokens by mutableStateOf(0)
        private set

    var permissionNeeded by mutableStateOf(false)
        private set

    fun clearPermissionNeeded() {
        permissionNeeded = false
    }

    private val client = MiniMaxClient(
        baseUrl = { prefs.baseUrl },
        apiKey = { prefs.apiKey },
        model = { prefs.model },
        maxTokens = { prefs.maxTokens },
        thinkingBudget = { prefs.thinkingBudget },
    )

    private val tools by lazy { DeviceTools(context.applicationContext) }
    private val history = mutableListOf<ChatMsg>()
    private var job: Job? = null
    private var seq = 1L

    // ------------------------------------------------------------ sessions

    fun newSession() {
        stop()
        persist()
        messages.clear()
        history.clear()
        sessionId = sessions.newId()
        title = "新会话"
        inputTokens = 0
        outputTokens = 0
        sessionList = sessions.list()
    }

    fun openSession(id: String) {
        stop()
        persist()
        messages.clear()
        history.clear()
        sessionId = id
        title = sessions.title(id)
        val loaded = sessions.load(id)
        messages.addAll(loaded)
        seq = (loaded.maxOfOrNull { it.id } ?: 0L) + 1
        // rebuild a text-only history so the model still has the conversation
        loaded.forEach { m ->
            when (m.role) {
                Role.User -> history.add(ChatMsg("user", mutableListOf(Block.Text(m.text))))
                Role.Assistant -> if (m.text.isNotBlank() || m.toolCalls.isNotEmpty()) {
                    val trace = if (m.toolCalls.isEmpty()) "" else
                        "\n\n[上一轮调用过工具：" + m.toolCalls.joinToString("、") { it.name } + "]"
                    history.add(ChatMsg("assistant", mutableListOf(Block.Text(m.text + trace))))
                }
            }
        }
        sessionList = sessions.list()
    }

    fun renameSession(id: String, newTitle: String) {
        val trimmed = newTitle.trim().take(40)
        if (trimmed.isBlank()) return
        sessions.rename(id, trimmed)
        if (id == sessionId) title = trimmed
        sessionList = sessions.list()
    }

    fun deleteSession(id: String) {
        sessions.delete(id)
        sessionList = sessions.list()
        if (id == sessionId) {
            messages.clear()
            history.clear()
            sessionId = sessions.newId()
            title = "新会话"
        }
    }

    private val ioScope = CoroutineScope(Dispatchers.IO)

    /** 写盘放后台线程，避免主线程 IO 掉帧。 */
    fun persist() {
        if (messages.isEmpty()) return
        ioScope.launch { runCatching { persistNow() } }
    }

    private fun persistNow() {
        if (messages.isEmpty()) return
        val messageTitle = if (title == "新会话") {
            messages.firstOrNull { it.role == Role.User }?.text?.take(16) ?: "新会话"
        } else {
            title
        }
        if (title == "新会话") title = messageTitle
        sessions.save(sessionId, messageTitle, messages)
        sessionList = sessions.list()
    }

    fun renameTitle(text: String) {
        title = if (text.length > 16) text.take(16) else text
    }

    // -------------------------------------------------------------- engine

    fun shellReady(): Boolean = ShellGateway.rootGranted()

    fun requestShellPermission(): Boolean = ShellGateway.checkRoot()

    fun stop() {
        job?.cancel()
        job = null
        busy = false
        messages.indices.forEach { i ->
            if (messages[i].streaming) messages[i] = messages[i].copy(streaming = false)
        }
        approval = null
    }

    fun resolveApproval(allow: Boolean) {
        approval?.deferred?.complete(allow)
        approval = null
    }

    fun send(
        scope: CoroutineScope,
        text: String,
        imageBase64: String? = null,
        imageMediaType: String = "image/jpeg",
    ) {
        if (text.isBlank() || busy) return

        if (prefs.apiKey.isBlank()) {
            messages.add(
                UiMessage(
                    id = seq++,
                    role = Role.Assistant,
                    error = "还没有配置 MiniMax API Key，点输入框右侧的模型名可以设置。"
                )
            )
            return
        }

        if (messages.isEmpty()) renameTitle(text)
        messages.add(
            UiMessage(
                id = seq++,
                role = Role.User,
                text = text.ifBlank { "(图片)" },
                imageCount = if (imageBase64 != null) 1 else 0,
            )
        )
        val userBlocks = mutableListOf<Block>()
        if (text.isNotBlank()) userBlocks.add(Block.Text(text))
        if (imageBase64 != null) userBlocks.add(Block.Image(imageMediaType, imageBase64))
        history.add(ChatMsg("user", userBlocks))
        busy = true
        persist()
        AgentService.start(context, "正在处理：${text.take(20)}")

        job = scope.launch {
            runTurn()
        }
    }

    /** 把当前真实能力状态写给模型，避免它以为自己能或不能做某些事。 */
    private fun systemPrompt(): String {
        val a11y = com.mmx.agent.core.a11y.MmxA11yService.isReady()
        val root = ShellGateway.rootGranted()
        return buildString {
            append(SYSTEM_PROMPT)
            appendLine()
            appendLine()
            appendLine("## 当前能力状态（实时）")
            appendLine("- 无障碍读屏/点击/输入：" + if (a11y) "可用" else "不可用（调用会返回提示，请让用户到「权限与能力」里开启）")
            appendLine("- root 命令：" + if (root) "可用" else "不可用（不影响无障碍操作）")
            appendLine("- 你可以调用的工具：" + tools.specs.joinToString("、") { it.name })
            append("你只能通过上面这些工具操作手机；做不到的事直说，不要假装做过。")
        }
    }

    private suspend fun runTurn() {
        val uiId = seq++
        messages.add(UiMessage(id = uiId, role = Role.Assistant, streaming = true))

        var textAll = ""
        var thinkingAll = ""

        try {
            var step = 0
            while (step < MAX_STEPS) {
                step++
                val textSb = StringBuilder()
                val thinkingSb = StringBuilder()
                val toolUses = mutableListOf<Block.ToolUse>()

                client.stream(
                    messages = history,
                    system = systemPrompt(),
                    tools = tools.specs,
                    callbacks = MiniMaxClient.Callbacks(
                        onThinking = { piece ->
                            thinkingSb.append(piece)
                            update(uiId) { it.copy(thinking = thinkingAll + thinkingSb.toString()) }
                        },
                        onText = { piece ->
                            textSb.append(piece)
                            update(uiId) { it.copy(text = textAll + textSb.toString()) }
                        },
                        onToolUse = { toolUses.add(it) },
                        onUsage = { input, output ->
                            if (input > 0) inputTokens += input
                            if (output > 0) outputTokens += output
                        },
                    )
                )

                textAll += textSb.toString()
                thinkingAll += thinkingSb.toString()

                val assistantBlocks = mutableListOf<Block>()
                if (thinkingAll.isNotBlank()) assistantBlocks.add(Block.Thinking(thinkingAll))
                if (textAll.isNotBlank()) assistantBlocks.add(Block.Text(textAll))
                toolUses.forEach { assistantBlocks.add(it) }
                history.add(ChatMsg("assistant", assistantBlocks))

                if (toolUses.isEmpty()) break

                val results = mutableListOf<Block>()
                for (call in toolUses) {
                    val args = prettyArgs(call.inputJson)
                    update(uiId) {
                        it.copy(toolCalls = it.toolCalls + UiToolCall(call.id, call.name, args))
                    }

                    if (tools.requiresApproval(call.name, JSONObject(call.inputJson.ifBlank { "{}" }))) {
                        val approved = awaitApproval(call)
                        if (!approved) {
                            results.add(Block.ToolResult(call.id, "用户拒绝了这次操作", isError = true))
                            markTool(uiId, call.id, "用户拒绝", isError = true)
                            continue
                        }
                    }

                    AgentService.update(context, "执行 ${call.name}")

                    val output = try {
                        withContext(Dispatchers.IO) { tools.execute(call.name, JSONObject(call.inputJson.ifBlank { "{}" })) }
                    } catch (throwable: Throwable) {
                        ToolOutput("工具执行异常：${throwable.message}")
                    }

                    results.add(
                        Block.ToolResult(
                            toolUseId = call.id,
                            text = output.text.take(4000),
                            imageBase64 = output.imageBase64,
                            imageMediaType = output.imageMediaType,
                        )
                    )
                    markTool(uiId, call.id, output.text.take(300), isError = false)
                    if (output.text.contains("需要无障碍权限")) {
                        permissionNeeded = true
                    }
                }

                history.add(ChatMsg("user", results))
                trimHistory()
            }
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) {
                update(uiId) { it.copy(streaming = false) }
                persist()
                return
            }
            messages.add(
                UiMessage(
                    id = seq++,
                    role = Role.Assistant,
                    error = friendlyError(t)
                )
            )
        } finally {
            update(uiId) { it.copy(streaming = false) }
            busy = false
            approval = null
            persist()
            AgentService.update(context, "待命中")
        }
    }

    private suspend fun awaitApproval(call: Block.ToolUse): Boolean {
        if (prefs.autoApprove) return true
        val deferred = CompletableDeferred<Boolean>()
        approval = ApprovalRequest(call.name, prettyArgs(call.inputJson), deferred)
        AgentService.update(context, "等待你确认：${call.name}")
        val allowed = deferred.await()
        approval = null
        return allowed
    }

    private fun update(id: Long, transform: (UiMessage) -> UiMessage) {
        val index = messages.indexOfFirst { it.id == id }
        if (index >= 0) messages[index] = transform(messages[index])
    }

    private fun markTool(messageId: Long, callId: String, result: String, isError: Boolean) {
        update(messageId) { message ->
            message.copy(
                toolCalls = message.toolCalls.map {
                    if (it.id == callId) it.copy(result = result, running = false, isError = isError) else it
                }
            )
        }
    }

    private fun prettyArgs(json: String): String = runCatching {
        JSONObject(json).toString(2)
    }.getOrElse { json }.take(400)

    private fun trimHistory() {
        if (history.size <= MAX_HISTORY) return
        val head = history.first()
        val tail = history.takeLast(MAX_HISTORY - 1)
        history.clear()
        history.add(head)
        history.addAll(tail)
    }

    companion object {
        const val MAX_STEPS = 60
        const val MAX_HISTORY = 40

        val SYSTEM_PROMPT = """
            你是运行在安卓手机上的操作助手「MiniMax Agent」。你能读屏、点击、滑动、输入、启动 App，也能用 root shell 执行命令。

            工作方式：
            1. 先看再动。每次操作前先 screen_dump（或 screen_shot）确认界面，不要凭记忆点击。
            2. 一次只做一个动作，做完看结果再决定下一步。
            3. 点击优先用 screen_dump 返回的 [eN] 编号；界面一变编号就失效，必须重新 dump。
            4. 输入文字用 screen_text，它会自动处理中文和编码。
            5. 滚动列表用 screen_swipe，从下往上滑是往下翻。
            6. 需要读文件、改系统设置、查状态时用 device_shell，但每条命令用户都会确认。

            红线：
            - 涉及支付、转账、登录、验证码、发送消息给他人、删除数据的操作，先停下来说明，等用户明确同意。
            - 不要连续重复同一个失败动作超过两次，换个思路或直接告诉用户卡在哪里。
            - 看不到界面就说看不到，不要编造。

            回答风格：中文，简洁，先给结论。
        """.trimIndent()
    }
}

private fun friendlyError(t: Throwable): String {
    val raw = t.message ?: t.javaClass.simpleName
    return when {
        raw.contains("insufficient balance", true) || raw.contains("402") ->
            "账户余额不足（HTTP 402）。\n\n去 platform.minimaxi.com 充值后重试；也可以在设置里换一个有额度的 Key。"
        raw.contains("rate limit", true) || raw.contains("429") ->
            "请求太频繁或额度受限（429），稍等一会儿再试。"
        raw.contains("timeout", true) || raw.contains("timed out", true) ->
            "连接超时：网络可能是 IPv6 不通，或需要换成国内端点（设置 → 模型服务）。\n\n原始错误：$raw"
        raw.contains("Unable to resolve host", true) ->
            "解析不了域名，检查网络。原始错误：$raw"
        raw.contains("HTTP 401") ->
            "API Key 无效或已过期。原始错误：$raw"
        raw.contains("HTTP 429") ->
            "额度或频率受限，稍后再试。原始错误：$raw"
        else -> raw
    }
}
