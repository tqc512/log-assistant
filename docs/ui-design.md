# 底栏设计说明

主界面使用三个中文主模式“过去 / 未来 / 现在”，底部是悬浮半透明圆角栏，选中项会跟随滑动切换上方内容。

我们最终采用 `wzhdgithub/LiquidGlassBar` 作为同源实现。它的 NOTICE 明确标注底栏来自 KernelSU 的 `FloatingBottomBar`、`Lens` 和拖拽交互，并采用 GPL-3.0-or-later。该仓库的完整源码已经随本项目放在 `third_party/LiquidGlassBar`，应用内的“关于与开源”也提供两个上游地址。

上游组件是 Compose + Miuix 实现，要求 API 24，真实折射依赖 API 33+ 的 AGSL。日志助手需要覆盖 Android 6.0（API 23），因此主 APK 使用 `LiquidGlassBottomBar` 的 Java 兼容实现。它保留同一套悬浮胶囊、拖动切换、选中高光和玻璃边缘逻辑，并在 API 23 上稳定运行。上游源码、NOTICE 和许可证仍完整保留在仓库中，后续提高最低版本时可以替换为上游 Compose 组件而不改变三模式状态模型。
