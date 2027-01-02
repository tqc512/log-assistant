# 日志助手

面向小白的 Android 日志采集工具。它把 ADB shell、Root shell、应用选择和持续采集放进一个可解释的流程里，目标是让用户知道“采集到了什么、为什么有些内容读不到、下一步该怎么做”。

## 当前能力

当前正式版本为 **10.0.6**。Release 构建已经启用 R8 和资源压缩，应用会按系统窗口插入状态栏、刘海和导航栏安全区，主界面滚动时不会把标题或日志压到系统状态栏下方。

3.0.0 增加了“采集工作台”能力。4.0.0 在设置中增加“能力与存储”工作台，可查看设备 API、无线 ADB、Shizuku、Root 状态、采集总量与最新目录，并安全清理已完成的采集目录。5.x 完成采集清单、历史记录、诊断报告、路径复制、统计细节和无障碍描述。6.0.0 增加 Material 3 深色界面切换，底栏、系统栏和设置页会一起跟随主题变化。 10.0.1 修复 Android 6–7 的进程等待、排序和前台服务兼容性，并使用未导出广播接收器。 10.0.2 统一过去和未来时间滑块，修复两端裁切，并让右上角多边形只在点击时离散跳变。10.0.3 迁移旧的未来时长档位，保证滑块从 30 分钟到 24 小时严格递增。10.0.4 修复无线 ADB 等待期间通知操作不出现的问题，增加“输入端点”手动回退通道，并给应用内二级页面加入独立的左侧边缘返回预览手势。10.0.5 修复连接状态页面刷新滞后，采集清单改为逐文件操作，支持单文件导出和长按查看正文。

- ADB 模式和 Root 模式。ADB 模式是默认入口，Root 模式只在用户明确选择并通过 `su` 授权后启用。Android 11 及以上的首次引导会先请求通知权限，再提供直接无线 ADB 入口和 Shizuku 入口。
- 三种中文主模式。过去读取已经发生的历史日志，使用 24 档小时滑块，最右侧是“无限”并代表设备保留的全部日志，长按滑块可输入任意小时数。未来是持续日志，可选 30 分钟、1、2、4、6、12、24 小时档位或自定义分钟数。现在读取最近约 5 分钟的快照。
- 定时采集。可以按手机时间选择未来的开始时间，再按持续小时数或自定义分钟数运行，使用系统 AlarmManager 触发一次持续采集。
- 单个应用、多个应用和全局日志。多应用会为每个应用分别生成文件，应用过滤基于 `pidof` 和 logcat `--pid`，不会读取应用私有目录。
- 日志预设。基础诊断、完整日志、崩溃与 ANR、网络问题、电量与性能。
- 系统状态。进程、包列表、内存、图形、电池、网络和 DropBox 诊断信息。
- Root 增强项。尝试读取 dmesg、pstore 和 `/proc/last_kmsg`，失败项会留下说明。
- ADB 能力探测。每次采集生成 `CAPABILITIES.txt`，记录设备 API、shell 身份、logcat 缓冲区大小和命令成功率。
- 分享前压缩。日志只写入应用专属 Documents 目录，分享操作会先压缩为 zip。
- Material 3 Expressive 界面。使用 Google Jetpack Compose Material 3 1.5.0、`MaterialShapes` 和 `NavigationBar` 容器。底部导航栏只保留三个大图标，不显示重复文字。过去、未来、现在三个图标共用圆形、Cookie 六边形、Pentagon 五边形和 Sunny 多边形循环，每次点击都会旋转一周并切换到下一个形状。选中形状保持当前多边形，不会点击后立即跳回圆形。导航栏先保证 96dp 内容高度，再消费系统导航栏安全区，增加底部高度和对比度，使用独立的淡蓝色容器层级，避免被手势条覆盖。右上角设置按钮使用同一组动态多边形语言，图标更大、更清晰。卡片与按钮使用 Material 3 形状比例，保留滚动内容底部空间。
- Material 3 设置页。右上角使用 Material 3 设置图标，进入二级设置页后可以查看 AGPL-3.0-or-later 协议、GitHub 仓库、Kadb、Kadb mDNS、Shizuku 和 Material 3 上游项目链接。
- 控件规范统一。主界面、引导页和设置页的填充按钮、描边按钮、文字按钮、图标按钮、分段按钮、卡片和时间滑块统一使用 Material 3 间距、触控高度和圆角。过去时间滑块采用音乐播放器式粗轨道、大圆形拖拽点和无刻度视觉。
- 灵动滚动。主界面保留原生纵向滚动，底栏在向上查看内容时自动收起，向下返回时重新出现。日志区域底部留有可滚动空间，触及边缘时会有轻微回弹，不会把日志内容固定在底栏后面。
- 交互细节。未来模式只保留真实有效的持续时长选择，移除没有接入业务的重复开关。切换过去、未来、现在时卡片有轻量过渡，刷新应用列表不会清空已经选定的包名，Root 检测失败会自动回到 ADB 模式。

## ADB 授权和能力边界

Android 11 及以上现在有两条真正分开的路径。选择“设置并连接无线 ADB”后，日志助手会打开系统无线调试页面并启动一个前台监听服务。服务使用 [Kadb mDNS](https://github.com/flyfishxu/Kadb/blob/main/docs/mdns.md) 自动发现 `_adb-tls-pairing` 和 `_adb-tls-connect` 端点，不要求用户填写 IP、配对端口或连接端口。用户在系统页面点击“使用配对码配对设备”后，直接在日志助手的状态栏通知 RemoteInput 中输入 6 位配对码。这个通知由服务持有，关闭日志助手页面不会中断流程，配对码也不会写入页面或持久化配置。配对完成后，服务使用开源 [Kadb](https://github.com/flyfishxu/Kadb) 完成 SPAKE2 配对并连接本机 `adbd`。如果 mDNS 被虚拟机或厂商网络阻断，通知栏还提供“输入端点”回退操作，格式为 `IP:配对端口:连接端口`。通知栏配对交互参考了 [Shizuku 的 AdbPairingService](https://github.com/RikkaApps/Shizuku/blob/master/manager/src/main/java/moe/shizuku/manager/adb/AdbPairingService.kt) 的 RemoteInput 设计，实际 ADB 授权仍由日志助手自己的服务完成。选择“从 Shizuku 获取”时，Shizuku 只负责先获得自己的 shell 能力，日志助手再通过 [Shizuku API](https://github.com/RikkaApps/Shizuku-API/blob/master/README.md) 请求本应用权限。详见 [Shizuku 官方设置指南](https://shizuku.rikka.app/guide/setup/)。

没有直接无线 ADB 配置、Shizuku 或其他 bridge 时，应用仍会用本地 shell 采集可见的有限信息，并在界面标明“本地 shell（未授权 ADB）”。应用不会把这个降级路径冒充成 ADB，也不会把失败命令标记为成功。

真正的上限由以下因素共同决定：设备的 logcat 缓冲区大小、Android 版本、SELinux、厂商权限策略、目标应用 UID、应用是否 debuggable，以及是否授予 Root。`CAPABILITIES.txt` 会把这些结果落盘，便于对比不同设备。

10.0.6 将采集清单升级为完整历史日志列表。所有采集按最新在上方显示，每个文件都有独立分享按钮，长按可进入多选并批量分享，单击名称打开内置查看器，快速双击名称可重命名。采集目录按原始采集时间排序，重命名不会把旧采集错误移动到顶部。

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

正式包使用下面的命令生成。

```powershell
./gradlew test assembleRelease
```

Debug 包保留未压缩的 Compose、资源和调试信息，便于开发，因此体积会明显大于 Release。发布包启用了 `minifyEnabled true` 和 `shrinkResources true`。仓库 Release 页面中的 APK 使用当前开发机的测试签名，正式商店或长期分发前应替换为项目持有人保管的 release keystore。

也可以在 Android Studio 打开项目。源码采用 Java 17、Gradle 9.9.4、Android Gradle Plugin 9.4.1、Jetpack Compose Material 3 和 Google Material Components。主界面右上角的“关于与开源”会显示 ADB 相关依赖地址。界面设计说明见 `docs/ui-design.md`。直接无线 ADB 使用 [flyfishxu/Kadb](https://github.com/flyfishxu/Kadb) 和其 mDNS 模块，两个依赖采用 Apache-2.0。通知栏配对交互参考 [Shizuku AdbPairingService](https://github.com/RikkaApps/Shizuku/blob/master/manager/src/main/java/moe/shizuku/manager/adb/AdbPairingService.kt)，仅采用其公开的交互思路，具体配对实现保持在日志助手自己的服务中。依赖声明和许可证来源已经记录在构建配置中。

完整的第三方源码、许可证和贡献列表见 [`THIRD_PARTY.md`](THIRD_PARTY.md)。

## 隐私和安全

日志可能包含通知内容、账号标识、网络地址、崩溃堆栈和应用行为。分享前必须检查内容。采集服务带超时和 256 MB 目录上限，Root 命令仅使用明确列出的只读命令。报告中不会上传任何日志。

首次引导会按这个顺序检查能力。第一项是 Android 13+ 的通知权限，第二项是“无线调试 / ADB shell 通道”说明，第三项是 Android 6–9 在写共享目录时才需要的存储权限，应用列表使用 `QUERY_ALL_PACKAGES` 的包可见性能力。ADB 不是可以由 APK 通过 manifest 直接申请的运行时权限，必须由开发者选项、配对码、Shizuku 或外部 bridge 建立授权。

## 开源协议

本项目采用 **GNU Affero General Public License v3.0 or later（AGPL-3.0-or-later）**。详见 `LICENSE`。如果你把本项目作为网络服务提供，也需要向用户提供对应源代码。

