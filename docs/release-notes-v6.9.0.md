# 日志助手 6.9.0

## 本次更新

- 设置页从 PackageInfo 读取并显示真实安装包版本。
- 不再依赖手工维护的版本文字，后续发布版本会自动同步。
- 版本号更新为 6.9.0，6.x 十个版本完成。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
