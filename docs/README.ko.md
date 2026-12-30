<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

[简体中文](README.md) · [繁體中文（台灣）](README.zh-TW.md) · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · [English](README.en.md) · **한국어** · [Español](README.es.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [Português](README.pt.md)

HyperOS에서 앱이 사진을 선택할 때 모든 앨범이 표시되는 Xiaomi 갤러리의 전체 선택 화면을 사용하도록 하는 LSPosed 모듈입니다.

일부 HyperOS 시스템(예: 글로벌판 Xiaomi 갤러리가 설치된 xiaomi.eu)에서는 앱에서 사진을 고를 때 열리는 "보안 액세스" 사진 선택기에 일부 시스템 앨범만 표시되고, 직접 만든 앨범은 보이지 않습니다. 이 모듈은 이런 경우를 Xiaomi 갤러리의 선택 화면으로 넘깁니다.

모든 기능에는 개별 스위치가 있으며 기본값은 모두 꺼짐입니다. 모듈에서 필요한 기능만 켜세요.

## 기능

### 사진 선택

- **Xiaomi 갤러리로 사진 선택**: 앱에서 사진이나 동영상을 요청할 때 "보안 액세스" 대신 Xiaomi 갤러리의 전체 선택 화면을 엽니다. 다중 선택과 선택 개수 제한은 그대로 적용됩니다.
- **선택 화면에 카메라 표시**: Xiaomi 갤러리 선택 화면의 첫 번째 칸에 카메라를 표시하여 촬영한 사진을 바로 사용할 수 있습니다. 이미지를 한 장만 선택할 때만 작동합니다.
- **스와이프로 여러 장 선택**: Xiaomi 갤러리 사진 선택 화면에서 사진 위를 가로로 스와이프하거나 사진을 길게 누른 채 드래그하면 여러 장을 한 번에 선택하거나 해제할 수 있습니다(갤러리 앱과 같은 동작).

### 권한 요청

- **허용할 사진을 Xiaomi 갤러리에서 선택**: 앱이 사진 접근 권한을 요청할 때 일부 사진만 허용을 선택하면 Xiaomi 갤러리의 전체 선택 화면에서 허용할 사진을 고릅니다. 여기서는 사진을 추가만 할 수 있고 허용한 사진을 취소할 수는 없습니다. 취소하려면 시스템 설정에서 앱의 사진 권한을 끄세요.

### 선택 창

- **선택 창에 갤러리 추가**: 웹페이지나 앱에서 파일을 업로드할 때 "카메라 / 캠코더 / 사진 및 동영상" 선택 창에 "갤러리" 옵션을 추가합니다.

### 기타

- 홈에서 모듈 상태, 켜진 기능 수, Xiaomi 갤러리 버전, 필요한 시스템 구성 요소가 있는지를 보여 줍니다. 오른쪽 위 버튼으로 범위를 재시작할 수 있습니다.
- 인터페이스는 11개 언어를 지원합니다. 기본적으로 시스템 언어를 따르며, "설정" 페이지에서 직접 고를 수도 있습니다.
- 설정 페이지에서 업데이트를 직접 확인할 수 있습니다.

## 요구 사항

- HyperOS, 루팅, LSPosed(또는 호환되는 Xposed 프레임워크) 설치
- Xiaomi 갤러리(4.3.1.18-global에서 테스트)
- 현재 Xiaomi 15 Pro(HyperOS 3, xiaomi.eu)에서만 테스트했습니다. 다른 기기에서도 작동할 것으로 예상되며, 문제가 있으면 [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues)에 알려 주세요.

## 설치

1. [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases)에서 APK를 받아 설치합니다.
2. LSPosed에서 모듈을 활성화합니다. 범위에서는 다음 네 항목이 자동으로 선택됩니다.
   - 사진 선택기(`com.android.photopicker`)
   - 시스템 선택 창(`com.android.intentresolver`)
   - 미디어 저장소(`com.android.providers.media.module`): "허용할 사진을 Xiaomi 갤러리에서 선택"에 필요합니다
   - Xiaomi 갤러리(`com.miui.gallery`): "스와이프로 여러 장 선택"에 필요합니다
3. Hyper Picker Fix를 열어 필요한 기능을 켠 다음, 홈 오른쪽 위 버튼을 눌러 범위를 재시작합니다.

## 제한 사항

- 이 모듈은 시스템 구성 요소와 Xiaomi 갤러리의 내부 코드에 의존하므로, 시스템이나 갤러리를 업데이트하면 일부 기능이 작동하지 않을 수 있습니다.
- 클라우드에만 있고 기기에 원본이 없는 사진은 허용할 수 없으며 건너뜁니다.
- 어떤 데이터도 수집하지 않습니다. 설정 페이지에서 "업데이트 확인"을 누를 때만 새 버전을 확인하기 위해 GitHub에 접속합니다.

## 빌드

JDK 17 이상과 Android SDK가 필요합니다. `gradle assembleRelease`를 실행하세요. 서명 설정이 없으면 debug 키로 서명됩니다.

## 라이선스

이 프로젝트는 [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE)으로 배포되며, Xiaomi와 관련이 없습니다.
