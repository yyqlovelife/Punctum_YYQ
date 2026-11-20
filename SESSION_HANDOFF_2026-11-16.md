# Punctum 接续 · 2026-11-16 · 32 句名言版交付

已按用户要求打包并上传 Google Drive，Android 保持 **0.7.1/91**。保留原 28 句，新增用户选定的四句，三个首页模式共用 **32 句**，随机规则和文字下沉动效保持。

- 总有一处细节，替整张照片说话
- 那一眼的心动，值得再看一眼
- 拍下一个人，也拍下你看他的方式
- 想不明白的时候，出去拍一张

## 正式包与核验

- 本地：`APK/Punctum-0.7.1-91-quotes32.apk`，40,227,232 字节。
- SHA256：`617395b726533958c2c27eccbfccd58dd2fcedcc75dbd770ab29a26e3c70def4`。
- [Google Drive 下载](https://drive.google.com/file/d/1t2jHWr5FWHVBIBKuGYCsLvpvrcd9cCsy/view?usp=drivesdk)，ID `1t2jHWr5FWHVBIBKuGYCsLvpvrcd9cCsy`。
- Release、78 项 Release 单元测试、Lint（0 错误、17 条既有警告）与 APK v2 签名通过；读包版本为 0.7.1/91。
- 源码确认 32 句无重复，原 28 句及四句原文顺序保持；最终 APK 的 DEX 中核对全部 32 句存在。
- 与 11 月 8 日包比较，仅业务 DEX、生成的版本控制元数据及基线性能配置变化；Manifest、字体、图像等界面资源一致。
- 上传后独立读取云端元数据并认证下载原文件，字节数及 SHA256 与本地一致。读回证据在已忽略的 `docs/verification/2026-11-16/quotes32/`。

11 月 16 日核验了源码、构建产物与云盘下载。界面交互验证见 [11 月 8 日的模拟器记录](docs/ANDROID_HOME_QUOTE_VALIDATION_2026-11-08.md)。

11 月 20 日将 32 句版源码、交付记录和云盘下载入口同步至 GitHub `main`。Android 版本为 **0.7.1/91**，安装包见本页的 Google Drive 链接。
