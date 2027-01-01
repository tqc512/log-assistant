# 底栏设计说明

主界面使用三个中文主模式“过去 / 未来 / 现在”，底部是悬浮半透明圆角栏，选中项会跟随滑动切换上方内容。

我们最终采用 `wzhdgithub/LiquidGlassBar` 作为同源实现。它的 NOTICE 明确标注底栏来自 KernelSU 的 `FloatingBottomBar`、`Lens` 和拖拽交互，并采用 GPL-3.0-or-later。该仓库的完整源码已经随本项目放在 `third_party/LiquidGlassBar`，应用内的“关于与开源”也提供两个上游地址。

上游组件是 Compose + Miuix 实现，要求 API 24，真实折射依赖 API 33+ 的 AGSL。日志助手已经把上游模块直接作为 `:liquidglass` 引入，而不是只做外观仿制。API 33 及以上调用上游 `GlassShell`、`GlassBottomBar`、`Lens` 和 `InnerShadow`，所以玻璃模糊、选中胶囊和拖动交互使用同一份 KSU 同源代码。API 24–32 仍使用同一 Compose 容器，但关闭 AGSL，回退到应用内的 Java 兼容玻璃栏。API 23 完全走 Java 兼容路径，保证 Android 6.0 的最低版本要求。

主界面的内容放在 `SpringScrollView` 中。它保留原生纵向滚动，在接近底部时把底栏临时隐藏以避免遮挡日志，向下返回时恢复底栏。内容底部保留额外空间，触到边缘时用短时动画回到正常位置。底栏的 `barVisible` 参数是对上游 `GlassShell` 的最小兼容扩展，只负责根据滚动状态显示或隐藏整段底栏，玻璃绘制和交互仍由上游组件负责。
