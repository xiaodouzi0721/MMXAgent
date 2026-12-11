# MMX Agent

安卓手机上的 MiniMax Agent。UI 参考 MiniMax Code，引擎是自己写的 Kotlin loop，不依赖 DSH。

## 现在有什么

- **UI**：首页（吉祥物 / 有什么可以帮忙的 / 升级计划胶囊 / 连接电脑 chip / 输入卡）、侧边抽屉、会话页、消息渲染（thinking 折叠、工具卡、代码块、操作行）
- **引擎**：`MiniMaxClient`（Anthropic 协议 / SSE / thinking / tool_use 流式解析）+ `AgentRuntime`（多步工具循环、历史裁剪、审批中断）
- **能力层**：`ShellGateway` 走 Shizuku（本机是 root）执行命令；`DeviceTools` 提供
  - `screen_dump` 读屏（uiautomator dump → 带 [eN] 编号的元素表）
  - `screen_shot` 截图（缩放后以图片回传，给多模态模型看）
  - `screen_tap` / `screen_swipe` / `screen_text`（中文走剪贴板粘贴）
  - `app_launch` 启动 App
  - `device_shell` root 命令（**每条都要用户确认**）

## 目录

```
app/src/main/java/com/mmx/agent/
├── MainActivity.kt            入口 + Shizuku 授权
├── core/
│   ├── Protocol.kt            内容块 / 消息 / 工具 schema
│   ├── MiniMaxClient.kt       SSE 流式客户端
│   └── AgentRuntime.kt        agent loop（系统提示在这里）
├── capability/
│   ├── ShellGateway.kt        Shizuku root exec
│   └── DeviceTools.kt         设备工具实现
├── data/AppPrefs.kt           base url / key / 模型
└── ui/                        Compose 界面
```

## 编译

在手机上（Termux 或 adb shell，root）：

```sh
sh /sdcard/Projects/MiniMaxAgent/build.sh
```

会用到 AndroidIDE 自带的 JDK 21 / Gradle 9.6.1 / SDK 36，依赖缓存在
`/data/local/tmp/mmx-gh`。APK 输出在 `app/build/outputs/apk/debug/`。

也可以用 AndroidIDE（Code on the Go）直接打开这个目录。

## 配置

装好后点输入框右侧的模型名，填：

- Base URL：`https://api.minimax.io/anthropic`
- API Key：MiniMax 开放平台的 key
- 模型：`MiniMax-M4` 或 `MiniMax-M3.1-Flash`

然后点顶部黄色条授权 Shizuku，就能开始用「读屏 / 点击 / 输入 / 启动 App」了。

## 还没做

- 语音输入、附件
- 会话持久化（现在退出就没了）
- 后台虚拟屏（不占用户屏幕）
- IME 直写（现在中文靠剪贴板）
- 远程电脑模式
- 工具白名单 / 风险分级界面
