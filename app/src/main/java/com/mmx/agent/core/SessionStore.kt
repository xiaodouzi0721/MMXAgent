package com.mmx.agent.core

import android.content.Context
import com.mmx.agent.ui.Role
import com.mmx.agent.ui.UiMessage
import com.mmx.agent.ui.UiToolCall
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Plain-file session storage. One JSON file per conversation under
 * filesDir/sessions. No database, no background work — cheap on a phone.
 */
class SessionStore(context: Context) {

    data class Meta(
        val id: String,
        val title: String,
        val updatedAt: Long,
        val turns: Int,
    )

    private val dir = File(context.filesDir, "sessions").apply { mkdirs() }

    fun list(): List<Meta> = dir.listFiles { f -> f.extension == "json" }
        ?.mapNotNull { readMeta(it) }
        ?.sortedByDescending { it.updatedAt }
        ?: emptyList()

    fun newId(): String = "s" + UUID.randomUUID().toString().take(8)

    fun save(id: String, title: String, messages: List<UiMessage>) {
        if (messages.isEmpty()) return
        val json = JSONObject()
            .put("id", id)
            .put("title", title)
            .put("updatedAt", System.currentTimeMillis())
            .put("turns", messages.count { it.role == Role.User })
            .put("messages", JSONArray().also { arr ->
                messages.forEach { m -> arr.put(messageToJson(m)) }
            })
        runCatching { File(dir, "$id.json").writeText(json.toString()) }
    }

    fun load(id: String): List<UiMessage> {
        val file = File(dir, "$id.json")
        if (!file.exists()) return emptyList()
        return runCatching {
            val json = JSONObject(file.readText())
            val arr = json.optJSONArray("messages") ?: JSONArray()
            (0 until arr.length()).mapNotNull { i -> messageFromJson(arr.optJSONObject(i) ?: return@mapNotNull null) }
        }.getOrElse { emptyList() }
    }

    fun title(id: String): String =
        runCatching { JSONObject(File(dir, "$id.json").readText()).optString("title") }.getOrDefault("新会话")

    fun rename(id: String, title: String) {
        val file = File(dir, "$id.json")
        if (!file.exists()) return
        runCatching {
            val json = JSONObject(file.readText())
            json.put("title", title)
            file.writeText(json.toString())
        }
    }

    fun delete(id: String) {
        runCatching { File(dir, "$id.json").delete() }
    }

    private fun readMeta(file: File): Meta? = runCatching {
        val json = JSONObject(file.readText())
        Meta(
            id = json.optString("id", file.nameWithoutExtension),
            title = json.optString("title", "新会话"),
            updatedAt = json.optLong("updatedAt", file.lastModified()),
            turns = json.optInt("turns", 0),
        )
    }.getOrNull()

    private fun messageToJson(m: UiMessage): JSONObject = JSONObject()
        .put("id", m.id)
        .put("role", if (m.role == Role.User) "user" else "assistant")
        .put("text", m.text)
        .put("thinking", m.thinking)
        .put("error", m.error ?: "")
        .put("toolCalls", JSONArray().also { arr ->
            m.toolCalls.forEach { call ->
                arr.put(
                    JSONObject()
                        .put("id", call.id)
                        .put("name", call.name)
                        .put("args", call.args)
                        .put("result", call.result ?: "")
                        .put("isError", call.isError)
                )
            }
        })

    private fun messageFromJson(json: JSONObject): UiMessage {
        val calls = json.optJSONArray("toolCalls") ?: JSONArray()
        return UiMessage(
            id = json.optLong("id"),
            role = if (json.optString("role") == "user") Role.User else Role.Assistant,
            text = json.optString("text"),
            thinking = json.optString("thinking"),
            error = json.optString("error").ifBlank { null },
            toolCalls = (0 until calls.length()).map { i ->
                val c = calls.optJSONObject(i) ?: JSONObject()
                UiToolCall(
                    id = c.optString("id"),
                    name = c.optString("name"),
                    args = c.optString("args"),
                    result = c.optString("result").ifBlank { null },
                    running = false,
                    isError = c.optBoolean("isError"),
                )
            },
        )
    }
}
