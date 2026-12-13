# 系統架構與技術文件

本文件說明「簡單PDF閱讀器」的技術架構、模組職責、資料流與關鍵實作。文件對應版本 `1.0.0-prerelease`。

## 1. 技術摘要

| 類別 | 技術 |
| --- | --- |
| 語言 | Kotlin |
| UI | Jetpack Compose、Material 3 |
| PDF 引擎 | Android `android.graphics.pdf.PdfRenderer` |
| 狀態管理 | Compose State、`produceState`、`rememberSaveable` |
| 本機儲存 | Preferences DataStore、kotlinx.serialization |
| 檔案存取 | Storage Access Framework（SAF） |
| 建置系統 | Gradle Kotlin DSL、Android Gradle Plugin 8.10.1 |
| 壓縮與最佳化 | R8、資源壓縮（`isShrinkResources`） |
| 最低系統 | Android 12（API 31） |
| 目標系統 | Android 16（API 36） |

App 沒有網路權限，所有 PDF 解析、渲染與設定保存都在裝置本機完成。PDF 僅以唯讀方式開啟，不提供編輯、註解或寫回原始文件的能力。

## 2. 分層架構

```text
┌─────────────────────────────────────────────────────────────┐
│ Presentation Layer                                          │
│ MainActivity                                                │
│  └─ LightPdfReaderApp（路由、主題、系統列）                  │
│      ├─ HomeScreen（首頁、最近閱讀）                         │
│      ├─ PdfReaderScreen（閱讀器、縮放、搜尋、快速捲動）       │
│      └─ SettingsScreen（外觀設定）                            │
├─────────────────────────────────────────────────────────────┤
│ State & Storage Layer                                       │
│ ReaderPreferences                                           │
│  ├─ DataStore（reader_preferences）                          │
│  ├─ ReaderPreferencesState                                  │
│  └─ RecentDocument（JSON 序列化）                            │
├─────────────────────────────────────────────────────────────┤
│ Domain / PDF Layer                                          │
│ ReadOnlyPdfDocument                                         │
│  ├─ PdfRenderer                                             │
│  ├─ 頁面 Bitmap LruCache                                     │
│  ├─ 高倍率分頁區塊渲染                                       │
│  ├─ 文字搜尋（API 35+）                                      │
│  └─ 頁面／外部連結（API 35+）                                │
├─────────────────────────────────────────────────────────────┤
│ Android Platform                                            │
│ SAF、ContentResolver、ParcelFileDescriptor、Intent、Window    │
└─────────────────────────────────────────────────────────────┘
```

### 2.1 Presentation Layer

| 檔案 | 職責 |
| --- | --- |
| `MainActivity.kt` | Activity 入口、接收 `ACTION_VIEW`、保存 URI 權限、系統分享、外部連結、音量鍵攔截、螢幕常亮與方向控制。 |
| `ui/LightPdfReaderApp.kt` | 頂層 Composable，負責首頁／設定／閱讀器路由、主題套用、系統列配色與 DataStore 狀態注入。 |
| `ui/screens/HomeScreen.kt` | 首頁、開啟 PDF、最近閱讀清單、置頂與移除紀錄。 |
| `ui/screens/PdfReaderScreen.kt` | 閱讀器主畫面、PDF 載入狀態、縮放、快速捲動、搜尋、密碼輸入、閱讀設定面板。 |
| `ui/screens/SettingsScreen.kt` | 顯示模式、動態色彩、主題色相滑桿與預設色票。 |
| `ui/theme/AppTheme.kt` | Material 3 主題、色相計算、深淺模式與動態色彩。 |

路由不使用 Navigation 函式庫，而是由 `rememberSaveable` 保存 `home`、`settings`、`reader` 三種字串狀態，降低相依性並保持流程單純。

### 2.2 State & Storage Layer

`ReaderPreferences` 是唯一的本機設定來源，透過 Preferences DataStore 提供 `Flow<ReaderPreferencesState>`。

```text
ReaderPreferencesState
├─ appearance: UserAppearance
│  ├─ themeHue: Float
│  ├─ darkMode: DarkMode（SYSTEM / LIGHT / DARK）
│  └─ useDynamicColor: Boolean
├─ orientationMode: ReaderOrientation（SYSTEM / PORTRAIT / LANDSCAPE）
├─ pageFilter: ReaderPageFilter（NONE / NIGHT / SEPIA）
├─ keepScreenOn: Boolean
├─ volumeKeyNavigation: Boolean
└─ recentDocuments: List<RecentDocument>
```

`RecentDocument` 以 JSON 儲存在 DataStore，欄位包含：

- `uri`：SAF 文件 URI。
- `displayName`：顯示名稱。
- `lastOpenedAt`：最後開啟時間。
- `lastPage`：最後閱讀頁碼。
- `pageCount`：總頁數。
- `pinned`：是否置頂。

最近閱讀最多保留 30 筆，置頂文件優先保留。移除紀錄時會同時嘗試釋放持久 URI 讀取權限。

### 2.3 Domain / PDF Layer

`ReadOnlyPdfDocument` 封裝 `PdfRenderer` 與 `ParcelFileDescriptor`，是所有 PDF 操作的單一入口。

主要 API：

| API | 說明 |
| --- | --- |
| `open(contentResolver, uri, password)` | 以唯讀方式開啟 PDF，處理權限、密碼、損毀與空文件錯誤。 |
| `renderPage(index, requestedWidth)` | 渲染整頁 Bitmap，含尺寸與記憶體預算控制。 |
| `renderTile(index, fullPageWidthPx, tileRect)` | 高倍率時只渲染可視區塊，提升清晰度並降低記憶體用量。 |
| `prefetchPage(index, requestedWidth)` | 預取鄰近頁面。 |
| `warmPageAspectRatios(upTo)` | 預先取得前段頁面長寬比，供清單排版使用。 |
| `searchDocument(query)` | API 35+ 全文件文字搜尋。 |
| `getPageLinks(index)` | API 35+ 取得頁內跳轉與外部連結。 |
| `close()` | 釋放 Bitmap 快取、`PdfRenderer` 與檔案描述元。 |

錯誤類型：

- `PdfAccessException`：檔案無法開啟或權限失效。
- `PdfPasswordException`：PDF 受密碼保護或密碼錯誤。
- `PdfInvalidException`：PDF 損毀或格式不支援。
- `PdfEmptyException`：PDF 沒有可顯示頁面。

## 3. 關鍵資料流

### 3.1 開啟 PDF

```text
使用者點選「開啟 PDF」
  → ActivityResultContracts.OpenDocument
  → takePersistableUriPermission（若可用）
  → LightPdfReaderApp 設定 readerUri 並切換至 reader 路由
  → PdfReaderScreen 啟動載入
  → ReadOnlyPdfDocument.open()
  → PdfRenderer 建立
  → 首頁顯示最近閱讀（僅具持久權限時）
```

外部開啟流程：

```text
其他 App 以 ACTION_VIEW 開啟 PDF
  → MainActivity.onNewIntent / onCreate
  → Intent.pdfUri() 驗證 MIME type 或 .pdf 副檔名
  → 嘗試保存 URI 權限
  → incomingDocument 傳入 Compose
  → 直接開啟閱讀器
```

### 3.2 頁面渲染

1. `PdfReaderScreen` 依目前縮放倍率計算目標頁寬。
2. 先查詢 `ReadOnlyPdfDocument` 的 LruCache。
3. 未命中時在 `Dispatchers.IO` 取得互斥鎖並開啟頁面。
4. 依 `calculatePdfRenderSize()` 計算安全尺寸。
5. 建立 `ARGB_8888` Bitmap、填入白色背景、呼叫 `page.render()`。
6. 將結果寫入 LruCache 並回傳 Compose 顯示。

高倍率（大於 `1.5x`）時改用區塊渲染：

```text
目前可視區 + 15% 邊界
  → PdfTileRect
  → calculatePdfTileBitmapSize()
  → Matrix 縮放與位移
  → 只渲染可視區塊
```

### 3.3 閱讀進度保存

```text
使用者捲動
  → computePrimaryVisiblePage()
  → 延遲 400ms 避免高頻寫入
  → ReaderPreferences.updateReadingPosition()
  → DataStore 保存 lastPage
```

## 4. 效能與記憶體策略

| 策略 | 實作 |
| --- | --- |
| 頁面快取 | `LruCache<Long, RenderedPdfPage>`，以 Bitmap 位元組數計價。 |
| 快取預算 | 最大堆積記憶體的 1/8，限制在 16 MB～48 MB。 |
| 渲染寬度 | 限制在 480～2400 px。 |
| 單頁像素 | 最多 4,000,000 px。 |
| 單一維度 | 最多 8192 px。 |
| 區塊像素 | 最多 2,500,000 px。 |
| 併發控制 | `Mutex` 確保 `PdfRenderer` 單一存取。 |
| 預取 | 目前頁面完成後延遲 120ms 預取鄰近頁面。 |
| 取消 | 使用協程 `ensureActive()`，離開畫面時取消渲染。 |
| 長寬比預熱 | 前 40 頁預先取得頁面比例，改善清單排版。 |

這些限制可避免超大頁面、特殊比例 PDF 或高倍率縮放造成 `OutOfMemoryError`。因此 `8x` 是畫面縮放倍率，不代表 Bitmap 一定以 8 倍解析度建立。

## 5. 權限與安全設計

### 5.1 Android 權限

App 在 `AndroidManifest.xml` 中沒有宣告任何 `uses-permission`，包含：

- 沒有網路權限。
- 沒有 `MANAGE_EXTERNAL_STORAGE`。
- 沒有廣泛媒體存取權限。

檔案存取完全依賴 Storage Access Framework 與使用者授權。

### 5.2 URI 權限

- 從系統檔案選擇器取得 URI 後，嘗試呼叫 `takePersistableUriPermission()`。
- 只有取得持久讀取權限的文件才會加入最近閱讀。
- 外部交付但無法持久化的文件只在當次工作階段閱讀。
- 移除最近紀錄時嘗試釋放持久權限。
- 分享 PDF 時透過 `ClipData` 與 `FLAG_GRANT_READ_URI_PERMISSION` 授予接收 App 暫時唯讀權限。

### 5.3 PDF 處理

- `PdfRenderer` 以唯讀檔案描述元開啟。
- PDF 頁面渲染到 App 私有記憶體中的 Bitmap。
- 不寫入、不重新編碼、不上傳原始 PDF。
- 密碼只存在當次開啟流程，不會寫入 DataStore。

## 6. 版本相容性

| 功能 | 最低 API |
| --- | --- |
| 基本閱讀、縮放、最近閱讀、主題 | 31（Android 12） |
| 文字搜尋 | 35（Android 15） |
| 頁面內部連結與外部連結 | 35（Android 15） |
| 密碼保護 PDF 解鎖 | 35（Android 15） |

`ReadOnlyPdfDocument` 透過 `supportsTextSearch`、`supportsPageLinks`、`supportsPasswordUnlock` 集中管理能力判斷，UI 再依結果顯示或隱藏功能。

## 7. 建置變體

| Build Type | R8 | 資源壓縮 | 簽章 | 用途 |
| --- | --- | --- | --- | --- |
| `debug` | 否 | 否 | Debug | 本機開發 |
| `prerelease` | 是 | 是 | Debug 金鑰 | GitHub Pre-release 測試 |
| `release` | 是 | 是 | 未設定正式簽章 | 正式發行預留 |

`prerelease` 透過 `initWith(getByName("release"))` 繼承 Release 的壓縮設定，再指定 `signingConfig = signingConfigs.getByName("debug")`。

## 8. 測試範圍

目前單元測試位於 `app/src/test`：

- `PdfRenderSizeTest`：頁面與區塊渲染尺寸、像素預算、快取鍵、正規化座標命中測試。
- `AppThemeTest`：主題色相正規化、舊設定遷移、列舉鍵值、內容顏色、最近閱讀置頂與裁剪。

執行方式：

```powershell
.\gradlew.bat testDebugUnitTest
```

## 9. 延伸開發建議

- 若需新增 PDF 功能，優先擴充 `ReadOnlyPdfDocument`，避免 UI 直接操作 `PdfRenderer`。
- 新增設定時，同步更新 `ReaderPreferencesState`、DataStore 鍵值與 `ReaderPreferences` 存取方法。
- 新增 API 35+ 功能時，集中於 `ReadOnlyPdfDocument` 的能力旗標，並在 UI 顯示相容性提示。
- 若要正式上架，需建立獨立的 release keystore、設定簽章、調整 `versionCode`／`versionName`，並完成實機與商店政策驗證。
