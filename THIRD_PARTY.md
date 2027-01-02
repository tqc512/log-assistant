# 第三方源码与贡献列表

日志助手保持 AGPL-3.0-or-later。界面使用 Google Jetpack Compose Material 3 1.5.0、MaterialShapes 和 Google Material Components。下面列出无线 ADB 传输和配对交互参考的项目。

| 项目 | 用途 | 许可证 | 地址 |
| --- | --- | --- | --- |
| Kadb | Android 端 ADB 配对、连接和 shell 传输 | Apache-2.0 | [flyfishxu/Kadb](https://github.com/flyfishxu/Kadb) |
| Kadb mDNS 文档 | 自动发现 `_adb-tls-pairing` 和 `_adb-tls-connect` 服务 | Apache-2.0 | [Kadb mDNS](https://github.com/flyfishxu/Kadb/blob/main/docs/mdns.md) |
| Shizuku AdbPairingService | 通知栏 RemoteInput 配对码交互的设计参考 | Apache-2.0 | [AdbPairingService.kt](https://github.com/RikkaApps/Shizuku/blob/master/manager/src/main/java/moe/shizuku/manager/adb/AdbPairingService.kt) |
| Shizuku API | 可选的 Shizuku 授权桥接 | Apache-2.0 | [Shizuku-API](https://github.com/RikkaApps/Shizuku-API/blob/master/README.md) |

Shizuku 的配对服务只作为公开交互设计参考。日志助手没有把配对码交给 Shizuku，也没有把 Shizuku 的实现复制到自己的服务中。无线 ADB 配对由 `WirelessAdbPairingService` 通过 Kadb 和 Kadb mDNS 完成。
