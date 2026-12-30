<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

[简体中文](README.md) · **繁體中文（台灣）** · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · [English](README.en.md) · [한국어](README.ko.md) · [Español](README.es.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [Português](README.pt.md)

一個 LSPosed 模組，讓 HyperOS 上的應用程式選取相片時使用小米相簿的完整選圖介面，可以看到所有相簿。

在部分 HyperOS 系統上（例如安裝國際版小米相簿的 xiaomi.eu），應用程式選取相片時跳出的「安全存取」相片選擇器只會顯示少數系統相簿，看不到自己建立的相簿。本模組把這些情況交給小米相簿的選圖介面處理。

每個功能都有獨立開關，預設全部關閉，可在模組內依需要開啟。

## 功能

### 選取相片

- **使用小米相簿選取相片**：應用程式請求選取相片或影片時，開啟小米相簿的完整選圖介面，取代「安全存取」。複選與數量限制仍照常有效。
- **在選圖介面顯示拍照入口**：在小米相簿選圖介面的第一格顯示相機，可直接拍攝並選用。僅在單選圖片時有效。
- **滑動多選**：在小米相簿的選圖畫面中，從相片上橫向滑動，或長按相片後拖動，即可連續勾選或取消多張，與相簿本身的操作一致。

### 權限要求

- **用小米相簿選取授權相片**：應用程式要求相簿權限時選擇只允許部分相片，會改為在小米相簿的完整選圖介面中挑選要授權的相片。這裡只能追加相片，無法取消已授權的相片；如需收回，請在系統設定中關閉該應用程式的相片權限。

### 選擇框

- **在選擇框中加入相簿**：網頁或應用程式上傳檔案時，在「拍照 / 錄影 / 相片和影片」選擇框中加入「相簿」選項。

### 其他

- 首頁顯示模組狀態、已開啟的功能數、小米相簿版本，以及所需的系統元件是否存在；右上角的按鈕可以重新啟動作用域。
- 介面支援 11 種語言，預設跟隨系統，也可以在「設定」頁手動選擇。
- 設定頁可以手動檢查更新。

## 需求

- HyperOS，已 Root，並安裝 LSPosed（或相容的 Xposed 框架）
- 小米相簿（在 4.3.1.18-global 上測試）
- 目前只在 Xiaomi 15 Pro（HyperOS 3，xiaomi.eu）上實測過。其他機型理論上也能使用，遇到問題歡迎在 [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues) 回報。

## 安裝

1. 從 [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases) 下載 APK 並安裝。
2. 在 LSPosed 中啟用模組。作用域會自動勾選以下四項：
   - 相片選擇器（`com.android.photopicker`）
   - 系統選擇框（`com.android.intentresolver`）
   - 媒體儲存空間（`com.android.providers.media.module`），「用小米相簿選取授權相片」需要它
   - 小米相簿（`com.miui.gallery`），「滑動多選」需要它
3. 開啟 Hyper Picker Fix，開啟需要的功能，再點首頁右上角的按鈕重新啟動作用域。

## 限制

- 模組依賴系統元件和小米相簿的內部程式碼，系統或相簿更新後部分功能可能失效。
- 只存在於雲端、本機沒有原圖的相片無法授權，會被略過。
- 不收集任何資料。只有在設定頁點「檢查更新」時才會連到 GitHub 查詢新版本。

## 編譯

需要 JDK 17+ 和 Android SDK，執行 `gradle assembleRelease` 即可。找不到簽署設定時會使用 debug 金鑰簽署。

## 授權條款

本專案以 [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE) 發布，與小米公司無關。
