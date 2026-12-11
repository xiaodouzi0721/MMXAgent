package com.mmx.agent.core

import org.json.JSONArray
import org.json.JSONObject

sealed class Block {
    data class Text(val text: String) : Block()

    data class Thinking(val thinking: String) : Block()

    data class ToolUse(
        val id: String,
        val name: String,
        val inputJson: String,
    ) : Block()

    data class ToolResult(
        val toolUseId: String,
        val text: String,
        val isError: Boolean = false,
        val imageBase64: String? = null,
        val imageMediaType: String = "image/png",
    ) : Block()

    data class Image(
        val mediaType: String,
        val base64: String,
    ) : Block()

    fun toJson(): JSONObject = when (this) {
        is Text -> JSONObject().put("type", "text").put("text", text)

        is Thinking -> JSONObject().put("type", "thinking").put("thinking", thinking)

        is ToolUse -> JSONObject()
            .put("type", "tool_use")
            .put("id", id)
            .put("name", name)
            .put("input", runCatching { JSONObject(inputJson) }.getOrElse { JSONObject() })

        is ToolResult -> {
            val content = JSONArray()
            if (text.isNotBlank()) {
                content.put(JSONObject().put("type", "text").put("text", text))
            }
            if (imageBase64 != null) {
                content.put(
                    JSONObject()
                        .put("type", "image")
                        .put("source", JSONObject()
                            .put("type", "base64")
                            .put("media_type", imageMediaType)
                            .put("data", imageBase64))
                )
            }
            JSONObject()
                .put("type", "tool_result")
                .put("tool_use_id", toolUseId)
                .put("content", content)
                .put("is_error", isError)
        }

        is Image -> JSONObject()
            .put("type", "image")
            .put("source", JSONObject()
                .put("type", "base64")
                .put("media_type", mediaType)
                .put("data", base64))
    }
}

data class ChatMsg(
    val role: String,
    val blocks: MutableList<Block>,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("role", role)
        .put("content", JSONArray().also { arr -> blocks.forEach { arr.put(it.toJson()) } })
}

data class ToolSpec(
    val name: String,
    val description: String,
    val inputSchema: JSONObject,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("name", name)
        .put("description", description)
        .put("input_schema", inputSchema)
}

data class ToolOutput(
    val text: String,
    val imageBase64: String? = null,
    val imageMediaType: String = "image/png",
)
