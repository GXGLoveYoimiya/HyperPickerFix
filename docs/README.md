<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

**简体中文** · [繁體中文（台灣）](README.zh-TW.md) · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · [English](README.en.md) · [한국어](README.ko.md) · [Español](README.es.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [Português](README.pt.md)

一个 LSPosed 模块，让 HyperOS 上应用选择照片时使用小米相册的完整选图界面，可以看到全部相册。

在部分 HyperOS 系统上（例如装有国际版小米相册的 xiaomi.eu），应用选择照片时弹出的“安全访问”照片选择器只显示少数系统相册，看不到自己建的相册。本模块把这些场景交给小米相册的选图界面处理。

每个功能都有单独的开关，默认全部关闭，在模块里按需打开。

## 功能

### 选择照片

- **使用小米相册选择照片**：应用请求选择照片或视频时，打开小米相册的完整选图界面，代替“安全访问”。多选和数量限制照常有效。
- **在选图界面显示拍照入口**：在小米相册选图界面的第一格显示相机，可直接拍摄并选用。仅在单选图片时有效。
- **滑动多选**：在小米相册的选图界面中，从照片上横向滑动，或长按照片后拖动，即可连续勾选或取消多张，和相册本身的操作一致。

### 权限申请

- **用小米相册选择授权照片**：应用申请相册权限时选择“选择部分”，改为在小米相册的完整选图界面中挑选要授权的照片。这里只能追加照片，不能取消已授权的照片；如需收回，请在系统设置中关闭该应用的照片权限。

### 选择框

- **在选择框中加入相册**：网页或应用上传文件时，在“拍照 / 录像 / 照片和视频”选择框中加入“相册”选项。

### 其他

- 主页显示模块状态、已开启的功能数、小米相册版本，以及所需的系统组件是否存在；右上角的按钮可以重启作用域。
- 界面支持 11 种语言，默认跟随系统，也可以在“设置”页手动选择。
- 设置页可以手动检查更新。

## 要求

- HyperOS，已 Root，装有 LSPosed（或兼容的 Xposed 框架）
- 小米相册（在 4.3.1.18-global 上测试）
- 目前只在 Xiaomi 15 Pro（HyperOS 3，xiaomi.eu）上实测过。其他机型理论上也能用，遇到问题欢迎在 [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues) 反馈。

## 安装

1. 从 [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases) 下载 APK 并安装。
2. 在 LSPosed 中启用模块。作用域会自动勾选以下四项：
   - 照片选择器（`com.android.photopicker`）
   - 系统选择框（`com.android.intentresolver`）
   - 媒体存储（`com.android.providers.media.module`），“用小米相册选择授权照片”需要它
   - 小米相册（`com.miui.gallery`），“滑动多选”需要它
3. 打开 Hyper Picker Fix，打开需要的功能，再点主页右上角的按钮重启作用域。

## 局限

- 模块依赖系统组件和小米相册的内部代码，系统或相册更新后部分功能可能失效。
- 只存在于云端、本机没有原图的照片无法授权，会被跳过。
- 不收集任何数据。只有在设置页点“检查更新”时才会访问 GitHub 查询新版本。

## 编译

需要 JDK 17+ 和 Android SDK，运行 `gradle assembleRelease` 即可。找不到签名配置时用 debug 密钥签名。

## 许可

本项目以 [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE) 发布，与小米公司无关。
