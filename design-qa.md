# Punctum 设计与交互验证

## 当前验收 · 2026-12-31 · Android 0.7.6 / 102

以下为交互复查要点。各构建的实测范围见 [0.7.6 发布核验](docs/RELEASE_VALIDATION_2026-12-31.md)。

| 操作 | 预期结果 |
|---|---|
| 在 Android 11 及以上打开系统媒体库里的照片，轻点大图 | 右侧依次为爱心、编辑、保存、移动。默认图标纯白无阴影。已收藏显示红色实心爱心。打开菜单时照片保留 HDR |
| 收藏、取消、左右翻页再返回，或从系统更改收藏 | 爱心跟随当前照片的系统收藏状态。需要授权时可取消系统确认，保留原状态 |
| 首次选图集或在首页添加画廊 | 「系统收藏夹」在首行，零张也能添加，可与普通图集多选。同名文件夹与收藏夹独立，已添加项不能重复加入 |
| 在多个目录增减收藏，再看首页和画廊 | 数量、封面和内容随变化更新。明信片、票根、反转胶片都能查看。全部取消后显示「还没有收藏的照片」 |
| 在收藏夹大图取消收藏 | 当前照片保留，可重新点亮。回到列表后按最终状态更新 |
| 重命名、调整顺序、重启、移除画廊 | 名称和顺序可保留。移除只影响卡片。原片与系统收藏仍在，移动照片时不提供收藏夹作为目标 |
| 在原生 9∶16 手机上竖持查看标准及接近 2∶3 的照片 | 宽度偏差在 ±2% 内时等比满宽，No. 标题和 EXIF 更紧凑。手势导航与三键导航下，文字均避开导航区，上下留白均衡 |
| 对照 3∶4、9∶16 照片、方图、横图和其他屏幕比例 | 保留原布局。长按编辑和 JPG 保存尺寸不受本次屏幕排版调整影响 |

## 历史验收 · 2026-12-29 · Android 0.7.5 / 95

大图保存沿用已确认的尺寸选择和进度交互。以下为复查要点，实测范围见 [0.7.5 核验记录](docs/RELEASE_VALIDATION_2026-12-29.md)。

| 操作 | 预期结果 |
|---|---|
| 在明信片或票根的大图页点保存，选择自定义后取消再打开 | 默认选中「原尺寸」。取消不生成文件，重新打开仍为原尺寸 |
| 自定义长边留空、输入 0 或超过 65500，再改为 1920 | 无效时不可确认。合法输入更新整张成品的宽高。键盘完成只收起输入，点「确定」后才写入相册 |
| 分别以原尺寸和长边 1920 保存同一张竖图、横图 | 原尺寸保留照片像素宽高。自定义后成品长边为 1920，短边等比例取整。信息区背景纯黑，文字清晰，画面无裁切 |
| 将大图缩小到长边 384 或 1920 | 进度从读取原片开始逐步推进，全程不倒退、不切回转圈，相册写入成功后才走满 |
| 在保存中途取消，再次保存 | 退出后无残留文件。重试成功仅多一张 JPG，原图和 EXIF 不变 |
| 检查原尺寸、超大照片和自定义尺寸的成品 | 扩展名为 `.jpg`，媒体类型为 `image/jpeg`。质量 100，4∶4∶4 全色度采样 |

## 历史验收 · 2026-12-27 · Android 0.7.4 / 94

用户已确认试用体验。以下是复查步骤，已实测的范围和待验项见[0.7.4 核验记录](docs/RELEASE_VALIDATION_2026-12-27.md)。

| 操作 | 预期结果 |
|---|---|
| 在普通大图、16∶9 竖图左栏、横图、方图和胶片投影信息区长按 | 打开时间、地点、机型编辑框，不触发翻页或缩放 |
| 输入中英文和组合表情，粘贴超宽内容，再退格修正 | 超宽替换不生效，只标红对应行。合法输入恢复正常，组合表情保持完整 |
| 修改三项后取消，再编辑并确认 | 取消时原显示保持不变。确认后页面即时刷新，保存的成品使用新文字 |
| 换片再返回，退出重进，留空和恢复原值 | 其他照片不受影响。留空可隐藏，恢复后确认回到原值 |
| 缩放后保存 3000 × 4000 竖图、横图、宽幅和带方向标记的照片 | 完整照片方向正确。16∶9 双列竖图成品为 3000 × 5333。无工具栏、进度环或水印 |
| 保存一亿像素级照片，重复点击，取消后重试 | 保存中有进度和取消入口。取消后无多余成品，重新保存成功仅增加一张，原片哈希和 EXIF 不变 |
| 以已校验证书的正式包覆盖原版 | 系统提示更新同一应用。保留原图集、排序及访问状态。若提示冲突，停止安装并查签名，保留旧版和数据 |

## 历史验收 · 2026-12-24 · Android 0.7.3 / 93

用户已在 PYU110 验收升号前的体验。下表供后续回归使用。HDR 检查使用系统能识别增益图的照片与普通照片各一张，优先挑选灯具、窗光、金属反光等高光明显的场景。

| 操作 | 预期表现 |
|---|---|
| 图集列表轻推，标题仍部分可见 | 离开顶部即隐藏状态栏。只改变滑动方向不会让它出现 |
| 从列表中段打开大图，单击中间唤出工具栏 | 工具栏独立浮现。系统时间、电量图标不出现，照片和参数位置稳定 |
| 通过页面返回键或系统返回手势退回中段 | 状态栏持续隐藏。滚动到顶部后恢复 |
| 从顶部打开大图，连续快切到原先屏幕之外的照片再返回 | 列表先定位到最后查看的照片。按实际落点显示或隐藏状态栏，过程中不闪现 |
| 交替查看 HDR、普通照片，拖动一半再反向 | 高光跟随位置平滑变化。连续两张 HDR 之间不插入普通亮度画面 |
| 放大照片，再回到列表 | 原图分块与底图亮度衔接，退出时高光淡出，缩略图无额外提亮 |
| 胶片开灯，选中 HDR 照片再放大 | 增强只作用于上方照片。看片台、幕布光晕和 EXIF 沿用原有呈现 |

具体测量和机型范围见[本版验证记录](docs/RELEASE_VALIDATION_2026-12-24.md)。

## 历史验收 · 2026-11-05 · Android 0.7.1/91

用户已确认原图高清、快速回看与胶片投影体验通过，0.7.1/91为该实现的纯升号发布。普通大图/胶片共享高清底图与原图区域，左右各5预取；投影保留跟手分页、边缘快切、独立上滑与1–5倍缩放。幕布静态栅格缓存降低绘制开销；胶片首页旧实现回退、字体/纸纹/固定间距、灯光与精确文案保持。/90真机及清理证据见[高清验证](docs/ANDROID_ORIGINAL_DETAIL_VALIDATION_2026-11-05.md)，/91构建和远端状态见[发布记录](docs/RELEASE_VALIDATION_2026-11-05.md)。下方为历史阶段。

## 当前胶片首页与刷新 · 2026-11-02 · Android 0.7.0/90

- 首页：每图集按拍摄时间倒序取最新四张，通栏120胶片；不足四张留空，不重复填图。旧首页完整保留在开关后。
- 文字与纸栏：原始纸纹贴图、Averia Serif Libre英文与思源宋体中文；图集名黑色，小字#606060。所有首页的数量文案为Stories Behind xx Photographs，字体各自跟随对应图集英文名称。
- 诺贝尔固定校准：首卷上沿653px，与明信片/票根一致；纸栏122px；两段间距165/166px，第三卷纸栏底边2412px。不按屏幕高度均分；不承诺其他手机相同比例。
- 整卷按压与明信片/票根共用punctumPressable，缩至0.985、下移4dp、透明度0.96，松开进入、拖开取消。
- 刷新：旧完整列表缓存不得回写覆盖新首页；内容不一致先重扫。新照片预览切换高清时保留已显示画面，成功后替换；状态按照片身份/文件修订隔离。
- 投影空幕布精确文案：**观止，岂止于观**，无末尾句号。图集内/77已确认灯光曲线和投影交互保持。

Bodoni与凹印是已撤下的试验，资源/代码仅作回退。诺贝尔有相应截图与日志验证；用户PMA110已装/90，安装启动正常，未把其安装核对视作所有视觉用例验收。iOS未移植本轮内容。详见[本轮发布](docs/RELEASE_VALIDATION_2026-11-02.md)和[最新交接](SESSION_HANDOFF_2026-11-02.md)。

## 0.7.0 正式锁版 · 2026-10-30 · Android 0.7.0/77

用户已确认最终开灯与过曝观感，作为重要升级将版本从0.6.0提升至0.7.0。锁定/76的图像和交互实现，仅更新版本号及发布文档。新增完整黑色120正方形胶片、橙色PUNCTUM 800与序号、手动拟物开关、透光过曝与逐渐回落、暗部层次保留，以及沉浸布局、顶部菜单与缩略图边缘修整。

GitHub `main` 已完成源码与文档上传，源码提交 `89831a0`，211文件完整树逐项核对一致。锁版标签 `android-v0.7.0`；诺贝尔PJW110已保留数据升级0.7.0/77并核对安装包哈希。发布核验文档补充提交位于源码提交之后。

正式APK：`APK/Punctum-0.7.0-release.apk`。最新交接入口为 [2026-10-30交接](SESSION_HANDOFF_2026-10-30.md)，构建、安装与远端核验见 [发布记录](docs/RELEASE_VALIDATION_2026-10-30.md)。用户认可的参数与验收状态以本节及新交接为准；下方/76及更早记录均为历史。iOS保持0.5.10/60，未移植；后续未明确要求Demo时直接修改正式App，不主动维护Demo。

## 当前验收：Android 0.6.0 选片台与投影 · 2026-10-22

Android **0.6.0/61** 正式发布：上次 GitHub 0.5.9/59，开发试用版 0.6.0/60，本次构建号递增。用户已确认最终 1.2 秒投影节奏。iOS 保持 **0.5.10/60**，本轮未改。

反转胶片图集采用幕布与六格横向分页选片台合一；空幕布中央轻显“选择一张胶片，重映一段时光”；点片开片亮起 1.2 秒、左右边缘/横滑直接快切。原比例图片、横图与 EXIF 同 24dp 边距、竖图独立高度、参数常驻与空隙居中、必要时中心最多抬升 18dp。居中名称/时间数量，左返回右更多，切换排序后菜单不收起。下方按住与投影上滑加入待删除，退出图集统一确认，取消恢复；按住保留右上角进度图标，暗色蒙层已撤回。白色底板覆盖至导航区域并避让控件。

正式包 `APK/Punctum-0.6.0-release.apk`；Release、签名、Lint（0 错误/17 条既有警告）和 44 项单测通过。用户换接的新 PMA110 安装与远端上传核验见 [发布记录](docs/RELEASE_VALIDATION_2026-10-22.md)。用户确认与真实系统删除测试分开记录；本轮未删除用户照片。

首页保持旧样式，四张堆叠/黑色片基仅为设计探索，用户已暂缓；旧大图缩放和 Motion Photo 入口未移植至新选片台。完整迭代见 [选片台验证](docs/ANDROID_FILM_REVIEW_VALIDATION_2026-10-22.md)，新接续见 [本轮交接](SESSION_HANDOFF_2026-10-22.md)。以下带日期旧记录中的包、版本、未验收/未上传状态按各自阶段理解。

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

## 最新状态核对 · 2026-10-08（文档维护）

- Android 0.5.9/59 的 5 倍缩放、350ms 整体进出、返回文字同步淡出裁切、去风格及排序右下，用户已在 10 月 6 日明确全部确认。下方此前“手感/位置待确认”为历史状态；后续首页标题字号跟进未重新打包安装。
- iOS 0.5.10/60 已实现同步排序、前台刷新、完整提示与单行标题，以及删除后点击错位修复。10 月 6 日最终 58 项 XCTest 全通过、0 跳过；原 iPhone 图库的同步和随机删图错位仍待用户复核，不能把模拟器通过视作用户验收。
- 今天读取 Android 真实照片列表与 iOS 原生色块列表截图；Android 可用于现状视觉观察，iOS 色块只能支持部分布局判断。当前双端头部差异在交接中逐项列明。
- 本轮核对本地源码差异、版本、远端 ref、文件可用性与既有结果，没有重跑应用测试或设备交互。Android APK 哈希不变；iOS/IPA 当前无 IPA；不改源码/版本、不打包、不上传。

下一步为独立的图集内照片列表视觉评估，先提方案再实施。详见 [最新交接](SESSION_HANDOFF_2026-10-08.md) 与 [prompt](docs/GALLERY_VISUAL_REVIEW_PROMPT_2026-10-08.md)。

## 最新本地状态 · 2026-10-06

最新 APK 为 `Punctum-0.5.9-sort-only-header.apk`，已核对设备安装一致。安卓 5 倍缩放、整体返回的同步淡出/裁切、去风格/排序下移生效。初版整体返回虽然经过录屏检查，但用户后来明确指出白字露到列表，不能继续算作视觉验收通过；修正后的开发逐帧证据与最新位置截图通过，实际手感仍待用户明确确认。

检查按阶段区分：28 项完整单测在整体返回阶段；最终淡出/裁切为 Release/Lint + 逐帧/快速返回；最新词条移动为 Release + 截图/安装包核对。本次仅整理文档，没有重新测试。iOS 本轮无源码修改，47 项是此前验证，真机边界保留。详见 [验证汇总](docs/ANDROID_LOCAL_FOLLOWUP_VALIDATION_2026-10-06.md)和[总交接](SESSION_HANDOFF_2026-10-06.md)。下方为历史记录。

## 2026-10-05 · Android 0.5.9 发布验收

用户确认最终 350ms 图片与文字整体展开“状态稳定”；此前反馈的底部闪动、文字延后出现与页内飞图不再作为待确认方案。排序逻辑及词条布局已按用户反馈收敛，正式收录 0.5.9/59。28 项 Release 单测、Release、Lint 与签名检查通过，原始手机录屏仅保留忽略目录。正式包尚未覆盖安装（构建时设备断开）；前版同代码试用包的设备核验与用户验收保留。iOS 排序既有 47 项 XCTest 与 Release 通过，开屏 IPA 完整性复核通过，真机边界未扩大。详见 [发布验证](docs/RELEASE_VALIDATION_2026-10-05.md)。

## Android 大图与拍摄时间 · 2026-10-05

- 去编号版式已撤回；当前保留 No.xx 和原时间地点排版。
- PMA110 上 Phocus 500 张、DJI Album 255 张应用时间与原始 EXIF 全部相符，倒序列表无逆序。
- 大图真实抽查：哈苏问题照片从 14:17 改回 14:02，DJI 从 08:58 改回 08:43；最新照片与列表首屏顺序一致。
- 23 项单测、Release、Lint、APK 签名通过；当前包与手机内 APK 哈希一致。证据边界见 [核验摘要](docs/ANDROID_CAPTURE_TIME_VALIDATION_2026-10-05.md)。
- iOS 本轮无新增验收，继续遵循总交接中的待验收项。

## 2026-09-25 · 双端本地验证与用户反馈

- iOS：冷启动首页、封面恢复、图集进入和大图返回定位均已进入 0.5.9/59 源码。用户已确认新版本冷启动首页可自由滑动；封面、图集进入和返回定位仍缺少最新包的 iPhone 真机复测。大图返回定位的既有 43 项 XCTest、Release、IPA 完整性与版本核对通过。
- Android：修复系统相册修改拍摄时间后图集排序在新旧缓存间反复跳动。19 项单测、Release、Lint、APK 签名通过；用户远程安装最新 APK 后反馈目前状态不错。本机没有连接安卓手机，无法取得原图集的日志和长期连续刷新数据。
- 最新本地包分别为 `iOS/IPA/Punctum-0.5.9-return-center-unsigned.ipa` 与 `APK/Punctum-0.5.8-sort-stability.apk`。APK 已另行上传用户 Google Drive；安装包及私有设备素材不进 GitHub。

## 当前发布与接续 · 2026-09-20

- **iOS 0.5.9 / 59**：新增大图对比模式，支持系统单选、横竖布局、独立/联动缩放及删除返回；同时包含1–5倍保留缩放、批量删除性能和连续翻页续载修复。
- **Android 0.5.8 / 58**：包含按进入时可见范围判断的返回定位、返回闪动修复、缓存合并写入、按实际尺寸解码、逐张高清发布及异常预览比例修复。首次进入图集支持可取消加载，超过500ms才显示居中小卡片，完成即关闭。
- 安卓最新本地包：`APK/Punctum-0.5.8-delayed-loading.apk`，已覆盖安装PMX110；iOS本地包：`iOS/IPA/Punctum-0.5.9-unsigned.ipa`。
- 当前实现与待验收项见本节及 `SESSION_HANDOFF_2026-09-20.md`。下方旧日期内容为历史记录，旧“最新包”“未提交上传”及版本号均按当时范围理解。
- 发布源码、资源、测试、构建配置与文档到GitHub；安装包、签名凭据和含用户照片/URI的原始录屏与设备日志仅留本机。公开验证摘要见 `docs/RELEASE_VALIDATION_2026-09-20.md`。


## 当前接续状态 · 2026-09-20

新对话先读 [本轮交接](SESSION_HANDOFF_2026-09-20.md)。两端仍为0.5.8/58，本轮增量未提交上传。

- Android最新包：`APK/Punctum-0.5.8-return-flash-fix.apk`，已覆盖安装PMX110。用户确认返回定位逻辑正确；随后的一帧闪动已调整显示顺序，尚待用户复测。6项位置回归通过。
- iOS最新包：`iOS/IPA/Punctum-0.5.8-pagination-fix-unsigned.ipa`，含保留缩放、对比模式、批删卡顿和连续翻页修复；41项回归通过，剩余真机验收见交接。
- 构建证据归档：`docs/verification/2026-09-20/`。以下旧日期章节保留历史，其“最新包”和验收结论以当时范围为准。


## 当前验收结论 · 2026-09-16

用户先确认 iOS 原生快照删除“确实流畅了很多”，在收缩时长从 400ms 改为 280ms 后明确确认“可以了这个状态”，并授权同步近期源码和文档至 GitHub。因此 **原生快照删除流畅度及 280ms 节奏已获真机确认**。Android 照片缩放、双指平移与回弹此前已确认。两端保持 0.5.8 / 58。

以下各节保留当时的试验、待验证状态和证据；早期“280ms 待确认”已经被本结论取代。当前实现和安装包入口见 [PUNCTUM_HANDOFF.md](PUNCTUM_HANDOFF.md)。本次删除确认不扩写为首页、后台恢复、所有组合手势或量化帧率均已验收。


## Evidence

- Source of truth: the retained `LegacyReversalFilmCard` implementation.
- Final implementation screenshot: `/tmp/punctum_reversal_legacy_restored.png`.
- Implementation dimensions: `1440 x 3168`; native Android viewport `360 x 792dp` at density `4.0` (`640dpi`).
- State: Android home, reversal-film style, first six galleries in a two-column grid after a fresh app launch.

## Visual verification

- The original warm gray paper texture is restored.
- The original gallery-title typography, size and position are restored.
- The original 3:2 cover opening and four dark inner edges are restored.
- The original date and `SLIDE · DIAPOSITIVE` footer are restored.
- All Kodak-inspired colored bars, processing marks and custom Punctum badges are hidden.
- The experimental implementations remain in source and are disabled by `KodakInspiredReversalFilmEnabled = false` for a possible future revisit.

## Interaction and behavior checks

- Tapping the first card opens `徕卡影像` with its metadata and thumbnails intact.
- Android back returns to the home grid normally.
- Release build and Release Lint pass.
- The release APK is installed on OPPO PMA110.

final result: passed

---

# Design QA: home label and added-album state

## Evidence

- Home screenshot: `/tmp/punctum_studium_aligned.png`.
- Album picker screenshot: `/tmp/punctum_album_picker_added.png`.
- Device viewport: `1440 x 3168` on OPPO PMA110.

## Verification

- The home eyebrow reads `- PUNCTUM · STUDIUM -`; its `48dp` centering container matches both action buttons, with a `1dp` optical compensation for the font's visible glyph center.
- Albums already present in Punctum render with a checked checkbox, muted row treatment and the exact status text `已添加`.
- The accessibility tree reports each existing-album row as `enabled=false`.
- Tapping an existing-album row leaves the selection unchanged and the confirm action disabled when no new album is selected.
- The shared home header top inset is increased from `16dp` to `22dp`; postcard, ticket and reversal-film modes inherit the same `6dp` downward shift without changing their internal card geometry.
- Device screenshots for the three modes are `/tmp/punctum_home_weight_1.png`, `/tmp/punctum_home_weight_2.png` and `/tmp/punctum_home_weight_3.png`.
- Release build, Release Lint and APK installation pass.

final result: passed

---

# iOS Android alignment — 2026-09-15

## Scope and baseline

- Android reference: local `3b714ba`, file tree equivalent to remote `b1d0ba5` (verified before editing).
- iOS updated from 0.5.5 / 55 to 0.5.7 / 57. Android source is unchanged.
- Full implementation notes: `changelog/ios.md`, 2026-09-15 section.
- The abandoned modified-time sorting toggle remains absent.

## Verified evidence

- Final Debug simulator test run: `/tmp/punctum-ios-verified-tests.log`; **TEST SUCCEEDED**, 10 tests, 0 failures.
- Final Release iphoneos build: `/tmp/punctum-ios-verified-release.log`; **BUILD SUCCEEDED**.
- Tests cover EXIF timezone/invalid values plus existing deletion tombstone and formatting rules; they do not establish end-to-end deletion UI correctness.
- Final IPA ZIP integrity and Info.plist verified: 0.5.7 / 57, `com.chessyyq.punctum`.
- IPA: `iOS/IPA/Punctum-0.5.7-unsigned.ipa`.
- SHA256: `20b5f64c9f662f94d405bf37721b730577391b0ffc1a37ed0958bc0d61bce859`.
- Simulator: Punctum iPhone 14 Pro, iOS 18.2, `FAE0B8A7-B631-4AEA-AE84-133224A0A1E2`.
- Visible UI checked: all three home styles; new header label and subtitle; postcard spacing; ticket text; reorder sheet with fixed add action; moving a gallery via accessibility actions, dismissing and reopening with the changed order intact; original order restored afterwards.
- Gallery open, thumbnails, detail metadata and right-edge next-photo action checked on the simulator.
- Final build also checked for sort-sheet → album-picker presentation, selected/locked existing albums and exact `已添加` copy; cancellation returned home. Original reversal-film style restored.

## Motion review (animate / review-animations)

| Before | After | Why |
|---|---|---|
| Delayed navigation after button rebound | Release dispatches action immediately; rebound runs independently | Removes avoidable response delay |
| A canceled style transition could leave cards transparent | Retargeting back to the active style explicitly restores opacity | Rapid repeated switching remains interruptible |
| Removing detail as exit begins | Keep detail mounted for 140ms and disable underlying hit testing | Makes the exit visible without click-through |
| Capture index can change while paging | Pin the active gallery's asset order for the detail session | Preserve pagination identity during background refresh |

Source-level motion verdict: **Approve** for the implemented fade/transform timings and cancellation handling. Home and press transforms honor reduced motion; native interactive movement uses UIKit behavior. Native drag feel is not claimed as visually accepted from source review alone.

## Outstanding device checks and limits

- Manual long-press movement, both directions of edge auto-scroll, interrupted drag, Live Photo audio/video, deletion confirmation/cancellation and large-library frame/memory behavior still require iPhone verification.
- The computer-use drag attempt did not establish a successful long-press reorder or swipe-delete; only the explicitly described accessibility movement and click paths were verified.
- Physical iPhone 14 Pro is paired, with AltStore-installed `com.chessyyq.punctum.YJTQFDXG3N`, 0.5.5 / 55. It was not replaced.
- Native signed build is blocked by missing provisioning profile for `com.chessyyq.punctum`. Deliver the unsigned IPA through the user's existing AltStore identity for an in-place update.
- EXIF indexing only reads locally available originals; cloud-only assets use Photos dates until their originals are local. First indexing cost scales with library size and was not benchmarked on a large physical library.
- An intermediate overlapping build hit an Xcode build-database lock; the final test run was rerun serially and passed.

Result: implementation and build verification complete; physical-device acceptance pending.

## Follow-up: gallery entry gate fix

User reports that a three-photo gallery opens, while a larger gallery remains at “正在准备图集”. Source confirms entry awaited both a complete EXIF index and two unbounded high-quality image requests. Entry now loads the first page without awaiting either; image rendering and time indexing continue independently. The gallery visit pins its order across detail navigation and pagination; returning home releases that snapshot.

- Version remains 0.5.7 / 57; replacement: `iOS/IPA/Punctum-0.5.7-gallery-entry-fix-unsigned.ipa`.
- `/tmp/punctum-gallery-entry-tests.log`: 10 tests, 0 failures, TEST SUCCEEDED.
- `/tmp/punctum-gallery-entry-release.log`: BUILD SUCCEEDED.
- IPA ZIP and version verified.
- Simulator launched with `-openFirstGallery`: Recents (33 photos) and image grid visible; preparation overlay absent. This small simulator library does not establish real-device large-library performance.
- User to install via existing AltStore identity and retest the affected physical-device gallery.

## Follow-up: isolate the swipe-delete card

User reports horizontal paging inside the lifted deletion card. The transformed view was the entire TabView, and its ancestor scroll lock did not reliably cover the internal pager. The moving layer now contains one fixed, noninteractive DetailPage; its photo identity, display number and prepared metadata are captured when vertical intent begins. The real pager is hidden, rejects selection changes and is rebuilt before revealing the unchanged selection after cancellation. Confirmation queues the captured photo identity. Finishing blocks repeated deletion gestures until cleanup completes.

- Motion source review (`animate` / `review-animations`): existing 200ms confirmation and cancellation spring retained; transforms only affect the single-photo card. Card has no paging catcher, scrolling, live playback or hit testing. No additional decorative motion.
- `/tmp/punctum-delete-card-tests.log`: TEST SUCCEEDED, 10 tests, 0 failures. These existing unit tests do not exercise physical swipe gestures.
- `/tmp/punctum-delete-card-release.log`: BUILD SUCCEEDED.
- Delivery: `iOS/IPA/Punctum-0.5.7-delete-card-fix-unsigned.ipa`, version 0.5.7 / 57, includes the gallery-entry fix.
- Device acceptance pending: move horizontally during an upward drag; cancel then page normally; commit repeatedly; delete the final photo; check Live Photo behavior outside deletion. No successful physical-device gesture validation or installation is claimed for this build.

## Follow-up: swipe-delete rendering cost

The user reports a dropped-frame feel after the single-card fix. Source review found gesture-start page creation, per-progress reconstruction of the pager's photo collection, and a changing full-page blur shadow. These are performance risks; no device frame-time trace was captured.

### Motion review (animate / review-animations)

| Before | After | Why |
| --- | --- | --- |
| Create the single-photo page when dragging starts | Keep one current-photo card mounted invisibly before dragging | Avoid initial page construction and image-loader startup at gesture onset |
| Inline pager and photo subtrees depend on every parent progress update | Equatable boundaries around the pager, current card and replacement page | Stable inputs skip subtree updates; selection, lock, metadata and geometry changes still propagate |
| Animate full-page shadow blur and slight rotation | Remove both; retain scale and upward translation | Reduce offscreen rendering and visual motion complexity |
| Reduced motion still scales and springs back | Disable scaling and cancel spring, reduce direct drag distance | Gentler feedback for the accessibility preference |

Source review: **Approve** for the scoped simplification. Existing confirmation duration (200ms), gesture threshold, frozen deletion target and hidden pager safeguards are retained. The existing cancel cleanup rebuild remains covered by the stationary card. No motion timing is claimed to establish a measured frame-rate improvement.

Device checks pending: gesture onset on portrait / landscape / Live Photo, slow reversal, cancellation, repeated deletion, last-photo deletion, horizontal movement during lift, and normal paging after cancellation. Check both warm and newly loaded photos. The invisible current card adds one resident photo view; large-library memory behavior still requires physical-device observation.

Verification: final Debug simulator test run `/tmp/punctum-swipe-performance-tests.log` passed (10 tests, 0 failures); serial Release build `/tmp/punctum-swipe-performance-release.log` passed. Existing unit tests cover data/formatting behavior, not gesture frame rate. Version remains 0.5.7 / 57. Android is unchanged. Delivery uses the existing AltStore installation route; no physical-device install or frame-rate measurement is claimed.

## Follow-up: temporary photo-only pinch zoom

User requests lifting/enlarging the image layer with two fingers and springing back on release, while the metadata black area remains stationary. Added a UIPinchGestureRecognizer to the existing image input catcher. Both initial touch points must lie in the photo. A local DetailPage scale (1–3) and initial pinch anchor only transform DetailPhotoFrame's image stack, before its surrounding padding; metadata layout is unchanged. The photo is drawn above metadata while expanded. Static deletion cards have no pinch catcher.

### Motion review (animate / review-animations)

| Before | After | Why |
| --- | --- | --- |
| No temporary magnification | Finger-driven photo-only scale around the initial two-finger center | Provides intentional visual inspection feedback without shifting metadata |
| Paging / deletion / Live Photo can contend for input | Pinch locks selection and deletion, stops playback, suspends ancestor pans and restores them on end/cancel | Avoid accidental page navigation or deletion while inspecting an image |
| A new pinch can arrive during return animation | Cancel the pending unlock and retarget the local scale | Prevent an old callback from unlocking the current gesture |
| Automatic elastic return for all users | Existing 0.30 response / 0.88 damping spring; reduced motion uses 160ms ease-out | Reuse established motion; provide a no-bounce accessibility variant |

Source review: **Approve**. Scale is local to the photo page, with no frame-size or metadata-layout animation. Reuses existing image resources and existing spring values. This is source-level approval; two-finger feel, pinch-from-Live-hold, cancellation, backgrounding, portrait/landscape photos, reduced motion, and paging/deletion immediately after release need physical-device verification. Existing unit tests do not exercise multi-touch input. No physical-device install is claimed.

Final verification: `/tmp/punctum-pinch-tests.log` reports TEST SUCCEEDED (10 tests, 0 failures); `/tmp/punctum-pinch-release.log` reports BUILD SUCCEEDED. Delivered as `iOS/IPA/Punctum-0.5.7-photo-pinch-unsigned.ipa`, retaining version 0.5.7 / 57 and prior gallery-entry / single-card / swipe-performance changes. Android remains unchanged.

## Follow-up: horizontal detail paging performance

User reports visible stutter during horizontal swipes. Source inspection found duplicate full-frame requests across paging/deletion copies, image decoding directly in the Photos callback without an explicit background queue, metadata and Live Photo work for unselected pages, and nine-photo EXIF fan-out per selection. No physical frame-time capture is available.

Changes: coalesce full-frame requests by asset/size with independent cancellation subscribers; decode full-frame images on one background queue; drop stale deliveries; retain only current and adjacent full DetailPages with stable tags for all others; defer selected-page Live Photo and metadata work by 180ms, reduce metadata neighborhood to three and publish one batch. Empty PHLivePhotoViews are omitted and cancelled Live Photo tasks cannot update a page. Existing still-photo resolution (2200px), aspect handling, EXIF orientation, pinch and deletion motion remain.

### Motion/performance review (review-animations)

| Before | After | Why |
| --- | --- | --- |
| Duplicate original-data requests and decodes for one photo | One request/decode shared by active consumers | Reduce CPU, memory and original-file access during paging |
| Decode inside an unspecified Photos callback context | Explicit serial background decoding and main-thread publication | Keep synchronous ImageIO work away from UI updates |
| Complete page resources for distant pages | Current/previous/next full pages only, stable lightweight tags elsewhere | Bound expensive page count without changing gallery order |
| Unselected pages load Live Photo and metadata; nine-photo metadata fan-out | Selected-page resources after 180ms, three-photo metadata prefetch and batched publication | Reduce work during rapid repeated swipes |

Source review: **Approve** for the bounded work and unchanged gesture animation. New decoder regression tests cover landscape proportions and both colored edges, EXIF rotation and corrupt data. Real-device frame rate, rapid repeated paging in both directions, cold/iCloud photos, watermarked images, Live Photo, pinch return and swipe deletion remain pending. Do not equate compilation or simulator tests with physical paging smoothness.

Final verification: `/tmp/punctum-paging-tests.log` reports TEST SUCCEEDED, 13 tests / 0 failures; `/tmp/punctum-paging-release.log` reports BUILD SUCCEEDED. The corrupt-image test intentionally exercises ImageIO's failure path. Xcode project regeneration changed only the four references needed for `FullFrameImageDecoderTests.swift`. Delivery: `iOS/IPA/Punctum-0.5.7-paging-performance-unsigned.ipa`, version 0.5.7 / 57. Existing local work is retained, Android untouched, no Git commit or upload.

## Regression fix: horizontal swipes rebound

User reports the paging-performance IPA cannot finish horizontal swipes. Reverted the conditional Group/placeholder page structure in DetailPager to the exact direct DetailPage-plus-tag structure from before the paging optimization. All page identities now remain structurally fixed across index changes. The earlier three-full-page optimization is withdrawn; shared image requests, background decoding and delayed metadata/Live Photo work remain.

Actual simulator gesture verification on the rebuilt app (iPhone 14 Pro / iOS 18.2, Recents 33 photos): CUA horizontal drags produced No.1 → No.2 → No.3 → No.2 → No.1, with each completed page number verified from the accessibility tree. No edge-tap substitution was used. This validates completion in both directions, not physical-device frame rate.

13 unit tests passed in `/tmp/punctum-paging-rebound-tests.log`. Release log: `/tmp/punctum-paging-rebound-release.log`. Version remains 0.5.7 / 57; replacement IPA: `iOS/IPA/Punctum-0.5.7-paging-rebound-fix-unsigned.ipa`. Android and existing uncommitted work retained; no commit or upload.

## Fix: portrait image top clipped in detail

The detail scroll content applied `-safeAreaTop` to the entire stack while portrait images had no compensating top padding. Removed the parent negative inset, positioned portraits below the top safe area and constrained exceptionally tall portraits to available viewport height while preserving aspect ratio. Landscape positioning keeps the previous net offset. Actual image bounds continue to drive pinch anchoring and the Live Photo badge. Metadata remains below the image.

Added three layout regression tests: normal portrait safe-area placement, tall-photo full-frame aspect fit, and unchanged landscape position. Final Debug test run `/tmp/punctum-portrait-tests.log` passed 16 tests with zero failures.

Simulator visual check (iPhone 14 Pro / iOS 18.2): imported a synthetic 600x1600 test image with red TOP and blue BOTTOM strips; both strips and text are fully visible in initial detail display below the top cutout. Horizontal drag to the next landscape photo preserved its established position; reverse drag returned to the portrait (No.1 → No.2 → No.1). This verifies the synthetic image and navigation, not every user photo. Test fixture remains in simulator Recents only.

Release log: `/tmp/punctum-portrait-release.log`. Delivery: `iOS/IPA/Punctum-0.5.7-portrait-fit-unsigned.ipa`, version 0.5.7 / 57. No physical installation, commit or upload is claimed.

## Follow-up: portrait must meet the top screen edge

User clarifies the added portrait safe-area gap is unwanted. Portrait topPadding is now exactly zero; the removed parent negative inset stays removed. Thus the image begins at the screen edge without being shifted above it. Native camera cutout coverage is accepted by the user's edge-to-edge layout request. Tall-image aspect-fit and landscape layout remain unchanged. Updated the portrait layout regression test to require zero top padding even with a 59pt safe area.

Package: `iOS/IPA/Punctum-0.5.7-portrait-edge-unsigned.ipa`, version 0.5.7 / 57. This supersedes the preceding safe-area placement decision.

Verified rebuilt simulator with the same 600x1600 fixture: red image area now reaches the physical top screen boundary, with no added safe-area gap; blue bottom strip remains visible. The native camera cutout overlays the image as expected for edge-to-edge content. Final tests: 16 passed / 0 failures in `/tmp/punctum-portrait-edge-tests.log`; Release log `/tmp/punctum-portrait-edge-release.log`.

# iOS 0.5.8 release and Android photo pinch — 2026-09-15

## Audit and scope

Reviewed the previous handoff dated 2026-09-09, its historical baseline `4a4cc01 / f7cab89`, subsequent Android release commit `3b714ba`, all current iOS changes and the intervening QA records. Fresh fetch reports `origin/main=b1d0ba5`; `git diff origin/main HEAD` is empty. Current uncommitted changes are retained and are not on GitHub.

- iOS alone advances from 0.5.7 / 57 to **0.5.8 / 58** in project.yml and the generated project. The new top changelog section describes final behavior, including the rejected paging placeholders and rejected portrait safe-area gap. README, root handoff summary and the external PUNCTUM_HANDOFF.md have been updated; the former handoff is archived next to it.
- Android stays **0.5.7 / 57**. Only Android production source changed: `ui/DetailScreen.kt`. No Android layout, version, resources, repository or other screen is edited.

## Android motion review (animate / review-animations)

| Before | After | Why |
| --- | --- | --- |
| Photos cannot be temporarily enlarged | Two fingers within the photo scale its graphics layer 1–3x around their initial center | Inspect photo detail without moving the metadata layout |
| Existing single-finger actions can receive multi-touch movement | Initial-pass pinch claims multi-touch; pager, delete and Live Photo paths defer for that gesture | Avoid accidental navigation, deletion or playback |
| Release needs a stable original view | Reuse dampingRatio 0.82 / stiffness 700 spring; cancel old return on a new pinch | Keep an interruptible return consistent with Android motion |
| System animations disabled | Restore immediately after direct manipulation | Respect the user's system animation preference |

Source-level verdict: **Approve**. Per-frame scale uses primitive float state read in graphicsLayer; no size/metadata-layout animation or additional image request. Existing deletion and move-transition copies leave pinch disabled. `PHOTO_PINCH_ENABLED` provides one rollback switch. Device multi-touch feel and the full combination with paging, live playback and deletion remain user acceptance checks.

## Verification

- Android Release + Release Lint: `/tmp/punctum-android-pinch-build.log`; no Lint errors. Report: `app/build/reports/lint-results-release.html`. Existing non-error diagnostics remain outside this feature's scope.
- OPPO PMX110, serial `3B167100EXP00000`: `adb install -r` succeeded, package `com.punctum.gallery` reports 0.5.7 / 57. MainActivity started, screenshot `/tmp/punctum-android-pinch-installed.png` shows original galleries and counts. No uninstall or data clearing. Installation/startup do not prove multi-touch feel.
- iOS final tests `/tmp/punctum-ios-058-tests.log`: 16 tests, 0 failures; Release `/tmp/punctum-ios-058-release.log`: BUILD SUCCEEDED.
- `iOS/IPA/Punctum-0.5.8-unsigned.ipa`: ZIP integrity and Info.plist version verified; SHA256 `21ed0a5c2700acfbef658bda2058d271112095b3b7db2b02cc430d7fdf0a4ca1`. User to install using the existing AltStore identity.
- Android artifact: `APK/Punctum-0.5.7-photo-pinch-release.apk`. All previous source and rollback switches retained; no Git commit or upload.

Final Android rebuild after replacing boxed per-frame scale state with primitive float state: Release + Lint passed (0 errors, 17 warnings, 8 informational diagnostics). Final APK SHA256 `5f9cda82351a66f5de4d2962cd70fdbd9cdbe2495a4c0287bc4bb77179b8e262`; final package was again installed with `-r` successfully and launched. Android version remains 0.5.7 / 57.

## Android follow-up: two-finger pan while magnified

User requests moving the raised photo horizontally and vertically while both fingers remain down. Scoped to the current Android implementation; iOS source/version unchanged. Added x/y graphics-layer translation driven by the two-finger centroid. Combined zoom/pan updates preserve the point beneath the fingers, including the clamped zoom range. Re-anchoring an interrupted return compensates the existing translation instead of changing the visible image position.

| Before | After | Why |
| --- | --- | --- |
| Two fingers only change photo scale | Two fingers also move the magnified image in both axes | Inspect different photo regions without moving metadata |
| Scale-only return | One spring progress restores scale and both translations together | Avoid separate return timings or a residual offset |
| New pinch can change the transform anchor | Compensate translation on anchor change | Preserve position while interrupting the return |

Motion source review (`animate` / `review-animations`): **Approve**. Only transform properties change; retained existing spring, gesture locks, reduced-motion behavior and rollback switch. 10,000 randomized geometry checks passed the combined zoom/pan focal-point invariant; this checks math, not device multi-touch feel.

Release + Lint passed: `/tmp/punctum-android-pinch-pan-build.log`. Artifact: `APK/Punctum-0.5.7-pinch-pan-release.apk`. Android stays 0.5.7 / 57. Multi-touch feel and return need user verification on the connected PMX110.

Final install evidence: `adb install -r` returned Success on PMX110 `3B167100EXP00000`; MainActivity launched and package version verified as 0.5.7 / 57. Data retained. APK SHA256 `f2b819cc46e8688deca3a30506eaa321300e198280d2c0d50788f9752eec15eb`. No Git commit or upload.

# Android 0.5.8 and iOS pinch-pan completion — 2026-09-15

User explicitly confirms the Android combined zoom/pan/return experience and requests the next patch version. Android is advanced from 0.5.7 / 57 to **0.5.8 / 58**, with the already-accepted gesture code unchanged this turn. Changelog, root current-state summary, README and handoff now distinguish accepted Android behavior from pending iOS feel acceptance.

Android Release and Lint succeeded: `/tmp/punctum-android-058-build.log`. Final APK `APK/Punctum-0.5.8-release.apk`, SHA256 `da9f586920c28cf8e2eac85a8a13089353525091e7384719bac2da60e2fb5ea8`. Covered existing PMX110 installation using `-r`, returned Success, launched MainActivity and verified versionName 0.5.8 / versionCode 58. No uninstall or data clearing.

## iOS motion review (animate / review-animations)

| Before | After | Why |
| --- | --- | --- |
| Pinch scale follows fingers but their center movement is ignored | Pinch recognizer sends centroid displacement from gesture start; only photo layer offsets | Match Android's accepted two-finger movement while leaving metadata fixed |
| Return resets scale alone | Same animation transaction resets scale and x/y displacement | Restore original size and position together |
| Photo can leave the screen during a gesture | Cancellation and page cleanup reset displacement as well as scale | Avoid persisting offsets into another photo |

Source review: **Approve** for the scoped extension. Reuses existing spring/reduced-motion return and paging/deletion/Live Photo locks. Offset is a visual transform after photo scale and before layout padding; portrait top alignment and metadata placement are unchanged. iOS stays **0.5.8 / 58**. Actual two-finger feel remains pending user verification through AltStore; no iPhone installation is claimed.

Latest iOS artifact: `iOS/IPA/Punctum-0.5.8-pinch-pan-unsigned.ipa`. Earlier 0.5.8 IPA without the filename suffix predates iOS panning.

Final iOS verification: `/tmp/punctum-ios-pinch-pan-tests.log` reports TEST SUCCEEDED (16 tests, 0 failures), and `/tmp/punctum-ios-pinch-pan-release.log` reports BUILD SUCCEEDED. These existing tests cover model/decoder/layout regressions, not multi-touch feel. Version configuration remains 0.5.8 / 58. No Git commit or upload.


## iOS 0.5.8 interaction fixes — 2026-09-16

- Scope: invitation-card drag/tap arbitration, foreground refresh/index reuse and interrupted-gesture cleanup, gallery-management sheet scrolling. Android files not edited in this round.
- Release build passed: `/tmp/punctum-ios-interaction-release.log`.
- Debug application and XCTest target compiled; simulator remained on the system startup spinner and simulator control calls timed out. Test execution was interrupted; do not report the full XCTest suite or UI scenarios as passed.
- Extracted production `PressTravelGate` executed on the host with five passing regression assertions: small jitter, drag-return-to-origin, vertical movement, cancellation, new gesture. XCTest equivalents added in `PressTravelGateTests.swift`.
- IPA archive validated, bundle `com.chessyyq.punctum`, version/build `0.5.8 / 58`: `iOS/IPA/Punctum-0.5.8-interaction-fixes-unsigned.ipa`.
- SHA256: `a2f741ea6c14cab844019eaf93e8291ca1ecfdcea27619041e386a9164fb6731`.
- Physical-device checks pending: repeated left/right invitation-card swipes without album entry; short taps still enter; app-switcher return remains responsive from home/gallery/detail; list scrolls immediately with many galleries; pinch and interrupted delete drag recover correctly. Use the same AltStore identity for an overlay installation.

### review-animations scope review

| Before | After | Why |
| --- | --- | --- |
| Card press could finish after horizontal travel | Window-coordinate travel over 10pt permanently cancels this press | Scroll release cannot become navigation |
| Interrupted pinch could retain suspended ancestor pans | Resigning active finishes pinch and restores recognizers | Gesture ownership must end on lifecycle interruption |
| Sheet expansion preceded list scrolling; fixed 290pt list | Content scrolling prioritized; list fills available height | Direct manipulation reaches lower rows immediately |

Code review: Approve for packaging; no new animation added, existing reduced-motion behavior retained. Device acceptance remains pending, especially foreground responsiveness with a large photo library.


## iOS delete release timing — 2026-09-16

Purpose: spatial continuity for the full-screen card after release. User explicitly requested a slower second phase. Native SwiftUI transform animation and existing `(0.18, 0.74, 0.25, 1)` curve retained; duration extended from 200ms to 400ms. This deliberate, long-distance exit justifies exceeding the usual 300ms budget. First-phase dragging, arming threshold, cancel spring and reduced-motion branch are unchanged.

### review-animations

| Before | After | Why |
| --- | --- | --- |
| Automatic flight covers most of a screen in 200ms | Same path and curve over 400ms | User found release too abrupt; give travel more visible time |
| Photo commit waits a fixed 210ms | Normal-motion wait derives from exit duration + 10ms | Avoid removing the fixed card halfway through its longer animation |

Verdict: Approve scoped timing change for device trial. No new layout animation or image work; existing fixed noninteractive deletion card retained. True device smoothness and preferred pace remain unverified.

- Release build passed: `/tmp/punctum-ios-delete-exit-release.log`.
- `git diff --check` passed. No new tests for this timing-only adjustment.
- IPA: `iOS/IPA/Punctum-0.5.8-delete-exit-unsigned.ipa`; version/build unchanged at `0.5.8 / 58`; packaging verifies bundle metadata and ZIP integrity.
- Previous simulator system-startup failure still limits interactive verification; no claim of device validation. User should compare release at the upper limit and just past the deletion threshold, then repeat consecutive deletions.


## iOS first-stage drag and EXIF — 2026-09-16

| Before | After | Why |
| --- | --- | --- |
| First drag sample applies accumulated translation | Rebase to first recognized upward sample; subsequent updates disable inherited animations | Prevent recognition delay from producing a large initial jump |
| Every access to visiblePhotos filters all photos during body updates | Visible snapshot updates only on source changes or queued deletion | Remove repeated per-frame O(n) filtering |
| Metadata waits for full original Data and entire neighbor batch | Read ImageIO properties from original URL when available; publish each result immediately | Avoid large image copies and slow-neighbor blocking |
| Prefetch task keyed by numeric index | Keyed by current photo ID | Consecutive deletion changes identity even when index stays the same |

review-animations: Approve scoped code changes for device trial. Direct manipulation remains unanimated, existing 400ms release and cancellation spring retained, fixed noninteractive card preserved. Rebased 140pt drag range means the deletion threshold is now relative to the first recognized upward sample. No new animation or loading blocker added.

Release build passed: `/tmp/punctum-ios-drag-metadata-release.log`. `git diff --check` passed. IPA packaging checks archive integrity and version `0.5.8 / 58`. No physical-frame-rate or UI-test pass claimed; previous simulator system-startup failures remain a verification limitation. Test on device with slow initial upward drags, fast upward drags, reversal/cancel, several consecutive deletions at the same index, and a large next image with EXIF. Cloud-only originals may still require download; missing source EXIF is not synthesized.

IPA: `iOS/IPA/Punctum-0.5.8-drag-metadata-unsigned.ipa`. Android unchanged this round; no commit or push.


## iOS native deletion redesign — 2026-09-16

Scope: redesign iOS deletion using the accepted Android motion as reference. Android source remains unchanged. Version remains 0.5.8 / 58.

### review-animations

| Before | After | Why |
| --- | --- | --- |
| Drag updates SwiftUI state and changes a separately rendered page | UIKit captures the visible pager once; per-frame changes touch only the inert snapshot | Keep photo/EXIF/pager rendering outside the direct manipulation loop |
| Drag hits a hard cap then flies a full page offscreen | Android drag resistance (0.14, max progress 1.12), then shrink toward trash | Continuous physical resistance and a clear destination |
| Single exit curve drives the full page | Android quadratic travel and smoothstep shape tracks sampled into Core Animation keyframes | Shape and travel stay continuous from any armed release position |
| Fixed delays govern handoff | Animation completion, then host content layout, then restore | Avoid deleting the visual surface before motion completes |
| Active view could disappear during ownership transfer | Hide only its rendering layer, retain hit-tested hierarchy; restore suspended scroll pans on settle/teardown | Preserve touch sequence and prevent residual interaction locks |

Verdict: Approve scoped implementation for physical-device trial. 400ms is retained at the user's request for this long-distance committed motion. Cancellation uses a 300ms damped return; reduced motion uses a 160ms fade without card travel. No heavyweight shadow or interactive pager inside the moving card. Old SwiftUI path retained behind `nativeDeletionEnabled = false`.

Validation: 21 regression tests including overdrag continuity and release-position continuity; host checks cover 400 monotonic motion samples. Final logs: `/tmp/punctum-ios-native-delete-final-tests.log`, `/tmp/punctum-ios-native-delete-release.log`. Packaging checks bundle version and ZIP integrity.

UI limitation: Simulator launched and displayed correct full-frame content and page numbers. Automated CUA drags only generated touch-down/touch-up in the diagnostic recognizer (dy=0, no touchesMoved). Therefore this round does NOT claim verified dragging, cancelling, deletion, or physical frame-rate. Earlier apparent horizontal page changes may be edge taps. Temporary recognizer logging was removed. Physical checks needed: short drag cancellation, slow/fast upward drag, sequential deletes, horizontal paging, Live Photo hold, two-finger zoom, and app-switcher interruption. Do not mark motion accepted until the user confirms.

Delivery: `iOS/IPA/Punctum-0.5.8-native-delete-unsigned.ipa`. No commit/push.

Native deletion IPA SHA256: `1040b4bd5c1cf5700c9f815548b802eaec7baba027f2e7e85a76e9c1f501c9ca`.


## iOS native deletion 280ms — 2026-09-16

User confirmed the native snapshot version was substantially smoother, but requested a shorter release. Only the active native commit duration changes; legacy fallback remains 400ms.

| Before | After | Why |
| --- | --- | --- |
| Native release 400ms | 280ms | User-requested shorter completion, 30% less time; same path and easing |

review-animations: Approve scoped duration adjustment. Drag resistance, cancellation spring, reduced-motion branch and completion-based handoff are unchanged. Release build passed (`/tmp/punctum-ios-native-delete-280-release.log`); archive integrity and 0.5.8 / 58 metadata verified. `git diff --check` passed. Existing motion tests were not rerun for a duration-only change. 280ms device preference remains pending.

IPA: `iOS/IPA/Punctum-0.5.8-native-delete-280ms-unsigned.ipa`.
SHA256: `d0f3d143d550f7bef6a92fe18b26fe04029a8880b6752f53092f31c3e58d12e8`.


## 2026-09-16 GitHub synchronization audit

Scope: full uncommitted Android 0.5.8 photo gestures and iOS 0.5.8 parity/browsing/interaction/native-deletion changes, new services and regression tests, generated project, version configuration and documentation. User approved the final 280ms iOS deletion state and explicitly requested upload.

- Android Release + Release Lint rechecked successfully: `/tmp/punctum-publish-android.log`.
- iOS latest regression evidence: 21 tests passed (`/tmp/punctum-ios-native-delete-final-tests.log`); final 280ms Release passed (`/tmp/punctum-ios-native-delete-280-release.log`). No code changes during this publishing pass.
- README, iOS README, platform changelogs, changelog guidance, root index and repository handoff updated together. Earlier local handoff retained outside the repository as an archive; current copy synchronized to repository PUNCTUM_HANDOFF.md.
- Prior local/remote baseline trees verified equal (`e174ef2a0ac161bf17721eb713811b8a9c44286f`). Their parallel Git history was reconciled without changing baseline content before collecting this upload.
- APK/IPA and signing material remain excluded. User confirmation is scoped to Android pinch/pan and iOS native deletion feel/280ms timing; it does not imply all earlier reported issues or gesture combinations were independently reaccepted.


## iOS persistent photo zoom — 2026-09-17

Baseline: clean local `4fea135`, 2026-09-16 repository/changelog/README/handoff snapshot. Reviewed current root and iOS README, CHANGELOG, both platform changelogs, maintenance rules, PRD, QA history, synchronized chat handoff and older archived handoffs. Archived return-on-release descriptions remain historical. Only iOS implementation changes; version stays 0.5.8 / 58. No commit or upload.

The photo now retains 1–5x scale and position after release. One/two-finger pan moves the enlarged image in four directions; successive pinches continue from the retained pose. Double tap anywhere on the visible enlarged image or pinch down to 1x restores the original pose. The expanded image bounds are hit-tested; metadata layout stays fixed. Pan bounds keep the image reachable. Zoom locks paging, deletion, metadata scrolling and Live Photo hold/tap until reset. Background, selection change and teardown release state and suspended ancestor recognizers. Existing native deletion remains 280ms.

### review-animations

| Before | After | Why |
| --- | --- | --- |
| Every release springs back | Release retains the exact transform | Preserve the user's inspection position |
| Every pinch starts from 1x | Incremental scale and focal-point compensation | Continue from the current image pose |
| Panning limited to pinch lifetime | One/two-finger pan plus pinch centroid tracking; rebase on touch-count changes | Allow continued inspection and avoid centroid jumps |
| Hit region uses original bounds | Hit region follows the enlarged image | Double tap/pan also work outside the original frame |
| Gesture end restores competing pans | Keep them suspended while zoomed; restore on reset/teardown | Prevent accidental paging/deletion |
| All reset paths animate | Direct manipulation is unanimated; double-tap retains 0.30 response / 0.88 damping spring, reduced motion restores immediately | Preserve spatial feedback without forced release motion |

Source review: **Approve for device trial**. Only image scale/offset change; no metadata layout animation or new per-frame photo request. Old pending reset unlocks are cancelled on renewed manipulation. Physical multi-touch feel and rapid interruption during the double-tap return still require device testing.

Validation:

- Final XCTest: **28 tests, 0 failures**, including 7 new zoom tests. Covers successive pinches, 5x clamp and reversal, focal-point retention, four-direction pan bounds, reset to 1x, retained release/ancestor lock/double-tap reset, pinch-only centroid movement and teardown. Recognizer tests drive callback state; they do not synthesize physical touches.
- Test log: `/tmp/punctum-ios-persistent-zoom-tests.log`; Release: `/tmp/punctum-ios-persistent-zoom-release.log`, **BUILD SUCCEEDED**. Existing unrelated warnings remain.
- Simulator: installed and launched latest Debug on iPhone 14 Pro / iOS 18.2; tall 600x1600 fixture retained top/bottom edges, right-edge tap advanced No.1 to No.2, landscape image and EXIF layout remained correct. Screenshot `/tmp/punctum-ios-persistent-zoom-layout.png`.
- `git diff --check` and IPA ZIP/Info.plist checks passed. Android source/version and native deletion implementation unchanged.
- Paired physical iPhones were unavailable. No physical install or full UI multi-touch pass claimed. User should test release retention, single/two-finger pans, changing touch count, repeated pinch at different centers, 5x reversal, double tap on enlarged parts, pinch to 1x, and paging/deletion/Live Photo after reset.

Delivery: `iOS/IPA/Punctum-0.5.8-persistent-zoom-unsigned.ipa`; use the existing AltStore/AltServer identity for an overlay install.
SHA256: `879454aa71dc3cca8177014db9e8aff6d31ea935c2c55c5d51e0f6e58b47e4ee`.


## iOS comparison — 2026-09-18

Implemented system single-image selection, orientation-based split layout, independent/linked persistent zoom, per-cell confirmed PhotoKit deletion and stable return identity. Resumed the September 17 draft; fixed the RootView callback mistakenly attached to GalleryScreen, included the generated icon, and added the limited-library access path.

| Before | After | Why |
| --- | --- | --- |
| Static comparison transforms | Direct manipulation with persistent 1–5x poses | Keep inspection position after release |
| Immediate tap reset | 0.30s / 0.88 UIKit spring, presentation-layer takeover on interruption | Match existing return motion and avoid restarting from the target pose |
| Separate cell interaction | Optional scale and normalized-offset synchronization | Preserve direction across unlike aspect ratios |
| New controls could vary in feedback | Existing IconPressButtonStyle on application-owned controls | Match current press feedback and reduced-motion handling |

review-animations: source-level Approve for device trial; transform-only image animation, uncluttered clipped cells, existing button style, direct manipulation without implicit animation, reduced motion honored. Real multi-touch feel remains unverified.

35 tests passed, zero failures (`/tmp/punctum-ios-compare-tests.log`), including 7 comparison tests; Release passed (`/tmp/punctum-ios-comparison-release-final.log`). IPA ZIP, version0.5.8/build58 and bundled icon verified. Current package `iOS/IPA/Punctum-0.5.8-comparison-unsigned.ipa`, SHA256 `0a558663028884b9901dacc89d20cc0db76b12c82022a735c8239bd51ef8633f`.

UI attempt: CUA reported Mac locked and unable to auto-unlock. Asked user to unlock; no comparison UI, PhotoKit deletion, or multi-touch pass claimed. No user photo was deleted during this run. Existing layout/paging observations in the prior section predate comparison and must not be reused as comparison acceptance. Remaining checklist is in COMPARISON_HANDOFF.md. Android source unchanged; no commit or upload.


### Unlocked UI follow-up — 2026-09-18

Observed system image picker, mixed-orientation rows, independent tap zoom, linked tap zoom, linked double-tap reset, app confirmation cancellation and native PhotoKit cancellation. Deleting only synthetic LIVE B through PhotoKit returned to the original photo. These checks do not establish real multi-touch behavior.

The comparison toolbar icon was tappable but invisible. Explicit original rendering alone did not resolve the observed display; removed screen blend mode and rebuilt Debug successfully. Final visual confirmation remains pending: Mac locked again during subsequent picker testing. Do not claim icon acceptance or original-photo deletion acceptance. Latest simulator library count was 32; no further deletion was performed in this continuation, and this count alone is not deletion-flow evidence.

Remaining: icon visibility; portrait-pair columns and landscape-pair rows on screen; original/last/only deletion return; limited-access picker; cloud retry; physical pinch and one/two-finger pan. Model coverage remains 35 tests, zero failures.

## 批量删除卡顿修复 · 2026-09-18

验证：35项XCTest全部通过（`/tmp/punctum-batch-delete-final-tests.log`），Release通过（`/tmp/punctum-batch-delete-release.log`）；IPA完整性与0.5.8/58核对通过。最新包 `iOS/IPA/Punctum-0.5.8-batch-delete-fix-unsigned.ipa`，SHA256 `63d5f706e2bb20ad7e9846a136dd0dd2f2cf2e0ba46490658e3d0b92c4c79fbb`。真机批量删除滚动性能待复测，未声称黑屏问题已完成真机验收。

用户在真机批量标记数十张、返回列表确认删除后卡死，继续滚动可能黑屏。源码发现：删除通知触发全图集刷新；概览扫描、排序与索引写盘占用主线程；行重排会批量请求原图元数据。未取得该手机的卡死/内存终止日志，因此不把黑屏归因写成已证实。

本轮修改：删除期间合并刷新并暂停追加分页，防重复提交；过期刷新结果丢弃；概览分批让出主线程且旧任务可取消；排序和索引写盘移到后台，写盘串行保持新旧顺序；列表期间不生成首页封面；移除列表单元格出现时的原图元数据预读，保留点击读取。原生280ms删除、对比模式、版本0.5.8/58不变。

需真机复测：同一图集标记30–50张，确认删除后连续上下滚动；系统取消后照片仍在；删除后继续分页；回首页封面更新。未用用户照片做删除测试。

## Detail pagination fix - 2026-09-18

Latest IPA: `iOS/IPA/Punctum-0.5.8-pagination-fix-unsigned.ipa`. SHA256: `e53c5526ab35a61ded34805c0f06c395f22eb685342d3e54ab97e9cd11d71404`. Release and ZIP/version checks passed. Logs: `/tmp/punctum-pagination-final-tests.log`, `/tmp/punctum-pagination-release.log`. Physical-device continuous browsing remains to be verified.

The old trigger compared an index into visiblePhotos with photos.count, which still included pending deletions. With 80 loaded and 4 removed, the maximum visible index was 75 while the trigger required 76. Checking only index changes also missed entry at the final loaded photo and deletions that kept the same index.

DetailPagination now keys the loading task on selection, visible/loaded counts, exhaustion and gesture completion. It checks on entry and after removals/appends, uses the visible boundary, cancels superseded checks, and retains the existing model loading guard. Empty visible batches refill until exhaustion; deletion state is cleared if the old pager has been removed. Published exhaustion allows an empty final batch to close correctly. Existing ID-based selection preservation remains.

Six strategy tests cover 300 photos across four batches, direct entry at the last photo, 4/20/50/79 pending deletions, unchanged-index deletion, empty batches and gesture completion. All 41 XCTest cases passed; this is model validation, not a claim of 300 physical swipe gestures on an iPhone. Includes comparison mode and the preceding batch-delete performance fix; version stays 0.5.8/58. Android unchanged; no commit or upload.

## Android detail return position - 2026-09-19

6 JVM tests passed, Release built, APK signature verified. Package: `APK/Punctum-0.5.8-detail-return-fix.apk`; SHA256 `06696feb6af1174eb5348c3a891e73edfcc5a2d0104de73aba009dc84d38bc51`. Build log: `/tmp/punctum-android-return-position-final.log`.

Returning from detail now anchors the gallery to the last viewed photo URI instead of retaining the original list position. Detail reports the displayed photo after composition; close resolves an undeleted successor or predecessor if needed. The gallery scrolls directly to that photo's two-photo row (including the header offset). Pending delete confirmation, removal, cancellation and restoration recalculate the row by URI. Manual list dragging clears the anchor; opening detail or switching galleries clears the previous return request.

Regression scope: ordinary browsing, earlier photos removed/restored, deleting the current/last photo, empty albums, and header/two-column row offsets. PMX110 connected near the end of the run; `adb install -r` completed successfully, preserving app data. Physical navigation and deletion flows still need verification. iOS unchanged by this task. Version remains 0.5.8 / 58; no commit or upload.

## Android return flash follow-up - 2026-09-19

6 position tests and Release passed; APK signature verified. Package: `APK/Punctum-0.5.8-return-flash-fix.apk`; SHA256 `04b25fddbc3d521fbd67200dcab0ff34b0317924f5d112e66f487b028d4d36da`. Log: `/tmp/punctum-android-return-flash.log`.

The first return-position patch dismissed detail before the LaunchedEffect scrolled the gallery, allowing the old list position to appear for a frame. Close is now a two-phase handoff: resolve the photo anchor and retain detail, scroll the underlying list, await a frame, then dismiss detail and present any delete confirmation. Repeated back requests are coalesced; empty destinations finish immediately. Existing row-by-URI restoration and user-drag cancellation remain unchanged.

This addresses the observed ordering defect. Frame-level physical-device visual acceptance remains pending; JVM position tests do not establish absence of a flash.

## Android 首次进入图集：可取消加载 · 2026-09-20（当前）

最新包 `APK/Punctum-0.5.8-cancellable-gallery-loading.apk`；SHA256 `4efcaebb93bf7020ad09beff3b5fe05c8236ae9601ff3fd3bbc045a49994162d`。16项回归、Release/Lint与APK签名通过；已保留数据覆盖安装PMX110（安装Success）。证据归档 `docs/verification/2026-09-20/cancellable-gallery-loading/`。

- 开工前核对最新未提交工作树及交接，基于stable-preview版继续，SHA256 76864ba4c6862510c52db72deefdc3b2e7f7486ac1fe00cf792edf311778e2ec。保留系统快速预览、异常比例校正、逐张高清发布及按进入可见范围判断的返回规则；SINGLE_PASS_LIST仍关闭。
- MainActivity新增独立于隐藏列表层的加载弹窗，提示“项目数量较多，加载中”，提供取消按钮；系统返回/关闭弹窗同样取消。完成数据加载且首行ready后消失，空图集沿用内容ready回调。
- 缓存JSON读取移至IO线程；首次未缓存图集直接完整加载一次，避免先为4张封面全量扫描排序，再完整读取一次。加载期间暂停周期刷新竞争；已有缓存仍快速展示后后台刷新。
- 取消后回首页、清空当前展示，保留已添加图集及持久授权。取消entry Job及对应刷新，用generation隔离过期结果；逐张读取中检查协程取消。正在执行的系统提供商单次读取可能需要返回后才停止，界面无需等待它完成。
- 失败退出加载态并提示重试；不把加载错误伪装成一直等待。实现仅Android，本次不改iOS。版本0.5.8/58；未提交上传。
- 现有16项回归用于保护返回位置、缓存及预览规则；首次超大图集加载、取消后重进与系统返回的真机流程待用户复测，不能用这些单测替代新流程验收。

## Android 加载提示样式与延迟显示 · 2026-09-20（当前）

最新包 `APK/Punctum-0.5.8-delayed-loading.apk`，SHA256 `46e49e77c218ca5d2f2fc661bafdb29a48ff5dd70c8bdf93b4d9bef489063de8`。16项现有回归、Release/Lint与签名验证通过；已保留数据覆盖安装PMX110（Success）。证据在docs/verification/2026-09-20/delayed-loading/。

- 用户反馈旧AlertDialog文案过大、转圈未居中，快速进入时弹窗闪现。本次改为屏幕中央272dp圆角小卡片，28dp细线加载环、14sp居中文案和13sp取消按钮，保留正常可点击区域。
- 进入图集后连续等待500ms仍未达到内容ready才显示；500ms内完成不弹。图集切换、完成或取消会取消计时并重置状态，避免旧图集延迟弹出。加载完成立即关闭，不强制最短停留时长，不为展示提示额外阻塞进入。
- 取消按钮和系统返回保留；提示未出现的前500ms内系统返回也直接取消加载。点击卡片外不意外取消，返回首页保留图集/授权。
- 保留上一轮可取消加载和最新stable-preview构图修复，SINGLE_PASS_LIST=false。只改Android界面，版本0.5.8/58，未提交上传。样式和快慢图集实际观感待真机反馈。
