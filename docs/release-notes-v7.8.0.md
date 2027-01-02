# 日志助手 7.8.0

## 本次更新

- 能力与存储页的最新采集摘要新增递归文件数量。
- 文件数量和总大小并列展示，方便发现采集提前中断。
- 版本号更新为 7.8.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
