# My Application (Java Final Project)

這是一個以 **Android + Java** 開發的地圖應用程式，整合 **Google Maps**、**定位服務** 與 **地點搜尋/管理** 功能。  
專案主要提供「醫院資料地圖化」、「關鍵字搜尋」、「使用者自訂地點新增/刪除」三大核心能力，並以 CSV 檔案作為初始資料與本機儲存格式。

---

## 1. 專案簡介

本專案透過 Google Maps 顯示地圖與標記資訊，啟動時先載入內建醫療機構資料，再疊加使用者自行新增的地點。  
使用者可以：

- 依名稱或地址快速搜尋已標記地點
- 一鍵定位到目前位置
- 透過輸入地標名稱或地址新增個人地點
- 點擊資訊視窗刪除自己新增的地點

這個專案適合用於展示 Android 地圖整合、權限處理、CSV 讀寫與簡易資料持久化流程。

---

## 2. 功能特色

### 2.1 地圖顯示與標記管理

- 使用 `SupportMapFragment` 載入 Google Map
- 啟動時讀取 `assets/data_transformed.csv` 並建立醫院標記
- 可依地點類別顯示不同圖示（醫院/餐廳/景點/其他）

### 2.2 搜尋與自動提示

- 搜尋欄使用 `AutoCompleteTextView`
- 提示來源包含已載入標記的「名稱 + 地址」
- 支援模糊比對（關鍵字包含於 title/snippet）

### 2.3 目前位置定位

- 使用 `FusedLocationProviderClient` 取得最後定位
- 權限允許後可聚焦到使用者位置
- 若無法取得定位，地圖會回到台灣預設視角

### 2.4 新增自訂地點

- 透過對話框輸入地點與類別
- 呼叫 Google Places Text Search API 查詢經緯度
- 解析成功後加入地圖，並寫入 `user_places.csv`

### 2.5 刪除自訂地點

- 僅允許刪除使用者新增（tag = `user`）的地點
- 刪除流程會同步更新地圖與本機 `user_places.csv`

---

## 3. 技術棧與相依套件

### 3.1 開發語言與建置系統

- App 程式語言：`Java`
- 建置腳本：`Gradle Kotlin DSL`（`build.gradle.kts`）
- Android Gradle Plugin：`8.10.0`
- Gradle Wrapper 設定版本：`8.11.1`
- Java 編譯目標：`Java 11`

### 3.2 主要依賴

- `com.google.android.gms:play-services-maps:18.2.0`
- `com.google.android.gms:play-services-location:21.0.1`
- `com.google.android.material:material:1.10.0`
- `com.opencsv:opencsv:5.7.1`
- 測試：`junit`、`androidx.test.ext:junit`、`espresso-core`

---

## 4. 專案結構

```text
MyApplication_JavaFinalProject-master/
├─ app/
│  ├─ build.gradle.kts
│  └─ src/
│     ├─ main/
│     │  ├─ AndroidManifest.xml
│     │  ├─ java/com/example/myapplicationjavafinalproject/
│     │  │  └─ MainActivity.java
│     │  ├─ assets/
│     │  │  └─ data_transformed.csv
│     │  └─ res/
│     │     ├─ layout/
│     │     │  ├─ activity_main.xml
│     │     │  └─ dialog_add_place.xml
│     │     ├─ values/
│     │     └─ xml/
│     ├─ test/java/.../ExampleUnitTest.java
│     └─ androidTest/java/.../ExampleInstrumentedTest.java
├─ gradle/
│  ├─ libs.versions.toml
│  └─ wrapper/
│     └─ gradle-wrapper.properties
├─ build.gradle.kts
├─ settings.gradle.kts
├─ gradle.properties
├─ gradlew
└─ gradlew.bat
```

---

## 5. 執行入口與核心流程

### 5.1 啟動入口

- App 入口 Activity：`MainActivity`
- 啟動宣告位置：`app/src/main/AndroidManifest.xml`（`MAIN` + `LAUNCHER`）

### 5.2 啟動後資料流程

1. `onCreate()` 初始化地圖、搜尋欄、定位按鈕與新增地點按鈕  
2. `onMapReady()` 載入 `assets/data_transformed.csv` 建立初始醫院標記  
3. 同步讀取 app 私有儲存區的 `user_places.csv` 並回填使用者地點  
4. 搜尋功能對 `markerList` 進行比對並移動鏡頭  
5. 新增地點時呼叫 Places API 取得座標後寫入 `user_places.csv`  
6. 刪除地點時重寫 CSV（先寫 temp 再覆蓋原檔）

---

## 6. 環境需求

- 作業系統：Windows / macOS / Linux（可執行 Android Studio 即可）
- Android Studio：建議使用較新穩定版（含 Android SDK）
- Android SDK：
  - `compileSdk = 35`
  - `targetSdk = 35`
  - `minSdk = 24`
- JDK：專案設定以 `Java 11` 為編譯目標
- 裝置：Android 模擬器或實體裝置
- 網路：需可存取 Google Maps / Places API

---

## 7. 安裝與建置

### 7.1 以 Android Studio 開啟

1. 下載或解壓本專案
2. Android Studio 選擇「Open」並指定專案根目錄
3. 等待 Gradle Sync 完成
4. 選擇 `app` 模組執行

### 7.2 指令方式（Windows PowerShell）

在專案根目錄執行：

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

測試指令：

```powershell
.\gradlew.bat test
.\gradlew.bat connectedAndroidTest
```

---

## 8. 權限與 API 設定

### 8.1 Manifest 權限

目前已宣告：

- `android.permission.ACCESS_FINE_LOCATION`
- `android.permission.ACCESS_COARSE_LOCATION`
- `android.permission.INTERNET`

### 8.2 Google API Key（目前狀態）

目前專案在以下位置使用到 API Key：

- `AndroidManifest.xml` 的 `com.google.android.geo.API_KEY`
- `MainActivity.java` 內 `getLatLngFromPlace()` 直接使用字串

> 注意：目前是「硬編碼」做法，不建議直接用於公開版本。

### 8.3 建議改進（安全性）

建議將 API Key 改為以下其中一種管理方式：

- 使用 `local.properties` + `BuildConfig`
- 使用 `gradle.properties`（不進版控）注入
- 於 Google Cloud Console 限制金鑰來源（Package name + SHA-1）

---

## 9. 資料來源與儲存機制

### 9.1 內建資料

- 檔案：`app/src/main/assets/data_transformed.csv`
- 格式欄位：
  - 醫院所在縣市
  - 序號
  - 醫院中文名稱
  - 區碼
  - 電話
  - 地址
  - `lat`
  - `lng`

### 9.2 使用者資料

- 檔案名稱：`user_places.csv`
- 儲存位置：App 私有目錄（`getFilesDir()`）
- 寫入時機：新增地點成功後 append
- 刪除時機：使用者確認刪除後重建檔案內容

### 9.3 使用者 CSV 欄位格式

`name,phone,address,category,lat,lng`

---

## 10. 目前已知問題與注意事項

### 10.1 Drawable 資源缺漏風險

程式與版面引用了下列資源：

- `@drawable/add`
- `@drawable/location`
- `R.drawable.hospital_icon`
- `R.drawable.restaurant_icon`
- `R.drawable.spot_icon`
- `R.drawable.default_icon`

目前 `res/drawable` 目錄中僅看到：

- `ic_launcher_background.xml`
- `ic_launcher_foreground.xml`

若上述圖示檔確實未補齊，編譯時會出現資源找不到錯誤。

### 10.2 Gradle Wrapper 完整性

目前 `gradle/wrapper` 內僅有 `gradle-wrapper.properties`，未看到 `gradle-wrapper.jar`。  
若本機環境無法自動補齊，可能導致 `gradlew/gradlew.bat` 無法正常執行。

### 10.3 CSV 解析一致性

- 新增資料採 OpenCSV 寫入與讀取
- 刪除流程使用 `split(",")` 解析，若欄位含逗號需特別注意格式一致性

---

## 11. 測試說明

### 11.1 單元測試

- 檔案：`app/src/test/java/.../ExampleUnitTest.java`
- 指令：`.\gradlew.bat test`

### 11.2 儀器測試

- 檔案：`app/src/androidTest/java/.../ExampleInstrumentedTest.java`
- 指令：`.\gradlew.bat connectedAndroidTest`

> 目前測試內容為範本，建議後續補上地圖流程、CSV 解析與權限流程的測試案例。

---

## 12. 後續可改進方向

- 將 `MainActivity` 內的網路/檔案邏輯拆分為獨立層（Repository / Service）
- 以 `ViewModel` + 狀態管理提升可維護性
- 將硬編碼字串與 API Key 改為可配置參數
- 補齊圖示資源並統一 UI 視覺風格
- 增加錯誤處理與離線回復機制
- 提升單元測試與 UI 測試覆蓋率

---

## 13. 授權

目前專案未附 License 檔案。若要公開或多人協作，建議補上授權條款（例如 MIT）。

