<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

[简体中文](README.md) · [繁體中文（台灣）](README.zh-TW.md) · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · **English** · [한국어](README.ko.md) · [Español](README.es.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [Português](README.pt.md)

An LSPosed module that makes apps on HyperOS use the full Xiaomi Gallery picker, with all your albums, when they ask for photos.

On some HyperOS systems (for example xiaomi.eu with the global Xiaomi Gallery), the "Secure access" photo picker that opens when an app asks for photos shows only a few system albums, not the albums you created. This module hands those cases over to the Xiaomi Gallery picker.

Every feature has its own toggle and is off by default; enable what you need in the module.

## Features

### Photo picking

- **Pick photos with Xiaomi Gallery**: When an app asks for photos or videos, open the full Xiaomi Gallery picker instead of "Secure access". Multiple selection and selection limits still apply.
- **Show camera in the picker**: Show a camera tile as the first item in the Xiaomi Gallery picker, so you can take a photo and use it directly. Works only when picking a single image.
- **Swipe to select multiple photos**: In the Xiaomi Gallery picker, swipe sideways across photos, or long-press a photo and drag, to select or deselect several at once, like in the Gallery app itself.

### Permission requests

- **Pick allowed photos with Xiaomi Gallery**: When an app asks for photo access and you choose to allow only some photos, pick them in the full Xiaomi Gallery picker. Photos can only be added here, not removed; to take back access, turn off the app's photo permission in system settings.

### Chooser

- **Add Gallery to the chooser**: When a web page or app uploads a file, add a "Gallery" option to the "Camera / Camcorder / Photos & videos" chooser.

### Other

- Home shows module status, the number of enabled features, the Xiaomi Gallery version, and whether the required system components are present. The button in the top-right corner restarts the scope.
- The interface is available in 11 languages. It follows the system language by default, and you can choose one on the Settings page.
- Check for updates manually on the Settings page.

## Requirements

- HyperOS, rooted, with LSPosed (or a compatible Xposed framework)
- Xiaomi Gallery (tested on 4.3.1.18-global)
- So far tested only on a Xiaomi 15 Pro (HyperOS 3, xiaomi.eu). Other devices should work in principle; please report problems in [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues).

## Installation

1. Download the APK from [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases) and install it.
2. Enable the module in LSPosed. These four scope entries are checked automatically:
   - Photo picker (`com.android.photopicker`)
   - System chooser (`com.android.intentresolver`)
   - Media storage (`com.android.providers.media.module`), needed for "Pick allowed photos with Xiaomi Gallery"
   - Xiaomi Gallery (`com.miui.gallery`), needed for "Swipe to select multiple photos"
3. Open Hyper Picker Fix, turn on the features you need, then tap the button in the top-right corner of Home to restart the scope.

## Limitations

- The module relies on internal code of system components and Xiaomi Gallery, so some features may stop working after a system or Gallery update.
- Photos stored only in the cloud, without the original on the device, can't be allowed and are skipped.
- No data is collected. The module contacts GitHub only when you tap "Check for updates" on the Settings page.

## Building

Requires JDK 17+ and the Android SDK. Run `gradle assembleRelease`. If no signing config is found, the debug key is used.

## License

Released under [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE). Not affiliated with Xiaomi.
