<p align="center">
  <img src="iOS/Punctum/Punctum/Assets.xcassets/AppIcon.appiconset/Punctum-AppIcon-1024.png" width="160" alt="Punctum 图标">
</p>

<h1 align="center">Punctum · 观止</h1>

<p align="center"><strong>为回看而生的影像画廊</strong></p>

Punctum 直接映射设备里的系统图集，让照片以摄影画册与展览的方式被重新观看。保留作品原比例、拍摄时间、地点和影像参数，通过自然手势浏览、筛选与整理照片。

## 当前版本 · 2026-12-24

| 平台 | 版本 / 构建号 |
|---|---|
| Android | **0.7.3 / 93** |
| iOS | **0.5.10 / 60** |

## Android 0.7.3 · HDR 高光与沉浸看图

在支持 HDR 的 Android 14 及以上设备上，打开带有可识别增益图的照片，可以看到灯光、反光等亮部逐渐亮起。明信片和票根的大图、胶片上方的投影照片都支持。首页、列表、EXIF 和底部看片台保持普通亮度。

高于普通白色的亮度增量，目标比默认 HDR 渲染提高 **50%**。接近屏幕上限时逐渐收住，保留高光层次。放大时保持同一套效果，滑到普通照片或退回列表时平滑淡出。原片和系统亮度设置不变。

明信片和票根的图集列表只在顶部显示状态栏。离开顶部即隐藏，点开大图或唤出工具栏时继续隐藏。退出大图后，以列表最终停留的位置为准。胶片看片台延续原有全屏显示。

## 原生 16:9 屏幕适配

仅原生屏幕长宽比严格为 16:9 的 Android 设备在竖屏全屏时启用，覆盖各品牌和型号。其他屏幕、横屏和多窗口保留原布局。

120 胶片首页图集间距为 20dp。明信片底部牛皮纸高 56dp，完整展示两行英文，侧边 PUNCTUMS 底纹随米色卡面排布。普通大图页按照片方向安排信息，竖图双列，横图和方图使用同一套较小字号。方图靠顶部显示，照片长边比短边多 2% 以内均按方图处理。屏幕比例不使用这个容差。见[适配范围](SESSION_HANDOFF_2026-12-15.md)和[方图修正](https://github.com/yyqlovelife/Punctum_YYQ/commit/a1663c30c12e708574a1f83b2e9f41bc094fa9de)。

## 首页名言

三个首页模式共用 32 句影像名言。单击名言，文字下沉并回弹后，会随机切换到不同的一句。[历史下载 · Android 0.7.1/91](https://drive.google.com/file/d/1t2jHWr5FWHVBIBKuGYCsLvpvrcd9cCsy/view?usp=drivesdk)

## 原图高清与快速切图

普通大图与胶片投影共用原图加载管线。默认画面按真实显示像素从原文件解码，移除固定 1800 像素上限；放大或超大、超长照片通过原图分块补足细节。小图保持自身分辨率。

- 当前图优先，提前准备左右各 5 张；限定并发、取消过期请求，并按照片修订状态更新缓存。
- 列表继续使用轻量缩略图路径，滚动停稳后准备大图，快速滑动时暂停后台准备。
- 原图分块兼容 EXIF 方向和透明图片，避免坐标错误、透明区域重复叠色。
- 胶片幕布纹理缓存复用，减少换片时重复绘制。界面保留已验收的颜色、布局与光影。

诺贝尔实测覆盖冷进入、列表快滑、连续快切、拖动分页、缩放、格式与删除取消。左右预取窗口记录达到 `11/11`。胶片拖动短样本 P95 从 32ms 降至 13ms，边缘快切从 77ms 降至 40ms；短样本仍存在掉帧，不能据此承诺所有设备和任意原图零耗时。详见[原图验证](docs/ANDROID_ORIGINAL_DETAIL_VALIDATION_2026-11-05.md)。

## 四张照片组成一卷首页

图集最新四张照片拼成通栏 120 胶片，下方使用原始纸纹片签。英文使用内置 Averia Serif Libre，中文使用思源宋体；标题黑色，时间和数量灰色。数量文案统一为 `Stories Behind xx Photographs`，明信片和票根使用各自英文标题字体。

其他比例的胶片首页继续以诺贝尔机型固定校准：三种模式首卡上沿一致，首屏完整呈现三卷及纸栏，第三条纸栏底部贴齐屏幕；不按屏幕高度自动均分。整卷点击保留下沉反馈。旧胶片首页及回退开关保留，凹印和替换字体试验保持停用。

首页进入图集前核对完整列表缓存，避免旧封面闪回；新照片高清缩略图成功后再替换当前画面，避免露出空底。封面请求有修订缓存键、限定解码尺寸和异步过期结果保护。

## 胶片投影与选片

上方为深色织纹幕布，下方为白色发光选片台，看大图与选片在同一页完成。

- 默认空幕布配文为 **观止，岂止于观**，无句号；选片后以 1.2 秒开片、亮起并轻展开。
- 横向拖动时照片跟手分页；左右边缘点按立即快切。向上拖动只抬起照片，保留删除圆钮与收拢动效，不显示教学提示语；实际删除在退出图集时统一确认。
- 投影支持 1–5 倍双指缩放、单指平移和双击还原，裁切边界为整个投影区域；下方选片台保持不动。缩放中暂停切图和上滑删除，还原后恢复。
- 选片台每页 3 列 × 2 行，保留 120 胶片边框、稳定编号和轻微角度。进入时保持可辨识的中性暗态，点击实体开关手动开灯；过曝后约 2.4 秒回落到中性白。系统禁用动画时直接显示终态。
- 选片台熄灯时禁止翻页、选片和长按，开灯后恢复操作。
- 图像完整保留原比例；更多菜单可切换 EXIF，参数状态跨换片保留。按住列表删除仍须确认，取消时保留照片和当前投影。

明信片、票据模式保留各自列表及大图体验。常规大图同样支持 1–5 倍缩放、平移和双击还原；Android Motion Photo 与 iOS Live Photo 保留各自原有大图播放入口。

## 验证与交付边界

0.7.3 / 93 已通过 Release 构建、签名校验和 99 项单元测试。与 PYU110 上验收的 0.7.2 / 92 包相比，APK 内只有版本清单变化。见[本版实测与发布核验](docs/RELEASE_VALIDATION_2026-12-24.md)。

32 句版通过 Release 构建、78 项单元测试、Lint 和签名核验。确认全部 32 句已写入安装包，云端 APK 下载后与本地文件的 SHA-256 一致。[32 句版交付记录](SESSION_HANDOFF_2026-11-16.md)

11 月 8 日的模拟器验证涵盖三个模式的 10 次换句、取消按压和关闭系统动画。[名言彩蛋验证](docs/ANDROID_HOME_QUOTE_VALIDATION_2026-11-08.md)

11 月 5 日原图高清与快速切图已在诺贝尔手机验证并获用户验收，临时媒体清理已完成；对应安装与测量仅适用于当日包。该次升号包及 GitHub 标签/Release 记录保留在[历史发布核验](docs/RELEASE_VALIDATION_2026-11-05.md)，与 11 月 16 日同为 0.7.1/91 的安装包通过日期和 SHA256 区分。

GitHub 保存源码、资源、测试、版本配置与文档。Android 源码标签为 [android-v0.7.3](https://github.com/yyqlovelife/Punctum_YYQ/tree/android-v0.7.3)。本地签名包为 `APK/Punctum-0.7.3-93.apk`。本次未更新 Google Drive。安装包、签名资料、本机配置、用户照片和原始设备记录均不纳入 Git。

## 本地开发

Android 使用 Android Studio 打开仓库根目录，JDK 17。包名 `com.punctum.gallery`，最低 API 26，目标 API 35。

```sh
./gradlew :app:assembleDebug
./gradlew :app:assembleRelease :app:lintRelease :app:testReleaseUnitTest
```

Release 使用本机 `punctum-release.jks` 与 `local.properties` 的签名配置，资料单独迁移。

iOS 工程位于 `iOS/Punctum`，最低 iOS 17，Bundle Identifier 为 `com.chessyyq.punctum`。必要时运行 `xcodegen generate`；未签名 IPA 构建脚本为 `iOS/Punctum/scripts/build-unsigned-ipa.sh`。

## 文档入口

- [更新索引](CHANGELOG.md) · [Android 日志](changelog/android.md) · [iOS 日志](changelog/ios.md)
- [最新交接](SESSION_HANDOFF_2026-12-24.md) · [总交接与历史](PUNCTUM_HANDOFF.md) · [0.7.3 发布核验](docs/RELEASE_VALIDATION_2026-12-24.md)
- [原图与快切验证](docs/ANDROID_ORIGINAL_DETAIL_VALIDATION_2026-11-05.md) · [投影缩放](docs/ANDROID_FILM_PROJECTION_ZOOM_VALIDATION_2026-11-04.md) · [性能与颜色](docs/ANDROID_FILM_PROJECTION_PERF_VALIDATION_2026-11-03.md)
- [设计与交互](design-qa.md) · [日志维护规则](changelog/README.md) · [产品需求](PRD/PRD-Punctum观止.md)

历史版本、安装包与验收边界保留在带日期的交接及验证记录中。
