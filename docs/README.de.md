<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

[简体中文](README.md) · [繁體中文（台灣）](README.zh-TW.md) · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · [English](README.en.md) · [한국어](README.ko.md) · [Español](README.es.md) · [Français](README.fr.md) · **Deutsch** · [Русский](README.ru.md) · [Português](README.pt.md)

Ein LSPosed-Modul, mit dem Apps unter HyperOS beim Auswählen von Fotos die vollständige Auswahlansicht der Xiaomi Galerie mit allen Ihren Alben verwenden.

Auf manchen HyperOS-Systemen (zum Beispiel xiaomi.eu mit der globalen Version der Xiaomi Galerie) zeigt die Fotoauswahl „Sicherer Zugriff“, die sich öffnet, wenn eine App Fotos anfordert, nur einige Systemalben an, nicht aber die Alben, die Sie selbst erstellt haben. Dieses Modul überlässt diese Fälle der Auswahlansicht der Xiaomi Galerie.

Jede Funktion hat einen eigenen Schalter und ist standardmäßig ausgeschaltet; aktivieren Sie im Modul, was Sie brauchen.

## Funktionen

### Fotoauswahl

- **Fotos mit Xiaomi Galerie auswählen**: Wenn eine App Fotos oder Videos anfordert, wird statt „Sicherer Zugriff“ die vollständige Auswahlansicht der Xiaomi Galerie geöffnet. Mehrfachauswahl und Auswahllimits gelten weiterhin.
- **Kamera in der Auswahl anzeigen**: Zeigt eine Kamera-Kachel als erstes Element in der Auswahl der Xiaomi Galerie an, um direkt ein Foto aufzunehmen und zu verwenden. Funktioniert nur bei Einzelauswahl eines Bildes.
- **Wischen zur Mehrfachauswahl**: Im Bildauswahl-Bildschirm der Xiaomi-Galerie seitlich über Fotos wischen oder ein Foto gedrückt halten und ziehen, um mehrere auf einmal aus- oder abzuwählen – wie in der Galerie selbst.

### Berechtigungsanfragen

- **Erlaubte Fotos mit der Xiaomi Galerie auswählen**: Wenn eine App Zugriff auf Fotos anfordert und Sie nur einige Fotos erlauben, wählen Sie diese in der vollständigen Auswahlansicht der Xiaomi Galerie aus. Hier können Fotos nur hinzugefügt, nicht entfernt werden; zum Widerrufen deaktivieren Sie die Fotoberechtigung der App in den Systemeinstellungen.

### Auswahldialog

- **Galerie zum Auswahldialog hinzufügen**: Fügt beim Hochladen einer Datei über eine Webseite oder App die Option „Galerie“ zum Auswahldialog „Kamera / Camcorder / Fotos & Videos“ hinzu.

### Sonstiges

- Die Startseite zeigt den Modulstatus, die Anzahl aktivierter Funktionen, die Version der Xiaomi Galerie und ob die benötigten Systemkomponenten vorhanden sind. Die Schaltfläche oben rechts startet den Bereich neu.
- Die Oberfläche ist in 11 Sprachen verfügbar. Sie folgt standardmäßig der Systemsprache; auf der Seite Einstellungen können Sie eine Sprache auswählen.
- Auf der Seite Einstellungen können Sie manuell nach Updates suchen.

## Voraussetzungen

- HyperOS mit Root und LSPosed (oder einem kompatiblen Xposed-Framework)
- Xiaomi Galerie (getestet mit 4.3.1.18-global)
- Bisher nur auf einem Xiaomi 15 Pro (HyperOS 3, xiaomi.eu) getestet. Andere Geräte sollten grundsätzlich funktionieren; Probleme bitte unter [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues) melden.

## Installation

1. Laden Sie die APK unter [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases) herunter und installieren Sie sie.
2. Aktivieren Sie das Modul in LSPosed. Diese vier Einträge im Bereich werden automatisch ausgewählt:
   - Fotoauswahl (`com.android.photopicker`)
   - Systemauswahl (`com.android.intentresolver`)
   - Medienspeicher (`com.android.providers.media.module`), benötigt für „Erlaubte Fotos mit der Xiaomi Galerie auswählen“
   - Xiaomi Galerie (`com.miui.gallery`), benötigt für „Wischen zur Mehrfachauswahl“
3. Öffnen Sie Hyper Picker Fix, schalten Sie die gewünschten Funktionen ein und tippen Sie dann oben rechts auf der Startseite auf die Schaltfläche, um den Bereich neu zu starten.

## Einschränkungen

- Das Modul hängt vom internen Code von Systemkomponenten und der Xiaomi Galerie ab; nach einem System- oder Galerie-Update funktionieren manche Funktionen möglicherweise nicht mehr.
- Fotos, die nur in der Cloud liegen und deren Original nicht auf dem Gerät ist, können nicht erlaubt werden und werden übersprungen.
- Es werden keine Daten erfasst. Das Modul verbindet sich nur mit GitHub, wenn Sie auf der Seite Einstellungen auf „Nach Updates suchen“ tippen.

## Kompilieren

Benötigt JDK 17+ und das Android SDK. Führen Sie `gradle assembleRelease` aus. Ohne Signaturkonfiguration wird der Debug-Schlüssel verwendet.

## Lizenz

Veröffentlicht unter [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE). Keine Verbindung zu Xiaomi.
