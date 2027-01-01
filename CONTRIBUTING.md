# 参与贡献

提交前请运行 `./gradlew test` 和 `./gradlew assembleDebug`。新增日志命令时请同时更新 `docs/adb-capabilities.md`，说明命令在普通 shell 和 Root 下的预期差异，并为拒绝场景保留可读错误信息。

新增 Android 版本支持时，请使用对应 SDK 和至少一台真实设备验证前台服务、通知权限、定时触发和日志缓冲区行为。
