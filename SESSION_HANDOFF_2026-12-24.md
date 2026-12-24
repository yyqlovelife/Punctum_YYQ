# Punctum 开发交接 · 2026-12-24 · Android 0.7.3 / 93

用户已确认普通大图和胶片投影的 HDR 高光、进退场和换片过渡，以及图集列表和大图的状态栏行为。本次将两项改动合并发布，验收后只调整版本号。iOS 保持 0.5.10 / 60。

## 从哪里继续

- 开发主线为 GitHub `main`，本次版本对应 [android-v0.7.3](https://github.com/yyqlovelife/Punctum_YYQ/tree/android-v0.7.3)。上一提交 [a1663c3](https://github.com/yyqlovelife/Punctum_YYQ/commit/a1663c30c12e708574a1f83b2e9f41bc094fa9de) 已包含原生 16:9 设备的方图修正。本次两个功能适用于各屏幕比例。
- 已验收的安装包为 `APK/Punctum-0.7.2-92-status-bar.apk`，其中已含 HDR 增强。升号后的签名包为 `APK/Punctum-0.7.3-93.apk`。包内对照结果和哈希见[发布核验](docs/RELEASE_VALIDATION_2026-12-24.md)。
- GitHub 交付源码、配置、测试和文档。安装包与签名资料留本机，Google Drive 未更新。

## HDR 如何工作

1. **原图和缩略图分开。** `PhotoStill.kt` 与 `DetailImagePipeline.kt` 为大图保留系统解出的增益图和颜色信息。`PunctumApplication.kt` 与 `GalleryImageCache.kt` 让列表、首页及看片台继续使用普通缩略图。胶片投影的光晕另用普通亮度副本。
2. **一个浏览页面管理一个窗口。** `PhotoHdrWindow.kt` 只根据实际解码并挂载的照片决定是否启用 HDR。普通大图等入场完成，胶片等开灯、进入完成且投影揭幕达到 90%。首次激活前等待 48 毫秒过滤快速掠过的画面，亮起 280 毫秒、淡出 150 毫秒。实况播放和退出浏览时让出静态照片的 HDR 请求，进入后台时恢复原窗口设置。
3. **换片和强度分别处理。** `PhotoHdrRange.kt` 保留横滑两端各 8% 的容错，中间按位置平滑变化。相邻两张 HDR 持续激活。只预取、没有出现在画面上的照片不会触发增亮。
4. **高光目标为原增量的 1.5 倍。** `PhotoHdrShader.kt` 按线性亮度计算。普通白色记为 1，原亮度 2 的目标为 2.5。三个颜色通道等比例缩放，最亮通道接近屏幕上限时减小增幅。Android 15 及以上在系统给出更高显示余量时补偿原增益图的权重，避免重复增强。
5. **缩放共用渲染。** `OriginalPhotoTiles.kt` 让底图和原图分块使用相同增强逻辑。区域解码缺少增益图时，从底图中取方向、位置及边缘相符的部分。缓存预算计入增益图。

Android 14 及以上需要硬件加速、支持 HDR 的屏幕和可用增益图。Android 14 使用普通底图与系统 HDR 混合过渡，Android 15 及以上可调节窗口目标和增益图。无法获取实时显示余量或增强着色器不可用时，保留系统 HDR。Android 13 及以前、不支持 HDR 的屏幕和普通照片沿用原显示路径。

## 状态栏由谁控制

`MainActivity.kt` 中，明信片和票根的列表在大图后面持续挂载。`GalleryStatusBar.kt` 统一判断状态栏，只有大图及返回过程均已结束、列表首项索引和滚动偏移都为 0 时才显示。只露出标题的一部分仍算离开顶部。

`DetailScreen.kt` 只控制应用自己的工具栏。显示工具栏或销毁大图时都不要单独恢复系统状态栏。列表标题和工具栏保留稳定的顶边间距，避免系统栏变化引起布局跳动。胶片看片台保留原有全屏控制。

## 复查入口

- 自动化测试见 `PhotoHdrRangeTest.kt` 和 `GalleryStatusBarTest.kt`。覆盖高光增量、增益补偿、往返滑动、相邻照片组合、精确到顶和跨图返回。
- [交互验收表](design-qa.md) · [升号前实测和升号后构建](docs/RELEASE_VALIDATION_2026-12-24.md) · [Android 更新日志](changelog/android.md)
