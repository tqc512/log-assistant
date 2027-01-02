# 日志助手 9.6.0

## 本次更新

- 新增 ZIP 归档排序单元测试。
- 测试覆盖文件名排序和归档顺序，降低后续回归风险。
- 版本号更新为 9.6.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
