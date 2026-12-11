#!/usr/bin/env python3
"""再补一批译文，覆盖设置页/对话框里剩下的中文。"""
import pathlib

P = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent/core/Lang.kt")
text = P.read_text(encoding="utf-8")

extra = [
    ("不可恢复", "Cannot be undone"), ("中文", "Chinese"),
    ("中文输入 IME", "Chinese input (IME)"), ("会话操作", "Chat actions"),
    ("会话数", "Conversations"), ("保存", "Save"), ("允许", "Allow"),
    ("先聊天", "Chat only"), ("全部删除", "Delete all"),
    ("关闭", "Close"), ("删除", "Delete"), ("删除会话", "Delete chat"),
    ("单次最大输出 tokens", "Max output tokens"), ("去开启", "Enable"),
    ("发送", "Send"), ("取消", "Cancel"),
    ("只能读取文本类文件", "Only text files are supported"),
    ("启用", "Enable"), ("启用失败（需要 root）", "Failed (needs root)"),
    ("图片已附加", "Image attached"), ("图片待发送", "Image ready"),
    ("安装中…", "Installing…"), ("已列出应用", "Listed apps"),
    ("已启动 App", "Launched app"), ("已启用", "Enabled"),
    ("已安装", "Installed"), ("已截图", "Screenshot taken"),
    ("已打开链接", "Link opened"), ("已读取屏幕", "Read the screen"),
    ("已点击", "Tapped"), ("已滑动", "Swiped"), ("已输入文字", "Typed text"),
    ("已查看设备状态", "Checked device state"),
    ("已读取系统设置", "Read system settings"),
    ("已操作剪贴板", "Used clipboard"), ("已查看文件", "Read files"),
    ("有的话能执行系统命令；没有也能用无障碍", "Shell access when available; optional"),
    ("未启用", "Off"), ("未检查", "Not checked"),
    ("未授权也不影响无障碍", "Not granted (accessibility still works)"),
    ("本机保存的所有会话都会被删掉，不可恢复。", "All chats on this device will be deleted permanently."),
    ("模型想执行", "The model wants to run"),
    ("没有匹配的会话", "No matching chats"),
    ("这一轮还没有执行过工具", "No tools used yet"),
    ("这条回复没有思考或工具调用", "No reasoning or tool calls in this reply"),
    ("搜索会话", "Search chats"), ("本会话执行记录", "Tool activity"),
    ("已选", "Selected"), ("显示", "Show"), ("平衡", "Balanced"),
    ("推理等级", "Reasoning"), ("改动会自动保存", "Saved automatically"),
    ("应用内更新", "In-app update"), ("按需自动切换", "On demand"),
    ("无障碍服务", "Accessibility service"), ("中文输入", "Chinese input"),
    ("root（可选）", "root (optional)"), ("root 已授权", "root granted"),
]

start = text.index("private val dict")
end = text.index("\n)\n", start)
existing = text[start:end]
lines = "".join(
    '    "%s" to "%s",\n' % (zh, en) for zh, en in extra if ('"%s"' % zh) not in existing
)
text = text[:end + 1] + lines + text[end + 1:]
P.write_text(text, encoding="utf-8")
print("inserted", lines.count("\n"))
