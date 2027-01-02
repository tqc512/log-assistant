# 日志助手 9.2.0

## 本次更新

- 能力与存储页在可用空间低于 100 MB 时显示清理建议。
- 清理建议只提示，不会自动删除任何目录。
- 版本号更新为 9.2.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
