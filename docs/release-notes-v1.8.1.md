# 日志助手 1.8.1

## 动画与对比度修复

- 设置按钮点击时保留当前多边形动画相位，不再把形状重置为圆形。
- Material 3 Compose 选中容器统一改用更清晰的 `#BCC9FF`。
- 继续保留淡蓝色底栏外层、96dp 内容高度和导航栏安全区处理。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK v1、v2、v3 签名验证
- GitHub 远端文件哈希验证
