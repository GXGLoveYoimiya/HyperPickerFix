<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

[简体中文](README.md) · [繁體中文（台灣）](README.zh-TW.md) · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · [English](README.en.md) · [한국어](README.ko.md) · [Español](README.es.md) · **Français** · [Deutsch](README.de.md) · [Русский](README.ru.md) · [Português](README.pt.md)

Un module LSPosed qui fait utiliser aux applications de HyperOS le sélecteur complet de la Galerie Xiaomi, avec tous vos albums, lorsqu'elles demandent des photos.

Sur certains systèmes HyperOS (par exemple xiaomi.eu avec la version globale de la Galerie Xiaomi), le sélecteur de photos « Accès sécurisé » qui s'ouvre lorsqu'une application demande des photos n'affiche que quelques albums système, et pas les albums que vous avez créés. Ce module confie ces cas au sélecteur de la Galerie Xiaomi.

Chaque fonction possède son propre interrupteur et est désactivée par défaut ; activez dans le module celles dont vous avez besoin.

## Fonctions

### Sélection de photos

- **Sélectionner les photos avec la Galerie Xiaomi** : lorsqu'une application demande des photos ou des vidéos, ouvre le sélecteur complet de la Galerie Xiaomi au lieu de « Accès sécurisé ». La sélection multiple et les limites de sélection restent actives.
- **Afficher l'appareil photo dans le sélecteur** : affiche une vignette appareil photo en première position dans le sélecteur de la Galerie Xiaomi afin de prendre une photo et de l'utiliser directement. Fonctionne uniquement lors de la sélection d'une seule image.
- **Balayer pour sélectionner plusieurs photos** : Dans le sélecteur de la Galerie Xiaomi, balayez horizontalement sur les photos, ou appuyez longuement sur une photo puis faites glisser, pour en sélectionner ou désélectionner plusieurs à la fois, comme dans la Galerie elle-même.

### Demandes d'autorisation

- **Choisir les photos autorisées avec la Galerie Xiaomi** : lorsqu'une application demande l'accès aux photos et que vous choisissez de n'en autoriser que certaines, choisissez-les dans le sélecteur complet de la Galerie Xiaomi. Ici, vous pouvez seulement ajouter des photos, pas en retirer ; pour révoquer l'accès, désactivez l'autorisation Photos de l'application dans les paramètres du système.

### Sélecteur

- **Ajouter la Galerie au sélecteur** : lorsqu'une page web ou une application importe un fichier, ajoute l'option « Galerie » au sélecteur « Appareil photo / Caméra / Photos et vidéos ».

### Autres

- L'accueil affiche l'état du module, le nombre de fonctions activées, la version de la Galerie Xiaomi et la présence des composants système nécessaires. Le bouton en haut à droite redémarre la portée.
- L'interface est disponible en 11 langues. Elle suit la langue du système par défaut, et vous pouvez en choisir une dans la page Paramètres.
- Vous pouvez rechercher les mises à jour manuellement dans la page Paramètres.

## Configuration requise

- HyperOS rooté avec LSPosed (ou un framework Xposed compatible)
- Galerie Xiaomi (testé avec la version 4.3.1.18-global)
- Testé pour l'instant uniquement sur un Xiaomi 15 Pro (HyperOS 3, xiaomi.eu). Les autres appareils devraient fonctionner en principe ; signalez tout problème dans les [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues).

## Installation

1. Téléchargez l'APK depuis les [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases) et installez-le.
2. Activez le module dans LSPosed. Ces quatre éléments de la portée sont cochés automatiquement :
   - Sélecteur de photos (`com.android.photopicker`)
   - Sélecteur système (`com.android.intentresolver`)
   - Stockage multimédia (`com.android.providers.media.module`), nécessaire pour « Choisir les photos autorisées avec la Galerie Xiaomi »
   - Galerie Xiaomi (`com.miui.gallery`), nécessaire pour « Balayer pour sélectionner plusieurs photos »
3. Ouvrez Hyper Picker Fix, activez les fonctions souhaitées, puis appuyez sur le bouton en haut à droite de l'accueil pour redémarrer la portée.

## Limites

- Le module dépend du code interne de composants système et de la Galerie Xiaomi ; certaines fonctions peuvent cesser de fonctionner après une mise à jour du système ou de la Galerie.
- Les photos stockées uniquement dans le cloud, sans original sur l'appareil, ne peuvent pas être autorisées et sont ignorées.
- Aucune donnée n'est collectée. Le module ne contacte GitHub que lorsque vous appuyez sur « Rechercher des mises à jour » dans la page Paramètres.

## Compilation

Nécessite JDK 17+ et le SDK Android. Exécutez `gradle assembleRelease`. Si aucune configuration de signature n'est trouvée, la clé debug est utilisée.

## Licence

Publié sous [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE). Sans lien avec Xiaomi.
