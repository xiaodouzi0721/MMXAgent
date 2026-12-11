#!/usr/bin/env python3
"""历史会话恢复时保留工具调用痕迹，避免模型对上一轮“失忆”。"""
import pathlib

p = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent/core/AgentRuntime.kt")
s = p.read_text(encoding="utf-8")

old = '''                Role.Assistant -> if (m.text.isNotBlank()) {
                    history.add(ChatMsg("assistant", mutableListOf(Block.Text(m.text))))
                }'''

new = '''                Role.Assistant -> if (m.text.isNotBlank() || m.toolCalls.isNotEmpty()) {
                    val trace = if (m.toolCalls.isEmpty()) "" else
                        "\\n\\n[上一轮调用过工具：" + m.toolCalls.joinToString("、") { it.name } + "]"
                    history.add(ChatMsg("assistant", mutableListOf(Block.Text(m.text + trace))))
                }'''

if old in s:
    p.write_text(s.replace(old, new), encoding="utf-8")
    print("patched")
else:
    print("pattern missing")
