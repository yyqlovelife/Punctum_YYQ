# Punctum 开发交接

## 当前交付 · 2026-12-24 · Android 0.7.3 / 93

用户已在 PYU110 上验收 HDR 高光增强和状态栏修复。Android 由 0.7.2 / 92 升至 **0.7.3 / 93**。与验收包对照，仅 APK 内版本清单变化。iOS 仍为 0.5.10 / 60。

- 普通大图和胶片上方投影支持 HDR。超过普通白色的亮度增量以放大至原有的 1.5 倍为目标，接近上限时平缓过渡。首页、列表、EXIF、光晕和看片台保持普通亮度。
- 明信片、票根由列表与大图共同控制状态栏。仅列表精确回到顶部且大图已退出时显示。保留胶片看片台的全屏行为。
- GitHub 主线为 `main`，本版标签为 [android-v0.7.3](https://github.com/yyqlovelife/Punctum_YYQ/tree/android-v0.7.3)。签名包 `APK/Punctum-0.7.3-93.apk` 留本机。本轮未更新 Google Drive。

[接续开发](SESSION_HANDOFF_2026-12-24.md) · [构建、实测与验证边界](docs/RELEASE_VALIDATION_2026-12-24.md) · [交互验收](design-qa.md)

## 历史交付 · 2026-12-15 · Android 0.7.2 / 92

仅原生屏幕长宽比严格为 16:9 的 Android 设备在竖屏全屏时启用，覆盖各品牌和型号。其他屏幕、横屏和多窗口保留原布局。 用户确认发布范围为所有原生 16:9 机型。PYU110 是实机验收样机。

120 胶片首页图集间距调整为 20dp。明信片底部牛皮纸加高到 56dp，完整展示两行英文，侧边 PUNCTUMS 底纹随米色卡面排布。普通大图页按照片方向安排信息，竖图双列、横图单列，近方图保留原排版。

屏幕判断统一走 Native16x9Layout.kt，2% 的容差只用于照片。诺贝尔 PJW110 继续沿用原有参数。详见[本次交接](SESSION_HANDOFF_2026-12-15.md)。iOS 仍为 0.5.10/60，Google Drive 未更新。

## 历史交付 · 2026-11-20

11 月 20 日同步到 GitHub `main` 的更新包含用户选定的四句及交付记录。三个首页模式共用 **32 句**，Android 版本为 **0.7.1/91**。

11 月 16 日签名包已通过构建、78 项测试、Lint、包内 32 句检查及云盘下载核验。[Google Drive APK](https://drive.google.com/file/d/1t2jHWr5FWHVBIBKuGYCsLvpvrcd9cCsy/view?usp=drivesdk) · [交付记录](SESSION_HANDOFF_2026-11-16.md)

## 首页文案补充 · 2026-11-12

用户选定的四句已追加到首页名言库，原 28 句保留，共 **32 句**，三个模式共用；点击下沉动效与随机排除当前句的逻辑保持。新增内容为：

- 总有一处细节，替整张照片说话
- 那一眼的心动，值得再看一眼
- 拍下一个人，也拍下你看他的方式
- 想不明白的时候，出去拍一张

Android 版本保持 0.7.1/91。本次为源码文案更新，尚未重新打包或上传；下方 11 月 8 日云端 APK 及 GitHub 同步记录保留为此前 28 句版本的交付状态。

## 首页名言彩蛋 · 2026-11-08

三个模式首页单击影像名言，只让文字下沉、回弹后随机换一句；排除当前句，无背景框或 Ripple。用户已反馈效果很好，并授权上传 GitHub。**Android 0.7.1/91 严格保持，iOS 不变；本轮源码和文档已同步 GitHub 并读回核对。**

本轮完成三模式模拟器累计 10 次换句、取消按压和关闭动画验证；78 项单元测试、Release、Lint（0 错误、17 条既有警告）及签名通过。**本次未进行实体手机验证**，用户认可与模拟器验证分别记录。包内保留此前熄灯时禁用翻页、选片与长按的修改。

最新 [Google Drive APK](https://drive.google.com/file/d/1KzDPCjohrFJFWV9BkAQbmE8WWZ0A6O4o/view?usp=drivesdk) 已下载读回核对：40,227,232 字节，SHA256 `648754efb1f5737d657cf00979873bac364192d4b3aa26b569577b8962cbac3f`。源码提交 [`577c210`](https://github.com/yyqlovelife/Punctum_YYQ/commit/577c210737dd422e3a097cf10fe48c9920c0da72) 的 260 个文件完整树已逐项核对；当前入口为 [11 月 8 日交接](SESSION_HANDOFF_2026-11-08.md)和[同步核验](docs/GITHUB_SYNC_VALIDATION_2026-11-08.md)。

本轮仅同步源码、文档和云端 APK 链接，不传二进制；已有 `android-v0.7.1`、`android-v0.7.0` 标签和 Release 保持原状。下方为按日期保留的历史，历史包使用各自 SHA256 区分，不能作为本次装机结论。

## 历史本地修改 · 2026-11-06

看片台熄灯时禁止左右翻页、点选投影及长按；开灯恢复，重新关灯再次锁定。0.7.1/91 保持，已保留数据安装诺贝尔并完成开关灯交互验证；78 项测试、Release、Lint、签名及设备包哈希通过。本轮未上传远端，正式发布历史以下方 11 月 5 日记录为准。最新入口：[11 月 6 日交接](SESSION_HANDOFF_2026-11-06.md)。

## 历史发布结论 · 2026-11-05

用户已验收 **Android 0.7.0/90 原图高清与快速切图体验**，明确要求升一个补丁版本并同步 GitHub。本轮已发布 **Android 0.7.1/91**，只升号、保留验收效果；iOS 维持 **0.5.10/60**。

/91 已完成 Release、Lint（0 错误、17 条既有警告）、78 项单元测试与签名。正式包 `APK/Punctum-0.7.1-91.apk` 及同内容别名 `APK/Punctum-0.7.1-release.apk` 为 40,227,232 字节，SHA256 `3bf363a530f543ac15387e7dd48ac6594172ff5a510438b588b3fdccc6a8d974`。与已验收 /90 逐项 ZIP 比较仅 AndroidManifest.xml 变化，全部 DEX、资源和素材一致。GitHub 源码提交 `2941510`、独立标签及 Release 已发布并核对，256 个文件完整树一致。签名 APK 已在本地生成；附件上传遇到本机网络写入错误（Permission denied / EACCES），当前 Release 无 APK 附件。本轮未安装 /91，未更新 Google Drive。最新执行入口为 [11 月 5 日交接](SESSION_HANDOFF_2026-11-05.md)，发布结果集中写入 [本次发布核验](docs/RELEASE_VALIDATION_2026-11-05.md)。

[0.7.1 Release](https://github.com/yyqlovelife/Punctum_YYQ/releases/tag/android-v0.7.1) · [源码提交](https://github.com/yyqlovelife/Punctum_YYQ/commit/294151056027aecdaa1e3a1b42f6f8c59ef8a9af)。签名证书 SHA256 为 `413b0241791e433edb2257e84bc7304b4669b48002fdfc1ec24eee1a08657daf`。

### 已完成的 /90 验收与交付

- 诺贝尔手机已保留数据安装最终原图优化包，设备独立读回 APK 与本地 SHA256 一致；用户已明确确认体验。
- 22 张临时测试媒体和临时画廊已清理，其他媒体保留；原测试图集仍为 15 张，手机停在第 1 张投影，临时日志标签已恢复。**清理已经完成，不再运行旧清理步骤。**
- Google Drive 已交付并读回核对：[已验收 /90 下载](https://drive.google.com/file/d/184c7vu9ZlQlRyfNrYFIBf_jT-bzh-2GC/view?usp=drivesdk)。文件 `Punctum-0.7.0-90-original-detail.apk`，40,227,228 字节，SHA256 `f1b4c9664e619efb7e8efbeaf54e6c5e12ba428c2938d04c4aab9fe6108d9f89`。
- Release、Lint（0 错误、17 条既有警告）、78 项单元测试、签名通过；实测覆盖列表、冷入、快切/滑动、缩放、透明 PNG、HEIC 与删除取消。

### 本轮实现与保留约束

普通大图和胶片投影共用原图加载、真实显示像素底图及原图分块，移除固定 1800 像素上限；当前图优先、左右各 5 张预取、限定并发和过期请求取消。列表缩略图路径保持轻量，停稳后准备大图。幕布纹理缓存减少重复绘制，最终 UI 未接入预模糊光影试验。具体数据和限制见 [原图验证](docs/ANDROID_ORIGINAL_DETAIL_VALIDATION_2026-11-05.md)。

保留投影 1–5 倍缩放及区域裁切，横向拖动分页、边缘点按快切、照片独立上滑、删除圆钮与动效；胶片上滑不显示教学提示语。投影空状态准确文案为 **观止，岂止于观**，不加句号。接替照片的颜色交接、旧封面闪回与高清替换闪黑修复一并保留。

首页继续保留四张最新照片的 120 拼接、Averia Serif Libre 英文与思源宋体中文、黑色标题、灰色时间数量、用户纸纹贴图和按压下沉。`Stories Behind xx Photographs` 跟随各模式英文标题字体。诺贝尔固定布局保持首卡上沿 653px、胶片 354px、纸栏 122px、卷间 165/166px、第三纸栏底部 2412px；不按屏幕高度均分。旧首页及 `FilmStripHomeEnabled` 回退保留，凹印/替换字体试验停用。图集内手动开灯、24% 暗片、曝光节奏与比例不重新设计。

### 发布与接续规则

实际实现目录为 `/Users/80400763/Documents/Punctum`。这次不启动 L3、不改 iOS，不重做已验收 UI。GitHub 源码主线、`android-v0.7.1` 标签与 Release 均已核对；旧 `android-v0.7.0` 标签继续指向 /77。APK 附件上传失败，正式包保留本机，不进入 git 树；用户媒体、原始设备日志、签名及本机配置保持忽略。

本轮不更新 Google Drive，也未安排 /91 手机安装。11 月 3–5 日早先的“待装机、USB 断开、待清理”均为阶段历史；以本节及当前发布核验为准。

历史过程见 [11 月 3 日](SESSION_HANDOFF_2026-11-03.md)、[11 月 4 日](SESSION_HANDOFF_2026-11-04.md)、[11 月 2 日](SESSION_HANDOFF_2026-11-02.md)；下方保留早期决策和验收边界，不作为当前版本状态。

---

## 0.7.0 正式锁版 · 2026-10-30 · Android 0.7.0/77

用户已确认最终开灯与过曝观感，作为重要升级将版本从0.6.0提升至0.7.0。锁定/76的图像和交互实现，仅更新版本号及发布文档。新增完整黑色120正方形胶片、橙色PUNCTUM 800与序号、手动拟物开关、透光过曝与逐渐回落、暗部层次保留，以及沉浸布局、顶部菜单与缩略图边缘修整。

GitHub `main` 已完成源码与文档上传，源码提交 `89831a0`，211文件完整树逐项核对一致。锁版标签 `android-v0.7.0`；诺贝尔PJW110已保留数据升级0.7.0/77并核对安装包哈希。发布核验文档补充提交位于源码提交之后。

正式APK：`APK/Punctum-0.7.0-release.apk`。最新交接入口为 [2026-10-30交接](SESSION_HANDOFF_2026-10-30.md)，构建、安装与远端核验见 [发布记录](docs/RELEASE_VALIDATION_2026-10-30.md)。用户认可的参数与验收状态以本节及新交接为准；下方/76及更早记录均为历史。iOS保持0.5.10/60，未移植；后续未明确要求Demo时直接修改正式App，不主动维护Demo。

## 图像过曝加强 · 2026-10-30 · Android 0.6.0/76

用户认可/75的透光方向后，照片峰值编码增益从2.2提高到3.0，约增加一档曝光；峰值原图保留量从12%调到8%，加强亮部溢出，同时保留暗部轮廓。底板、黑边、时长、稳定原色和绘制路径不变，仅修改正式App。

58项单测、Release、Lint、签名通过。APK：`APK/Punctum-0.6.0-film120-transmission-76.apk`。当前接续以/76为准，/75与以下版本保留为历史。

## 透光曝光修正 · 2026-10-30 · Android 0.6.0/75

照片开灯峰值改用乘法曝光近似，取消点亮后整张加白；暗部保留轮廓，高光先过曝，同时保留少量原图细节，再平滑恢复原色。底板、120黑边、手动开关和既有时间不变。仅更新正式 App；用户未明确要求 Demo 时，后续默认不维护或发布 Demo。

58 项单测、Release、Lint、签名和安装包拉回哈希通过；保留数据覆盖安装 PMA110。当前包 `APK/Punctum-0.6.0-film120-transmission.apk`，见 [验证记录](docs/ANDROID_FILM_TRANSMISSION_VALIDATION_2026-10-30.md)。本轮未上传 GitHub/NAS，iOS 未改；以下为历史。

## 当前接续 · 2026-10-30 · Android 0.6.0/74

选片台已改为样图中的黑色 120 胶片边框，缩略图中心正方形裁剪，橙色 PUNCTUM 800、稳定随机双位数、双三角及从 1 起的照片序号。框图和数字图集复用网页资源；黑色片基独立控制曝光，峰值仍保留边框轮廓。手动开灯、横向开关、无方形按压反馈及高位更多菜单保留，投影仍显示原始画幅。

已保留数据安装 PMA110（[设备标识已省略]），56 项单测、Release、Lint、签名与设备安装包哈希一致。APK 为 `APK/Punctum-0.6.0-film120.apk`；实机确认黑边过曝、回黑与翻页后序号及随机码稳定，详见 [120 验证](docs/ANDROID_FILM120_VALIDATION_2026-10-30.md)。本轮未提交上传应用 GitHub/NAS，iOS 未改。以下 /73 等均为历史。

## 手动开灯与精修 · 2026-10-30 · Android 0.6.0/73

胶片图集每次进入保持熄灯，取消自动倒计时；标题右侧换成 34×18dp 的骨白/炭灰横向机械拨动开关（48dp 触控区）。手动开灯即进入过曝与细节恢复，再点关灯；关灯取消未完成的开灯动画。关闭系统动画时，也先保持熄灯，手动开灯后直接终态。按压反馈仅限本体，去掉矩形 Ripple。

更多入口移至投影右上，顶部 4dp、右侧 20dp，原生菜单字体/配色/圆角/图标/菜单项保持原样。投影顶部留白至少 48dp，避开竖向 3:4 影像。灯板从峰值 RGB 253/253/253 在约 2.4 秒内单向平滑回落至中性 232/232/230，拉开稳定态和过曝差距；保留胶片原色恢复及现有裁切、抗锯齿。/72 是此前手动开关试装阶段，/73 为本次反馈后的版本。

已保留数据覆盖安装 PMA110；51 项单测、Release、Lint、签名和拉回安装包哈希通过。实机按压本体外像素差为零，近 3:4 投影与菜单图标间隔 46px，录屏显示稳定暗态、手动开灯与逐步回落。见 [验证记录](docs/ANDROID_MANUAL_LIGHT_VALIDATION_2026-10-30.md)。APK：`APK/Punctum-0.6.0-manual-light-switch.apk`。本轮未提交或上传 GitHub/NAS，iOS 未改；以下为历史。


## 入场修复 · 2026-10-30 · Android 0.6.0/71

修复进出胶片图集时首页顶部跳动：首页顶部留白改用不受状态栏显隐影响的固定系统安全区。将入场就位后的熄灯等待由 900ms 缩至 150ms；仅跳过参考曲线前 750ms 的恒定暗态，后续过曝和细节恢复保持 /70 的原速度及颜色。含 280ms 入场，缓存已就绪时额外动效等待约 430ms，图片准备时间另计。

49 项单测、Release、Lint（0 错误、17 条既有警告）、签名验证通过。已保留数据覆盖安装 PMA110，包 `APK/Punctum-0.6.0-film-entry-fix.apk`；安装包拉回哈希一致。录屏和 UI 坐标确认首页顶部进出前后一致、暗停缩短。见 [验证记录](docs/ANDROID_FILM_ENTRY_VALIDATION_2026-10-30.md)。下方 /70 为此前版本；本轮未上传 GitHub/NAS，iOS 未改。


## 本地正式接入 · 2026-10-30 · Android 0.6.0/70

将用户已确认的网页开灯预演接入原生胶片图集。页面就位后保持 900ms 中性暗态，台面、胶片框和小缩图亮度固定；开灯直接进入过曝，随后按同一份参考曲线恢复细节，去掉额外黄染，最后台面为 RGB 248/247/243，胶片恢复原色。每次重入播放，选片和翻页不重播；系统禁用动画直接显示终态。保留沉浸布局、4:3 中心裁切、抗锯齿和投影手势。

48 项单测、Release、Lint（0 错误，17 条既有警告）、签名通过；已保留数据覆盖安装当前连接的 PMA110。安装包 `APK/Punctum-0.6.0-film-light-table.apk` 与拉回的 base.apk 哈希一致。实机录屏确认稳定暗态、过曝与细节回落；详见 [验证记录](docs/ANDROID_FILM_LIGHT_TABLE_VALIDATION_2026-10-30.md)。本轮未提交或上传 GitHub/NAS，iOS 未改。下方 /69 等为历史。


## 最新接续 · 2026-10-26

最新本地 Android **0.6.0/69**，包 `APK/Punctum-0.6.0-film-lamp-soft.apk`。用户否定 /68 的近黑与过快亮起；当前暗片为 **24% 亮度**，画面可辨，页面就位后暗停 **400ms**，再用 **1200ms / LinearEasing** 同步渐亮。白框、文字和台子不变。已保留数据安装换接的诺贝尔 **PJW110**，拉回核对哈希一致；PMA110 仍为 /68。本轮连续截图验证暗态、过渡和全亮；最终观感待用户体验。见 [开灯验证](docs/ANDROID_FILM_LAMP_VALIDATION_2026-10-26.md)。以下 /68 参数仅为历史，不能回退成默认。

最新为本地 Android **0.6.0/68**，包 `APK/Punctum-0.6.0-film-lamp.apk`。每次进入胶片图集，小缩图先以 2.5% 亮度暗停，等页面展开、首屏图片准备后停 200ms，再用 160ms 同步恢复原色；台面、胶片框与文字不变，配系统 CLOCK_TICK 触感。共享 Animatable 仅在缩略图绘制阶段读取，保留 /67 抗锯齿；翻页、排序及选片不重播，系统禁用动画立即全亮。PMA110保留数据安装与 APK 哈希核对通过；见 [开灯验证](docs/ANDROID_FILM_LAMP_VALIDATION_2026-10-26.md)。本轮未提交上传，iOS 未改，下方版本均为较早记录。

最新为本地 Android **0.6.0/67**，包 `APK/Punctum-0.6.0-film-edge-fix.apk`。在 /65 基础上修复缩略图四边硬锯齿：`FilmThumbnail` 复用 Coil 取图，源位图中心取 4:3，再用抗锯齿与滤波绘制，替代窗口 Crop+硬裁切。/66 离屏尝试未解决，已撤回。已保留数据安装 PMA110并拉回核对哈希一致。实机验证见 [边缘记录](docs/ANDROID_FILM_EDGE_VALIDATION_2026-10-26.md)。本轮仍未提交上传；以下 /65 是同日较早记录。

用户随后换接 PMA110，同一 /65 已保留数据安装并拉回核对哈希；已打开反转胶片“风光信仰”图集供体验。PJW110 的安装记录保留为本日较早阶段。

本地 Android **0.6.0/65**：胶片图集隐藏状态栏、移除选片台底部整行并加高投影，影像参数开关移至“更多”；缩略图统一横向 4:3 居中裁切铺满，投影仍完整原比例。标题、时间数量和胶片间距收紧，胶片整体上提，底部新增 20dp 留白。最终包 `APK/Punctum-0.6.0-immersive-film.apk` 保留数据安装 PJW110。本轮工作区改动未提交上传；10 月 23 日 GitHub 上传基线为 `5ad81c7` /63。iOS 未改。见 [本轮验证](docs/ANDROID_IMMERSIVE_FILM_VALIDATION_2026-10-26.md)，下方均为历史记录。

## GitHub 源码同步 · 2026-10-23

本次同步 Android **0.6.0/63** 的列表长按立即确认、媒体管理授权及取消后删除角标清理，包含源码、版本配置、资源、测试和文档。iOS 保持 **0.5.10/60**。不包含 APK/IPA、签名资料、本机配置及私有设备记录。下方“未上传”描述保留为 10 月 22 日至本次同步前的历史状态；最新交接见 [2026-10-23 交接](SESSION_HANDOFF_2026-10-23.md)。

## 最新接续 · 2026-10-23

先读 [新对话交接](SESSION_HANDOFF_2026-10-23.md)：本地 0.6.0/63 的列表删除及取消角标修复尚未提交上传；GitHub 仍为 0.6.0/61。最新包曾安装 PMA110，当前接入 PJW110 未核对安装状态。本次仅整理交接，以下为历史记录。

## 本地修复：取消删除后清理角标 · 0.6.0/63

明信片与票据共用的普通列表在按住完成后、打开确认窗前立即隐藏删除进度图标；手势结束/取消统一在 finally 清理，避免取消弹窗后图标残留。两个模式各连续执行两次长按/取消和一次 400ms 提前松手，照片保留、无残留图标。当前包 `APK/Punctum-0.6.0-delete-badge-reset.apk`，44 项单测、Release、Lint、签名通过，保留数据安装 PMA110（末尾 L2N00000）并拉回核对哈希一致。未实际删除照片，未上传 GitHub/NAS。

## 本地修复：0.6.0/62 · 2026-10-22

所有列表长按完成后立即弹观止删除确认，确认前照片及当前投影不变；取消保留，胶片列表不再攒到退出图集时确认。当前手机已确认媒体管理授权；单张/批量缺少权限时先走一次授权，临时测试图已验证一次观止确认即进入系统回收站，无第二个系统弹窗。明信片、票据、反转胶片均验证长按与取消。投影上滑/原大图的批量退出确认保留。

当前包 `APK/Punctum-0.6.0-list-delete-confirm.apk`，44 项单测、Release、Lint、签名及 PMA110 保留数据安装、哈希核对通过。仅临时测试图执行真实移入回收站并清理，用户原照片未删。本轮未再次上传 GitHub/NAS。详见 [列表删除验证](docs/ANDROID_LIST_DELETE_CONFIRM_VALIDATION_2026-10-22.md)。此前 0.6.0/61 的 GitHub 发布记录为历史阶段。

## 当前接续：Android 0.6.0 正式发布 · 2026-10-22

Android **0.6.0/61** 正式发布：上次 GitHub 0.5.9/59，开发试用版 0.6.0/60，本次构建号递增。用户已确认最终 1.2 秒投影节奏。iOS 保持 **0.5.10/60**，本轮未改。

反转胶片图集采用幕布与六格横向分页选片台合一；空幕布中央轻显“选择一张胶片，重映一段时光”；点片开片亮起 1.2 秒、左右边缘/横滑直接快切。原比例图片、横图与 EXIF 同 24dp 边距、竖图独立高度、参数常驻与空隙居中、必要时中心最多抬升 18dp。居中名称/时间数量，左返回右更多，切换排序后菜单不收起。下方按住与投影上滑加入待删除，退出图集统一确认，取消恢复；按住保留右上角进度图标，暗色蒙层已撤回。白色底板覆盖至导航区域并避让控件。

正式包 `APK/Punctum-0.6.0-release.apk`；Release、签名、Lint（0 错误/17 条既有警告）和 44 项单测通过。用户换接的新 PMA110 安装与远端上传核验见 [发布记录](docs/RELEASE_VALIDATION_2026-10-22.md)。用户确认与真实系统删除测试分开记录；本轮未删除用户照片。

首页保持旧样式，四张堆叠/黑色片基仅为设计探索，用户已暂缓；旧大图缩放和 Motion Photo 入口未移植至新选片台。完整迭代见 [选片台验证](docs/ANDROID_FILM_REVIEW_VALIDATION_2026-10-22.md)，新接续见 [本轮交接](SESSION_HANDOFF_2026-10-22.md)。以下带日期旧记录中的包、版本、未验收/未上传状态按各自阶段理解。

## 双端最新验收与发布 · 2026-10-10

用户已明确将近期 Android 与 iOS 改动全部视为验收通过。版本保持 **Android 0.5.9/59、iOS 0.5.10/60**；本次授权将全部近期源码、资源、测试、构建配置和说明同步到 GitHub `main`。最新功能、安装包和验证范围见 [本次发布汇总](docs/RELEASE_VALIDATION_2026-10-10.md)。下方旧“待验收”“未提交／未上传”、空 IPA 目录及旧测试数量均为各自日期的历史记录；用户验收状态以本节为准。未执行的测试或真机操作保留原证据边界。


## Android 保留缩放 · 2026-10-10

Android **0.5.9/59** 大图已支持松手保持倍率与位置、放大后单指移动、双击复原；最大 5 倍。放大期间避免误触翻页/删除/Live Photo，复原后恢复原操作；返回或切后台清理缩放。iOS **0.5.10/60** 未改。

最新 APK `APK/Punctum-0.5.9-retained-zoom.apk` 已保留数据安装 OPPO PMA110，设备拉回包与本地哈希一致：`668d95dae00985b33cb62c3673392a3a5230ba706283495bf774fd55fdb5aad0`。34 项单测、Release、Lint（0 错误/17 条既有警告）、签名通过，真机横竖图保持/移动/复原、切后台及返回列表已验证；本次手感尚待用户确认。此前新用户标题字号源码跟进也纳入此包，未清数据测试开屏。

本轮保留全部已有改动，版本不变，没有提交上传。最新接续见 [10 月 10 日交接](SESSION_HANDOFF_2026-10-10.md)，具体范围见 [保留缩放验证](docs/ANDROID_RETAINED_ZOOM_VALIDATION_2026-10-10.md)。下方“最新包”和旧松手回弹行为按历史阶段理解。

## 最新交接状态 · 2026-10-08

最新接续以 [10 月 8 日交接](SESSION_HANDOFF_2026-10-08.md) 为准，给新 AI 的 [视觉评估 prompt](docs/GALLERY_VISUAL_REVIEW_PROMPT_2026-10-08.md) 已整理。下一步先评估进入图集后的照片列表页，等用户选择方案再改代码。

- **Android 0.5.9/59**：5 倍缩放、350ms 整体进出、返回文字淡出裁切、去风格和排序右下已获用户确认；新用户标题单行为后续源码跟进，未重新打包安装。
- **iOS 0.5.10/60**：同步排序、当前图集前台刷新、4 秒完整提示及导航取消、标题单行、删除后照片身份修复均在本地；仍保留排序/风格两行。最终 58 项测试通过为 10 月 6 日模拟器结果，原 iPhone 图库同步和删图后点击仍待验收。
- 10 月 8 日复核：Android 最新本地 APK 仍存在且哈希不变；**iOS/IPA 目录当前没有 IPA**，下方旧包路径与哈希仅是历史交付记录。私有截图与原始测试结果仍在本机忽略目录。
- 本地 HEAD 与 GitHub main 均为 `aaaa86be14187401312e98e33e80634cc24a2da8`；10 月 6 日跟进及本轮文档仍未提交上传。全部已有改动保留；本轮只更新文档，没有改源码、版本、打包或重跑应用测试。

下方有日期的“最新”“当前”“待验收”和包状态按各阶段理解；旧 Android 待确认状态已由用户确认取代。

## 最新 iOS 修复 · 删除后点击错位 · 2026-10-06

iOS 仍为 **0.5.10/60**，修复删除返回后列表显示与点击照片可能错位的问题。最新修复包 `iOS/IPA/Punctum-0.5.10-delete-identity-fix-unsigned.ipa`（未签名，使用 AltStore）；58 项测试全部通过、0 跳过，Release 与包检查通过。删除后重新配对、延迟点击、返回定位及真实 RootView 再次打开已在模拟器覆盖，用户原图库仍待 iPhone 复核。Android 0.5.9/59 保留，全部本地改动保留，未提交或上传。详见 [修复验证](docs/IOS_DELETE_IDENTITY_VALIDATION_2026-10-06.md)。下方包和测试状态为此前阶段记录。

## 当前版本 · 2026-10-06

| 平台 | 版本 / 构建号 | 当前状态 |
|---|---|---|
| iOS | **0.5.10 / 60** | 新增系统图集「同步」排序、前台刷新、4 秒完整提示；新用户标题完整单行 |
| Android | **0.5.9 / 59** | 已验收的缩放、动效和排序位置跟进保留，本轮暂不升号 |

最新 IPA：`iOS/IPA/Punctum-0.5.10-unsigned.ipa`（未签名，使用 AltStore）。Release 构建、包完整性及包内版本检查通过。

本次仅 iOS 升级。用户可在系统相册调整图集自定义位置，再切回观止刷新当前同步图集；各图集排序独立保存。完整说明见 [iOS 更新日志](changelog/ios.md)，打包验证见 [0.5.10 验证](docs/IOS_RELEASE_VALIDATION_2026-10-06.md)。真实图库同步仍待 iPhone 验收；没有再次提交上传。下方为此前阶段记录。

## 新增本地跟进 · iOS 同步排序 · 2026-10-06

用户已明确确认 Android 最新本地改动全部验收通过。iOS 本轮新增「拍摄／编辑／同步」三模式；同步保留系统图集自定义位置，回到前台直接刷新当前图集，无需退出重进。首次提示使用用户完整三模式文案、4 秒，退出图集或进入大图立即取消；看过旧提示的用户可再看到一次新说明。

两端仍为 0.5.9/59。iOS 新包为 `iOS/IPA/Punctum-0.5.9-sync-sort-unsigned.ipa`，Release 与包完整性检查通过；真机验收待执行。进出动效与去风格布局仍未同步 iOS。详细实现和测试范围见 [iOS 同步排序验证](docs/IOS_SYNC_SORT_VALIDATION_2026-10-06.md)。本轮未提交上传，全部原有本地改动保留。下方为此前阶段记录，其「iOS 本轮无源码修改」与「Android 最新验收待确认」表述已由本节更新。


## 最新接续 · 2026-10-06

新对话先读 [2026-10-06 总交接](SESSION_HANDOFF_2026-10-06.md)。两端仍为 0.5.9/59。Android 最新本地包为 `APK/Punctum-0.5.9-sort-only-header.apk`：5 倍缩放、350ms 图片文字整体进出、返回文字同步淡出与裁切、去掉风格并将排序移至右下数量行。最新返回与词条位置有开发检查记录，但尚无用户最终明确验收。

iOS 源码本轮未改，仍保留排序/风格两行，进出动效未移植。GitHub `main` 与本地 HEAD 均为 `aaaa86be14187401312e98e33e80634cc24a2da8`；本地后续四个 Kotlin 文件及文档尚未再次提交上传。最新包、证据范围、撤回结论与保护项以上述总交接为准；下方为历史阶段。

## Android 排序词条移到右下 · 2026-10-06

移除图集列表头部的「风格 · 原幅」，将「排序 · 拍摄／编辑」移到原风格位置，与左侧照片数量按基线对齐；原字号、颜色、下沉反馈、首次提示和排序逻辑保留。Android 仍为 0.5.9/59，iOS 未改。Release 通过，`APK/Punctum-0.5.9-sort-only-header.apk` 已保留数据安装 PMA110；实际截图核对无风格词条且位置正确，设备/本地 SHA256 同为 `1681fcb0418b713b18c8ae90ade90f627d672a90bf53298af6f9e20fb690a058`。私人截图留在忽略目录 `docs/verification/2026-10-06/sort-only-header`。本轮尚未再次提交。

## Android 返回文字收边修正 · 2026-10-06（试用待确认）

用户最新录屏指出上一版整体返回时，白色文字仍显示在列表缩略图下方；之前的检查未充分识别过渡中的露字，旧整体返回包不再推荐。本轮保留 350ms 整体缩小，同时让信息透明度按同一进度从 1 降到 0，并将整个内容的裁切下沿逐渐收至图片下沿。图片保持清晰，文字同步缩小、淡出并被收边，不再保持不透明到落位。进入动效、5 倍缩放、返回定位与版本 0.5.9/59 保留。

Release 与 Lint 通过。包 `APK/Punctum-0.5.9-return-text-contained.apk` 已保留数据安装 PMA110，设备/本地 SHA256 一致：`c8b78166c731a14abb0eb64b9b8bcde483fea8d4a7b8b6a266d1df91825cfd62`。已录屏逐帧检查横图 No.17、竖图 No.15 的返回缩小/淡出与落位尾段，快速返回正常，近期未检出崩溃；手感待用户复核。私有证据留在 `docs/verification/2026-10-06/return-text-containment`；原用户录屏未修改。未删除或移动照片，iOS 未改。本轮未再次提交发布。

## Android 本地跟进 · 2026-10-05（返回整体缩回）

用户最新录屏确认返回时文字先退场、图片随后缩回。本轮移除独立的 80ms 信息淡出，让图片、间距与文字共用同一变换层同步缩小，进入与返回均为 350ms；背景按同一进度渐退，内容保持可见直至整体落位。页内左右切图和返回定位规则保留，首页/图集仍为 280ms。大图最大缩放已提高至 5 倍，Android 版本仍为 0.5.9/59。

28 项 Release 单测、Release 与 Lint 通过（0 错误、17 条既有警告）。包 `APK/Punctum-0.5.9-unified-photo-return.apk` 已保留数据安装 PMA110，设备/本地 SHA256 一致：`b9dd170d9a2fe164a1856c73e3e8e34a2e7a85e4d9e7e7f9e9a735b9e91929f5`。录屏逐帧检查横图返回与竖图翻页后返回；连续翻到第 11 张、进入前可见范围之外再返回，目标行上下界 1314/1854，中心 1584，与屏幕中点一致。快速进入后返回正常，近期未检出崩溃。未删除/移动真实照片，iOS 未改，实际手感待用户确认。

接续使用 `SharedPhotoMotion.kt` 的 `DETAIL_MOTION_MILLIS = 350` 与 `DetailMotionEase`；`PhotoFlight.unifiedContent` 同时控制进入和返回，`detailAnchor` 固定返回时未变换的大图基准，支持打断进入后反向返回。已移除 `informationAlpha` 独立信息退场通道；背景透明度与内容缩放分开绘制，避免返回照片过早淡掉。之前“返回先隐去文字再缩回”的记录为旧方案。本地跟进尚未再次提交；已上传的 0.5.9 发布记录在下方。

## 当前接续 · 2026-10-05 · Android 0.5.9 发布

Android 从 0.5.8/58 升级为 **0.5.9/59**。本版主要更新进出页面动效与照片排序方式；用户已确认最新 350ms 整体进入效果稳定，可以发布。

- **进出动效**：列表缩略图展开进入大图，图片、间距与文字作为一个整体完成 350ms 展开；返回先用 80ms 隐去信息，再用 280ms 将图片缩回列表对应位置。页内左右切图保持稳定分页。首页三种邀请卡与图集按来源位置展开/收回，均为 280ms。
- **照片排序**：「排序 · 拍摄／编辑」位于「风格 · 原幅」上方，两行分别与左侧时间、照片数量对齐；一点切换、最新在前，每个图集独立记忆。首次点击提示 2 秒：「可切换按「拍摄时间」或「编辑时间」排序」。编辑模式使用系统文件修改时间，缺失时回退拍摄时间；大图日期、首页封面及时间跨度继续使用真实拍摄时间。
- **新用户开屏**：标题为「Select Exhibition」，正文为「选择一个图集，作为你的第一个画廊」「让每一次回望，都重新感受影像的重量」，移除句号。

发布检查：28 项 Release 单测零失败，Release 构建通过；Lint 0 错误、17 条既有警告，APK v2 签名通过，包内版本核对为 0.5.9/59。正式包 `APK/Punctum-0.5.9-release.apk`，SHA256 `d1b682982631e2b8ca55c6c92c29097be90cf9698402292d6f8d836fdbc761fd`。350ms 同代码试用包已在 PMA110 核对设备包一致并获得用户稳定反馈；正式升号包生成时手机已断开，未完成该包的覆盖安装。

本轮一起同步此前完成的 iOS 排序与开屏文案源码及文档，iOS 保持 **0.5.9/59**，进出动效仍仅 Android 实现。既有 iOS 47 项 XCTest、Release 通过；最新本地 IPA `iOS/IPA/Punctum-0.5.9-onboarding-copy-unsigned.ipa` 的 ZIP 完整性本轮复核通过，iPhone 本轮视觉与真实图库交互仍待真机验证。公开检查见 [发布验证](docs/RELEASE_VALIDATION_2026-10-05.md)。

### 接续保护项

真实源码目录 `/Users/80400763/Documents/Punctum`，GitHub `yyqlovelife/Punctum_YYQ` 的 `main`。本次上传覆盖此前未提交的双端排序、开屏文案及 Android 最终动效，iOS 不再升号。

- `SharedPhotoMotion.kt` 的 `DETAIL_ENTRY_MILLIS = 350`、`DetailEntryEase = (0.32, 0.72, 0, 1)` 仅用于大图进入；`SHARED_MOTION_MILLIS = 280` 用于返回与首页/图集。进入用 `detailNavigationGroup` 将图片和信息放在同一变换层；手势、最终字号和版式保留。页内翻页不得触发来源位置过渡。
- 原返回定位规则保留：最后照片在进入前可见范围内则列表不动，否则先居中目标行再缩回；待删除确认在返回结束后出现。动画关闭或缓存/边界缺失走直接切换或淡出回退。
- 每图集排序与首次提示状态持久化；切换后列表回顶部。拍摄时间仍优先原始 EXIF，编辑时间仅影响当前图集照片顺序。保留已修复的新旧排序刷新稳定性与后台排序取消机制。
- `No.xx`、中文地名、原比例预览、可取消的延迟加载以及原删除/移动链路保留。本轮未实际删除/移动用户照片；第三方工具是否更新修改时间需按用户具体导出流程观察。
- 旧 0.5.8 试用包保留本机用于回退；不恢复已撤回的独立信息淡入或旧右上角排序图标。iOS 尚未移植本轮进出动效。

### 构建与验证

Android 使用 Android Studio JBR，发布检查 `testReleaseUnitTest assembleRelease lintRelease`。iOS 使用现有工程和 `scripts/build-unsigned-ipa.sh`，最新未签名 IPA 保留原 AltStore 安装方式。验证详情见 [动效](docs/ANDROID_SHARED_MOTION_VALIDATION_2026-10-05.md)、[Android 排序](docs/ANDROID_PHOTO_SORT_VALIDATION_2026-10-05.md)、[iOS 排序](docs/IOS_PHOTO_SORT_VALIDATION_2026-10-05.md)。本轮发布前远端 `main` 基线为 `b1eb4b79228f77dd1b2e417e11f4c497245b5257`；源码上传核验已完成，远端 `main` 与本地同为 `f98f6e7ca1d3bfadfa86e848a47e40c9c1ad3080`，完整 171 个文件路径、权限和哈希一致；本次核验记录会作为后续文档提交上传。

## 历史阶段记录

下方旧“当前”“最新包”“版本不变”“待确认”“未上传”等按当时阶段理解，接续以上方 0.5.9 发布章节为准。

## Android 大图整体进入节奏 · 2026-10-05（350ms 试用）

用户认可图片与文字整体展开，反馈 280ms 太快。本轮仅大图进入改为 350ms，并使用 `(0.32, 0.72, 0, 1)` 曲线放缓起步；整体绘制层与最终排版保持。返回图片及首页/图集动效仍为 280ms。上一包 `APK/Punctum-0.5.8-unified-photo-entry.apk` 保留回退。

Release 构建通过，`APK/Punctum-0.5.8-unified-photo-entry-350ms.apk` 已保留数据覆盖安装 PMA110。安装包与设备拉回包 SHA256 均为 `189a61a1701f5a65bc192c0002638447beca39a38229ae634d835cce5a67b21a`。系统相机图集检查整体进入、左右切图与返回，返回列表正常，近期日志未发现崩溃；录屏存于忽略目录 `docs/verification/2026-10-05/unified-photo-entry-350ms`。本次只调整动效参数，未新增测试；版本维持 Android 0.5.8/58。新节奏待用户试用确认，以下为历史方案。

## Android 图片与文字整体展开 · 2026-10-05（试用待用户确认）

按用户新想法，进入大图时图片、原有间距和整块信息由同一个绘制层、同一套 280ms 位移/缩放一起展开，文字随图片一起从小到大；移除上一版进入时的独立文字透明度动画及下沿避让位移。用大图最终照片矩形映射到被点击的缩略图位置，落位后移除变换，最终字体与排版不变。布局准备时保留源缩略图，准备完成后切换到整体内容，避免双图或空白帧。返回仍沿用先隐去文字再缩回图片，页内切图维持正常分页。

最新 `APK/Punctum-0.5.8-unified-photo-entry.apk` 已保留数据覆盖安装 PMA110，设备/本地 SHA256 一致：`8c3b2f9f29519a3433c812b1392073c977a852767043e706dc58894e135790b2`。28 项单测、Release、Lint 通过；有效录屏核对风光信仰 No.13 竖图与 No.14 横图整体展开、正常分页及快速进出，未发现崩溃日志。私有逐帧证据以忽略目录 `docs/verification/2026-10-05/unified-photo-entry` 的 `entry-verified` 和 `landscape-verified` 为准。未删除/移动任何照片，Android 0.5.8/58 与 iOS 不变，实际手感待用户试用。

上一试用包 `APK/Punctum-0.5.8-photo-info-follow.apk` 保留作回退，改前源文件也已保存。接续以本节为准，以下为历史方案。

## Android 图片与信息同步进入 · 2026-10-05（试用待用户确认）

用户反馈上一版“图片结束后再显示文字”有停顿感。进入改为图片放大与 160ms 信息淡入同时开始，整块信息按 `max(0, 当前过渡图片下沿 - 最终图片下沿)` 向下平移；来自列表下半部的图片经过最终信息位置时，文字始终位于图片下方保留原间距。图片落位时文字同时回到原布局，无结束后单独出现的阶段。返回继续沿用上一版先隐去文字再缩回，页内切图逻辑不变。

最新 `APK/Punctum-0.5.8-photo-info-follow.apk` 已安装 PMA110，设备/本地 SHA256 一致：`a3522c56263fe57280927ce4238a5cb353414a66f148703608ef3c3a69545bbc`。28 项单测、Release、Lint 通过，录屏逐帧检查下半部进入时文字跟随间距、上半部进入、正常分页与快速返回，无崩溃日志。原 0.5.8/58 版本号不变，手感仍待用户体验。上一版包 `APK/Punctum-0.5.8-sequential-photo-info.apk` 保留用于回退，本次改前源文件与私有帧在忽略目录 `docs/verification/2026-10-05/photo-info-follow`。接续以本节为准，以下为历史方案。

## Android 图片落位后显示文字 · 2026-10-05（试用待用户确认）

根据最新录屏，取消文字在图片过渡进度 65% 时提前出现。进入先完成 280ms 图片放大，撤下过渡位图并等一帧交接到固定图片，再将整块信息用 120ms 淡入；返回先用 80ms 淡出信息、等一帧，再缩回图片。文字始终参与排版，仅改变透明度，分页逻辑不变。

`APK/Punctum-0.5.8-sequential-photo-info.apk` 已保留数据覆盖安装 PMA110，设备包与本地 SHA256 一致：`012c2bc9868a47ead0d2d1bdbe18c5034fced92021f2a51c415a304805806a6b`。28 项单测、Release、Lint 通过；真机录屏逐帧检查从列表下半部分进入与返回、分页、快速返回，关闭系统动画时文字正常显示，设置已恢复。只调整 Android 的展示时序，0.5.8/58 不变，实际手感由用户试用确认。

回退包保留 `APK/Punctum-0.5.8-stable-photo-motion.apk`，其 SHA256 为 `2ef040729beffadef543c7898e6d7411624cddcfbe3ca09d8b1c2b28899fc051`；本次修改前的 `MainActivity.kt` 与私有 QA 帧保存在忽略目录 `docs/verification/2026-10-05/sequential-photo-info`。接续以本节为准，以下为之前的方案和验证历史。

## Android 大图进入闪动与翻页飞图修复 · 2026-10-05

读取 PMA110 最新 18.7 秒录屏，确认进入大图时列表和底部信息叠着淡入，以及分页改变共享匹配后再次触发缩放。将图片动效改为仅在进入、返回时创建的缓存位图过渡层；页内滑动/点击切图不再参与共享匹配，也关闭图片加载时的微缩放。进入时背景立即遮住列表，图片从原位置放大，信息在落位前最后一段淡入；返回时先布置目标行，再淡出信息并缩回。使用实际窗口高度稳定横图位置，280ms 和原返回定位规则保留。

28 项单测、Release 与 Lint 通过。真机检查横/竖图进入、滑动与点击切图、快速进出、连续点击至第 42 张后的居中返回、系统关闭动画；动画倍率已恢复到原值 1.0。未执行实际照片删除/移动。最新包 `APK/Punctum-0.5.8-stable-photo-motion.apk` 已保留数据覆盖安装，设备与本地 SHA256 一致：`2ef040729beffadef543c7898e6d7411624cddcfbe3ca09d8b1c2b28899fc051`。iOS 和版本号不变。旧动效包为初版历史记录，接续以本节为准。源码尚未推送 GitHub，视觉手感待用户体验确认。

## Android 从来源位置展开与缩回 · 2026-10-05

参考用户手机最新 15 秒系统相册录屏，新增两组连续动效：缩略图从列表当前位置放大进入大图，返回时缩回对应缩略图；首页明信片、票据、反转胶片卡片分别从被点击的位置展开图集，返回时沿原路径收回。页面继续使用现有颜色、布局、加载提示与排序规则，iOS 本轮未改。

图片使用 Compose 共享元素和照片 URI 对应身份，首页使用实际卡片边界驱动图集表面的位移/缩放；时长 280ms，沿用现有强 ease-out 曲线。大图返回先依旧规则判断是否居中并完成目标行布局，再缩回；动画完成才移除大图和展示待删除确认。图库页固定本次访问的状态栏留白，避免恢复状态栏时出现末帧位移。详情预览复用已缓存缩略图；删除/移动临时画面不参与共享匹配。退出时屏蔽重复触摸，系统关闭动画时直接切换。

28 项单测、Release、Lint 通过。PMA110 已保留数据覆盖安装，设备包与本地 SHA256 均为 `ea00ef61a2cb28db1f0f609c7fee6b3b151103c4a50ee9111bfbf0ffb2a69d9b`。真机录屏检查覆盖三种首页卡片进出、横/竖图进出、连续翻到第 15 张后居中返回、取消一张暂存删除后 1420 张系统相机照片完整保留、快速返回以及系统动画关闭；系统设置已恢复，原始用户录屏保留未修改。开发中的一次票据/DJI 翻页与返回采样共 1056 帧、8 个 janky frames（0.76%，legacy 3.79%，无先前基线）；该采样早于最后的退出触摸保护调整，不能作为所有设备帧率承诺。

最新包 `APK/Punctum-0.5.8-shared-motion.apk` 已装在手机，Android 版本仍为 0.5.8/58。未上传 Google Drive，源码尚未推送 GitHub。私有参考录屏与 QA 帧保存在忽略目录 `docs/verification/2026-10-05/shared-motion`，手机临时 QA 输出已清理。实际手感仍请用户体验确认。

## iOS 图集排序与 Android 对齐 · 2026-10-05

新增各图集独立保存的「排序 · 拍摄／编辑」一点切换，放在「风格 · 原幅」上方，使用相同字号、字距与金色。两行分别与时间、照片数量按 firstTextBaseline 对齐。按键沿用点击下沉动效，切换后列表回顶部并短暂淡入；首次有效点击显示「可切换按「拍摄时间」或「编辑时间」排序」2 秒，已读状态跨重启保存。

编辑模式按 PHAsset.modificationDate 最新在前，时间缺失回退已解析拍摄时间，同值比较拍摄时间与稳定 ID。完整图集顺序后台排序并固定给分页与大图浏览；取消删除、移动和刷新沿用当前模式。首页封面独立使用拍摄顺序，大图日期保持原拍摄时间。旧图库配置缺少排序字段时默认拍摄，保留原图集。9 月撤回的排序入口约束由本次明确需求取代。

47 项 XCTest（新增 4 项排序与配置兼容测试）、Debug/Release 构建、IPA ZIP 与版本核验通过。iOS 仍为 0.5.9/59，包为 `iOS/IPA/Punctum-0.5.9-photo-sort-unsigned.ipa`，SHA256 `9c3539c218216921757f9a123ebfb432d435e47cc3da3b9ba013f76e8db0bcb9`。未签名，使用原 AltStore/AltServer 方式签名安装。本轮无 iPhone 真机，Mac 锁屏限制模拟器鼠标操作，排版、首次提示及真实图集分页仍待用户安装体验。未上传 Google Drive，源码尚未推送 GitHub。

### 两侧文字按行对齐

时间与「排序」、照片数量与「风格」分别按文字基线对齐，移除排序词条额外上下内边距，保留原字号与颜色。Release 构建通过，已覆盖安装 PMA110 并检查实际界面；本地包 `APK/Punctum-0.5.8-photo-sort-aligned.apk`，未上传 Drive。


## Android 排序入口简化 · 2026-10-05

移除图集右上角排序图标，改在「风格 · 原幅」正上方右对齐显示「排序 · 拍摄／编辑」，颜色与字体完全沿用风格词条，保留点击下沉与一点切换。首次有效点击显示「可切换按「拍摄时间」或「编辑时间」排序」2 秒；提示已读标记保存在应用设置，切换图集及重启后不再提示。仅显示名称改为编辑，底层仍使用文件修改时间，已有图集排序偏好兼容。用户明确要求：以后仅在明确指示上传时上传 Google Drive。本次包保留本地与手机，未上传 Drive。

当前词条版包 `APK/Punctum-0.5.8-photo-sort-text.apk` 已安装 PMA110，28 项单测、Release、Lint 通过；最新 SHA256 `53f7e6f958f2d84e918543c073b27179e9ecc3c219772b11fe1323df225466eb`。

## Android 图集排序切换 · 2026-10-05（未升版本）

图集右上角新增一点切换的「拍摄／修改」按钮：相机代表拍摄，时钟代表修改，两种状态都有倒序符号和文字；修改态为金色。默认按拍摄时间最新在前，每个图集独立保存选择，长按显示完整说明，沿用点击下沉动效。切换在后台重排已加载照片，列表回到顶部并短暂淡入。

修改时间采用现有 Photo.modifiedMillis（Android MediaStore DATE_MODIFIED，秒转毫秒；文件来源使用 lastModified）。修改时间相同时依次比较拍摄时间、照片 URI；缺失修改时间回退拍摄时间。部分编辑器的非破坏性编辑不会更新原文件修改时间，这类操作无法保证置顶。大图日期始终显示真实拍摄时间，翻页跟随当前列表；取消删除与移动后的重排沿用对应图集模式。首页封面与时间跨度继续按拍摄时间计算。

PMA110 真机：Phocus 502 张、DJI Album 255 张，两种模式全量排序均通过；修改时间与媒体库记录一致，缓存拍摄时间与已有 EXIF 一致。已验证独立记忆、重启保持、长按不切换、修改模式的大图翻页/返回和取消待删除恢复。真实照片未执行删除或移动；未穷举第三方编辑器的修改时间写入行为。28 项单测、Release、Lint 与签名通过。摘要见 [排序验证](docs/ANDROID_PHOTO_SORT_VALIDATION_2026-10-05.md)。

最新包 `APK/Punctum-0.5.8-photo-sort.apk` 已保留数据覆盖安装，手机 APK 与本地 SHA256 均为 `d90db77319c4bc6c675fabd0607d5d064139058ee9963489a57249e9f1dc47b7`；已上传 [Google Drive](https://drive.google.com/file/d/1avFG-Geu-g1GO4ixbn0cj-etlKj4ubLa/view?usp=drivesdk) 并核对大小 38,950,996 字节。Android 仍为 0.5.8/58，iOS 本轮未改。以下原始时间修复记录为前一阶段，本轮源码和文档尚未推送 GitHub。

## 近期维护同步 · 2026-10-05（版本不变）

Android 保持 **0.5.8/58**，iOS 保持 **0.5.9/59**。本次同步近期修复及说明，不升版本。

- Android 中文地名：请求并保留简体中文地名；照片位置权限后来获准时，旧空 GPS 缓存可重新读取。文件本身缺少 GPS 时仍无法补出坐标，中文地名服务覆盖率继续观察。
- Android 大图版式：已撤回去除 `No.xx` 的试验，保留用户接受的原编号、字号与时间地点位置。
- Android 拍摄时间：所有来源统一优先文件原始 EXIF 时间，大图显示、列表倒序、首页封面及时间跨度一致；旧缓存核验后展示。Phocus 500 张、DJI Album 255 张在 PMA110 上逐张通过，修复后时间不匹配与列表逆序均为 0；23 项单测、Release、Lint、签名通过。
- 当前 APK `APK/Punctum-0.5.8-original-capture-time.apk` 已保留数据覆盖安装 PMA110，手机与本地 SHA256 同为 `4682d62e3c5da7978cc2c4f0af7b061a68b382367cb377e6c6cd35c8325dc715`，已上传 Google Drive。
- iOS 延续 9 月 25 日状态：43 项 XCTest/Release 通过；首页冷启动滑动已获用户确认，最新封面、进入与返回定位仍待 iPhone 真机复测。本轮未改 iOS 代码。

详见 [新对话交接](SESSION_HANDOFF_2026-10-05.md)、[开发交接](PUNCTUM_HANDOFF.md)及 [Android 真机摘要](docs/ANDROID_CAPTURE_TIME_VALIDATION_2026-10-05.md)。源码、测试和文档同步 GitHub；安装包、签名资料、原始照片元数据与设备抓取留在本地/Drive。

## Android 外部相机原始拍摄时间 · 2026-10-05（真机已核验）

PMA110 上的 10 月 2 日包与当时本地哈希一致，逐张对照 Phocus_Exported 500 张、DJI Album 255 张的 EXIF 后，发现旧包仍有 182/50 张选错系统时间。已撤销导入时间的 5 分钟判断，所有 Android 来源统一优先文件 DateTimeOriginal/DateTimeDigitized；只有缺少原始时间才回退 MediaStore。缓存保留原始时间；v4 缓存在首帧展示前重新解析选择结果并排序，旧缓存先核验再展示。系统相册修改日期若与文件 EXIF 冲突，按用户“真正设备拍摄时间”要求采用 EXIF。

已覆盖安装并实测：755 张应用时间全部匹配原文件，两个图集倒序均无逆序。问题照片哈苏 14:17→14:02，DJI 08:58→08:43；23 项单测、Release、Lint 通过。设备原始验证数据保留在忽略目录；摘要见 `docs/ANDROID_CAPTURE_TIME_VALIDATION_2026-10-05.md`。下方 10 月 2 日规则及包是历史记录。

最终包 `APK/Punctum-0.5.8-original-capture-time.apk`，SHA256 `4682d62e3c5da7978cc2c4f0af7b061a68b382367cb377e6c6cd35c8325dc715`；已保留数据覆盖安装 PMA110，手机内 APK 哈希与本地一致，签名通过，已上传 [Google Drive](https://drive.google.com/file/d/1ynjBKkkOsgJli0pb8MXZZlxS3LzGlXDu/view?usp=drivesdk) 并核对文件大小。临时核验工具已卸载。

## Android 相机导出照片拍摄时间 · 2026-10-02

修复大图页与列表把相机 APP 导出时间当成拍摄时间：系统 MediaStore 的 DATE_TAKEN 若与 DATE_ADDED 或 DATE_MODIFIED 接近，而与 EXIF DateTimeOriginal/DateTimeDigitized 明显不同，则显示、排序、封面选择均采用 EXIF 拍摄时间；明确改成其他日期的系统相册时间继续生效。Photo 缓存记录 EXIF 原始时间，旧 v3 缓存升级至 v4 时重新读取，避免旧的错误时间持续出现。文件缺少可靠 EXIF 时回退系统时间。21 项单测、Release、Lint、签名通过；`APK/Punctum-0.5.8-capture-time.apk` SHA256 `29b90e5329c54d5bc7a0f756563f6544dcdcb6d56fcf6cb893f5633bafa06e5a` 已上传 [Google Drive](https://drive.google.com/file/d/1mmX-Q7_3tVGzoyYOUD1X0c9H5lE--czn/view?usp=drivesdk)。无手机连接，仍需用户以原哈苏图集验证真实文件。

## Android 大图页版式回退 · 2026-10-02

用户试用去除 `No.xx` 的版式后更喜欢原版。Android 大图页已恢复原有编号、字号、编号下方 18dp 间距及地点/时间位置；删除、移动与翻页过渡也恢复同一布局。2026-09-28 中文地名和位置缓存改动保留，版本仍为 0.5.8/58。19 项单测、Release、Lint、签名通过。最新包 `APK/Punctum-0.5.8-number-restored.apk`，SHA256 `ed328d0f8a9d257a104e479223c48a3003455ce065c34815f2ffcee9444bdb92`，与试验前中文地名版逐字节一致，已上传用户 Google Drive。`no-number-detail` 包只作为历史试验，不再使用。

## Android 大图中文地名与坐标缓存 · 2026-09-28

大图页逆地理编码改为请求简体中文并保留中文结果；无可用地名时继续显示坐标。原始照片位置权限后来获准时，旧的空坐标缓存会重新读 EXIF；有坐标的缓存继续复用，避免重复扫描。没有嵌入 GPS 的照片仍需另行提供位置数据。仅本地 Android 增量，版本仍为 0.5.8/58；19 项单测、Release、Lint、签名通过。最新本地包 `APK/Punctum-0.5.8-chinese-location.apk` 已保留数据安装 PMA110，设备内包与本地 SHA256 同为 `ed328d0f8a9d257a104e479223c48a3003455ce065c34815f2ffcee9444bdb92`；实际中文地名返回结果待验。

## Android 图集排序反复跳闪修复 · 2026-09-25（待原图集真机复测）

系统相册批量改图、改拍摄时间后，Android 图集每 3 秒刷新时会把旧缓存时间参与临时排序，再用完整扫描结果改回新顺序，形成持续往返跳动。已删除临时排序发布，完整扫描后一次更新；系统图集以当前 MediaStore 拍摄时间覆盖旧缓存，同尺寸照片的其他新元数据也能生效。图集页的后台刷新只处理当前图集。19 项单测、Release、Lint 和 APK 签名通过；本地包 `APK/Punctum-0.5.8-sort-stability.apk`，SHA256 `5f7a5ddddfe36bc4ced8621f8d8bc3761c4b33f51b897bcf886223f9819ac89f`，版本 0.5.8/58。用户远程安装后反馈目前状态不错；本轮无法直接读取手机日志，长期稳定性继续观察。APK 已上传用户 Google Drive；源码、测试和文档的 GitHub 状态见根目录当前交接。

## iOS 大图返回列表定位 · 2026-09-25（本地待真机复测）

参考 Android 已实现的规则：进入大图时记录列表视口中完整或部分可见的照片 ID；返回时，若最后浏览的照片仍在这组 ID 内，列表保持原位；若已浏览到后续照片，按照片 ID 找到所在双列行，将该行无动画移到视口中间。待删除照片会跳过并选临近可保留照片。先在大图遮挡下完成定位，再退出大图，避免看见列表跳动。43项XCTest、Release构建、IPA完整性与包内0.5.9/59核对通过；新包 `iOS/IPA/Punctum-0.5.9-return-center-unsigned.ipa`，SHA256 `8ee3250fd133d7c10e743dddaa5d9d005cc58c5cfb9b3ca0e33ae366d32c6050`。未连接iPhone，本次尚待真机手势与滚动验证；未提交或上传。


## iOS 首页封面与图集进入修复 · 2026-09-25（本地待真机复测）

用户安装上一版后确认：首页冷启动可自由滑动，但所有图集封面黑屏，进入图集再返回才显示；点图集时会短暂卡住，卡片停在下沉状态。本轮保留冷启动后台刷新，另从概览快照的照片 ID 在后台快速恢复封面照片；缓存封面文件失效时可直接显示这些照片并异步重建封面。点图集后立即切到图集加载态，整本图集的照片枚举和顺序固定转到后台，完成后填入首批照片。41项XCTest通过，Release、IPA完整性与包内0.5.9/59核对通过；最新本地 IPA：`iOS/IPA/Punctum-0.5.9-cover-entry-fix-unsigned.ipa`，SHA256 `29ee9f100bf885e1600343e5bbe2a36161914eadfda603475dbd2ce73404dcb4`。未连接iPhone，需用户在大图库验证封面和点击响应；本轮未提交或上传。


## iOS 冷启动首页优化 · 2026-09-25（本地待真机验收）

针对照片和已映射图集较多时冷启动首页短暂卡死：启动先展示已保存的图集数量、时间范围和封面；日期索引解码、图集有效性校验与照片枚举移至后台；整批刷新合并为单轮并逐个处理图集；封面拼图、颜色提取和写盘移至后台；无变化的概览不重复写入缓存。图集内容与排序规则保持原样。41项XCTest通过，Release构建与IPA完整性、包内0.5.9/59已核对。最新本地 IPA 为 `iOS/IPA/Punctum-0.5.9-fast-launch-unsigned.ipa`，SHA256 `37ca5c9a4b534e3186ba3210b547f61ae8bc5375da24049312029efd51138f89`；未提交或上传。本轮没有连接 iPhone，需在用户的大图库上复测冷启动流畅度。

下方 2026-09-20 的发布记录为当时状态，本轮源码和 IPA 属于其后的本地增量。

## 当前发布与接续 · 2026-09-20

源码与文档已上传GitHub main，首个发布提交 `7d8e74580d9d73f1545e381254923d4bfda93db5`；远端文件树已与本地逐项核对一致。iOS 0.5.9/59重新运行41项XCTest全部通过。此记录取代下方历史“未提交上传”状态。

iOS 0.5.9安装包SHA256：`a55562270301e7b8e61acd10890c7a072667d1510ad63a9b1f396f1c9bc27c2e`，Release与包内版本资源核对通过。

- **iOS 0.5.9 / 59**：新增大图对比模式，支持系统单选、横竖布局、独立/联动缩放及删除返回；同时包含1–5倍保留缩放、批量删除性能和连续翻页续载修复。
- **Android 0.5.8 / 58**：包含按进入时可见范围判断的返回定位、返回闪动修复、缓存合并写入、按实际尺寸解码、逐张高清发布及异常预览比例修复。首次进入图集支持可取消加载，超过500ms才显示居中小卡片，完成即关闭。
- 安卓最新本地包：`APK/Punctum-0.5.8-delayed-loading.apk`，已覆盖安装PMX110；iOS本地包：`iOS/IPA/Punctum-0.5.9-unsigned.ipa`。
- 当前实现与待验收项见本节及 `SESSION_HANDOFF_2026-09-20.md`。下方旧日期内容为历史记录，旧“最新包”“未提交上传”及版本号均按当时范围理解。
- 发布源码、资源、测试、构建配置与文档到GitHub；安装包、签名凭据和含用户照片/URI的原始录屏与设备日志仅留本机。公开验证摘要见 `docs/RELEASE_VALIDATION_2026-09-20.md`。


## Android 加载提示样式与延迟显示 · 2026-09-20（当前）

最新包 `APK/Punctum-0.5.8-delayed-loading.apk`，SHA256 `46e49e77c218ca5d2f2fc661bafdb29a48ff5dd70c8bdf93b4d9bef489063de8`。16项现有回归、Release/Lint与签名验证通过；已保留数据覆盖安装PMX110（Success）。证据在docs/verification/2026-09-20/delayed-loading/。

- 用户反馈旧AlertDialog文案过大、转圈未居中，快速进入时弹窗闪现。本次改为屏幕中央272dp圆角小卡片，28dp细线加载环、14sp居中文案和13sp取消按钮，保留正常可点击区域。
- 进入图集后连续等待500ms仍未达到内容ready才显示；500ms内完成不弹。图集切换、完成或取消会取消计时并重置状态，避免旧图集延迟弹出。加载完成立即关闭，不强制最短停留时长，不为展示提示额外阻塞进入。
- 取消按钮和系统返回保留；提示未出现的前500ms内系统返回也直接取消加载。点击卡片外不意外取消，返回首页保留图集/授权。
- 保留上一轮可取消加载和最新stable-preview构图修复，SINGLE_PASS_LIST=false。只改Android界面，版本0.5.8/58，未提交上传。样式和快慢图集实际观感待真机反馈。


## Android 首次进入图集：可取消加载 · 2026-09-20（当前）

最新包 `APK/Punctum-0.5.8-cancellable-gallery-loading.apk`；SHA256 `4efcaebb93bf7020ad09beff3b5fe05c8236ae9601ff3fd3bbc045a49994162d`。16项回归、Release/Lint与APK签名通过；已保留数据覆盖安装PMX110（安装Success）。证据归档 `docs/verification/2026-09-20/cancellable-gallery-loading/`。

- 开工前核对最新未提交工作树及交接，基于stable-preview版继续，SHA256 76864ba4c6862510c52db72deefdc3b2e7f7486ac1fe00cf792edf311778e2ec。保留系统快速预览、异常比例校正、逐张高清发布及按进入可见范围判断的返回规则；SINGLE_PASS_LIST仍关闭。
- MainActivity新增独立于隐藏列表层的加载弹窗，提示“项目数量较多，加载中”，提供取消按钮；系统返回/关闭弹窗同样取消。完成数据加载且首行ready后消失，空图集沿用内容ready回调。
- 缓存JSON读取移至IO线程；首次未缓存图集直接完整加载一次，避免先为4张封面全量扫描排序，再完整读取一次。加载期间暂停周期刷新竞争；已有缓存仍快速展示后后台刷新。
- 取消后回首页、清空当前展示，保留已添加图集及持久授权。取消entry Job及对应刷新，用generation隔离过期结果；逐张读取中检查协程取消。正在执行的系统提供商单次读取可能需要返回后才停止，界面无需等待它完成。
- 失败退出加载态并提示重试；不把加载错误伪装成一直等待。实现仅Android，本次不改iOS。版本0.5.8/58；未提交上传。
- 现有16项回归用于保护返回位置、缓存及预览规则；首次超大图集加载、取消后重进与系统返回的真机流程待用户复测，不能用这些单测替代新流程验收。


## Android 高清替换构图跳变修复 · 2026-09-20（当前）

- 聚焦用户反馈“停住补高清时图片动一下”，保留系统快速预览；SINGLE_PASS_LIST继续false，不恢复整屏黑色的单次加载试验。
- 已在测试图集真机录屏复现：原图5952×3968(3:2)的系统预览返回160×120(4:3)，换高清636×424后，树/栏杆明显改变位置、出现范围和大小。普通关闭加载动画不足以解决这个构图差异。
- PhotoStill携带原图方向修正后的宽高，对系统预览宽高比做2%容差检查（允许整数取整）。正常预览保持快速路径；比例异常时用同一个原图解码器生成长边320px预览，最多2个异常预览解码并行。失败时保留系统图避免黑块。高清缓存1400px及列表按实际尺寸解码保持；预览key版本v3隔离旧错误构图。
- 16项回归（新增4项真实比例异常/取整/方向/未知尺寸测试）、Release、Lint、APK签名通过。
- 同照片设备对照：修复前preview160×120->hq636×424；修复后preview320×213->hq636×424。after.mp4中相同场景的树、栏杆、人物构图保持，清晰度提升，未再见此前明显缩放/跳变。录屏复测用仅ADB开启的PunctumPreviewQA开关让已有缓存重放2200ms预览，不删除用户照片或缓存；开关与PunctumThumb日志均已设INFO并重启应用，交付为正常行为。该钩子默认关闭。
- 最新APK/Punctum-0.5.8-stable-preview.apk已保留数据覆盖安装PMX110，0.5.8/58。SHA256 76864ba4c6862510c52db72deefdc3b2e7f7486ac1fe00cf792edf311778e2ec。
- before.mp4/after.mp4及对应log在本目录。记录包含用户照片，未来上传前需排除私有录屏素材。验证覆盖已复现照片，不代表所有提供商的同宽高比异构图均可检测；仍需用户原问题图集复测。
- 未提交上传。


## Android 单次加载试验撤回 · 2026-09-20（当前状态）

- 用户真机反馈single-pass版比之前更差，快速滑动时整片黑屏无图。立即撤回该方案；系统预览必须保留，不能为了消除高清替换而移除快速预览。
- 已通过adb install -r将APK/Punctum-0.5.8-progressive-thumbnails.apk覆盖安装回PMX110，保留数据；安装Success、版本0.5.8/58和启动已核对。旧包SHA256 3319a19c994fb3a9f492a062f20c801a045cd1e22ad51334787a98b4c18d535c。
- 源码PhotoStill.SINGLE_PASS_LIST=false，恢复系统预览+后台逐张高清发布的默认行为；试验代码保留但禁用，后续构建不得再次默认开启。
- single-pass采集已停止，status complete，218秒；DEBUG尺寸开关由脚本关闭。
- 原来的高清替换时似乎移动问题仍未解决，不将回退报告为修复该问题。此前少量代理滑动、静止bounds和帧统计不足以验收图片可见性，后续必须验证快速滚动时的内容覆盖率/空白时长及用户体验。
- 当前保留按实际像素加载、背景缓存合并、逐张高清发布和按进入范围条件返回的功能；不追加安装未经充分验证的新替代方案。未提交上传。


## Android 列表单次图片加载试用 · 2026-09-20

- 用户换图集后仍看到自上而下逐张加载，替换时似乎移动。源码中列表animateOnLoad=false、crossfade=false，路径发布不改变Photo宽高，未证实布局移动；系统预览切换到另一个高清源是待验证的视觉跳动因素。
- 新试用：PhotoStill.SINGLE_PASS_LIST=true。有1400px高清文件就使用；没有时按单元格实际尺寸直接解码原图，不先请求系统预览。请求按URI/修改时间稳定，路径变化不重新请求。只对列表的fetch/decode使用共享limitedParallelism(2)，大图不变。
- 单次模式关闭后台整批高清生成和发布，避免同时解码压缩同一原图和二次换图。保留原生成代码及false回退开关。现有1400px缓存继续使用，但本模式不额外为列表生成新的1400px磁盘缓存，未缓存图片跨会话可能再次读取原图；首次显示仍可能逐张出现，整体速度需跨图集验证。
- 12项回归、Release、Lint、签名通过；APK/Punctum-0.5.8-single-pass-thumbnails.apk已保留数据覆盖安装PMX110，0.5.8/58。SHA256 f0d0c29a421465436e865e37645079ca45603d502182663c52c8678f0cbbb617。
- 真机Camera图集快速滑动5次，图像正常显示；两次静止UI采样12张缩略图bounds一致。初始短采样323帧/janky6（1.86%），P95=11ms，仅启动和代理手势小样本，不与历史用户测试作性能对照。日志按实际636×848、636×477等尺寸解码，无hq-ready，无已捕获崩溃。未证实用户原来的瞬间动一下在所有情况下消失。
- 本轮采集docs/verification/2026-09-20/single-pass-thumbnails/live/，脚本/tmp/punctum_single_capture.py，最长30分钟；用户测试结束创建live/STOP后分析。旧progressive包保留可回退。未提交上传。


## Android 高清缩略图逐张发布 · 2026-09-20

- 用户确认按实际像素加载的清晰度可以接受，肉眼看不出变化；新反馈为滑动停住后高清替换等待2–3秒。
- 代码确认旧任务等待可见区+后续8张全部生成后统一发布；现改为可见照片优先、每完成一张立即发布路径，后续预加载不阻塞前面的照片显示。
- 停稳等待250ms缩为80ms；GalleryScreen观察可见行和照片数量，路径更新不重启LaunchedEffect/生成任务。保留滚动时取消额外生成、串行解码、1400px磁盘缓存、实际像素显示和条件返回位置规则。
- 单张发布仍在后台合并列表，校验快照身份以避免覆盖删除/刷新；持久化沿用合并写入。
- 12项回归、Release、Lint、APK签名通过。已覆盖安装PMX110。最新APK/Punctum-0.5.8-progressive-thumbnails.apk，0.5.8/58，SHA256 3319a19c994fb3a9f492a062f20c801a045cd1e22ad51334787a98b4c18d535c。
- 真机进入4322张图集并滑动，工具读取日志观察到hq-ready slot7=1627ms、slot8=1814ms，并在各自之后约50ms记录对应decoded；最后slot21=3678ms。这证明批次完成前逐张发布，不代表所有照片能在固定时长内清晰。原始该段环形日志随后未能重新导出，以上数值来自本轮已读工具输出。
- 上轮adaptive-thumbnails采集已停止：2258帧，janky72（3.19%），P95 12ms/P99 18ms。场景不同，无前后严格对照，不以其判断性能变差。
- 本次采集已重新开启，目录docs/verification/2026-09-20/progressive-thumbnails/live/，脚本/tmp/punctum_progressive_capture.py，最长30分钟。查看status.json；创建live/STOP结束，再读取用户测试数据。实际等待改善待用户复测。
- 未提交上传。


## Android 按显示尺寸加载缩略图试用 · 2026-09-20

- 用户授权试用按实际显示像素加载列表缩略图。GalleryScreen去掉固定size(900)，使用AsyncImage按实际约束解析尺寸；原比例、1400px高清磁盘缓存与JPEG质量92保留，大图未修改。缓存key增加fit-v1避免复用旧请求的尺寸结果。
- PMX110日志实证：实际解码636×435、815×611、458×611，来源DISK；列表已正常显示。Components里PunctumThumb仅在DEBUG日志开关启用时记录解码尺寸和来源，不记录照片身份。
- 12项回归、Release、Lint、签名验证通过。最新APK/Punctum-0.5.8-adaptive-thumbnails.apk已保留数据覆盖安装PMX110，0.5.8/58。SHA256 7c5b6d0f45aeecf865acf389d7fb93fe5084d087c95e23b100d6e709f6791048。
- 清晰度和性能改善仍待用户试用。前一个已验收规则包APK/Punctum-0.5.8-smart-return.apk可作回退；现有条件返回规则与滚动优化均保留。
- 本次实时采集通过/tmp/punctum_adaptive_capture.py运行，最长30分钟，当前输出docs/verification/2026-09-20/adaptive-thumbnails/live/：每10秒gfxinfo，每60秒meminfo，持续应用logcat。查看status.json判断运行状态；创建live/STOP文件结束，脚本退出会关闭尺寸DEBUG开关。用户说测完时先停止，再分析增量，不能把安装检查帧当成纯滑动测量。未开长期自动化，无完整Perfetto采集。
- 未提交上传。


## Android 按进入时可见范围返回 · 2026-09-20（最新规则）

- 用户修正规则：最后查看的照片若仍属于进入大图时列表的可见范围，返回不滚动；超出这个范围才居中。本规则取代上一节无条件居中。
- 点击打开大图前记录当时可见照片URI，含边缘部分可见的行；每次进入重新记录，以照片身份判断，避免删除后行号变化改变判断。范围内不发起滚动，范围外沿用大图遮挡下居中定位。首尾受正常滚动边界限制。
- PMX110真机验证通过：范围内返回前后目标bounds均为[0,1776][636,2211]；另一次从最后完整可见行进入并连续翻6页，目标已超原范围，返回bounds=[636,1169][1272,1604]，中心1386.5px，屏幕中线1386px。未测试真实照片删除。
- 12项JVM回归、Release、Lint、签名通过；最新包 APK/Punctum-0.5.8-smart-return.apk 已保留数据覆盖安装PMX110，仍为0.5.8/58，保留滚动优化。
- SHA256 1d2eeef364b7db24c9e108e496cab4a99de2f9cdf3f3c749492756a87ccf6a35。证据 docs/verification/2026-09-20/smart-return/。未提交上传。


## Android 返回列表居中 · 2026-09-20

- 用户已确认首轮滚动优化“确实流畅多了”。新增要求：退出大图后，最后查看照片的缩略图中心对齐列表可见区域中心。
- 按实际照片行高和viewport计算滚动差值；目标不在可见区时先定位测量，再居中，保留大图遮挡直至定位完成。已在可见区时直接调整，避免再次先跳顶部。列表首尾受正常滚动边界限制。
- 最新包 APK/Punctum-0.5.8-centered-return.apk，SHA256 96f1dea846ec836f424c590fccbfe36d5d311873ba4162f04e30f536a39ca603；保留此前滚动优化。已覆盖安装PMX110，0.5.8/58。
- 10项JVM测试通过，Release/Lint/签名验证通过。PMX110真机打开No.15再返回，目标缩略图bounds=[0,1168][636,1603]，中心1385.5px，屏幕中线1386px；未执行真实照片删除测试。
- 性能采集完成：gfxinfo共4671帧，109帧janky（2.33%），P95=12ms，P99=17ms；应用日志未检出FATAL EXCEPTION、ANR in或OutOfMemoryError。统计包含采集期间整体界面操作，未具备优化前同场景对照，不作为提升比例。Perfetto已拉回，约134MB达到配置上限，可能提前结束；尚未做完整轨迹归因。
- 证据：docs/verification/2026-09-20/centered-return/、pmx110-scroll-live/。未提交或上传。


## Android 列表滚动首轮优化 · 2026-09-20

- 照片缓存JSON整理和保存移到单一后台线程；400ms窗口合并同图集更新，删除与保存按序执行，未落盘的新快照可立即读取。缓存最多存在短暂延迟，进程突然终止可能丢失最近的可重建缓存更新。
- 列表拖动/惯性滚动时取消额外高清缩略图任务；停稳250ms后恢复。已在进行的底层解码不能立即中断，完成后检查取消，不继续压缩/发布；生成任务用互斥锁防止重叠，临时文件原子改名避免半成品缓存。
- 缩略图路径合并移到后台，仅更新路径；检测原列表身份，避免覆盖期间发生的删除或刷新。
- 原有1400px缓存、900px列表请求、画质、布局和手势保留。首轮未做按显示尺寸加载优化。
- 8项JVM测试通过（6项返回位置、2项缓存合并与写入顺序），Release、Lint和APK签名验证通过。
- 最新包：`APK/Punctum-0.5.8-scroll-performance.apk`；SHA256 `cf73c33d949e1a837173ffaf21c1247b73c67908f6352bcb6ad0121f3b8808b4`。
- 已保留数据覆盖安装至本次连接的PMA110（3B15CV002XY00000，原0.5.7），安装后核验0.5.8/58并发出启动请求。交接中的PMX110并非本次设备。
- 尚无同一大图集的优化前后帧耗时对照，滚动体感待用户验收；不宣称卡顿已消除。证据：docs/verification/2026-09-20/scroll-performance/。
- 未提交、推送或升版本；已有iOS及Android未提交工作保留。


## 当前接续状态 · 2026-09-20

新对话先读 [本轮交接](SESSION_HANDOFF_2026-09-20.md)。两端仍为0.5.8/58，本轮增量未提交上传。

- Android最新包：`APK/Punctum-0.5.8-return-flash-fix.apk`，已覆盖安装PMX110。用户确认返回定位逻辑正确；随后的一帧闪动已调整显示顺序，尚待用户复测。6项位置回归通过。
- iOS最新包：`iOS/IPA/Punctum-0.5.8-pagination-fix-unsigned.ipa`，含保留缩放、对比模式、批删卡顿和连续翻页修复；41项回归通过，剩余真机验收见交接。
- 构建证据归档：`docs/verification/2026-09-20/`。以下旧日期章节保留历史，其“最新包”和验收结论以当时范围为准。


## Android return flash follow-up - 2026-09-19

6 position tests and Release passed; APK signature verified. Package: `APK/Punctum-0.5.8-return-flash-fix.apk`; SHA256 `04b25fddbc3d521fbd67200dcab0ff34b0317924f5d112e66f487b028d4d36da`. Log: `/tmp/punctum-android-return-flash.log`.

The first return-position patch dismissed detail before the LaunchedEffect scrolled the gallery, allowing the old list position to appear for a frame. Close is now a two-phase handoff: resolve the photo anchor and retain detail, scroll the underlying list, await a frame, then dismiss detail and present any delete confirmation. Repeated back requests are coalesced; empty destinations finish immediately. Existing row-by-URI restoration and user-drag cancellation remain unchanged.

This addresses the observed ordering defect. Frame-level physical-device visual acceptance remains pending; JVM position tests do not establish absence of a flash.


## Android detail return position - 2026-09-19

6 JVM tests passed, Release built, APK signature verified. Package: `APK/Punctum-0.5.8-detail-return-fix.apk`; SHA256 `06696feb6af1174eb5348c3a891e73edfcc5a2d0104de73aba009dc84d38bc51`. Build log: `/tmp/punctum-android-return-position-final.log`.

Returning from detail now anchors the gallery to the last viewed photo URI instead of retaining the original list position. Detail reports the displayed photo after composition; close resolves an undeleted successor or predecessor if needed. The gallery scrolls directly to that photo's two-photo row (including the header offset). Pending delete confirmation, removal, cancellation and restoration recalculate the row by URI. Manual list dragging clears the anchor; opening detail or switching galleries clears the previous return request.

Regression scope: ordinary browsing, earlier photos removed/restored, deleting the current/last photo, empty albums, and header/two-column row offsets. PMX110 connected near the end of the run; `adb install -r` completed successfully, preserving app data. Physical navigation and deletion flows still need verification. iOS unchanged by this task. Version remains 0.5.8 / 58; no commit or upload.


## Detail pagination fix - 2026-09-18

Latest IPA: `iOS/IPA/Punctum-0.5.8-pagination-fix-unsigned.ipa`. SHA256: `e53c5526ab35a61ded34805c0f06c395f22eb685342d3e54ab97e9cd11d71404`. Release and ZIP/version checks passed. Logs: `/tmp/punctum-pagination-final-tests.log`, `/tmp/punctum-pagination-release.log`. Physical-device continuous browsing remains to be verified.

The old trigger compared an index into visiblePhotos with photos.count, which still included pending deletions. With 80 loaded and 4 removed, the maximum visible index was 75 while the trigger required 76. Checking only index changes also missed entry at the final loaded photo and deletions that kept the same index.

DetailPagination now keys the loading task on selection, visible/loaded counts, exhaustion and gesture completion. It checks on entry and after removals/appends, uses the visible boundary, cancels superseded checks, and retains the existing model loading guard. Empty visible batches refill until exhaustion; deletion state is cleared if the old pager has been removed. Published exhaustion allows an empty final batch to close correctly. Existing ID-based selection preservation remains.

Six strategy tests cover 300 photos across four batches, direct entry at the last photo, 4/20/50/79 pending deletions, unchanged-index deletion, empty batches and gesture completion. All 41 XCTest cases passed; this is model validation, not a claim of 300 physical swipe gestures on an iPhone. Includes comparison mode and the preceding batch-delete performance fix; version stays 0.5.8/58. Android unchanged; no commit or upload.


## 批量删除卡顿修复 · 2026-09-18

验证：35项XCTest全部通过（`/tmp/punctum-batch-delete-final-tests.log`），Release通过（`/tmp/punctum-batch-delete-release.log`）；IPA完整性与0.5.8/58核对通过。最新包 `iOS/IPA/Punctum-0.5.8-batch-delete-fix-unsigned.ipa`，SHA256 `63d5f706e2bb20ad7e9846a136dd0dd2f2cf2e0ba46490658e3d0b92c4c79fbb`。真机批量删除滚动性能待复测，未声称黑屏问题已完成真机验收。

用户在真机批量标记数十张、返回列表确认删除后卡死，继续滚动可能黑屏。源码发现：删除通知触发全图集刷新；概览扫描、排序与索引写盘占用主线程；行重排会批量请求原图元数据。未取得该手机的卡死/内存终止日志，因此不把黑屏归因写成已证实。

本轮修改：删除期间合并刷新并暂停追加分页，防重复提交；过期刷新结果丢弃；概览分批让出主线程且旧任务可取消；排序和索引写盘移到后台，写盘串行保持新旧顺序；列表期间不生成首页封面；移除列表单元格出现时的原图元数据预读，保留点击读取。原生280ms删除、对比模式、版本0.5.8/58不变。

需真机复测：同一图集标记30–50张，确认删除后连续上下滚动；系统取消后照片仍在；删除后继续分页；回首页封面更新。未用用户照片做删除测试。


更新：2026-09-18。本轮在 9 月 16 日的 0.5.8 上传快照基础上实现 iOS 保留式缩放；当前增量尚未提交或上传。历史试验与构建记录保留在 [design-qa.md](design-qa.md)，分平台变化见 [Android](changelog/android.md) / [iOS](changelog/ios.md)。

## 对比模式接续 · 2026-09-18

iOS 对比模式已实现，35项回归及Release通过；最新包 `iOS/IPA/Punctum-0.5.8-comparison-unsigned.ipa`。系统单图选择、双图布局、独立/联动1–5倍缩放、删除确认与返回逻辑均已接入。已验证系统选图、混合布局、点击缩放联动、双击复原及删新选合成测试图返回；Mac再次锁屏，入口图标最终修复、删原图、多指与受限权限仍待复核。详见 [COMPARISON_HANDOFF.md](COMPARISON_HANDOFF.md)。本轮不升号、不提交上传。

## 当前结论

- Android、iOS 均保持 **0.5.8 / 58**。本轮只改 iOS，大图支持 1–5 倍保留式缩放、单指/双指拖动与双击复原。
- Android 照片双指放大、放大后双指平移和松手回弹已获用户真机确认。
- iOS 原生快照删除已获用户确认“确实流畅了很多”；由 400ms 调至 **280ms** 后，用户确认“可以了这个状态”。当前保留 280ms。
- 9 月 16 日 GitHub 上传已经完成；9 月 17 日增量尚未提交。后续没有明确要求时，不擅自提交或上传。
- 所有 Punctum 工作直接在真实仓库进行，永远不启用 L3 Workflow。保留既有功能、回退开关和用户改动。
- “按文件修改时间排序”切换已回退，不在当前版本中。

## 接续与同步范围

GitHub：<https://github.com/yyqlovelife/Punctum_YYQ>，接续开发使用远端 `main`。

9 月 16 日同步以 Android 0.5.7 基线为起点，核对全部未提交源码、新增测试和 9 月 15–16 日验证记录，收录 Android 照片手势、iOS 能力对齐及其后反馈修复。上传前本地 `3b714ba` 与远端 `b1d0ba5` 文件树相同，SHA 差异来自此前 API 同步；不能将它们误判为产品功能分叉。当前提交身份以包含本文件的 Git 历史和远端分支为准，不在文件内硬写自身 SHA。

原机器真实仓库为 `/Users/80400763/Documents/Punctum`；聊天目录只存交接副本，不能作为源码仓库。在其他电脑直接克隆完整仓库，签名和本机环境单独配置。

## Android 当前状态

- `app/build.gradle.kts`：`versionName=0.5.8`、`versionCode=58`。
- `ui/DetailScreen.kt`：照片区域 1–3 倍双指缩放、二维平移，参数黑区不动；松手位置和大小一起 spring 复原。缩放与平移同时进行时保持指下内容连续，回弹可被下一次捏合打断。
- `PHOTO_PINCH_ENABLED = true` 为回退开关；只在正常当前大图页启用，删除卡片和移动过渡不启用。双指期间暂停分页、详情滚动、实况及单指删除。
- 原横图居中、竖图贴顶、边缘瞬切、实况播放、上滑删除参数保持既有实现；不要随 iOS 调整顺手修改 Android。
- 0.5.7 已包含首页样式过渡、约 180ms 大图 fade-through、排序 placement spring（0.82 / 700）；既有 LEGACY / SUBTLE / EMPHASIZED 开关保留。
- 首页进图集黑屏修复有构建/安装记录，用户未单独明确确认的体验不补写为验收通过。

Android 源码入口相对于 `app/src/main/java/com/punctum/gallery/`。

## iOS 当前状态

项目入口 `iOS/Punctum/`，版本在 `project.yml` 和生成的 Xcode 工程中均为 0.5.8 / 58。源码入口相对于 `iOS/Punctum/Punctum/`。

### 删除与大图手势

- `Views/NativeDeletionPager.swift`：UIKit 单指上滑只移动当前分页的一张不可交互快照；原分页保留层级、暂时隐藏渲染，避免逐帧重建照片、EXIF 或分页树。
- 参照 Android：140pt 行程，0.72 门槛；超程阻力 0.14，最大进度 1.12；上移 132–150pt，缩放至 0.92–0.91。松手以 **280ms** 收缩到垃圾桶，位移 quadratic、形变 smoothstep；取消 300ms 回弹，减少动态效果使用 160ms 淡出。
- 完成回调后更新照片，再布局、恢复分页。失活时取消未提交拖动；已确认松手的删除只完成一次。释放被暂停的滚动手势。
- `Views/DetailScreen.swift`：`nativeDeletionEnabled = true`。改为 false 可对照保留的 SwiftUI 路径；旧路径 400ms 不代表当前默认时长。
- 删除只加入本次待删除集合，退出大图统一确认；取消保留图集列表，系统删除成功后才更新列表。不要为调动画改变删除语义。
- 照片双指缩放 1–5 倍，结束后保留大小和位置；单指或双指支持四向拖动，后续捏合从当前倍率继续。双击放大图片的任意可见位置，或捏合缩回 1 倍，恢复原始大小和位置。黑色参数区不动。
- `Models/PhotoZoomState.swift` 管理增量缩放、焦点保持、平移边界及变换后热区；`LiveHoldCatcher` 管理识别器和锁。放大状态与翻页、删除、Live Photo 互斥；仅手指松开不解锁，复原、离开照片或失活时清理。双击使用原有 0.30/0.88 弹簧，减少动态效果时直接复原。

### 浏览与 EXIF

- 每张照片对应固定 `DetailPage` 和稳定 tag；禁止恢复导致翻页回弹的动态占位分页方案。
- 竖图顶边为零，不加安全区留白，不加负顶部偏移；超长竖图等比适配，横图位置保留。
- `PhotoImageLoader.swift`：合并高清请求，ImageIO 串行后台解码，取消及过期回调按请求身份隔离。
- `MetadataService.swift`：优先通过原始文件 URL 读取属性，无 URL 时回退 Data；相邻参数按张发布，预读任务按照片 ID 触发，连续删除不依赖页码变化。云端原图仍可能等待。
- `CaptureDateIndex.swift` / `PhotoLibraryService.swift`：本地 EXIF 时间缓存，数据代复用，一次图集浏览固定排序快照；进入图集不等待整库索引或高清图，先展示首批 80 张。缩略图按屏幕请求 360–900px。

### 首页、面板和生命周期

- 原生 `SortGalleriesSheet` 支持长按、跨页自动滚动和顺序持久化；面板优先滚动内容，列表使用剩余高度。旧箭头组件保留。
- 已添加图集锁定；排序 Sheet 关闭后再打开添加 Sheet。三类面板统一暖深灰、圆角和描边。
- 首页三态过渡、顶部标签、28 条名言与 Android 对齐。卡片窗口坐标移动超过 10pt 后取消点击；滚动/减速中不触发进入图集。
- 仅照片权限变化时在前台恢复补刷新，其余照片变化由 PhotoKit 监听；失活时清理按钮按压、实况长按和缩放，恢复暂停的翻页识别。

## 验证与验收边界

- 9 月 17 日最终 28 项测试、0 失败（含 7 项新增缩放回归），Release、IPA 完整性与版本检查通过；模拟器确认原尺寸布局和边缘切图。多指真机手感仍待复测，详细记录见 `design-qa.md` 最新节。

- Android 0.5.8 Release/Lint 已通过，之前已覆盖安装到 OPPO PMX110 并核验版本启动；本次同步另做 Release/Lint 检查，不重复改动 Android 交互。
- iOS 原生删除版本最近一轮 **21 项测试、0 失败**；最终 280ms 仅改时长，Release 和安装包完整性通过，用户随后真机确认该节奏。
- 自动测试覆盖模型、EXIF 日期、解码、布局、点击移动判定、删除轨迹；不能代替帧率、多指或所有组合手势验证。
- 模拟器曾启动失败，恢复后本轮自动 drag 诊断仅收到点击（无 touchesMoved，dy=0）。因此本轮模拟器记录不证明删除拖动或取消动作通过；原生删除体验的确认来自用户真机反馈。
- 邀请卡、后台恢复、长列表、大库 EXIF 以及组合手势仍按各自证据保留复测边界，用户本次认可删除节奏不等于全部场景验收。

## 构建与安装包

Android（仓库根目录）：

```bash
JAVA_HOME='/Applications/Android Studio.app/Contents/jbr/Contents/Home' ./gradlew :app:assembleRelease :app:lintRelease
```

产物 `app/build/outputs/apk/release/app-release.apk`，本地验收留档 `APK/Punctum-0.5.8-release.apk`。包名 `com.punctum.gallery`。换手机时先查连接设备，优先覆盖安装，核验版本和启动；不默认卸载或清数据。

iOS：

```bash
xcodegen generate --spec iOS/Punctum/project.yml
iOS/Punctum/scripts/build-unsigned-ipa.sh
```

详见 [iOS README](iOS/Punctum/README.md)。最低 iOS 17，基础 Bundle ID `com.chessyyq.punctum`。固定 `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`，同一个 DerivedData 不同时运行多个构建。

- 当前缩放试用包：`iOS/IPA/Punctum-0.5.8-persistent-zoom-unsigned.ipa`；验证结果见 `design-qa.md` 最新节。
- 已验收删除版本留档：`iOS/IPA/Punctum-0.5.8-native-delete-280ms-unsigned.ipa`，不包含本次保留式缩放。
- SHA256：`d0f3d143d550f7bef6a92fe18b26fe04029a8880b6752f53092f31c3e58d12e8`。
- 通用脚本生成 `iOS/IPA/Punctum-0.5.8-unsigned.ipa`；重新构建同一源码时内容以当前源码为准，打包时间不同可导致哈希不同。
- 用户使用 AltStore / AltServer 自行签名侧载，沿用原账号和应用身份覆盖安装。未签名包不代表已直接装到真机。
- APK、IPA、签名密钥、证书、profile、密码、local.properties 和构建缓存不上传 GitHub。

## 后续维护

动效实施用 `animate`，完成后用 `review-animations` 复核。更新文档覆盖上次交接以来全部差异；当前默认方案写入版本节，过期方案明确标为历史。上传必须核对远端分支和文件树，不能只看本地 commit 或 push 文本。

最新文案包：`iOS/IPA/Punctum-0.5.9-onboarding-copy-unsigned.ipa`、`APK/Punctum-0.5.8-onboarding-copy.apk`，两端 Release 构建通过，IPA 完整性通过。未上传 Drive。
