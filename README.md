# 簡單PDF閱讀器

簡單PDF閱讀器是一款 Android 離線唯讀 PDF 閱讀器，目標是保持簡單、易用且不干擾閱讀。App 不包含 PDF 編輯、註解、廣告或帳號系統，也不要求廣泛儲存空間及網路權限。

> [!WARNING]
> 目前 GitHub Release 提供的是 `1.0.0-prerelease` 測試發行版本，不是正式上線版本。此 APK 使用 R8 壓縮與 Android Debug 金鑰簽署，未完成正式簽署、商店上架審查及完整裝置相容性驗證，請勿作為正式營運版本散布。

## 版本資訊

| 項目 | 內容 |
| --- | --- |
| 版本名稱 | `1.0.0-prerelease` |
| Build Type | `prerelease` |
| 簽署方式 | Android Debug 金鑰 |
| 程式碼壓縮 | R8／資源壓縮 |
| 發行狀態 | GitHub Pre-release（測試版本） |

## 主要功能

- 從 Android 系統檔案選擇器開啟 PDF。
- 註冊 `ACTION_VIEW`，可出現在 PDF 的「選擇開啟 App」清單。
- PDF 永遠以唯讀模式開啟，不修改原始文件。
- 垂直連續閱讀與單指慣性捲動。
- 雙指縮放與雙擊縮放，支援 `1x` 至 `8x`，放大後可水平及垂直移動頁面。
- 右側快速捲動撥桿，可按住拖曳並快速跳頁。
- 點擊標題列頁碼可直接跳至指定頁面。
- 點擊畫面可隱藏或顯示閱讀工具列，享受沉浸閱讀。
- 透過 Android 系統分享面板分享目前 PDF。
- 閱讀設定可切換原色、夜間反色、護眼暖色頁面色彩。
- 閱讀設定可切換跟隨系統、直向、橫向，並提供螢幕常亮與音量鍵翻頁。
- 文字搜尋與頁面／外部連結點擊（Android 15／API 35 以上）。
- 密碼保護 PDF 解鎖（Android 15／API 35 以上）。
- 記住最近閱讀文件與最後閱讀頁面，可置頂常用文件並顯示閱讀進度。
- 移除最近紀錄後可復原。
- 彩色滑桿、預設色票與 Material You 動態色彩可自訂主題色相。
- 跟隨系統、淺色及深色顯示模式。
- 系統狀態列與底部導覽列會配合深淺模式調整。
- Adaptive Icon 與 Android 13 以上單色主題圖示。

## 系統需求

- Android 12（API 31）以上。
- 文字搜尋、頁面連結與密碼解鎖需要 Android 15（API 35）以上。
- PDF 檔案必須能由 Android Storage Access Framework 提供唯讀存取。

## 下載測試 APK

請前往 [GitHub Releases](https://github.com/mark216tw/simple-pdf-reader-android/releases) 下載標示為 **Pre-release** 的 `app-prerelease.apk`。

安裝與操作方式請參考 [使用說明](docs/USAGE.md)。

## 專案文件

| 文件 | 說明 |
| --- | --- |
| [使用說明](docs/USAGE.md) | 安裝、閱讀操作、設定與問題排除 |
| [系統架構與技術文件](docs/ARCHITECTURE.md) | 模組分层、關鍵元件、PDF 渲染與資料流 |
| [系統設計文件](docs/DESIGN.md) | 設計目標、UI 狀態、資料模型與記憶體策略 |
| [建置與發行](docs/BUILD.md) | 環境需求、Gradle 指令、APK 產出與簽章說明 |
| [發行流程](docs/RELEASE.md) | 版本命名、Pre-release 流程與檢查清單 |
| [隱私說明](docs/PRIVACY.md) | 權限、資料存取與本機資料保存方式 |
| [版本紀錄](CHANGELOG.md) | 各版本新增、調整與修正內容 |
| [MIT License](LICENSE) | 專案授權條款 |

## 隱私

- App 沒有宣告網路權限。
- App 不會掃描整台手機，只能讀取使用者主動選擇或交由 App 開啟的 PDF。
- 主題設定、最近文件 URI 與最後閱讀頁面只儲存在裝置本機，並排除於 Android 備份之外。
- 詳細內容請參考 [隱私說明](docs/PRIVACY.md)。

## 技術架構

- Kotlin
- Jetpack Compose + Material 3
- Android `PdfRenderer`
- Preferences DataStore
- Storage Access Framework
- Gradle Kotlin DSL
- R8／ProGuard 壓縮

更完整的架構說明請參考 [系統架構與技術文件](docs/ARCHITECTURE.md)。

## 本機建置

需求：JDK 17（或以上）、Android SDK 36。

Windows PowerShell：

```powershell
.\gradlew.bat assemblePrerelease
```

可安裝的壓縮測試 APK 產生於：

```text
app/build/outputs/apk/prerelease/app-prerelease.apk
```

`prerelease` 繼承 `release` 的 R8／ProGuard 與資源壓縮設定，但改用 Android Debug 金鑰簽署，只適合測試及 GitHub Pre-release，不可用於正式上架。詳細建置方式請參考 [建置與發行](docs/BUILD.md)。

## 測試與檢查

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assemblePrerelease assembleRelease
```

專案測試涵蓋主題與頁面色彩設定轉換、最近閱讀置頂排序，以及 PDF 渲染尺寸／記憶體預算。Release 建置目前沒有正式簽署設定，不應直接上架。

## 已知限制

- 不支援編輯、註解、簽名或表單填寫。
- 文字搜尋、頁面連結與密碼解鎖僅支援 Android 15（API 35）以上；較舊系統無法使用。
- 損毀或不支援的 PDF 會顯示錯誤訊息。
- 深色模式只改變 App 介面；PDF 頁面需在閱讀設定選擇夜間反色才會反轉色彩。
- 高倍率會受到頁面 Bitmap 記憶體預算限制，避免大型 PDF 造成記憶體不足。
- Android 是否顯示 App 選擇對話框取決於系統預設值與來源檔案管理器。
- 無法取得持久 URI 權限的外部文件只在當次工作階段閱讀，不加入最近紀錄。

## 授權

本專案採用 [MIT License](LICENSE)，Copyright (c) 2026 Mark Lin。
