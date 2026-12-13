# 發行流程

本文件說明「簡單PDF閱讀器」的版本命名、GitHub Pre-release 流程與發行前檢查清單。

## 1. 版本命名規則

```text
<major>.<minor>.<patch>-prerelease
```

目前版本：

```text
1.0.0-prerelease
```

對應 Build Type：`prerelease`。

## 2. 發行類型

| 類型 | Git Tag 範例 | GitHub Release | APK |
| --- | --- | --- | --- |
| 開發測試 | `v1.0.0-prerelease` | Pre-release | `app-prerelease.apk` |
| 正式版本（未來） | `v1.0.0` | Latest | 需正式簽章 APK |

本專案目前只發行 Pre-release 測試版本，尚無正式簽章與商店發行。

## 3. 發行前檢查清單

- [ ] 更新 `app/build.gradle.kts` 的 `versionCode` 與 `versionName`。
- [ ] 更新 `CHANGELOG.md`。
- [ ] 更新文件中的版本資訊。
- [ ] 執行 `.\gradlew.bat testDebugUnitTest`。
- [ ] 執行 `.\gradlew.bat lintDebug`。
- [ ] 執行 `.\gradlew.bat assemblePrerelease`。
- [ ] 確認 `app-prerelease.apk` 存在。
- [ ] 確認 APK 版本名稱含 `-prerelease`。
- [ ] 確認 APK 使用 Debug 金鑰簽署。
- [ ] 在 Android 12 以上裝置完成基本安裝與閱讀測試。
- [ ] Android 15 以上裝置測試搜尋、連結與密碼 PDF（若可用）。
- [ ] 確認 Release 說明標示「Pre-release 版本」。

## 4. 建置 Pre-release APK

```powershell
.\gradlew.bat clean assemblePrerelease
```

產出：

```text
app/build/outputs/apk/prerelease/app-prerelease.apk
```

## 5. 建立 Git 提交與標籤

```powershell
git add .
git commit -m "release: 1.0.0-prerelease"
git tag v1.0.0-prerelease
git push origin main
git push origin v1.0.0-prerelease
```

## 6. 建立 GitHub Pre-release

使用 GitHub CLI：

```powershell
gh release create v1.0.0-prerelease `
  app\build\outputs\apk\prerelease\app-prerelease.apk `
  --title "1.0.0-prerelease" `
  --prerelease `
  --notes "Pre-release 版本：此為測試發行版本，使用 R8 壓縮與 Android Debug 金鑰簽署，不是正式上線版本。"
```

或使用 GitHub 網頁：

1. 進入儲存庫的 **Releases**。
2. 點選 **Draft a new release**。
3. 選擇或建立標籤 `v1.0.0-prerelease`。
4. 標題填入 `1.0.0-prerelease`。
5. 勾選 **Set as a pre-release**。
6. 上傳 `app-prerelease.apk`。
7. 在說明中註明：
   - 這是 Pre-release 測試版本。
   - 使用 R8 壓縮。
   - 使用 Android Debug 金鑰簽署。
   - 不是正式上線版本。
8. 發布 Release。

## 7. Release 說明範本

```markdown
## 1.0.0-prerelease

> 這是 **Pre-release 測試版本**，不是正式上線版本。

- Build Type：`prerelease`
- 版本名稱：`1.0.0-prerelease`
- 簽署：Android Debug 金鑰
- 壓縮：R8 + 資源壓縮
- 系統需求：Android 12（API 31）以上

### 功能

- 唯讀 PDF 閱讀、連續捲動與縮放。
- 最近閱讀、置頂、閱讀進度與復原移除。
- 夜間反色、護眼暖色、主題色與動態色彩。
- Android 15 以上支援文字搜尋、PDF 連結與密碼解鎖。

### 注意事項

- 此 APK 使用 Debug 金鑰簽署，不可作為正式發行版本。
- 尚未完成商店上架審查與完整裝置相容性驗證。
- 若裝置已安裝不同簽章的同套件 App，請先解除安裝。
```

## 8. 後續正式發行需求

若要發布正式版本，需另外完成：

1. 建立並保管 release keystore。
2. 在 CI 或本機以環境變數注入簽章資訊，不提交金鑰。
3. 設定 `release` signingConfig。
4. 將 `versionName` 移除 `-prerelease` 後綴。
5. 完成實機相容性、效能與安全性測試。
6. 準備商店 listing、隱私政策與截圖。
7. 建立非 Pre-release 的 GitHub Release 或商店版本。
