# Material 3 界面设计说明

日志助手的主界面采用 Google Material 3 Expressive。底部使用 Jetpack Compose Material 3 `NavigationBar` 容器，三个导航项分别对应“过去 / 未来 / 现在”。选中项使用 Material 3 官方 `MaterialShapes`，过去从 Cookie 六边形、未来从 Pentagon 五边形、现在从 Oval 椭圆形过渡到统一的 Circle 圆形指示器。点击时使用系统点击音效、触感反馈、图标旋转和选中指示器 Morph 动画。右上角设置按钮循环播放圆形、六边形、八边形和柔和多边形，图标随形状旋转。图标、文字和颜色来自统一的 `lightColorScheme`。

页面主体继续由现有的 `SpringScrollView` 承载。Compose `Scaffold` 负责 Material 3 底部导航和系统导航栏安全区，AndroidView 承载既有采集表单。这样可以保留已经验证过的日志采集业务，同时逐步把表单组件迁移到 Material 3 视觉规范。

## 组件规范

- 颜色使用 Material 3 `lightColorScheme`，主色为 `#2457D6`，背景为 `#F7F9FF`。
- 底部导航使用 Material 3 `NavigationBar` 容器和 `MaterialShapes`，不再使用自定义液态玻璃、AGSL、Miuix 或第三方悬浮栏。
- Android XML 主题切换为 `Theme.Material3.DayNight.NoActionBar`，卡片、按钮、开关和输入控件沿用 Google Material 组件主题。
- 页面仍然使用 edge-to-edge 窗口。`SystemBars` 负责把状态栏、刘海和导航栏安全区传给内容根视图。
- 内容底部保留可滚动空间，避免最后一组采集按钮被 Material 3 导航栏遮住。
- 右上角设置图标打开独立的 Material 3 二级设置页，开源协议和上游项目链接集中在该页面维护。
- 时间范围控件使用音乐播放器式粗轨道、大圆形拖拽点和无刻度视觉，长按仍然可以输入精确小时数。

## 授权入口

首次引导先请求通知权限，再显示两个中文入口。直接无线 ADB 入口会打开 Android 11 及以上的无线调试设置，同时启动日志助手自己的前台监听服务。服务通过 Kadb mDNS 自动发现配对端口和连接端口，用户只需在系统页面点击“使用配对码配对设备”，然后在状态栏通知的 RemoteInput 中输入 6 位配对码。通知由服务持有，关闭页面不会中断配对，应用也不会把配对码写入页面或持久化配置。配对完成后由 Kadb 直接连接本机 `adbd`。Shizuku 入口只打开官方应用，检测到 binder 后由日志助手请求本应用的 Shizuku 权限。

应用范围选择器支持应用名称和包名搜索，用户应用、系统应用和全部筛选，支持多选，也支持直接输入符合格式的包名。没有选择应用时代表全局系统日志。
