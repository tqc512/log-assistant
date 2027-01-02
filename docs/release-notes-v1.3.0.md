# 日志助手 1.3.0

## Material 3 交互升级

- 底栏选中形状改用 Material 3 官方 `Cookie6Sided`、`Diamond` 和 `Pill`。
- 底栏点击增加系统点击音效和触感反馈。
- 底栏图标增加 360° 旋转过渡，选中指示器增加缩放过渡。
- 删除主界面旧的“关于与开源”按钮。
- 右上角改为 Material 3 设置图标。
- 新增独立的 Material 3 二级设置页。
- 设置页集中展示 AGPL-3.0-or-later、GitHub 仓库、Kadb、Kadb mDNS、Shizuku 和 Google Material 3 上游项目。
- 应用图标重新设计为 Material 3 圆形容器加圆角日志卡片。

## 验证

- `./gradlew --no-daemon test assembleRelease`
- API 35 Android Emulator 安装启动验证
- 底栏过去、未来、现在三种模式点击验证
- 设置入口、设置页返回和上游链接入口验证
