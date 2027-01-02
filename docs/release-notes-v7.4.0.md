# 日志助手 7.4.0

## 本次更新

- ADB 能力探测结果标题显示成功项目和受限项目数量。
- 受限包含命令失败或执行错误，详细原因仍保留在报告正文。
- 版本号更新为 7.4.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用仓库签名密钥签名并通过 apksigner v1、v2、v3 校验。
