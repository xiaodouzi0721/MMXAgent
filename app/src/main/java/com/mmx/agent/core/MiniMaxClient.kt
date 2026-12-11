package com.mmx.agent.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Minimal Anthropic-messages compatible client for MiniMax (M4 / M3.1-Flash).
 *
 * - The full assistant turn (thinking + text + tool_use) is echoed back into
 *   history, as MiniMax requires for a continuous reasoning chain.
 * - SSE is parsed by hand to avoid an extra dependency.
 * - Usage (prompt / completion tokens) is reported through [Callbacks.onUsage].
 */
class MiniMaxClient(
    private val baseUrl: () -> String,
    private val apiKey: () -> String,
    private val model: () -> String,
    private val maxTokens: () -> Int = { 8192 },
    private val thinkingBudget: () -> Int = { 0 },
) {
    private val ipv4First = object : okhttp3.Dns {
        override fun lookup(hostname: String): List<java.net.InetAddress> {
            val all = okhttp3.Dns.SYSTEM.lookup(hostname)
            val v4 = all.filter { it is java.net.Inet4Address }
            return if (v4.isNotEmpty()) v4 else all
        }
    }

    private val http = OkHttpClient.Builder()
        .dns(ipv4First)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(180, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    data class Callbacks(
        val onThinking: (String) -> Unit = {},
        val onText: (String) -> Unit = {},
        val onToolUse: (Block.ToolUse) -> Unit = {},
        val onUsage: (input: Int, output: Int) -> Unit = { _, _ -> },
    )

    /** Streams one assistant turn; returns the stop reason (or null). */
    suspend fun stream(
        messages: List<ChatMsg>,
        system: String,
        tools: List<ToolSpec>,
        callbacks: Callbacks,
    ): String? = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (key.isBlank()) throw IOException("缺少 API Key")

        val body = JSONObject().apply {
            put("model", model())
            put("max_tokens", maxTokens())
            put("stream", true)
            if (system.isNotBlank()) put("system", system)
            put("messages", JSONArray().also { arr -> messages.forEach { arr.put(it.toJson()) } })
            val budget = thinkingBudget()
            if (budget > 0) {
                put("thinking", JSONObject().put("type", "enabled").put("budget_tokens", budget))
            }

            if (tools.isNotEmpty()) {
                put("tools", JSONArray().also { arr -> tools.forEach { arr.put(it.toJson()) } })
            }
        }

        val url = baseUrl().trimEnd('/') + "/v1/messages"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-api-key", key)
            .addHeader("authorization", "Bearer $key")
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
            .post(body.toString().toRequestBody(jsonMedia))
            .build()

        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val raw = runCatching { response.body.string() }.getOrNull().orEmpty()
                val parsed = runCatching {
                    val json = JSONObject(raw)
                    val err = json.optJSONObject("error")
                    err?.optJSONObject("error")?.optString("message")
                        ?: err?.optString("message")
                        ?: json.optString("message")
                }.getOrNull().orEmpty()
                val detail = parsed.ifBlank { raw.take(300) }
                throw IOException("HTTP ${response.code}: $detail")
            }
            val source = response.body.source()
            val blocks = HashMap<Int, JSONObject>()
            val accumulated = HashMap<Int, StringBuilder>()
            var stopReason: String? = null

            while (true) {
                val line = source.readUtf8Line() ?: break
                if (line.isBlank() || !line.startsWith("data:")) continue
                val payload = line.removePrefix("data:").trim()
                if (payload.isEmpty() || payload == "[DONE]") continue

                val event = runCatching { JSONObject(payload) }.getOrNull() ?: continue
                when (event.optString("type")) {
                    "message_start" -> {
                        val usage = event.optJSONObject("message")?.optJSONObject("usage")
                        if (usage != null) {
                            callbacks.onUsage(usage.optInt("input_tokens"), 0)
                        }
                    }

                    "content_block_start" -> {
                        val index = event.optInt("index", 0)
                        val block = event.optJSONObject("content_block") ?: continue
                        blocks[index] = JSONObject(block.toString())
                        accumulated[index] = StringBuilder(
                            when (block.optString("type")) {
                                "text" -> block.optString("text")
                                "thinking" -> block.optString("thinking")
                                else -> ""
                            }
                        )
                    }

                    "content_block_delta" -> {
                        val index = event.optInt("index", 0)
                        val delta = event.optJSONObject("delta") ?: continue
                        val sb = accumulated.getOrPut(index) { StringBuilder() }
                        when (delta.optString("type")) {
                            "text_delta" -> {
                                val piece = delta.optString("text")
                                sb.append(piece)
                                callbacks.onText(piece)
                            }

                            "thinking_delta" -> {
                                val piece = delta.optString("thinking")
                                sb.append(piece)
                                callbacks.onThinking(piece)
                            }

                            "input_json_delta" -> sb.append(delta.optString("partial_json"))
                            else -> Unit
                        }
                    }

                    "content_block_stop" -> {
                        val index = event.optInt("index", 0)
                        val block = blocks[index]
                        val full = accumulated[index]?.toString().orEmpty()
                        if (block?.optString("type") == "tool_use") {
                            callbacks.onToolUse(
                                Block.ToolUse(
                                    id = block.optString("id"),
                                    name = block.optString("name"),
                                    inputJson = full.ifBlank { "{}" }
                                )
                            )
                        }
                    }

                    "message_delta" -> {
                        stopReason = event.optJSONObject("delta")?.optString("stop_reason") ?: stopReason
                        val usage = event.optJSONObject("usage")
                        if (usage != null) callbacks.onUsage(0, usage.optInt("output_tokens"))
                    }

                    "error" -> {
                        val message = event.optJSONObject("error")?.optString("message")
                            ?: event.toString()
                        throw IOException("SSE error: $message")
                    }
                }
            }
            stopReason
        }
    }
}
