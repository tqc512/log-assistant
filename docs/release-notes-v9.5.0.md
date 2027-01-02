# 日志助手 9.5.0

## 本次更新

- 新增 StorageGuard 统一存储保护类。
- 主页面、能力与存储页和定时采集共用 100 MB 最低可用空间阈值。
- 版本号更新为 9.5.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
