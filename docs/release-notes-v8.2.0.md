# 日志助手 8.2.0

## 本次更新

- 确认分享后显示“正在压缩采集目录”提示。
- 压缩完成后才打开系统分享面板，失败时显示原因。
- 版本号更新为 8.2.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
