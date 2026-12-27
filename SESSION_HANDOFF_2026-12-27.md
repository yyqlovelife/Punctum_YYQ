# 观止 Android 0.7.4 / 94 开发交接 · 2026-12-27

## 从哪里继续

本次以 `android-v0.7.3` 的 `82b568e3123edb705f8d14643db43b648cd4000a` 为基线。已验收的试用源码提交为 `b8c9cbcadded52ac686eb211670bf2b5b5faf903`，Git 文件树为 `7fd8676ad0b41ab6b3835e236277fb42e87cad3d`。相对该提交，`app/` 只调整 `versionName` 和 `versionCode`。iOS 仍为 0.5.10 / 60，本次只同步文档入口。

用户确认了 `0.7.3-preview / 93` 的使用体验。正式版必须在持有原签名的开发机上构建为 `com.punctum.gallery`，沿用原证书。请按[签名与覆盖升级](docs/RELEASE_VALIDATION_2026-12-27.md#正式包构建和核验)核对，再交付 APK。禁止以 `preview` 或 `debug` 作为覆盖升级包。保留旧正式应用及其数据。

## 保存的入口与约束

- `DetailScreen.kt` 在点保存时锁定当前照片、文字及版式。保存期间显示右上角进度，拦截重复点击，保留关闭和系统返回取消。`DetailExport.kt` 在 IO 协程中串行执行导出，完成写入后才反馈成功。
- `OriginalImageSource.kt` 复用原图分区解码，`OriginalTileGeometry.kt` 处理八种 EXIF 方向。动态照片读取静态部分。在系统无法分区解码时，只有在预算内才尝试全尺寸解码。不要回退到屏幕预览图，也不要把 RAW 内嵌的低分辨率预览视为原尺寸。
- `DetailPrint.kt` 与 `CompactPortraitCaption.kt` 按照片宽度重绘文字。16∶9 竖图双列的追加高度为 `round(width × 640 / 1440)`。单列按可用宽度、实际行数与间距排版。换设备、字号或信息项后，导出的高度可能不同。
- `PrintGeometry.kt` 在分配内存前检查尺寸和溢出。可用预算取剩余 Java 堆的一半与 128 MiB 中较小的值。常规成品用质量 95 的 JPEG。PNG 原图、超出 JPEG 尺寸或位图预算的成品使用 `StreamingPng.kt` 分段写入 RGB8 / sRGB。每带约一百万像素以内，最多 512 行。无法按原尺寸完成时明确报错。
- Android 10 及以上通过 MediaStore 待发布记录写入 `DCIM/Punctum`。取消与异常会尝试清除未完成记录。Android 8 和 9 沿用文件写入后登记的路径。原照片的 HDR 浏览、动态播放与静态 SDR 导出各自独立。

## 单张照片的展示文字

`CaptionEditor.kt` 负责长按与三行编辑。单列、双列左栏及胶片投影按各自字体和字号测量。计算时包含机型前缀、编号及时间与地点同行的宽度。字素计数与实际显示宽度共同约束输入，超宽整段拒绝，允许继续删除和合法替换。

`PhotoCaptionStore.kt` 将与原值不同的字段以照片 URI 为键写入应用私有的 `punctum_photo_captions`。缺失字段继续使用原值，空字符串隐藏一项，恢复原值并确认后移除覆盖。旧数据无需迁移。确认前只编辑草稿。移动或重新导入导致 URI 变化时，不保证沿用旧文字。正式版与试用版的数据独立。

## 下一步复查

1. 按[交互验收](design-qa.md)核对长按、输入超宽、取消、跨照片、重进、保存和恢复原值。
2. 对照[验收样张](docs/ANDROID_FULL_RESOLUTION_CAPTION_PREVIEW_2026-12-27.md)检查照片方向、完整像素及信息区。保存进度不能进入成品。
3. 在原 Mac 的原项目目录构建并校验签名。记录 APK 字节数、SHA-256、唯一签名证书指纹和实际源码提交。覆盖安装后单独记录旧图集、排序和访问权限的回归结果。标签 `android-v0.7.4` 应指向核验过的正式构建源码，保留旧标签。
