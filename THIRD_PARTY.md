# 第三方源码与贡献列表

日志助手保持 AGPL-3.0-or-later。下面的项目用于界面、无线 ADB 传输和配对交互参考，相关许可证随各上游仓库发布。应用内“关于与开源”也会显示这些地址。

| 项目 | 用途 | 许可证 | 地址 |
| --- | --- | --- | --- |
| LiquidGlassBar | 液态玻璃悬浮底栏的同源实现和拖拽交互 | 以仓库 NOTICE 为准，包含 GPL-3.0-or-later 来源声明 | [wzhdgithub/LiquidGlassBar](https://github.com/wzhdgithub/LiquidGlassBar) |
| KernelSU | LiquidGlassBar NOTICE 中记录的底栏相关来源 | GPL-3.0-or-later | [tiann/KernelSU](https://github.com/tiann/KernelSU) |
| Kadb | Android 端 ADB 配对、连接和 shell 传输 | Apache-2.0 | [flyfishxu/Kadb](https://github.com/flyfishxu/Kadb) |
| Kadb mDNS 文档 | 自动发现 `_adb-tls-pairing` 和 `_adb-tls-connect` 服务 | Apache-2.0 | [Kadb mDNS](https://github.com/flyfishxu/Kadb/blob/main/docs/mdns.md) |
| Shizuku AdbPairingService | 通知栏 RemoteInput 配对码交互的设计参考 | Apache-2.0 | [AdbPairingService.kt](https://github.com/RikkaApps/Shizuku/blob/master/manager/src/main/java/moe/shizuku/manager/adb/AdbPairingService.kt) |
| Shizuku API | 可选的 Shizuku 授权桥接 | Apache-2.0 | [Shizuku-API](https://github.com/RikkaApps/Shizuku-API/blob/master/README.md) |

Shizuku 的配对服务只作为公开交互设计参考。日志助手没有把配对码交给 Shizuku，也没有把 Shizuku 的实现复制到自己的服务中。无线 ADB 配对由 `WirelessAdbPairingService` 通过 Kadb 和 Kadb mDNS 完成。
