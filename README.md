# 日志助手

面向小白的 Android 日志采集工具。它把 ADB shell、Root shell、应用选择和持续采集放进一个可解释的流程里，目标是让用户知道“采集到了什么、为什么有些内容读不到、下一步该怎么做”。

## 当前能力

- ADB 模式和 Root 模式。ADB 模式是默认入口，Root 模式只在用户明确选择并通过 `su` 授权后启用。
- 三种中文主模式。过去读取已经发生的历史日志，使用 24 档小时滑块，最右侧是“无限”并代表设备保留的全部日志，长按滑块可输入任意小时数。未来是持续日志，可选 30 分钟、1/2/6 小时、最长 24 小时或自定义分钟数。现在读取最近约 5 分钟的快照。
- 定时采集。可以按手机时间选择未来的开始时间，再按持续小时数或自定义分钟数运行，使用系统 AlarmManager 触发一次持续采集。
- 单个应用、多个应用和全局日志。多应用会为每个应用分别生成文件，应用过滤基于 `pidof` 和 logcat `--pid`，不会读取应用私有目录。
- 日志预设。基础诊断、完整日志、崩溃与 ANR、网络问题、电量与性能。
- 系统状态。进程、包列表、内存、图形、电池、网络和 DropBox 诊断信息。
- Root 增强项。尝试读取 dmesg、pstore 和 `/proc/last_kmsg`，失败项会留下说明。
- ADB 能力探测。每次采集生成 `CAPABILITIES.txt`，记录设备 API、shell 身份、logcat 缓冲区大小和命令成功率。
- 分享前压缩。日志只写入应用专属 Documents 目录，分享操作会先压缩为 zip。
- 液态玻璃底栏。底栏可以整段左右拖动切换“过去 / 未来 / 现在”，上游同源源码随仓库保存在 `third_party/LiquidGlassBar`。Android 13 及以上使用上游 Compose + AGSL 实现，Android 7–12 使用同一套 Compose 容器里的 Java 兼容玻璃栏，Android 6 使用 Java 兼容路径。
- 灵动滚动。主界面保留原生纵向滚动，底栏在向上查看内容时自动收起，向下返回时重新出现。日志区域底部留有可滚动空间，触及边缘时会有轻微回弹，不会把日志内容固定在底栏后面。

## ADB 极限如何判断

Android APK 本身不能凭空变成桌面端 `adb` 客户端。ADB 模式因此保留了清晰的 transport seam，当前默认使用设备本地 shell bridge，后续可以接入 Shizuku 或已配对的无线调试 bridge。应用不会把普通应用 shell 冒充成 root，也不会把失败命令标记为成功。

真正的上限由以下因素共同决定：设备的 logcat 缓冲区大小、Android 版本、SELinux、厂商权限策略、目标应用 UID、应用是否 debuggable，以及是否授予 Root。`CAPABILITIES.txt` 会把这些结果落盘，便于对比不同设备。

## 兼容策略

- `minSdk 23`，覆盖 Android 6.0 及以上。
- 只使用稳定 Android API 和运行时版本判断，Android 7–17 可按能力运行。更高版本会走同一套探测和降级路径。
- `targetSdk 35` 用于当前构建。未来 Android 18、19 的完整行为需要相应 SDK 发布后再做设备验证，应用不会把未经验证的版本写成已支持。
- 厂商 ROM 可能限制 `dmesg`、DropBox、radio 缓冲区或其他 UID 的日志，这是系统安全边界。

## 构建

```powershell
$env:ANDROID_HOME = 'C:\Android\Sdk'
./gradlew assembleDebug
```

也可以在 Android Studio 打开项目。源码采用 Java 17、Gradle 9.9.4、Android Gradle Plugin 9.4.1、Jetpack Compose 和 Google Material Components（Material 2）。主界面右上角的“关于与开源”会显示并打开底栏上游地址。底栏的兼容性取舍见 `docs/ui-design.md`。同源仓库是 [wzhdgithub/LiquidGlassBar](https://github.com/wzhdgithub/LiquidGlassBar)，其 NOTICE 记录了 KernelSU 的直接来源和 GPL-3.0-or-later 许可。

## 隐私和安全

日志可能包含通知内容、账号标识、网络地址、崩溃堆栈和应用行为。分享前必须检查内容。采集服务带超时和 256 MB 目录上限，Root 命令仅使用明确列出的只读命令。报告中不会上传任何日志。

首次引导会按这个顺序检查能力。第一项是 Android 13+ 的通知权限，第二项是“无线调试 / ADB shell 通道”说明，第三项是 Android 6–9 在写共享目录时才需要的存储权限，应用列表使用 `QUERY_ALL_PACKAGES` 的包可见性能力。ADB 不是可以由 APK 通过 manifest 直接申请的运行时权限，必须由开发者选项、配对码、Shizuku 或外部 bridge 建立授权。

## 开源协议

本项目采用 **GNU Affero General Public License v3.0 or later（AGPL-3.0-or-later）**。详见 `LICENSE`。如果你把本项目作为网络服务提供，也需要向用户提供对应源代码。

