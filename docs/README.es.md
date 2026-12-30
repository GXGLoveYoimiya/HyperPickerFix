<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

[简体中文](README.md) · [繁體中文（台灣）](README.zh-TW.md) · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · [English](README.en.md) · [한국어](README.ko.md) · **Español** · [Français](README.fr.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · [Português](README.pt.md)

Un módulo de LSPosed que hace que las aplicaciones de HyperOS usen el selector completo de Galería de Xiaomi, con todos tus álbumes, cuando piden fotos.

En algunos sistemas HyperOS (por ejemplo, xiaomi.eu con la versión global de Galería de Xiaomi), el selector de fotos "Acceso seguro" que se abre cuando una aplicación pide fotos solo muestra algunos álbumes del sistema y no los álbumes que has creado. Este módulo deja esos casos en manos del selector de Galería de Xiaomi.

Cada función tiene su propio interruptor y está desactivada por defecto; activa en el módulo las que necesites.

## Funciones

### Selección de fotos

- **Seleccionar fotos con Galería de Xiaomi**: cuando una aplicación solicite fotos o videos, abre el selector completo de Galería de Xiaomi en lugar de "Acceso seguro". La selección múltiple y los límites de selección siguen aplicándose.
- **Mostrar cámara en el selector**: muestra un acceso de cámara como primer elemento del selector de Galería de Xiaomi para tomar una foto y usarla directamente. Solo funciona al seleccionar una única imagen.
- **Deslizar para seleccionar varias**: En el selector de Galería de Xiaomi, desliza en horizontal sobre las fotos, o mantén pulsada una foto y arrastra, para seleccionar o deseleccionar varias a la vez, igual que en la propia Galería.

### Solicitudes de permisos

- **Elegir fotos permitidas con Galería de Xiaomi**: cuando una aplicación solicite acceso a las fotos y elijas permitir solo algunas, elígelas en el selector completo de Galería de Xiaomi. Aquí solo se pueden añadir fotos, no quitarlas; para retirar el acceso, desactiva el permiso de fotos de la aplicación en los ajustes del sistema.

### Selector

- **Añadir Galería al selector**: cuando una página web o aplicación suba un archivo, añade la opción "Galería" al selector "Cámara / Videocámara / Fotos y videos".

### Otros

- Inicio muestra el estado del módulo, el número de funciones activadas, la versión de Galería de Xiaomi y si están presentes los componentes del sistema necesarios. El botón de la esquina superior derecha reinicia el ámbito.
- La interfaz está disponible en 11 idiomas. Sigue el idioma del sistema por defecto y también puedes elegirlo en la página Ajustes.
- Puedes buscar actualizaciones manualmente en la página Ajustes.

## Requisitos

- HyperOS con root y LSPosed (o un framework Xposed compatible)
- Galería de Xiaomi (probado en 4.3.1.18-global)
- Por ahora solo se ha probado en un Xiaomi 15 Pro (HyperOS 3, xiaomi.eu). En principio debería funcionar en otros dispositivos; si encuentras problemas, infórmalos en [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues).

## Instalación

1. Descarga el APK desde [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases) e instálalo.
2. Activa el módulo en LSPosed. Estos cuatro elementos del ámbito se marcan automáticamente:
   - Selector de fotos (`com.android.photopicker`)
   - Selector del sistema (`com.android.intentresolver`)
   - Almacenamiento multimedia (`com.android.providers.media.module`), necesario para "Elegir fotos permitidas con Galería de Xiaomi"
   - Galería de Xiaomi (`com.miui.gallery`), necesario para "Deslizar para seleccionar varias"
3. Abre Hyper Picker Fix, activa las funciones que necesites y toca el botón de la esquina superior derecha de Inicio para reiniciar el ámbito.

## Limitaciones

- El módulo depende del código interno de componentes del sistema y de Galería de Xiaomi, por lo que algunas funciones pueden dejar de funcionar tras una actualización del sistema o de Galería.
- Las fotos guardadas solo en la nube, sin el original en el dispositivo, no se pueden permitir y se omiten.
- No se recopila ningún dato. El módulo solo se conecta a GitHub cuando tocas "Buscar actualizaciones" en la página Ajustes.

## Compilación

Necesitas JDK 17+ y el Android SDK. Ejecuta `gradle assembleRelease`. Si no se encuentra la configuración de firma, se usa la clave debug.

## Licencia

Publicado bajo [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE). Sin relación con Xiaomi.
