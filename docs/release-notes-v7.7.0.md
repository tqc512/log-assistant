# 日志助手 7.7.0

## 本次更新

- 能力探测命令超时会在报告中明确标注。
- 超时阈值为 5 秒，帮助区分设备响应慢和权限受限。
- 版本号更新为 7.7.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
