# 日志助手 9.1.0

## 本次更新

- 主页面最近采集卡片新增应用可用空间。
- 可用空间和最近采集大小一起展示，减少开始采集前的判断成本。
- 版本号更新为 9.1.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
