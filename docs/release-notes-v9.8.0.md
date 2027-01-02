# 日志助手 9.8.0

## 本次更新

- 能力与存储页显示已保存的 ADB 能力报告数量。
- 统计只读取应用专属 diagnostics 目录，不扫描原始日志正文。
- 版本号更新为 9.8.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
