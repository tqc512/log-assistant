# 日志助手 1.2.0

## Material 3 Expressive 视觉升级

- 将 Compose Material 3 升级到 1.5.0。
- 使用 Google Material 3 `MaterialShapes` 官方形状库。
- “过去”选中态使用圆形指示器。
- “未来”选中态使用方形指示器。
- “现在”选中态使用胶囊指示器。
- 页面卡片改用 Material 3 `ShapeAppearance.Material3.Corner.Large`。
- 移除按钮上的固定圆角，交给 Material 3 主题形状系统处理。
- 保留 ADB、Root、Shizuku、无线调试和三种日志采集模式。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- API 35 Android Emulator 启动验证
- 过去、未来、现在三个形状指示器点击验证
