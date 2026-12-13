# 建置與發行

本文件說明「簡單PDF閱讀器」的開發環境、Gradle 建置指令、APK 產出位置與 `prerelease` 簽章設定。

## 1. 環境需求

| 項目 | 需求 |
| --- | --- |
| 作業系統 | Windows、macOS 或 Linux |
| JDK | JDK 17 或以上 |
| Android SDK | API 36（Android 16）平台 |
| Build Tools | 由 Android Gradle Plugin 管理 |
| Gradle | 使用專案內附 `gradlew`／`gradlew.bat` |
| 網路 | 首次建置需下載 Gradle 與 Maven 相依套件 |

本專案使用 `ANDROID_HOME` 或 `local.properties` 指定 Android SDK。`local.properties` 不應提交到版本控制。

## 2. 專案設定

- Application ID：`com.status.lightpdfreader`
- Namespace：`com.status.lightpdfreader`
- `minSdk`：31
- `targetSdk`：36
- `compileSdk`：36
- Java／Kotlin JVM Target：17
- 版本名稱：`1.0.0`
- 版本代碼：`4`

Build Type 命名：

| Build Type | 版本名稱 | 說明 |
| --- | --- | --- |
| `debug` | `1.0.0-debug.1` | 開發除錯。 |
| `prerelease` | `1.0.0-prerelease` | R8 壓縮、Debug 金鑰簽署的測試發行版。 |
| `release` | `1.0.0` | R8 壓縮，尚未設定正式簽章。 |

## 3. 常用指令

### Windows PowerShell

```powershell
# 單元測試
.\gradlew.bat testDebugUnitTest

# Android Lint
.\gradlew.bat lintDebug

# 開發用 Debug APK
.\gradlew.bat assembleDebug

# 測試發行 APK（R8 + Debug 金鑰）
.\gradlew.bat assemblePrerelease

# 未簽署正式 Release APK
.\gradlew.bat assembleRelease
```

### macOS／Linux

```bash
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
./gradlew assemblePrerelease
./gradlew assembleRelease
```

## 4. APK 產出位置

| Build Type | 路徑 |
| --- | --- |
| Debug | `app/build/outputs/apk/debug/app-debug.apk` |
| Prerelease | `app/build/outputs/apk/prerelease/app-prerelease.apk` |
| Release | `app/build/outputs/apk/release/app-release-unsigned.apk` |

`prerelease` 檔名由 Gradle 依 Build Type 自動產生，即 GitHub Release 要上傳的 `app-prerelease.apk`。

## 5. Prerelease 設定

`app/build.gradle.kts`：

```kotlin
release {
    isMinifyEnabled = true
    isShrinkResources = true
    proguardFiles(
        getDefaultProguardFile("proguard-android-optimize.txt"),
        "proguard-rules.pro",
    )
}

create("prerelease") {
    initWith(getByName("release"))
    signingConfig = signingConfigs.getByName("debug")
    versionNameSuffix = "-prerelease"
    matchingFallbacks += listOf("release")
}
```

代表：

- 啟用 R8 程式碼壓縮。
- 啟用資源壓縮。
- 使用 `release` 的 ProGuard 規則。
- 使用 Android SDK 內建的 Debug 金鑰簽署。
- 版本名稱加上 `-prerelease`。

> [!WARNING]
> Debug 金鑰不是正式發行金鑰。`prerelease` 只適合內部測試與 GitHub Pre-release，不可用於 Google Play 或其他正式通路。

## 6. 驗證 APK

### 6.1 確認檔案存在

```powershell
Get-Item app\build\outputs\apk\prerelease\app-prerelease.apk
```

### 6.2 確認簽章

使用 Android SDK 的 `apksigner`：

```powershell
& "$env:ANDROID_HOME\build-tools\<version>\apksigner.bat" verify --print-certs app\build\outputs\apk\prerelease\app-prerelease.apk
```

預期顯示 `CN=Android Debug` 相關憑證資訊。

### 6.3 確認版本與套件

使用 `aapt2` 或 `apkanalyzer`：

```powershell
& "$env:ANDROID_HOME\build-tools\<version>\aapt2.exe" dump badging app\build\outputs\apk\prerelease\app-prerelease.apk
```

預期包含：

```text
package: name='com.status.lightpdfreader' versionCode='4' versionName='1.0.0-prerelease'
```

## 7. 測試與檢查

建議在發行前執行：

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assemblePrerelease
```

檢查項目：

- 單元測試全部通過。
- Lint 沒有阻斷性錯誤。
- APK 可成功安裝於 Android 12 以上裝置。
- 可從系統檔案選擇器開啟 PDF。
- 可從其他 App 以 `ACTION_VIEW` 開啟 PDF。
- 最近閱讀、置頂、移除與復原正常。
- 縮放、快速捲動、跳頁與閱讀設定正常。
- Android 15 以上可測試搜尋、連結與密碼 PDF。

## 8. 疑難排解

### 找不到 Android SDK

設定環境變數：

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
```

或在根目錄建立 `local.properties`：

```properties
sdk.dir=C\:\\Users\\<使用者>\\AppData\\Local\\Android\\Sdk
```

### Gradle 下載失敗

確認網路可連線至 Google Maven 與 Maven Central，或設定公司 Proxy。

### 建置記憶體不足

可調整 `gradle.properties` 的 `org.gradle.jvmargs`，例如提高 `-Xmx`。

### 安裝時簽章衝突

若裝置已安裝不同金鑰簽署的同套件 App，請先解除安裝舊版。`prerelease` 與 `debug` 都使用 Debug 金鑰，但若曾安裝其他來源的同 Application ID 版本，仍可能衝突。
