# 日志助手 10.0.1

## 本次更新

- 修复 Android 6–7 上的 Java 排序和进程等待 API 兼容性，不再依赖 API 24/26 才提供的方法。
- 前台服务停止逻辑按系统版本选择兼容调用，Android 11+ 的通知气泡配置也增加版本保护。
- 主界面状态广播统一使用未导出接收器，减少外部应用伪造采集状态的风险。
- 保留 10.0.0 的安全诊断包功能。

## 验证

- `./gradlew --no-daemon test lint assembleRelease`
- lint 无 error，保留的内容是依赖版本和本地化建议 warning。
- APK 使用本机 Android debug.keystore 进行可安装验证签名，正式分发前应换成项目自己的生产签名密钥。
