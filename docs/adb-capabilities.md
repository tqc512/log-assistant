# ADB 日志能力矩阵

这份说明描述日志助手会如何探索当前设备，而不是承诺每台设备都可以读取所有项目。

| 能力 | ADB shell | Root | 备注 |
| --- | --- | --- | --- |
| `logcat -b main/system/crash` | 通常可用 | 可用 | 缓冲区容量由 `logcat -g` 决定 |
| `events`、`radio` 缓冲区 | 取决于 ROM | 通常可用 | 厂商经常限制 radio |
| `logcat --pid` | 取决于 Android/UID | 可用 | 需要能解析目标进程 PID |
| `dumpsys activity processes` | 通常可用 | 可用 | 只读系统服务快照 |
| `pm list packages -f` | 通常可用 | 可用 | 不等于应用私有文件访问 |
| `dumpsys meminfo/gfxinfo` | 通常可用 | 可用 | 目标应用可能需要额外权限 |
| `dumpsys dropbox --print` | 部分 ROM | 可用范围更大 | 可能包含敏感信息 |
| `dmesg -T` | 通常拒绝 | 取决于 SELinux | Root 也可能被内核策略拒绝 |
| `/sys/fs/pstore`、`/proc/last_kmsg` | 通常拒绝 | 设备相关 | 目录可能不存在或被清空 |

## 采集方式

- 现在模式会用 `logcat -d -T` 请求最近约 5 分钟，实际范围受 ROM 缓冲区和时间戳解析限制。
- 过去模式会按用户选择的小时数把 `logcat -T` 作为起点。选择全部保留、上次开机或上次关机前时，会读取 ROM 当前保留的完整缓冲区并把选择写进元数据。
- 未来模式使用 `logcat -T 1` 加前台服务轮询。这样能兼容不同 ROM 的 logcat 行为，也能在应用后台运行时更新状态。
- 多应用模式为每个目标包单独生成命令和文件，避免不同应用的输出混成一份难以过滤的文本。

## 不会做的事情

日志助手不会读取其他应用的私有目录，不会绕过 Android 的授权弹窗，不会伪造“完整 bugreport”，也不会把不成功的命令静默丢弃。每个命令的错误会写进对应的 `.log` 文件或能力报告。
