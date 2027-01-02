# 日志助手 9.4.0

## 本次更新

- 定时采集因空间不足跳过时，系统日志记录精确可用字节数。
- 便于根据真实边界排查后台采集未启动原因。
- 版本号更新为 9.4.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
