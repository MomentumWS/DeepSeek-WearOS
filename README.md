# DeepSeek-WearOS

> **非官方修改版。** 这是基于 DeepSeek Android 客户端制作的 Wear OS 圆屏适配项目，由独立维护者开发。DeepSeek 保留对原客户端、代码、资源和商标的相关权利。

项目记录了圆形手表屏幕上聊天阅读、输入和选项的适配设计及测试结果。

## 界面与操作

- **阅读**：短消息气泡按文字宽度收紧并靠右，助手回复使用纯文本排版。阅读区域、底部输入入口和分页圆点各有独立空间。
- **输入**：点击底部的“发消息…”或横向滑动进入输入页。Gboard 的完成键收起键盘并保留草稿，发送按钮单独提交。
- **选项**：包含字号、历史对话、思考和搜索。字号范围为 10–14sp，默认 11sp。
- **滚动**：列表中央的条目比两端更大。阅读时在竖向滑动结束后收起栏位，轻点正文恢复。

## 解决了哪些手表使用问题

| 手表上的问题 | 适配后的体验 |
| --- | --- |
| 手机布局放进圆屏后，边缘文字和按钮容易被圆弧裁掉 | 阅读、输入和选项分成三个页面。标题、正文、输入入口和分页点各有空间，选项列表在屏幕中央放大，靠近上下边缘时缩小。 |
| 只有“你好”两个字，气泡也占一大块，下一条回复被挤到下面 | 用户气泡按内容收紧，消息从安全区顶部开始排列。助手回复用纯文本显示，给正文留出更多空间。 |
| 一边滑正文一边收起工具栏，页面会来回跳动 | 列表停稳后再决定是否收起工具栏。收起后可以多看几行，轻点正文可恢复入口。 |
| 在手表键盘按勾后草稿丢失，或键盘挡住下一步 | 完成键收起键盘并保留草稿。发送由独立按钮操作，确认原会话收到新消息后回到阅读页。 |
| 手表上默认文字偏大，切换界面后字号不一致 | Wear 和原界面共用 10–14sp 五档字号，默认 11sp，可从选项页调整。 |
| 登录或验证界面依赖系统组件 | 保留原账号流程。设备缺少可用 WebView 时，安全验证组件执行取消路径，避免创建组件时退出应用。验证码和真机登录效果取决于系统组件，未纳入本次 Wear 回归。 |

## 下载与安装

从 [GitHub Release](https://github.com/MomentumWS/DeepSeek-WearOS/releases/tag/v0.1.1-preview) 下载与手表 ABI 对应的安装包。ARM64 对应 arm64-v8a，ARM32 对应 armeabi-v7a。可用 `adb shell getprop ro.product.cpu.abilist` 查看设备支持的 ABI。通过 ADB 安装或更新时使用 `adb install -r <APK 文件路径>`。安装前可用 `Get-FileHash -Algorithm SHA256 <APK 文件路径>` 与 Release 的 SHA256SUMS.txt 核对。

## 模拟器测试图

| 聊天阅读 | 选项滚动 | 字号设置 |
| --- | --- | --- |
| ![两条消息与底部输入入口](screenshots/chat.png) | ![列表中央条目放大](screenshots/options-scroll.png) | ![圆屏字号列表](screenshots/font-preview.png) |
| 最终测试构建的聊天布局。 | 较早构建中记录的滚动效果。 | 字号页标题调整前的预览。 |

## 测试

本地使用 Wear OS 6、Android 16（API 36）、480 × 480 圆屏模拟器。

| 测试项 | 结果 |
| --- | --- |
| 圆屏排版 | 已有对话中的短消息与回复完整显示，输入入口与正文分开。 |
| Android Instrumentation | 通过 30 次分页、12 次界面切换、草稿保留、字号持久化、阅读栏位收起与恢复。 |
| 消息发送 | 本地探针验证文字发送路径，实际网络发送与回复未纳入本次验证。 |
| ARM64 | 使用维护者证书签名，通过 SDK 验证、模拟器覆盖安装及回归测试。 |
| ARM32 | 通过签名和对齐校验，真机运行待验证。 |

## 源码与构建

- `wearos-native/runtime/` 包含 Wear 界面、原生输入框、分页和圆屏列表。
- `wearos-native/patch-src/` 和 `wearos-native/prepare_variant.py` 接入原有会话、草稿和字号。
- `patch-src/` 与 `repair_layout.py` 包含圆屏布局、键盘和 WebView 不可用时的适配逻辑。
- `wearos-native/test-src/` 包含 Wear 模拟器 Instrumentation 回归。根目录 `test-src/` 保留原认证组件测试源码。
- [构建与签名指南](BUILD.md)说明如何用自己的原版 APK 输入在本地生成双 ABI 包及测试包。

## 许可证和发布状态

MIT 许可证适用于仓库中由项目维护者发布的原创材料。DeepSeek 保留原客户端、代码、资源和商标的相关权利。MIT 许可范围不涵盖 APK 内的第三方材料或截图中的第三方内容。[DeepSeek 用户协议](https://cdn.deepseek.com/policies/zh-CN/deepseek-terms-of-use.html)

安装包使用 Android SDK 的 zipalign 与 apksigner，以项目维护者证书签名，两种 ABI 均通过 v2/v3 校验。证书 SHA-256 指纹为 `7935823bcec7dec721aab9b1bff1df1720e0762c09c8a5f49defa16cecdea3dd`。[Android 应用签名文档](https://developer.android.com/studio/publish/app-signing)
