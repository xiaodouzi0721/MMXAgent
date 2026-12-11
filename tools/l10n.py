#!/usr/bin/env python3
"""把 ui/*.kt 里剩下的中文字面量包成 T.z("…")，统一走语言层。"""
import pathlib
import re

UI = pathlib.Path("/sdcard/Projects/MiniMaxAgent/app/src/main/java/com/mmx/agent/ui")
CJK = re.compile(r'(?<!T\.z\()"([^"\n]*[\u4e00-\u9fff][^"\n]*)"')

changed = 0
for path in sorted(UI.glob("*.kt")):
    text = path.read_text(encoding="utf-8")
    new = CJK.sub(lambda m: "com.mmx.agent.core.z(\"%s\")" % m.group(1), text)
    if new != text:
        path.write_text(new, encoding="utf-8")
        changed += 1

print("files changed:", changed)
