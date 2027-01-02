# 日志助手 7.9.0

## 本次更新

- 能力探测报告补充 Android 11 及以上无线调试提示。
- 同时说明 Android 6–10 主要依赖 USB ADB 或 Shizuku。
- 版本号更新为 7.9.0，7.x 十个版本完成。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
