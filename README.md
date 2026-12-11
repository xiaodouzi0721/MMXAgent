# MMX Agent

安卓手机上的 MiniMax Agent。界面参考 **MiniMax Code**，引擎是**自己写的 Kotlin agent loop**
（不 fork DSH、不嵌 Node），能力层走**无障碍 + root 双通道**。

- 模型：MiniMax-M4 / MiniMax-M3.1-Flash（Anthropic 兼容协议，流式 + thinking + tool_use）
- 包名：`com.mmx.agent`　版本：`0.2.0`
- 体积：debug ~63 MB / **R8 release ~2.6 MB**

## 能力

| 工具 | 说明 | 需要 root |
|---|---|---|
| `screen_dump` | 读屏元素树（无障碍优先，回退 uiautomator） | 否 |
| `screen_shot` | 截图并缩放回传给多模态模型 | 是 |
| `screen_tap` | 按元素编号点击（无障碍节点）或坐标 | 否 |
| `screen_swipe` | 手势滑动 / 滚动 | 否 |
| `screen_text` | 输入任意文字：无障碍直写 → input → IME → 剪贴板 | 否 |
| `app_launch` / `app_list` | 启动 App / 列已装应用 | 是 |
| `device_info` | 电量、屏幕、前台 App、存储、网络 | 是 |
| `device_key` | back / home / recents / 音量 / 媒体键 | 是 |
| `device_settings` | 读写系统设置（写入需确认） | 是 |
| `device_clipboard` | 读写剪贴板 | 否 |
| `device_files` | 列目录 / 读文本 | 是 |
| `open_url` | 打开链接或深链 | 是 |
| `device_shell` | root 命令（**每条都要用户确认**） | 是 |

安全设计：涉及支付、登录、验证码、发消息给他人、删数据的操作，系统提示要求模型先停下来问用户；
`device_shell` 与写系统设置走审批弹窗。

## 界面

复刻 MiniMax Code 的浅色风格：纯白基底、墨黑文字、28dp 圆角输入卡、底部蓝色光晕、
圆形悬浮按钮、无气泡的助手正文 + thinking 折叠 + 工具卡 + 操作行。
首页 / 抽屉 / 会话页 / 设置页全部 Compose 实现，吉祥物是自绘的（不占用原版素材）。

## 编译

手机上（不需要电脑，也不需要 Termux）：

```sh
sh build.sh            # debug
sh build.sh release    # R8 正式包
sh build.sh install    # 构建并静默安装
```

使用 AndroidIDE 自带的 JDK 21 / Gradle 9.6.1 / Android SDK（含 platform 37）。
依赖缓存在 `/data/local/tmp/mmx-gh`。

CI 见 `.github/workflows/build.yml`，**手动触发**，构建并发 release（`app-debug.apk` + `update.json`）。

## 配置

打开 App → 点输入框右侧模型名 → 设置页：

- Base URL：`https://api.minimax.io/anthropic`
- API Key：MiniMax 开放平台的 key
- 模型：`MiniMax-M4` / `MiniMax-M3.1-Flash`

然后：顶部黄条点一下授权 root；设置页「设备能力」里可启用无障碍与输入法。

## 自检

```sh
adb shell am broadcast -a com.mmx.agent.action.SELFTEST -n com.mmx.agent/.core.SelfTestReceiver -f 32
adb shell cat /sdcard/Android/data/com.mmx.agent/files/selftest.txt
```

输出 root / a11y / ime 状态 + 当前界面前 40 个元素。

## 还没做

- 后台虚拟屏（不占用户屏幕地操作 App）
- 自动化规则（定时 / 条件触发）
- 通知读取与回复、语音输入
- 会话里保存工具轨迹（现在只存 UI 消息）
- 远程电脑模式

## 说明

非 MiniMax 官方客户端，仅借用其开放 API 与界面风格。仓库里不含任何密钥。
