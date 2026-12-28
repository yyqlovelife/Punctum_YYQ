# Android 0.7.4 / 94 验证与签名 · 2026-12-27

## 12 月 28 日 · 同版本回顶更新

已用原正式证书构建 Android 0.7.4 / 94。基线 `9a35c80` 已在 PYU110 从 0.7.3 / 93 覆盖安装并核对签名、文件、数据目录、照片权限和启动状态。以下是合入双击回顶后的独立构建记录。

- `Punctum-0.7.4-94-gallery-top.apk` 共 40,292,796 字节，SHA-256 为 `3bc5f3069a8c5a2a9fe3408938458427c2b3861462a4cc191742db147d6e0fe0`。与基线的应用清单完全一致，签名为下文所列的同一张证书。安装包内只有 `classes2.dex` 和两个基线配置文件变化。
- Release 单元测试 120 项全部通过，其中回顶 3 项、HDR 范围 7 项、状态栏 3 项。Lint 为 0 错误、19 条警告。
- 真机复查时，在明信片和票根列表滑过标题后双击顶部，确认回到开头且没有进入大图。再检查单击开图、滑动、从大图返回后回顶和到顶时状态栏恢复。

## 已验收的试用版

`com.punctum.gallery.preview`，版本 `0.7.3-preview / 93`。读回安装包与试用文件的 SHA-256 均为 `791675998e65807ba356eddd9f0f43a14b8871995b20bc7e5e1fa0d13d4419cd`。独立测试签名只用于试用。

- 两次 Release 单元测试各 117 项通过。Lint 为 0 错误、13 条警告。API 35 宿主测试通过 17 项，宿主区域解码器使用测试适配。环境细节及宿主弹窗等待超时的范围见[专项记录](ANDROID_FULL_RESOLUTION_CAPTION_PREVIEW_2026-12-27.md)。
- Android 13 AOSP 模拟器，540 × 960、240 dpi、三键导航。从系统图集经大图长按编辑，验证超宽拒绝、退格修正、取消、三项确认、换片隔离和重启保留。工具栏进度、防重复、取消清理和重试均通过。修改后的三项出现在保存的宽幅图下方。
- 通过大图按钮保存后从系统相册读回以下六张，检查发布状态、方向、全图像素及信息区。九张原始测试图的 SHA-256 和 EXIF 保持不变。

| 输入 | 正向照片 | 追加高度 | 系统相册成品 | 格式 |
|---|---:|---:|---:|---|
| 竖图 | 3000 × 4000 | 1333 | 3000 × 5333 | JPEG |
| 横图 | 4000 × 3000 | 2358 | 4000 × 5358 | PNG |
| 16∶9 宽幅 | 3840 × 2160 | 2709 | 3840 × 4869 | JPEG |
| EXIF 方向 6，编码为 4000 × 3000 | 3000 × 4000 | 1333 | 3000 × 5333 | JPEG |
| 方图 | 1600 × 1600 | 1069 | 1600 × 2669 | JPEG |
| 一亿像素 | 11656 × 8742 | 6871 | 11656 × 15613 | PNG |

两个 PNG 的照片区域逐像素与解码原图一致。四个 JPEG 保留完整分辨率，有二次压缩，各图通道绝对差均值小于 0.23。合成的一亿像素样本包含 101,896,752 个像素，核对全部 305,690,256 个 RGB 通道值。导出期间的 12 次进程 PSS 采样最高为 125,356 KiB，约 122.4 MiB。采样不能确定瞬时峰值或其他机型的内存上限。

## 升号后的快速复核

- 对照原试用包的 Git 文件树和源码归档。`app/` 内只改 `app/build.gradle.kts` 的两行版本配置。正式包名、签名配置、数据存储和资源与验收源码一致。
- 使用仓库版本 Kotlin 2.0.21 与 JUnit 4.13.2 直接运行 `OriginalTileGeometryTest`、`PrintGeometryTest`、`StreamingPngTest` 和 `PhotoCaptionTest`，共 22 项通过。检查 Git 差异和文档入口。
- 重新解码上述六张已保存的成品，复核原片、EXIF 和 MediaStore 记录。本次没有用升号后的正式包重新安装或重跑完整设备测试。
- 自动化样本为合成测试图，未验证哈苏专有 RAW、实体设备性能、厂商特定 HDR 或 Android 8 和 9 的实际写入。iOS 代码和构建号未改，Linux 云端未编译 iOS。

## 正式包构建和核验

在原 Mac 现有项目目录使用 JDK 17、Android SDK 35、原 `punctum-release.jks` 和原 `local.properties`。密钥和口令只留在原位置。先确认工作区干净，已切到本次核验过的 0.7.4 / 94 源码提交。执行以下步骤，任一检查失败即停止交付。

```sh
(
  set -eu
  test -z "$(git status --porcelain --untracked-files=no)"
  git rev-parse HEAD
  test -f punctum-release.jks && test -f local.properties || exit 1
  ./gradlew :app:assembleRelease :app:testReleaseUnitTest :app:lintRelease
  apk=app/build/outputs/apk/release/app-release.apk
  sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
  bt="${BUILD_TOOLS:-$sdk/build-tools/35.0.0}"
  info=$("$bt/aapt2" dump badging "$apk")
  printf '%s\n' "$info" | grep -F "package: name='com.punctum.gallery' versionCode='94' versionName='0.7.4'"
  sig=$("$bt/apksigner" verify --verbose --print-certs "$apk")
  printf '%s\n' "$sig" | grep -Fx 'Verified using v2 scheme (APK Signature Scheme v2): true'
  printf '%s\n' "$sig" | grep -Fx 'Number of signers: 1'
  printf '%s\n' "$sig" | grep -Fx 'Signer #1 certificate SHA-256 digest: 413b0241791e433edb2257e84bc7304b4669b48002fdfc1ec24eee1a08657daf'
  wc -c < "$apk"
  shasum -a 256 "$apk"
)
```

若 Build Tools 安装在其他版本目录，可将 `BUILD_TOOLS` 指到该目录。把新包的实际字节数、文件 SHA-256 及核验过的源码提交和证书指纹一并记入交付记录。正式标签只指向对应提交，不挪用旧标签。

**可信基准**。重新读取[11 月 16 日的正式包](../SESSION_HANDOFF_2026-11-16.md)，文件大小 40,227,232 字节，SHA-256 为 `617395b726533958c2c27eccbfccd58dd2fcedcc75dbd770ab29a26e3c70def4`。`aapt2` 读得 `com.punctum.gallery`、0.7.1 / 91。`apksigner` 验证 v2 签名通过，唯一证书 SHA-256 与上面命令中的值及[11 月 5 日记录](RELEASE_VALIDATION_2026-11-05.md)一致。上版 [0.7.3 / 93](RELEASE_VALIDATION_2026-12-24.md) 只留在原机，可在原机再次比对该包或手机当前正式包的证书。APK 文件哈希和证书指纹须分别核对。

**覆盖升级**。只在系统提示更新原正式应用时继续。保留原应用和数据，不先卸载、不清除存储。若提示签名冲突或要安装第二个应用，停止安装并核对包名、证书与版本号。升级后检查原图集、排序、照片访问和大图保存。试用版有独立存储，不能将其记录视为正式版记录。
