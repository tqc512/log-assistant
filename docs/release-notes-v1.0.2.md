# 日志助手 1.0.2

## 无线 ADB 配对修复

- 删除无线 ADB 弹层中的 IP、配对端口、配对码和连接端口输入框。小白只需要打开系统无线调试并点击“使用配对码配对设备”。
- 新增 `WirelessAdbPairingService` 前台服务。服务通过 Kadb mDNS 自动发现 `_adb-tls-pairing` 和 `_adb-tls-connect` 端点，页面关闭后仍继续监听。
- 配对码改为从系统状态栏通知的 RemoteInput 输入，行为参考 Shizuku `AdbPairingService` 的公开交互设计。配对码不写入页面，也不保存到持久化配置。
- 配对成功、失败、等待和停止状态都在同一条通知中更新，通知提供“停止监听”操作。
- 关于与开源页面和 `THIRD_PARTY.md` 增加 Kadb、Kadb mDNS、Shizuku 参考源码和 Shizuku API 的贡献地址。
- 液态玻璃底栏减少重复玻璃层和矩形蒙层，收窄模糊采样边界，降低底色不透明度，改用圆角表面裁剪并减小阴影、折射强度。拖动保持硬件渲染，低版本兼容底栏移除不必要的软件图层。

## 构建验证

- `./gradlew --no-daemon test assembleRelease` 通过。
- APK 已通过 `apksigner verify`，v1、v2、v3 签名均为 true。
- API 35 模拟器启动了配对弹层，点击“开始监听配对”后确认前台服务和“日志助手正在搜索无线调试”通知出现。
- APK SHA-256：`EB6FDDA184D7B5B37DB0A2EDCAF27788458932617C2B7C9A918194A1B765218C`

此构建使用开发机测试签名，正式分发前请替换为项目持有人保管的 release keystore。



