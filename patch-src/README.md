# 圆屏兼容补丁

这些辅助类供原客户端的圆屏界面使用。`CircleSafeArea` 和 `CircleGeometry` 计算圆弧避让区域，`WatchKeyboard` 为认证编辑框提供完成键，`WebFallback` 处理系统缺少 WebView 时的原有取消路径。`WatchComposer.smali` 和 `WatchText.smali` 分别辅助输入区显隐和圆屏文字排版。

运行根目录的 `build.py` 应用补丁，详见[构建指南](../BUILD.md)。
