# 日志助手 7.3.0

## 本次更新

- 能力探测报告自动清理 30 天前的旧文件。
- 清理只作用于应用专属 diagnostics 目录，不触碰原始采集日志。
- 版本号更新为 7.3.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
