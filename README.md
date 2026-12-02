# DeepSeek-WearOS

让 DeepSeek 的聊天、输入和选项更适合 Wear OS 圆屏。

**[下载 APK](https://github.com/MomentumWS/DeepSeek-WearOS/releases/latest)** · [查看测试图](#界面预览) · [从源码构建](BUILD.md)

> **非官方修改版。** 本项目基于 DeepSeek Android 客户端，由独立维护者开发。DeepSeek 保留原客户端、代码、资源和商标的相关权利。

## 界面预览

| 聊天阅读 | 选项滚动 | 字号设置 |
| :---: | :---: | :---: |
| [<img src="screenshots/chat.png" width="185" alt="两条消息与底部输入入口">](screenshots/chat.png) | [<img src="screenshots/options-scroll.png" width="185" alt="列表中央条目放大">](screenshots/options-scroll.png) | [<img src="screenshots/font-preview.png" width="185" alt="圆屏字号列表">](screenshots/font-preview.png) |

选项和字号图来自较早的测试构建。

## 手表上有哪些改进

- **圆屏阅读**。短消息气泡贴合文本，助手回复用纯文本展示。标题、正文、输入入口和分页点各有空间。
- **原生分页与滚动**。左右滑动切换阅读、输入和选项；列表中央的条目放大。正文滚动停稳后收起栏位，轻点正文可恢复。
- **键盘与草稿**。按 Gboard 的完成键会收起键盘并保留草稿。点“发送”才提交，本地会话出现新消息后返回阅读。
- **统一字号**。Wear 界面与原界面共用 10–14sp 五档字号，默认 11sp。
- **认证兼容**。保留原登录流程。设备缺少系统 WebView 时，验证码组件走原有取消路径，避免在创建时退出应用。

## 安装与验证

| 下载版本 | 对应 ABI | 已验证 |
| --- | --- | --- |
| ARM64 | arm64-v8a | Wear OS 6 / Android 16 圆屏模拟器覆盖安装和自动化回归 |
| ARM32 | armeabi-v7a | 签名和对齐。真机待测 |

1. 执行 `adb shell getprop ro.product.cpu.abilist`，从 [Release](https://github.com/MomentumWS/DeepSeek-WearOS/releases/latest) 下载对应的 APK。
2. 用 `Get-FileHash -Algorithm SHA256 <APK 文件路径>` 与附件 `SHA256SUMS.txt` 核对。
3. 执行 `adb install -r <APK 文件路径>` 安装或更新。

模拟器回归覆盖 30 次分页、12 次界面切换、键盘草稿、字号持久化和阅读栏位收起恢复。发送测试使用本地探针。网络发送、验证码和真机登录有待专项验证。

## 源码

| 路径 | 内容 |
| --- | --- |
| [build.py](build.py) | 主构建入口 |
| [scripts/](scripts/) · [patch-src/](patch-src/) | 布局补丁、圆屏安全区、键盘与 WebView 适配 |
| [wearos-native/runtime/](wearos-native/runtime/) · [wearos-native/patch-src/](wearos-native/patch-src/) | Wear 界面及原会话、草稿、字号桥接 |
| [wearos-native/test-src/](wearos-native/test-src/) | 模拟器回归测试 |

构建需要准备匹配的 DeepSeek Android 2.4.3 原版 APK。证书指纹、构建与签名命令见[构建指南](BUILD.md)。

## 许可证

[MIT](LICENSE) 适用于维护者发布的原创材料。APK 和测试截图中的第三方内容保留各自权利归属。[DeepSeek 用户协议](https://cdn.deepseek.com/policies/zh-CN/deepseek-terms-of-use.html)
