# 日志助手 1.6.0

## 动态形状统一

- 右上角设置按钮放大到 64dp，齿轮图标更清晰。
- 设置按钮继续循环播放圆形、六边形、八边形和柔和多边形。
- 点击设置按钮会重新开始一轮旋转和形变。
- 底部导航栏复用同一组 Material 3 Expressive 形状语言。

## 底部导航栏

- 移除“过去 / 未来 / 现在”文字，底栏只保留三个大图标。
- 图标尺寸调整到 36dp，三个触控区域保持等宽。
- 每次点击都会旋转一周并切换到下一个动态多边形。
- 保留无障碍 contentDescription，TalkBack 仍然可以识别三个模式。
- 保留系统点击音效、触感反馈和 Morph 过渡。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- Debug Kotlin、Java 编译通过
- Release APK v1、v2、v3 签名验证
- API 35 Android Emulator 安装启动验证
