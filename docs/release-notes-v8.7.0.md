# 日志助手 8.7.0

## 本次更新

- ZIP 压缩包按文件名排序写入。
- 同一份采集内容重复导出时结构更稳定，便于校验和对比。
- 版本号更新为 8.7.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
