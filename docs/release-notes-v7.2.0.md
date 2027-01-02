# 日志助手 7.2.0

## 本次更新

- 每次 ADB 能力探测自动保存纯文本报告。
- 报告写入应用专属 `Documents/diagnostics` 目录，不需要额外存储权限。
- 报告对话框显示保存路径，方便小白找到文件。
- 版本号更新为 7.2.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
