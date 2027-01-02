# 日志助手 6.8.0

## 本次更新

- 最新采集清单支持递归列出子目录文件。
- 清单使用相对路径和大小展示，压缩日志、Root 日志和厂商目录都能看见。
- 版本号更新为 6.8.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
