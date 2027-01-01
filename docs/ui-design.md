# 底栏设计说明

主界面使用三个中文主模式“过去 / 未来 / 现在”，底部是悬浮半透明圆角栏，选中项会跟随滑动切换上方内容。

我们评估过几个开源 liquid glass 方案。`vvccwang/android-liquid-glass` 是基于 Jetpack Compose 和 Backdrop 的 Android 参考实现，`woojaeHEO/PrismGlass` 提供了 Compose 导航栏、拖拽跟手和 Android 13+ 的 AGSL 光学效果。它们都要求引入 Compose 和较新的 Android 版本，而日志助手当前需要覆盖 Android 6.0（API 23）并保持 Java + Material 2 的低依赖构建，所以当前使用 MaterialCardView 的半透明、描边、圆角和阴影做兼容性优先的近似实现。

如果未来把最低版本提升到 Android 8.0 或更高，可以在不改变三模式状态模型的前提下，把这个底栏替换为上述开源 Compose 组件。采集逻辑和 UI 状态已经分离，替换不会改变日志文件格式。
