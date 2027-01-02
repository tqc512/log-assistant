# 日志助手 1.8.0

## 底栏对比度

- 底部导航栏容器改用独立的淡蓝色层级，不再和页面背景混在一起。
- 选中形状继续使用更高对比度的 primary container。
- 保持 96dp 内容高度和系统导航栏安全区处理。

## 形状和安全区

- 选中形状保持当前多边形，点击后继续向下一个形状 Morph。
- 设置按钮背景和描边使用更清晰的对比度。
- `NavigationBar` 显式消费 `navigationBarsPadding`，避免手势条遮挡。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- APK v1、v2、v3 签名验证
- GitHub 远端文件哈希验证
