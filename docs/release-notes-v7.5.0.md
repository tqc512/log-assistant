# 日志助手 7.5.0

## 本次更新

- ADB 能力探测报告增加生成时间。
- 保存、复制或分享的报告都能和一次具体探测对应。
- 版本号更新为 7.5.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
