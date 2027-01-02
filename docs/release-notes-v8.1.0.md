# 日志助手 8.1.0

## 本次更新

- 分享前自动清理应用缓存中 7 天前的日志 ZIP。
- 清理只作用于分享缓存，不会删除采集目录和能力报告。
- 版本号更新为 8.1.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
