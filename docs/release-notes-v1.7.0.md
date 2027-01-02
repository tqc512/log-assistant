# 日志助手 1.7.0

## 形状过渡修正

- 选中形状会保持当前多边形，点击后不会立刻跳回圆形。
- 每个导航项从自己的当前形状过渡到循环中的下一个形状。
- 继续保留图标旋转、Morph、系统点击音效和触感反馈。

## 对比度和尺寸

- 设置按钮外层颜色改为更高对比度的 Material 3 primary container。
- 设置按钮描边加粗并提高不透明度。
- 底栏选中指示器使用更清晰的背景颜色。
- 底栏高度调整到 96dp，内容更容易识别。

## 系统导航栏安全区

- `NavigationBar` 显式使用 `navigationBarsPadding()`。
- 关闭 `NavigationBar` 的重复默认 inset，避免手势条覆盖底栏。
- 内容区域继续保留 Scaffold 的滚动底部空间。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- Debug 编译通过
- Release 编译通过
- APK v1、v2、v3 签名验证
