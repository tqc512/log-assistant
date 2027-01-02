# 日志助手 8.5.0

## 本次更新

- 分享前校验 ZIP 文件存在且大小大于零。
- 压缩异常会显示错误，不会把空文件交给系统分享面板。
- 版本号更新为 8.5.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
