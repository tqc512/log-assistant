# 日志助手 7.1.0

## 本次更新

- ADB 能力探测结果支持复制。
- ADB 能力探测结果支持通过系统分享面板发送。
- 分享内容只包含能力探测文本，不会附加原始日志文件。
- 版本号更新为 7.1.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
