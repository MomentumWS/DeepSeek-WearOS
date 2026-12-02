# Wear 界面与回归测试

- [runtime/](runtime/) 提供阅读、输入和选项三页，负责分页、圆屏滚动与字号显示。
- [patch-src/](patch-src/) 将 Wear 界面接到原客户端的会话、草稿和偏好设置。
- [test-src/](test-src/) 提供 Android Instrumentation 回归，覆盖分页、草稿、字号、阅读模式和本地发送路径。

从仓库根目录运行 `build.py` 生成安装包与测试包。详见[构建指南](../BUILD.md)。
