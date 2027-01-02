# 日志助手 7.0.0

## 本次更新

- 能力与存储页新增“探测 ADB 能力上限”。
- 探测使用当前可用的 Root、无线 ADB、Shizuku 或本地 shell 通道。
- 只读检查 SDK、设备信息、shell 身份、logcat 缓冲区、第三方应用列表、DropBox，以及 Root 下的 dmesg、pstore 和 last_kmsg。
- 报告明确记录成功、失败和设备限制，帮助理解 ADB 能拉到什么。
- 版本号更新为 7.0.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
