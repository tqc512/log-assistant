# 底栏设计说明

主界面使用三个中文主模式“过去 / 未来 / 现在”，底部是悬浮半透明圆角栏，选中项会跟随滑动切换上方内容。

我们最终采用 `wzhdgithub/LiquidGlassBar` 作为同源实现。它的 NOTICE 明确标注底栏来自 KernelSU 的 `FloatingBottomBar`、`Lens` 和拖拽交互，并采用 GPL-3.0-or-later。该仓库的完整源码已经随本项目放在 `third_party/LiquidGlassBar`，应用内的“关于与开源”也提供两个上游地址。

上游组件是 Compose + Miuix 实现，要求 API 24，真实折射依赖 API 33+ 的 AGSL。日志助手已经把上游模块直接作为 `:liquidglass` 引入，而不是只做外观仿制。API 33 及以上调用上游 `GlassShell`、`GlassBottomBar`、`Lens` 和 `InnerShadow`，所以玻璃模糊、选中胶囊和拖动交互使用同一份 KSU 同源代码。API 24–32 仍使用同一 Compose 容器，但关闭 AGSL，回退到应用内的 Java 兼容玻璃栏。API 23 完全走 Java 兼容路径，保证 Android 6.0 的最低版本要求。

主界面的内容放在 `SpringScrollView` 中。它保留原生纵向滚动，在接近底部时把底栏临时隐藏以避免遮挡日志，向下返回时恢复底栏。内容底部保留额外空间，触到边缘时用短时动画回到正常位置。底栏的 `barVisible` 参数是对上游 `GlassShell` 的最小兼容扩展，只负责根据滚动状态显示或隐藏整段底栏，玻璃绘制和交互仍由上游组件负责。

## 系统窗口安全区

主界面和首次引导都使用 edge-to-edge 窗口。`SystemBars` 通过 `WindowInsetsCompat` 把状态栏、刘海和导航栏的安全区加到内容根视图，Compose 宿主重新附着时再次请求 inset。这样玻璃底栏仍然可以悬浮，标题和授权页内容不会与状态栏重合，日志滚动区域也不会被导航栏盖住。

## 授权入口

首次引导先请求通知权限，再显示两个中文入口。直接无线 ADB 入口会打开 Android 11 及以上的无线调试设置，回到日志助手后在液态玻璃弹层填写地址、配对端口、6 位配对码和连接端口，应用通过 Kadb 直接完成 SPAKE2 配对并连接本机 `adbd`。Shizuku 入口只打开官方应用，检测到 binder 后由日志助手请求本应用的 Shizuku 权限，授权完成后 `AdbBridge` 才会使用 UID 2000 shell。两条路径互不传递配对码。未授权时会明确显示本地 shell 降级状态。

应用范围选择器也采用同一套半透明液态玻璃弹层。它支持应用名称和包名搜索，用户应用、系统应用和全部筛选，支持多选，也支持直接输入符合格式的包名。没有选择应用时代表全局系统日志。
