#!/usr/bin/env python3
"""把补充译文插进 Lang.kt 的 dict 里。"""
import pathlib

P = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent/core/Lang.kt")
text = P.read_text(encoding="utf-8")

extra = [
    ("未启用", "Off"), ("检测中", "Detecting"), ("检测", "Detect"),
    ("检查", "Check"), ("检查中…", "Checking…"), ("立即更新", "Update now"),
    ("本次会话", "This session"), ("会话数", "Chats"),
    ("删除全部会话", "Delete all chats"), ("全部删除", "Delete all"),
    ("删除会话", "Delete chat"), ("需要开启手机操作权限", "Phone control needs permission"),
    ("去开启", "Enable"), ("先聊天", "Chat only"),
    ("重命名", "Rename"), ("重命名会话", "Rename chat"), ("会话操作", "Chat actions"),
    ("需要确认", "Confirm"), ("发送", "Send"), ("附件", "Attach"),
    ("自动签到", "Daily check-in"), ("看看屏幕", "Look at my screen"),
    ("总结群聊", "Summarize a group chat"), ("查订单物流", "Track an order"),
    ("整理截图", "Sort screenshots"), ("今日热点", "Today's trending"),
    ("正在思考…", "Thinking…"), ("正在执行", "Running"),
]

start = text.index("private val dict")
end = text.index("\n)\n", start)
lines = "".join('    "%s" to "%s",\n' % (zh, en) for zh, en in extra)
text = text[:end + 1] + lines + text[end + 1:]
P.write_text(text, encoding="utf-8")
print("inserted", len(extra))
