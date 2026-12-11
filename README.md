# MiniMax Agent

手机上的 **MiniMax Agent**：让模型真的能操作你的安卓手机——读屏、点击、输入、跑系统命令。

界面参考 [MiniMax Code](https://www.minimaxi.com)，但**不是它的修改版**：引擎是自己写的 Kotlin agent loop，
不 fork 别的 agent 项目、不嵌 Node 运行时。

<p align="left">
  <b>包名</b> com.mmx.agent ·
  <b>版本</b> 0.3.0 ·
  <b>minSdk</b> 29 ·
  <b>targetSdk</b> 37
</p>

---

## 它能做什么

给一句自然语言，它会拆成动作并在手机上执行：

> 「打开设置把屏幕休眠改成 5 分钟」
> 「看看我当前屏幕上有什么」
> 「帮我把这个页面上的订单号找出来」

## 三条能力通道

| 通道 | 身份 | 门槛 | 用途 |
|---|---|---|---|
| **无障碍服务** | 应用自身 | 免 root，App 内开启 | 读屏、按元素点击、滑动、输入（**必需**） |
| **ADB / Shizuku** | uid 2000 shell | 装 Shizuku 并用无线调试启动 | shell、启动 App、改系统设置（**推荐，免 root**） |
| **root（su）** | uid 0 | KernelSU / Magisk | 与 ADB 相同，权限更全（**可选**） |

执行顺序：**ADB → root**，都不可用时工具会明确告诉你缺什么，而不是静默失败。

## 特性

- **流式对话**：SSE 增量上屏，带 thinking、工具卡片、token 用量
- **摘要时间线**：一条回复里的思考与工具调用合并成可展开的时间线
- **会话管理**：本地 JSON 持久化、自动标题、长按重命名/删除、恢复时保留工具痕迹
- **中英双语**：首次启动选语言，设置里随时切换
- **多模型**：MiniMax-M4 / M3.1-Flash / M3，推理等级 low / medium / high / default
- **端点可切**：国内 `api.minimaxi.com`（默认）/ 国际 `api.minimax.io`
- **安全**：API Key 用 Android Keystore 加密；命令注入防护（白名单 + 单引号转义）；读屏跳过密码框；敏感工具默认需确认

## 工具集

| 工具 | 说明 |
|---|---|
| `screen_dump` | 读屏元素树（无障碍优先） |
| `screen_shot` | 截图回传给多模态模型 |
| `screen_tap` | 按元素编号或坐标点击 |
| `screen_swipe` | 手势滑动 / 滚动 |
| `screen_text` | 输入任意文字（无障碍直写 → input → IME） |
| `app_launch` / `app_list` | 启动 App / 列出已装应用 |
| `device_info` | 电量、屏幕、前台 App、存储、网络 |
| `device_key` | back / home / recents / 音量 / 媒体键 |
| `device_settings` | 读写系统设置（白名单校验） |
| `device_clipboard` | 读写剪贴板（读取需确认） |
| `device_files` | 列目录 / 读文本（限制在白名单目录） |
| `open_url` | 打开链接或深链（协议白名单） |
| `device_shell` | 执行 shell 命令 |

## 编译

### 手机上（不需要电脑）

用 **AndroidIDE** 打开本仓库，或者用自带的脚本：

```sh
sh build.sh            # 编译 debug
sh build.sh install    # 编译并安装
sh build.sh release    # R8 精简包（约 2.6 MB）
```

### 电脑上

```sh
./gradlew :app:assembleDebug
```

工具链版本见 [`docs/02-构建与发布.md`](docs/02-构建与发布.md)：
JDK 21 · Gradle 9.6.1 · AGP 9.5.3（内置 Kotlin）· Compose BOM 2026.09.00 · compileSdk 37。

### CI

`.github/workflows/build.yml`，**手动触发**（workflow_dispatch）。
成功后发布 Release `v<versionName>` 并更新 `update.json`。

## 快速开始

1. 安装 APK
2. 打开 App → 侧边栏 → **权限与能力** → 开启**无障碍服务**
3. （推荐）安装 Shizuku 并授权 **ADB**，免 root 获得 shell 能力
4. 设置 → 填 **API Key**（默认国内端点）
5. 回首页发一句话试试

> 覆盖安装后系统会清掉无障碍绑定，需要重新开启——所有无障碍 App 都这样。

## 文档

| 文档 | 内容 |
|---|---|
| [00 总览](docs/00-READ-ME-FIRST.md) | 项目定位与目录 |
| [01 架构与文件](docs/01-架构与文件.md) | 分层、数据流 |
| [02 构建与发布](docs/02-构建与发布.md) | 版本矩阵、CI、推送 |
| [03 当前状态与待办](docs/03-当前状态与待办.md) | 进度与已知问题 |
| [04 界面参考](docs/04-MiniMaxCode-界面参考.md) | 竞品拆解 |
| [05 安全设计](docs/05-安全设计.md) | 特权通道与防护 |
| [06 国际化](docs/06-国际化与文案.md) | 双语机制 |
| [07 后续方向](docs/07-后续开发方向.md) | 想法池 |
| [08 接口与模型](docs/08-接口与模型.md) | 端点、模型、SSE |
| [09 设备与环境](docs/09-设备与环境.md) | 路径与命令 |
| [10 版本与发布](docs/10-版本与发布记录.md) | 发版流程 |
| [11 环境与工具](docs/11-设备环境与工具清单.md) | 本机工具链 |
| [99 踩坑记录](docs/99-踩坑记录.md) | 22 条实战踩坑 |

## 免责声明

本项目是个人自建工具，与 MiniMax 官方无关，不使用其任何素材或代码。
Agent 会调用系统能力，请自行评估风险；涉及支付、账号、隐私页面的操作建议不要交给它自动执行。

## License

[MIT](LICENSE) © xiaodouzi0721
