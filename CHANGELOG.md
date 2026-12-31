# Punctum 更新说明

当前源码版本为 Android **0.7.6 / 102** 和 iOS **0.5.10 / 60**。

## Android 0.7.6 / 102 · 2026-12-31 · 点亮爱心，回看系统收藏

在大图上点爱心就能收藏。把「系统收藏夹」添加到首页，过去和新收藏的照片都能在同一本画廊里回看。9∶16 手机上，接近 2∶3 的竖图也能等比铺满屏宽，拍摄信息更紧凑，上下留白更均衡。

[Android 更新说明](changelog/android.md) · [构建与验证](docs/RELEASE_VALIDATION_2026-12-31.md) · [开发交接](PUNCTUM_HANDOFF.md)

## Android 0.7.5 / 95 · 2026-12-29 · 保存大图，自选分辨率

保存照片和拍摄信息时，默认保留原片分辨率，也可以输入成品长边，预览尺寸后再确认。所有尺寸都按同一最高质量设置保存为 JPG。进度环随实际处理进度连续推进，保存中可取消。

[Android 更新说明](changelog/android.md) · [构建与验证](docs/RELEASE_VALIDATION_2026-12-29.md) · [开发交接](PUNCTUM_HANDOFF.md)

## Android 0.7.4 / 94 · 2026-12-29 · 2∶3 竖图满宽

原生 16∶9 屏幕竖持查看 2∶3 照片时，画面完整铺满宽度。下方信息按可用高度调整留白，长按左栏仍可编辑。同步 12 月 28 日的 JPEG 与分段 PNG 导出纯黑背景修正。本次仅更新源码。

## Android 0.7.4 / 94 · 2026-12-28 · 双击回顶

明信片和票根的图集列表支持双击屏幕顶部回顶，标题滑出屏幕后也能用。保留 HDR 与普通照片切换时的大图纯黑背景。版本号和构建号不变。

## Android 0.7.4 / 94 · 2026-12-27 · 原尺寸保存与照片文字

- 大图保存保留原片的完整分辨率和方向，在下方按比例排入拍摄信息。取消原有长边限制。
- 长按信息区即可为单张照片改时间、地点和机型的展示文字。保存沿用编辑结果，可以恢复原值，原图与 EXIF 保持不变。
- 一亿像素级照片可分段保存。进度环提示当前状态，支持取消和重试。空间或内存不足时给出提示。

试用体验已验收。12 月 28 日已用原证书构建正式覆盖包，iOS 保持原版本。

[Android 详细日志](changelog/android.md) · [开发交接](SESSION_HANDOFF_2026-12-27.md) · [验证记录](docs/RELEASE_VALIDATION_2026-12-27.md)

## Android 0.7.3 / 93 · 2026-12-24 · HDR 高光与沉浸看图

仅 Android 更新。普通大图和胶片投影支持 HDR 照片，超出普通白色的高光增量目标提高 50%。滑动换片、放大和返回列表时保持亮度过渡，首页和列表不触发 HDR。

图集列表离开顶部即隐藏状态栏。大图显示工具栏、退出大图或重新定位列表时，状态栏不再来回闪现。列表回到顶部才恢复。

[Android 详细日志](changelog/android.md) · [开发交接](SESSION_HANDOFF_2026-12-24.md) · [验证记录](docs/RELEASE_VALIDATION_2026-12-24.md)

## Android 0.7.2 / 92 · 2026-12-15 · 原生 16:9 屏幕适配

仅原生屏幕长宽比严格为 16:9 的 Android 设备在竖屏全屏时启用，覆盖各品牌和型号。其他屏幕、横屏和多窗口保留原布局。

120 胶片首页图集间距调整为 20dp。明信片底部牛皮纸加高到 56dp，完整展示两行英文，侧边 PUNCTUMS 底纹随米色卡面排布。普通大图页按照片方向安排信息，竖图双列、横图单列，近方图保留原排版。光圈与感光度统一显示为 Lens Aperture 和 ISO Sensitivity。票根首页、胶片投影区和 iOS 保持原样。[交接与验证](SESSION_HANDOFF_2026-12-15.md)

## 32 句名言版交付 · 2026-11-16 · Android 0.7.1/91

首页名言库新增四句，共 32 句。签名 APK 通过构建、78 项测试、Lint 和云盘下载核验。11 月 20 日同步源码及交付文档至 GitHub `main`。[交付记录](SESSION_HANDOFF_2026-11-16.md)

## 首页名言补充 · 2026-11-12 · Android 0.7.1/91 本地

追加用户选定的四句：首页名言库由 28 句增至 32 句，原有内容、随机规则与按压动效保持。版本号不变，尚未重新打包或上传；具体句子见 [当前交接](PUNCTUM_HANDOFF.md)。

## 首页名言彩蛋 · 2026-11-08 · Android 0.7.1/91

明信片、票根、胶片首页单击影像名言，文字先下沉并回弹，再随机切换不同的一句；只移动文字，无背景框或波纹。按压取消不换句，模式切换保留当前句。78 项测试、构建、Lint、签名及三模式模拟验证通过，已上传 Google Drive 并读回核对哈希。用户确认后同步 GitHub，版本及构建号保持 0.7.1/91，旧标签和 Release 保留；见 [本轮交接](SESSION_HANDOFF_2026-11-08.md)和[远端核验](docs/GITHUB_SYNC_VALIDATION_2026-11-08.md)。

## 熄灯锁定看片台 · 2026-11-06 · Android 0.7.1/91 本地

看片台未开灯时禁止左右翻页、点选投影及长按，开灯后恢复；重新关灯后再次锁定。投影区手势与预加载保持。已在诺贝尔保留数据安装并验证，78 项测试、Release、Lint 与签名通过。本轮不升号、未上传远端，详见 [11 月 6 日交接](SESSION_HANDOFF_2026-11-06.md)。

## Android 0.7.1 / 91 · 原图高清与快速回看 · 2026-11-05

用户已验收本轮普通大图和胶片投影体验，作为补丁升级发布0.7.1，构建号递增至91。功能与已验收0.7.0/90优化包保持一致，本次升号不再调整视觉或交互。

- 普通大图与胶片投影共用原文件取图：按屏幕物理像素准备画面，放大时按需加载原图可见区域，支持方向校正和透明图片合成。
- 统一当前及左右各5张预取、前台优先、过期取消与修订缓存；列表停稳后准备大图，快滑时缩略图优先。
- 胶片照片跟手左右分页，边缘点击立即快切；支持1–5倍保留缩放、平移与双击还原，画面裁切在投影区内。
- 上滑仅移动照片，复用大图删除圆钮/收拢动效；保留无教学提示文字、快切、既有灯光和选片台布局。
- 修复上滑性能及接替图色变，缓存静态幕布绘制；原首页、字体、纸纹、四图封面和刷新修复保持。

/90已在诺贝尔完成真机实测、测试媒体清理与安装包核验，并交付谷歌；本轮/91已完成Release、Lint（0错误/17条既有警告）、78项测试与签名核验。与验收包逐项比较仅AndroidManifest.xml版本信息变化，业务DEX、资源和素材一致；GitHub源码、独立标签和Release已发布，256文件完整树逐项一致；APK附件上传遇到本机网络写入错误，正式包保留本机。/91真机未重装、Google Drive未更新，iOS仍0.5.10/60。发布证据见[0.7.1发布记录](docs/RELEASE_VALIDATION_2026-11-05.md)。

## 首页与刷新修复整理 · 2026-11-02 · Android 0.7.0/90

本轮按用户要求重新打包并同步源码、资源和文档，**versionName 0.7.0、versionCode 90 均保持不变**。从此前/77补齐单列四图120胶片首页、内置Averia Serif Libre/思源宋体与纸纹、首页英文数量文案、统一按压动效、投影空状态“观止，岂止于观”，以及点击旧封面闪回和新照片切换高清缩略图时闪黑两项修复。旧胶片首页与字体试验保留回退；当前采用原字体黑灰文字，凹印/Bodoni试验未启用。

诺贝尔PJW110与用户PMA110均已保留数据安装/90并正常启动；详细视觉与刷新验证在各轮记录中，PMA110本轮仅核对安装/启动。Release、Lint（0错误/17既有警告）、60项Release单测和签名通过。最新包 `APK/Punctum-0.7.0-90.apk`；`APK/Punctum-0.7.0-release.apk`同内容，旧/77归档为`APK/Punctum-0.7.0-77.apk`。APK与私有真机素材不进GitHub，本轮不更新Google Drive；云端仍为/88。iOS保持0.5.10/60。

GitHub main已同步源码提交[5776b52](https://github.com/yyqlovelife/Punctum_YYQ/commit/5776b52e516d05a786b4a21e922fbc4fee0ae4da)，236文件完整树一致；后续文档提交补入发布核验结果。

最新接续以[11月2日交接](SESSION_HANDOFF_2026-11-02.md)及[本次发布记录](docs/RELEASE_VALIDATION_2026-11-02.md)为准。下方旧版本、旧文案、未同步状态均为对应日期的历史。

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

## 120 胶片选片台 · 2026-10-30 · Android 0.6.0/74

选片台六张胶片改为参考样图的黑色 120 样式：画面居中正方形裁剪，按原图比例保留细黑边、橙色印字和两枚三角标记。上方为 PUNCTUM 800 与稳定随片的随机双位数，底部沿用从 1 开始的照片序号。黑色片基独立透光，开灯峰值仍保留边框，再随曝光回落恢复黑色；保留手动开关、菜单位置与既有投影手势。

网页先行核对后，56 项单测、Release、Lint、签名及安装包拉回哈希通过，已保留数据覆盖安装 PMA110。当前包 `APK/Punctum-0.6.0-film120.apk`，见 [验证记录](docs/ANDROID_FILM120_VALIDATION_2026-10-30.md)。本轮未提交或上传应用源码到 GitHub/NAS，iOS 未改；以下为历史版本。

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


## 本地跟进 · 2026-10-26 · Android 0.6.0/69

/69 根据用户反馈调整开灯观感：暗片从 2.5% 提至 24% 亮度，保留淡淡原图；暗停 200ms 改为 400ms，亮起从 160ms 快速 ease-out 改为 1200ms 匀速渐亮。/68 的近黑与快速亮起被用户否定，不再作为当前标准。已保留数据安装用户换接的 PJW110，并通过连续截图检查暗态、中间态和全亮；44 项单测、Release、Lint、签名和 APK 哈希通过。见 [开灯记录](docs/ANDROID_FILM_LAMP_VALIDATION_2026-10-26.md)。下方均为同日历史阶段。

/68 新增每次进入胶片图集的“开灯”：仅小缩图先暗约 200ms，再于 160ms 内同步显出原色，白框、文字和台面保持正常，配一次轻微开关触感。效果等页面展开和首屏解码完成后开始；翻页、排序及选片不重播，系统关闭动画时直接亮片。PMA110 已保留数据安装，录屏确认首屏同步和减少动画分支，44 项单测、Release、Lint、签名及 APK 哈希通过。见 [开灯记录](docs/ANDROID_FILM_LAMP_VALIDATION_2026-10-26.md)。下方是同日较早 /67、/65 内容。

在 /65 沉浸与选片台优化基础上，修复小照片随胶片旋转后的四边锯齿。缩略图改为源图中心取 4:3 区域，再用抗锯齿、滤波位图绘制，避免旋转硬裁切。PMA110 已保留数据安装 /67，实机放大对比改善；[边缘修复记录](docs/ANDROID_FILM_EDGE_VALIDATION_2026-10-26.md)。下段为同日 /65 已完成内容。

胶片图集隐藏顶部状态栏，退出恢复；移除选片台底部 LIGHT TABLE 与页码整行，投影增加 44dp，影像参数开关移到右上角“更多”。缩略图统一横向 4:3 居中裁切并铺满窗口；投影大图保留完整原比例。标题区 88dp 收紧至 72dp，标题与时间数量间距 6dp，胶片上提并增加底部 20dp 留白。iOS 未改，本轮未上传 GitHub/NAS。验证与安装见 [沉浸选片台记录](docs/ANDROID_IMMERSIVE_FILM_VALIDATION_2026-10-26.md)。

## GitHub 源码同步 · 2026-10-23

本次同步 Android **0.6.0/63** 的列表长按立即确认、媒体管理授权及取消后删除角标清理，包含源码、版本配置、资源、测试和文档。iOS 保持 **0.5.10/60**。不包含 APK/IPA、签名资料、本机配置及私有设备记录。下方“未上传”描述保留为 10 月 22 日至本次同步前的历史状态；最新交接见 [2026-10-23 交接](SESSION_HANDOFF_2026-10-23.md)。

## 本地修复：取消删除后清理角标 · 0.6.0/63

明信片与票据共用的普通列表在按住完成后、打开确认窗前立即隐藏删除进度图标；手势结束/取消统一在 finally 清理，避免取消弹窗后图标残留。两个模式各连续执行两次长按/取消和一次 400ms 提前松手，照片保留、无残留图标。当前包 `APK/Punctum-0.6.0-delete-badge-reset.apk`，44 项单测、Release、Lint、签名通过，保留数据安装 PMA110（末尾 L2N00000）并拉回核对哈希一致。未实际删除照片，未上传 GitHub/NAS。

## 本地修复：0.6.0/62 · 2026-10-22

所有列表长按完成后立即弹观止删除确认，确认前照片及当前投影不变；取消保留，胶片列表不再攒到退出图集时确认。当前手机已确认媒体管理授权；单张/批量缺少权限时先走一次授权，临时测试图已验证一次观止确认即进入系统回收站，无第二个系统弹窗。明信片、票据、反转胶片均验证长按与取消。投影上滑/原大图的批量退出确认保留。

当前包 `APK/Punctum-0.6.0-list-delete-confirm.apk`，44 项单测、Release、Lint、签名及 PMA110 保留数据安装、哈希核对通过。仅临时测试图执行真实移入回收站并清理，用户原照片未删。本轮未再次上传 GitHub/NAS。详见 [列表删除验证](docs/ANDROID_LIST_DELETE_CONFIRM_VALIDATION_2026-10-22.md)。此前 0.6.0/61 的 GitHub 发布记录为历史阶段。

## Android 0.6.0 正式发布 · 2026-10-22

Android **0.6.0/61** 正式发布：上次 GitHub 0.5.9/59，开发试用版 0.6.0/60，本次构建号递增。用户已确认最终 1.2 秒投影节奏。iOS 保持 **0.5.10/60**，本轮未改。

反转胶片图集采用幕布与六格横向分页选片台合一；空幕布中央轻显“选择一张胶片，重映一段时光”；点片开片亮起 1.2 秒、左右边缘/横滑直接快切。原比例图片、横图与 EXIF 同 24dp 边距、竖图独立高度、参数常驻与空隙居中、必要时中心最多抬升 18dp。居中名称/时间数量，左返回右更多，切换排序后菜单不收起。下方按住与投影上滑加入待删除，退出图集统一确认，取消恢复；按住保留右上角进度图标，暗色蒙层已撤回。白色底板覆盖至导航区域并避让控件。

正式包 `APK/Punctum-0.6.0-release.apk`；Release、签名、Lint（0 错误/17 条既有警告）和 44 项单测通过。用户换接的新 PMA110 安装与远端上传核验见 [发布记录](docs/RELEASE_VALIDATION_2026-10-22.md)。用户确认与真实系统删除测试分开记录；本轮未删除用户照片。

首页保持旧样式，四张堆叠/黑色片基仅为设计探索，用户已暂缓；旧大图缩放和 Motion Photo 入口未移植至新选片台。完整迭代见 [选片台验证](docs/ANDROID_FILM_REVIEW_VALIDATION_2026-10-22.md)，新接续见 [本轮交接](SESSION_HANDOFF_2026-10-22.md)。以下带日期旧记录中的包、版本、未验收/未上传状态按各自阶段理解。

## 开发试用记录（历史）· 2026-10-22

最新按用户指定将点选投影动效调至 1200ms，快切保持原样。当前包 `APK/Punctum-0.6.0-projection-1200ms.apk`，Release、签名与 PMA110 保留数据安装、哈希核对及点选投影验证通过。

最新按用户指定将点选投影动效调至 720ms，快切保持原样。当前包 `APK/Punctum-0.6.0-projection-720ms.apk`，Release、签名与 PMA110 保留数据安装、哈希核对及点选投影验证通过。

最新将点选胶片投影动效由 280ms 放慢至 480ms，初选和重选一致，左右快切保持直接切换。当前包 `APK/Punctum-0.6.0-slower-projection.apk`，Release、签名与 PMA110 保留数据安装、哈希核对通过；实机连续重选 8 次为 8/471 卡顿帧、95 分位 12ms，快切正常。最终节奏待用户体验。

最新将幕布中央文案透明度由 40% 压低至 22%，减弱存在感。当前包 `APK/Punctum-0.6.0-film-subtle-caption.apk`，Release、签名与 PMA110 保留数据安装及哈希核对通过，实机截图已确认。

最新：未投影时在幕布中央显示“选择一张胶片，重映一段时光”，选片后隐藏，再进图集重新显示；撤回长按时整片暗色蒙层，右上角删除进度图标保留。当前包 `APK/Punctum-0.6.0-film-empty-caption.apk`，44 项单测、Release、Lint、签名通过，已保留数据安装 PMA110 并核对安装包哈希；空状态、投影后隐藏、重进恢复及无蒙层长按已实机确认。首页保持现状。

最新修整长按删除：进度角标移到整张胶片右上角，长按时整片覆盖 42% 黑色蒙层，松手取消后消失。当前包 `APK/Punctum-0.6.0-film-delete-overlay.apk`，44 项单测、Release、Lint、签名与 PMA110 保留数据安装及哈希核对通过，真机截图确认角标/蒙层位置及松手恢复。首页保持现状。

最新补回选片台长按删除：与原列表一致，按住 200ms 后显示删除进度，再按 500ms 加入待删除，中途松手取消；当前投影仅在删除自身时换片，返回首页统一确认。当前包 `APK/Punctum-0.6.0-film-hold-delete.apk`，保留此前横图/EXIF 对齐与排序菜单修整，44 项单测、Release、Lint、签名及 PMA110 安装哈希核对通过。实机短按取消、长按选中/未选胶片、退出统一确认并取消后恢复均通过；未实际删除照片。首页新样式正在设计探索，尚未落地。

最新微调：横图与 EXIF 信息共用左右 24dp 边距，完整等比放大；EXIF 信息组在图像底部与投影区底部之间居中。切换拍摄/编辑排序后更多菜单保持展开，重命名仍关闭菜单后弹出改名框。当前包 `APK/Punctum-0.6.0-aligned-landscape.apk`，44 项单测、Release、Lint、签名通过，已保留数据安装 PMA110 并核对安装包哈希。实机横图与 EXIF 左边缘均为 x=96px，信息组上下空隙均为 81px；连续切换排序及改名/取消验证通过。未上传 NAS 或 GitHub。

以下为前一阶段记录：

最新按用户选定的图 2「居中片签」落地：名称、精简日期和数量居中，左返回、右更多，改名与拍摄/编辑排序收进菜单；参数键移至底部页码旁。投影动画状态改为在绘制与图层阶段读取，静态幕布和模糊光晕不再每帧重绘整页，保留 280ms 开片与投影亮起。开启参数时按实际空间让位：能放下的横图保持原位，竖图中心最多轻抬 18dp，必要时等比缩小，参数区高 76dp。

当前包 `APK/Punctum-0.6.0-centered-film.apk`，44 项单元测试、Release、Lint、签名与 PMA110 安装验证通过。同机同一照片连续点选 8 次，卡顿帧从 94/200（47%）降到 8/448（1.79%），95 分位帧耗时从 77ms 降到 13ms；补充轮流选择不同胶片 8 次为 16/414（3.86%）。这些是各自样本，不代表所有图库或冷加载情形。菜单、排序、改名、快切、参数常驻与退出删除确认验证通过，未删除用户照片。用户已选定设计方向，最终手感待体验。本轮未上传 NAS 或 GitHub。


上一阶段幕布与头部修整：空投影去掉加号，增强中央明暗与四周晕影；黑灰幕布加入缓存织纹及柔和褶皱，照片边缘增加暗角与不带硬边的柔光。图集名从 20sp 缩至 18sp，按中英文字形实际高度排版，上方与时间行之间的留白一致；返回键移至名称左侧，编辑键与字面中心对齐。待删除数量移至选片台底部。

上一阶段包 `APK/Punctum-0.6.0-curtain-review.apk`，42 项单元测试、Release、Lint 与签名检查通过。用户确认搬家结束后，已保留数据安装 PMA110（末尾 XY00000），拉回安装包哈希一致。英文 Lightroom 与中文风光信仰的两处可见留白均实测 57/58px；快切、参数常驻、翻页、改名及退出确认通过，未删除用户照片。本轮未上传 NAS、未推送 GitHub；视觉手感仍待用户反馈。


上一阶段沉浸投影修整：撤掉顶部文字和占位栏，只留悬浮返回键；按屏幕顶端至选片台计算上下等距，竖图使用更大的独立高度预算，保持原比例。参数展开时上移并为文字让出空间。编辑图标对齐标题字面中心，投影白边与相框阴影移除，改为柔化幕布光晕与投影光路。点选胶片使用 280ms 中心开片、亮起与轻微展开，左右快切直接替换，关闭系统动画时直接显示。

上一阶段包 `APK/Punctum-0.6.0-immersive-projection.apk`，42 项单元测试、Release、Lint 与签名检查通过；最终包已安装用户新接入的 PJW110。下方快切修复属于上一阶段记录，最新实机证据见本轮验证文档。


Android **0.6.0/60**：反转胶片模式进入图集后，使用上方固定高度投影区与下方 3 列 × 2 行横向分页看片台。默认空投影，点选胶片触发浮现，左右滑动快速换片；原比例照片完整显示，胶片框带 PUNCTUM、连续编号、间隙与轻微摆放倾角。图集信息和参数开关位于看片台，参数显示跨换片保持。上滑暂存删除，返回首页时统一确认；系统删除确认完成后再离开，取消时保留照片。

看片台底板延伸至屏幕底部，控件按系统导航条避让，进入时调整导航图标对比度、离开时恢复。其他邀请卡模式保留现有图集/大图关系。iOS 本轮未改。

按用户标注继续修整：默认投影在工具栏下方的投影区上下居中（较上一版下移），开启参数时才上移；手势提示仅首次点选后短暂显示，并持久记录已展示状态。改名按钮紧邻图集名，文字采用应用现有思源宋体与 Newsreader，看片台换成纯白发光底板，保留导航条适配。

继续修复五处反馈：投影区左右外侧四分之一区域可点按快切，中间点按无动作；参数按钮去掉方形底层，保留触控范围；图像接入已有 detail 预加载缓存，在下一张解码完成后同时替换照片、边框和参数，等待期间保留上一张，快切不做位置补间；标题上方及标题到时间行均为 12dp。

Release、签名、Lint 和 41 项单元测试通过；PMA110 真机已保留数据安装，验证翻页防误触、快切、参数常驻、退出确认与取消。上一阶段包 `APK/Punctum-0.6.0-film-quick-switch.apk`。用户最新要求本轮仅更新手机，底部适配和视觉修整包未再上传飞牛；NAS 上先前的 `Punctum-0.6.0-film-light-table.apk` 为修复前版本。具体证据和边界见 [本轮验证](docs/ANDROID_FILM_REVIEW_VALIDATION_2026-10-22.md)。用户视觉与手感验收待确认。

## 双端最新验收与发布 · 2026-10-10

用户已明确将近期 Android 与 iOS 改动全部视为验收通过。版本保持 **Android 0.5.9/59、iOS 0.5.10/60**；本次授权将全部近期源码、资源、测试、构建配置和说明同步到 GitHub `main`。最新功能、安装包和验证范围见 [本次发布汇总](docs/RELEASE_VALIDATION_2026-10-10.md)。下方旧“待验收”“未提交／未上传”、空 IPA 目录及旧测试数量均为各自日期的历史记录；用户验收状态以本节为准。未执行的测试或真机操作保留原证据边界。


## iOS 后台恢复与重复删除修复 · 2026-10-10

iOS **0.5.10/60** 本地修复：观止的删除确认完整退出后再请求系统删除；切后台保留待确认批次，回前台恢复确认；删除动效被打断时恢复照片与手势，已松手确认的动作只处理一次。当前图集的拍摄、编辑、同步三种模式均在回前台异步读取最新列表；列表长按与大图批量删除共用串行提交，删除前重新解析照片标识，系统成功后核对照片已移除，再更新列表。

新增 8 项回归，最终 **66 项 XCTest 全通过，0 失败、0 跳过**；iPhone arm64 Release、IPA ZIP、应用标识及包内版本检查通过。最新本地包 `iOS/IPA/Punctum-0.5.10-foreground-delete-fix-unsigned.ipa`，SHA256 `eee2d1d08c9092fecb46cabf388fbffc42432227490f7eea500ffc1e5d0cac9b`，沿用 AltStore 签名安装。

本轮未连接到可用 iPhone，未覆盖安装。用户原图库的“列表切回卡住”和“首次删图后切后台、再次删图没有系统确认”仍需真机复测；弹窗回归验证了 UIKit 退出完成后的提交回调，PhotoKit 集成验证了真实图集重排/移除成员及三种模式前台刷新，尚未在真实 iPhone 驱动连续两轮系统删除确认。Android 保持 **0.5.9/59**，本轮未改；全部已有本地改动保留，无升号或上传。详细验证见 [后台恢复与删除验证](docs/IOS_FOREGROUND_DELETE_VALIDATION_2026-10-10.md)。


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

## 发布记录 · 2026-10-05

| 平台 | 版本 / 构建号 | 当前状态 |
|---|---|---|
| Android | **0.5.9 / 59** | 350ms 图片文字整体展开已获用户稳定确认；新增拍摄／编辑排序 |
| iOS | **0.5.9 / 59** | 排序与开屏文案已同步；本轮真实图库交互待 iPhone 验证 |

Android 从 0.5.8/58 升级为 **0.5.9/59**。本版主要更新进出页面动效与照片排序方式；用户已确认最新 350ms 整体进入效果稳定，可以发布。

- **进出动效**：列表缩略图展开进入大图，图片、间距与文字作为一个整体完成 350ms 展开；返回先用 80ms 隐去信息，再用 280ms 将图片缩回列表对应位置。页内左右切图保持稳定分页。首页三种邀请卡与图集按来源位置展开/收回，均为 280ms。
- **照片排序**：「排序 · 拍摄／编辑」位于「风格 · 原幅」上方，两行分别与左侧时间、照片数量对齐；一点切换、最新在前，每个图集独立记忆。首次点击提示 2 秒：「可切换按「拍摄时间」或「编辑时间」排序」。编辑模式使用系统文件修改时间，缺失时回退拍摄时间；大图日期、首页封面及时间跨度继续使用真实拍摄时间。
- **新用户开屏**：标题为「Select Exhibition」，正文为「选择一个图集，作为你的第一个画廊」「让每一次回望，都重新感受影像的重量」，移除句号。

发布检查：28 项 Release 单测零失败，Release 构建通过；Lint 0 错误、17 条既有警告，APK v2 签名通过，包内版本核对为 0.5.9/59。正式包 `APK/Punctum-0.5.9-release.apk`，SHA256 `d1b682982631e2b8ca55c6c92c29097be90cf9698402292d6f8d836fdbc761fd`。350ms 同代码试用包已在 PMA110 核对设备包一致并获得用户稳定反馈；正式升号包生成时手机已断开，未完成该包的覆盖安装。

本轮一起同步此前完成的 iOS 排序与开屏文案源码及文档，iOS 保持 **0.5.9/59**，进出动效仍仅 Android 实现。既有 iOS 47 项 XCTest、Release 通过；最新本地 IPA `iOS/IPA/Punctum-0.5.9-onboarding-copy-unsigned.ipa` 的 ZIP 完整性本轮复核通过，iPhone 本轮视觉与真实图库交互仍待真机验证。公开检查见 [发布验证](docs/RELEASE_VALIDATION_2026-10-05.md)。

源码发布提交 `f98f6e7ca1d3bfadfa86e848a47e40c9c1ad3080` 已验证远端 `main`、树与全部 171 个文件一致；本轮核验记录随后补充文档提交。源码、资源、测试、版本配置和本轮文档一并同步 GitHub `main`；安装包、签名凭据与原始设备素材留本机。完整日志见 [Android](changelog/android.md)、[iOS](changelog/ios.md)，接续见 [会话交接](SESSION_HANDOFF_2026-10-05.md)。

## 历史阶段记录

下方版本、安装包、待确认和 Git 状态均对应各自记录时点，当前状态以上方发布章节为准。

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

## Android 排序入口简化 · 2026-10-05

移除图集右上角排序图标，改在「风格 · 原幅」正上方右对齐显示「排序 · 拍摄／编辑」，颜色与字体完全沿用风格词条，保留点击下沉与一点切换。首次有效点击显示「可切换按「拍摄时间」或「编辑时间」排序」2 秒；提示已读标记保存在应用设置，切换图集及重启后不再提示。仅显示名称改为编辑，底层仍使用文件修改时间，已有图集排序偏好兼容。用户明确要求：以后仅在明确指示上传时上传 Google Drive。本次包保留本地与手机，未上传 Drive。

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

## 当前交接状态 · 2026-09-25（未升版本）

- **iOS 0.5.9 / 59**：冷启动先显示已保存的首页概览，照片索引与图集刷新移到后台；修复封面黑屏和点击图集短暂停顿；大图返回列表时，仍在进入前可见范围的照片保持原位置，浏览到范围外的照片所在行居中。43 项 XCTest 与 Release 构建通过。冷启动首页可滑动已获用户确认，其余最新交互待 iPhone 真机复测。最新本地 IPA：`iOS/IPA/Punctum-0.5.9-return-center-unsigned.ipa`。
- **Android 0.5.8 / 58**：系统相册批量编辑、调整拍摄时间后的图集排序现在由完整扫描一次更新，当前系统时间覆盖旧缓存。19 项单测、Release、Lint、签名检查通过；用户远程安装后反馈暂时状态不错。最新本地 APK：`APK/Punctum-0.5.8-sort-stability.apk`，另有 Google Drive 副本。
- 详细说明见 [Android](changelog/android.md)、[iOS](changelog/ios.md) 更新记录和 [开发交接](PUNCTUM_HANDOFF.md)。安装包、签名资料与含用户照片的日志不进入 GitHub。

## 上次发布记录 · 2026-09-20

源码与文档已上传GitHub main，首个发布提交 `7d8e74580d9d73f1545e381254923d4bfda93db5`；远端文件树已与本地逐项核对一致。iOS 0.5.9/59重新运行41项XCTest全部通过。此记录取代下方历史“未提交上传”状态。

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
- 已在StreetPho真机录屏复现：原图5952×3968(3:2)的系统预览返回160×120(4:3)，换高清636×424后，树/栏杆明显改变位置、出现范围和大小。普通关闭加载动画不足以解决这个构图差异。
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


Android 与 iOS 分开记录，按版本倒序。写法见 [`changelog/README.md`](changelog/README.md)。

| 平台 | 当前版本 | 当前确认状态 | 完整日志 |
|---|---|---|---|
| Android | `0.5.8 / 58` | 照片放大、双指平移与回弹已确认 | [`android.md`](changelog/android.md) |
| iOS | `0.5.8 / 58` | 原生快照删除与 280ms 节奏已确认 | [`ios.md`](changelog/ios.md) |

## 当前交接状态 · 2026-09-18

iOS对比模式已实现，35项回归及Release通过；包 `iOS/IPA/Punctum-0.5.8-comparison-unsigned.ipa`，已验证部分模拟器交互与删新选测试图返回，剩余验收见交接。版本不变，未提交上传。详见 `COMPARISON_HANDOFF.md`。

## 上轮交接状态 · 2026-09-17

iOS 新增保留式 1–5 倍缩放，支持单指/双指四向拖动、连续捏合和双击复原；版本保持 `0.5.8 / 58`，280ms 删除动效保留。Android 本轮未修改。本轮改动尚未提交或上传。最新试用包为 `iOS/IPA/Punctum-0.5.8-persistent-zoom-unsigned.ipa`，验证记录见 `design-qa.md`。

## 历史交接状态 · 2026-09-16

本次同步包含 Android 0.5.8 照片手势，以及 iOS 能力对齐、照片缩放和平移、分页/竖图/图集准备修复、EXIF 加载优化、首页及面板交互修复、原生删除动效。iOS 当前删除收缩为 **280ms**，用户已确认这个状态；旧 SwiftUI 路径和回退开关保留。两端版本不再增加。

本次 GitHub 同步同时收录源码、项目配置、测试、README、分平台日志、验证记录和仓库内的 [`PUNCTUM_HANDOFF.md`](PUNCTUM_HANDOFF.md)，便于换电脑接续。完整实现、保护项和验收范围以交接文档为准。修改时间排序切换继续保持回退状态。

最新本地产物：Android `APK/Punctum-0.5.8-release.apk`；iOS `iOS/IPA/Punctum-0.5.8-native-delete-280ms-unsigned.ipa`。构建脚本会生成通用版本名 IPA；带动效后缀的文件是本次验收留档。安装包和签名凭据不纳入 Git。

Android Release/Lint 通过；iOS 最近一轮 21 项回归通过、最终 280ms Release 通过。详细证据与剩余复测边界见 [`design-qa.md`](design-qa.md)。

以下保留历史记录，旧版本、旧 Git 状态及旧安装包不代表当前状态。

## 历史交接状态 · 2026-09-07

给接手同事的入口。本段以文档上一次正式基线 `2026-09-02 / f726124` 为起点，汇总此后完成的全部变化。Android 正式版保持 `0.5.6`：已修复大图返回列表时标题区受状态栏显隐影响而跳动的问题，调整删除动效、明信片与票据文字，完善图集排序弹窗的固定高度、跨页拖动、自动滚动和多处列表滚动提示；反转胶片卡最终恢复原版；首页顶部标签更新为 `- PUNCTUM · STUDIUM -`，三个首页模式整体下移 `6dp`；已加入的系统图集在添加面板中保持勾选并锁定；首页随机名言库由 17 条扩充到 28 条。以上内容等待下次正式发版收录。iOS 当前为正式 `0.5.5`，三类弹窗的视觉层级更新同样等待下次正式发版收录。

### Git 状态

`origin/main` 当前为 `f7cab89`，已经包含 Android `0.5.6` 之后的 2026-09-03 至 09-04 未发版更新、README 刷新，以及 iOS 待下次发版收录的弹窗视觉更新。本地 `HEAD` 为 `4a4cc01`，两组既有提交 SHA 不同但补丁等价；本轮又补充了 `CHANGELOG.md`、`changelog/android.md`、`changelog/README.md` 三份尚未提交的文档。安装包作为本地构建产物，不纳入 Git；换电脑后从源码重新构建即可。

### 安装包（本地构建输出，不纳入 Git）

| 平台 | 路径 | 说明 |
|---|---|---|
| Android | `APK/Punctum-0.5.6-release.apk` | 本地执行正式构建后生成；签名文件和密码需在新电脑安全迁移 |
| iOS | `iOS/IPA/Punctum-0.5.5-unsigned.ipa` | 本地执行未签名 IPA 脚本后生成；交给 AltStore / AltServer 签名后安装真机 |

### 怎么编

- **Android**：Android Studio 或 `./gradlew assembleRelease`。包名 `com.punctum.gallery`。
- **iOS**：在 `iOS/Punctum` 必要时先 `xcodegen generate`。模拟器 Debug 可用本地 ad-hoc 签名；真机未签名包跑 `scripts/build-unsigned-ipa.sh`。脚本里写死 `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer`，不要随便改全局 `xcode-select`。
- iOS 工程 bundle id：`com.chessyyq.punctum`，最低 iOS 17。启动参数（模拟器联调）：`-punctumStyle postcard|ticket|reversal_film`、`-openFirstGallery`、`-openFirstDetail`、`-openAlbumPicker`。

### 两端各停在哪

**Android 0.5.6 正式版：** 包含 0.5.5 的列表稳定性与新版大图上滑动效，并正式收录以下改进：

1. 大图页上滑仅在当前会话中标记待删除照片；退出大图页时统一显示「本次删除 N 项」，确认后才进入系统回收站，取消则完整保留。
2. 返回列表时，在确认前维持原列表稳定；确认后被删除照片统一移除，后续照片直接补位。批量删除、系统权限确认和失败恢复均走同一链路。
3. 列表缩略图使用约 900px 长边的高清缓存，Camera 等图集最近拍摄照片的清晰度得到改善；缓存分版后不会继续复用旧低清结果。
4. 首页图集排序、添加图集和大图页移动图集统一使用暖深灰卡片、淡描边、阴影与页面遮罩，弹窗和背后页面层级更清楚。
5. 三类 Android 弹窗统一改为页面内浮层，修复从屏幕右下角出现的感受，以及排序到图集选择时双层重叠、前后闪和尺寸二次变化。
6. 图集列表提前加载；首页弹窗切换保持同一遮罩亮度，大图页移动图集的遮罩以 180ms 平滑加深，卡片以 180ms 从 `0.98` 缩放到原大小。
7. Release 构建已通过，并在 OPPO PMX110 完成覆盖安装与本轮交互验收。

**iOS 0.5.5 正式版：** 包含与 Android 对齐的三态首页、实况、图集多选、列表原比例和移动到图集，并正式收录以下真机优化：

1. 首页中文标题用 Noto SemiBold 的 UILabel，禁止描边、禁止 Button 合成加粗；胶片中文光学居中。
2. 大图集列表先取 80 张再分页；缩略图长边 360、带缓存；进列表不再对每张图查 `PHAssetResource`。真机滑动已确认顺畅。
3. 列表长按：UIKit 小圈画在格子右上角；滑动不再误出圈；只有单击进大图，长按松手不进大图。
4. 实况角标贴原图右下角（26pt + 6pt 边距，热区 44×44）；点角标只开播；左右 25% 切图。长按会真正开播并出声（opportunistic 加载 + 播放音轨）。
5. 大图上滑删除：真实页面跟手上滑并顺滑飞出；背后冻结替代照片，删除后透明重建分页，避免旧图回闪和下一张横向滑入。
6. 黑底参数区与横图顶部留白支持切换沉浸态；实况长按、角标点击和页面热区恢复稳定。
7. 首页图集、列表返回、首页右上角与大图页顶部按钮统一为按下下沉、松手回弹、回弹后执行；大图页左上角使用返回箭头。
8. 画廊可见照片提前读取参数，大图页预备当前照片前后各 4 张；从列表进入、左右切图和删除后承接下一张均无参数加载跳变。
9. 大图复用画廊缩略图缓存，并移除入口淡入重影；图片和参数首帧同步出现。
10. 修复真机实况照片只有震动、没有画面和声音的问题；长按和实况角标播放已在 iPhone 14 Pro 验收通过。

**iOS 未发版视觉更新（2026-09-02）：** 首页调整图集、首页添加/选择图集和大图页移动到图集已统一为暖深灰弹窗底、28pt 连续圆角、淡米白描边、柔和阴影和额外页面遮罩；保留原生 Sheet 的拉起、拖动、滚动与关闭体验，并已在 iPhone 14 Pro、iOS 18.2 模拟器验证。

**Android 未发版更新（2026-09-03）：** 大图页隐藏状态栏期间，列表标题继续保留固定的状态栏安全区，返回列表时顶部标题和宫格不再发生纵向跳动；上滑删除确认飞出动效由 300ms 缩短为 200ms；明信片卡片的两组双行文字均增加 2dp 间距；首页图集顺序管理改为长按整行上下拖动，原上下按钮替换为拖动横线，并锁定拖动期间的排序快照、实时重算起始索引，避免后台刷新或同一弹窗内连续拖动造成换位失效。顺序列表固定为 290dp 高度，超出 5 行后在弹窗内部滚动。反转胶片卡最终恢复为本轮视觉实验前的原版米灰纸框、标题、日期和 `SLIDE · DIAPOSITIVE` 排版；三款彩色反转片实验代码完整保留并关闭。Release 构建与 Lint 已通过，并在 OPPO PMA110（Android 16 / ColorOS 16.1）完成覆盖安装、返回路径、明信片显示、拖动排序与反转胶片视觉回归。

**Android 未发版更新（2026-09-04）：** 首页顶部标签更新为 `- PUNCTUM · STUDIUM -`，并与右侧两个按钮按上下中线对齐为同一横排；三个首页模式的共同顶部留白增加 `6dp`，整体视觉重心同步轻微下移；添加图集面板会将已加入 Punctum 的图集保持勾选并锁定，状态文案显示为「已添加」，确认时同步过滤已加入项以避免重复提交；首页随机中文名言库由 17 条扩充到 28 条，继续在冷启动时随机展示。

### 双端不要弄反的约定

- **纸纹**在 Android `app/src/main/res/drawable/`（票据、胶片、明信片票尾），iOS 工程直接打进包，不要各复制一份。
- **实况**：Android 是 Motion Photo（JPEG 尾部 MP4）；iOS 是静图 + 配对 MOV，走 `PHLivePhoto`。不要把安卓解析套到 iOS。
- **上滑删除**：安卓是 `progress > 0` 时藏 `HorizontalPager`，只变换当前页；iOS 必须用静图，不要再对整个 TabView 做 scale。
- **中文标题不要描边。** 用户明确禁止。
- **不要把徕卡 / LFI 商业字体拷进仓库。** 英文用 Newsreader。
- 内网环境：不要上传文件到公网，不要做内网穿透。

### 关键代码入口

| 场景 | Android | iOS |
|---|---|---|
| 首页三态卡 | `ui/SwitcherScreen.kt` | `Views/SwitcherScreen.swift` |
| 图集列表 | `ui/GalleryScreen.kt` | `Views/GalleryScreen.swift` |
| 大图 / 实况 / 上滑删 | `ui/DetailScreen.kt` | `Views/DetailScreen.swift`、`LivePhotoViews.swift` |
| 图集选择 | `ui/AlbumPickerDialog.kt` | `Views/AlbumPickerView.swift` |
| 相册数据 | `data/PhotoRepository.kt`、`MotionPhotoService.kt` | `Services/PhotoLibraryService.swift`、`PhotoImageLoader.swift` |
| 版本号 | `app/build.gradle.kts` | `iOS/Punctum/project.yml`（改完 `xcodegen generate`） |
