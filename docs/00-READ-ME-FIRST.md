# MMX Agent —— 交接手册（给下一个 AI / 给未来的自己）

> 这是一个**独立新项目**，和 `/sdcard/azxzzz` 里的 DSH Studio 无关（那边只借用了 GitHub 账号与推送方式）。
> 本文件是 MMX Agent 的唯一入口。

## 一句话

给 MiniMax 做一个手机 Agent：UI 复刻 **MiniMax Code**，引擎是**自己写的 Kotlin loop**（不魔改 DSH、不嵌 Node），
能力层用**无障碍 + root 双通道**，全程在这台手机上开发、编译、安装、验证。

## 关键路径

| 项 | 值 |
|---|---|
| 仓库 | `xiaodouzi0721/MMXAgent`（public，分支 `main`） |
| 源码 | `/sdcard/Projects/MiniMaxAgent` |
| 包名 | `com.mmx.agent` |
| 版本 | `0.2.0` / versionCode `2` |
| 构建 | `sh /sdcard/Projects/MiniMaxAgent/build.sh`（本机，约 15–30 秒） |
| 推送 | `python3 tools/push.py "English || 中文"`（Trees API） |
| Token | `/data/local/tmp/gh_token`（curl/API 必须 `--ipv4`） |
| 装包 | `su -c "pm install -r -t /data/local/tmp/mmx-agent.apk"` |
| 自检 | `am broadcast -a com.mmx.agent.action.SELFTEST -n com.mmx.agent/.core.SelfTestReceiver -f 32` → `/sdcard/Android/data/com.mmx.agent/files/selftest.txt` |
| CI | GitHub Actions **手动触发**（workflow_dispatch），出包并发 release |

## 两条原则

1. **本机能编就不上云**：15–30 秒出包，比 CI 快两个数量级；CI 只用来发版。
2. **没在真机上看过就不算做完**：至少跑 `SELFTEST` 广播，把 `/sdcard/.../selftest.txt` 读一遍再说结论。

## 现在到哪了

见 `03-当前状态与待办.md`。架构见 `01-架构与文件.md`，构建发布见 `02-构建与发布.md`。
