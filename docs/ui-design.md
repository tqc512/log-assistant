# 底栏设计说明

主界面使用三个中文主模式“过去 / 未来 / 现在”，底部是悬浮半透明圆角栏，选中项会跟随滑动切换上方内容。

我们最终以 `wzhdgithub/LiquidGlassBar` 作为同源参考。它的 NOTICE 明确标注底栏来自 KernelSU 的 `FloatingBottomBar`、`Lens` 和拖拽交互，并采用 GPL-3.0-or-later。它是 Compose + Miuix 的实现，要求 API 24，真实折射依赖 API 33+ 的 AGSL。日志助手当前需要覆盖 Android 6.0（API 23）并保持 Java + Material 2 的低依赖构建，因此没有把该库的 Compose 运行时硬塞进主 APK，而是把它的交互模型落地到本项目的 `LiquidGlassDrawable`、可拖动底栏和运行时降级路径中。

如果未来把最低版本提升到 Android 8.0 或更高，可以在不改变三模式状态模型的前提下，把这个底栏替换为上述开源 Compose 组件。采集逻辑和 UI 状态已经分离，替换不会改变日志文件格式。
