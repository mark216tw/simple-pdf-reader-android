# 簡單PDF閱讀器

簡單PDF閱讀器是一款 Android 離線唯讀 PDF 閱讀器，目標是保持簡單、易用且不干擾閱讀。App 不包含 PDF 編輯、註解、廣告或帳號系統，也不要求廣泛儲存空間及網路權限。

> [!WARNING]
> 目前 GitHub Release 提供的是開發測試用 Debug APK，不是正式發行版本。Debug 版本未針對效能、安全性與上架需求完成正式簽署及完整裝置驗證，請勿作為正式營運版本散布。

## 主要功能

- 從 Android 系統檔案選擇器開啟 PDF。
- 註冊 `ACTION_VIEW`，可出現在 PDF 的「選擇開啟 App」清單。
- PDF 永遠以唯讀模式開啟，不修改原始文件。
- 垂直連續閱讀與單指慣性捲動。
- 雙指縮放，支援 `1x` 至 `8x`。
- 放大後可水平及垂直移動頁面。
- 右側快速捲動撥桿，可按住拖曳並快速跳頁。
- 透過 Android 系統分享面板分享目前 PDF。
- 閱讀器支援標準、沉浸、專注顯示模式及跟隨系統、直向、橫向切換。
- 記住最近閱讀文件與最後閱讀頁面。
- 彩色滑桿可即時預覽並自訂主題色相。
- 跟隨系統、淺色及深色顯示模式。
- 系統狀態列與底部導覽列會配合深淺模式調整。
- Adaptive Icon 與 Android 13 以上單色主題圖示。

## 系統需求

- Android 12（API 31）以上。
- PDF 檔案必須能由 Android Storage Access Framework 提供唯讀存取。

## 下載 Debug APK

請前往 [GitHub Releases](https://github.com/mark216tw/simple-pdf-reader-android/releases) 下載標示為 Pre-release 的 Debug APK。

安裝與操作方式請參考 [使用說明](docs/USAGE.md)。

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

## 本機建置

需求：JDK 17、Android SDK 36。

Windows PowerShell：

```powershell
.\gradlew.bat assemblePrerelease
```

可安裝的壓縮測試 APK 產生於：

```text
app/build/outputs/apk/prerelease/app-prerelease.apk
```

`prerelease` 使用 Release 的 R8/ProGuard 壓縮設定與 Android Debug 金鑰簽署，只適合測試及 GitHub Pre-release，不可用於正式上架。

## 測試與檢查

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug assemblePrerelease assembleRelease
```

專案測試涵蓋主題設定轉換與 PDF 渲染尺寸／記憶體預算。Release 建置目前沒有正式簽署設定，不應直接上架。

## 已知限制

- 不支援編輯、註解、簽名、文字搜尋或表單填寫。
- 密碼保護、損毀或不支援的 PDF 會顯示錯誤訊息。
- 深色模式只改變 App 介面，不會反轉 PDF 頁面內容。
- 高倍率會受到頁面 Bitmap 記憶體預算限制，避免大型 PDF 造成記憶體不足。
- Android 是否顯示 App 選擇對話框取決於系統預設值與來源檔案管理器。
- 無法取得持久 URI 權限的外部文件只在當次工作階段閱讀，不加入最近紀錄。

## 版本紀錄

請參考 [CHANGELOG.md](CHANGELOG.md)。

## 授權

本專案採用 [MIT License](LICENSE)。
