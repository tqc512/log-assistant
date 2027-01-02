# 日志助手 8.8.0

## 本次更新

- ZIP 分享 Intent 增加 ClipData URI 授权。
- Android 11 以上系统分享接收方获得文件读取权限时更稳定。
- 版本号更新为 8.8.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
