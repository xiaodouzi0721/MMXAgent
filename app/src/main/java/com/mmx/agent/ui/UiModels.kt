package com.mmx.agent.ui

import androidx.compose.runtime.Immutable

enum class Role { User, Assistant }

@Immutable
data class UiToolCall(
    val id: String,
    val name: String,
    val args: String,
    val result: String? = null,
    val running: Boolean = true,
    val isError: Boolean = false
)

@Immutable
data class UiMessage(
    val id: Long,
    val role: Role,
    val text: String = "",
    val thinking: String = "",
    val toolCalls: List<UiToolCall> = emptyList(),
    val streaming: Boolean = false,
    val error: String? = null,
    val ts: Long = System.currentTimeMillis(),
    val imageCount: Int = 0
)
