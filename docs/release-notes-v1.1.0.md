# 日志助手 1.1.0

## Material 3 界面迁移

- 删除 LiquidGlassBar 模块、第三方液态玻璃源码、Java 兼容底栏和所有 AGSL 玻璃依赖。
- 使用 Google Jetpack Compose Material 3 `NavigationBar` 和 `NavigationBarItem`。
- 将应用主题切换为 `Theme.Material3.DayNight.NoActionBar`。
- 保留过去、未来、现在三种采集模式和点击切换行为。
- 保留 Android 6.0 及以上的系统安全区、滚动页面、ADB、Root、Shizuku 和日志采集功能。
- 更新关于页面、第三方清单、README 和界面设计文档。

## 验证

- `./gradlew --no-daemon :app:assembleDebug`
- API 35 Android Emulator 启动、底部导航点击切换和未来模式页面验证
