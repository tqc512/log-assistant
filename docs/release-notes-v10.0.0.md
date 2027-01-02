# 日志助手 10.0.0

## 本次更新

- 能力与存储页新增“导出安全诊断包”。
- 诊断包包含设备、授权通道、采集统计、最近采集摘要和已保存的 ADB 能力报告。
- 诊断包不自动复制原始日志正文，适合小白提交给开发者前先做安全检查。
- 通过系统分享面板导出，并使用 FileProvider 和 ClipData 授权。
- 版本号更新为 10.0.0。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK 使用本机 Android debug.keystore 进行可安装验证签名，并通过 apksigner v1、v2、v3 校验。正式分发前应换成项目自己的生产签名密钥。
