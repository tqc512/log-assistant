# 日志助手 6.7.0

## 本次更新

- 最新采集摘要新增递归文件数量。
- 文件数量和总大小一起显示，便于发现采集提前中断。
- 版本号更新为 6.7.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
