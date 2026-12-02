# 从源码构建

本仓库包含适配代码和补丁。构建需要自行准备与补丁匹配的 DeepSeek Android 2.4.3 原版 APK。原版 APK、反编译工作目录及签名凭证均为本地输入或临时文件。构建脚本会检查原版包的 SHA-256，支持的输入为 `29a6675463085d4c62b269262f028566c6399a6636c31fd1377963269712d6e0`。

## 发布包签名

Release 安装包由项目维护者证书签名，两种 ABI 均通过 v2/v3 校验。证书 SHA-256 指纹为 `7935823bcec7dec721aab9b1bff1df1720e0762c09c8a5f49defa16cecdea3dd`。

## Windows 构建环境

- Python 3.9 或更新版本、JDK 21，设置 `JAVA_HOME`。
- Android SDK Platform 36 和 Build-Tools 36.0.0，设置 `ANDROID_HOME`。
- Gradle 8.14.3、Apktool 3.0.3 JAR 和 JADX 1.5.6 的 all-in-one JAR。构建用后者提供的 baksmali 反汇编编译后的适配辅助类。
- Gradle 需要解析 Google Maven、Maven Central 和 Gradle Plugin Portal 中的依赖。已有本地 Maven 镜像时，可设置 `WEAR_MAVEN_REPO`，并在依赖均已缓存时使用 `--gradle-home` 和 `--offline`。

在仓库根目录运行，替换下列四个路径：

```powershell
python build.py --base-apk 'C:\input\DeepSeek-2.4.3.apk' --apktool 'C:\tools\apktool.jar' --baksmali 'C:\tools\jadx-1.5.6-all.jar' --gradle 'C:\tools\gradle-8.14.3'
```

构建输出位于 `dist/`，包含 ARM64、ARM32 及 Instrumentation 测试的未签名 APK。安装前需要用 SDK 的 zipalign 和 apksigner 处理。以 ARM64 为例：

```powershell
zipalign -P 16 -f 4 dist/DeepSeek-WearOS-arm64-unsigned.apk dist/arm64-aligned.apk
apksigner sign --ks 'C:\secure\your-maintainer-key.p12' --out dist/arm64-signed.apk dist/arm64-aligned.apk
apksigner verify --verbose --print-certs dist/arm64-signed.apk
```

覆盖升级要求签名与设备上同包名应用兼容。自行签名时请使用自己的密钥，测试包和测试对象须用同一密钥签名。安装两个签名包后，可对 Android 16 Wear OS 模拟器运行回归：

```powershell
adb shell am instrument -w com.deepseek.wearnativetests/com.deepseek.wearnativetests.NativeUiTest
```

已使用本地缓存的 Gradle 依赖验证从原版 APK 构建两个 ABI 和测试包。重新构建并签名的 ARM64 和测试包已在 Android 16 Wear OS 模拟器通过回归测试。

[Android 签名文档](https://developer.android.com/studio/publish/app-signing) · [Android ZIP 对齐文档](https://developer.android.com/tools/zipalign)
