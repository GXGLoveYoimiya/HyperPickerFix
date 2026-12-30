<img src="icon.png" width="96" alt="">

# Hyper Picker Fix

[简体中文](README.md) · [繁體中文（台灣）](README.zh-TW.md) · [繁體中文（香港）](README.zh-HK.md) · [日本語](README.ja.md) · [English](README.en.md) · [한국어](README.ko.md) · [Español](README.es.md) · [Français](README.fr.md) · [Deutsch](README.de.md) · [Русский](README.ru.md) · **Português**

Um módulo LSPosed que faz os apps do HyperOS usarem o seletor completo da Galeria Xiaomi, com todos os seus álbuns, quando pedem fotos.

Em alguns sistemas HyperOS (por exemplo, xiaomi.eu com a versão global da Galeria Xiaomi), o seletor de fotos "Acesso seguro" que abre quando um app pede fotos mostra apenas alguns álbuns do sistema, e não os álbuns que você criou. Este módulo entrega esses casos ao seletor da Galeria Xiaomi.

Cada recurso tem sua própria chave e vem desativado por padrão; ative no módulo o que você precisar.

## Recursos

### Seleção de fotos

- **Selecionar fotos com a Galeria Xiaomi**: quando um app solicitar fotos ou vídeos, abre o seletor completo da Galeria Xiaomi em vez de "Acesso seguro". A seleção múltipla e os limites de seleção continuam valendo.
- **Mostrar câmera no seletor**: exibe um bloco da câmera como primeiro item no seletor da Galeria Xiaomi para tirar uma foto e usá-la diretamente. Funciona apenas ao selecionar uma única imagem.
- **Deslizar para selecionar várias**: No seletor da Galeria Xiaomi, deslize na horizontal sobre as fotos, ou toque e segure uma foto e arraste, para selecionar ou desmarcar várias de uma vez, como na própria Galeria.

### Solicitações de permissão

- **Escolher fotos permitidas com a Galeria Xiaomi**: quando um app solicitar acesso às fotos e você permitir apenas algumas, escolha-as no seletor completo da Galeria Xiaomi. Aqui só é possível adicionar fotos, não removê-las; para revogar o acesso, desative a permissão de fotos do app nas configurações do sistema.

### Seletor

- **Adicionar Galeria ao seletor**: quando uma página da web ou app enviar um arquivo, adiciona a opção "Galeria" ao seletor "Câmera / Filmadora / Fotos e vídeos".

### Outros

- O Início mostra o status do módulo, o número de recursos ativados, a versão da Galeria Xiaomi e se os componentes do sistema necessários estão presentes. O botão no canto superior direito reinicia o escopo.
- A interface está disponível em 11 idiomas. Por padrão segue o idioma do sistema, e você também pode escolher um na página Configurações.
- Você pode verificar atualizações manualmente na página Configurações.

## Requisitos

- HyperOS com root e LSPosed (ou um framework Xposed compatível)
- Galeria Xiaomi (testado na 4.3.1.18-global)
- Até agora testado apenas em um Xiaomi 15 Pro (HyperOS 3, xiaomi.eu). Em princípio, outros aparelhos devem funcionar; relate problemas em [Issues](https://github.com/GXGLoveYoimiya/HyperPickerFix/issues).

## Instalação

1. Baixe o APK em [Releases](https://github.com/GXGLoveYoimiya/HyperPickerFix/releases) e instale.
2. Ative o módulo no LSPosed. Estes quatro itens do escopo são marcados automaticamente:
   - Seletor de fotos (`com.android.photopicker`)
   - Seletor do sistema (`com.android.intentresolver`)
   - Armazenamento de mídia (`com.android.providers.media.module`), necessário para "Escolher fotos permitidas com a Galeria Xiaomi"
   - Galeria Xiaomi (`com.miui.gallery`), necessário para "Deslizar para selecionar várias"
3. Abra o Hyper Picker Fix, ative os recursos que precisar e toque no botão do canto superior direito do Início para reiniciar o escopo.

## Limitações

- O módulo depende do código interno de componentes do sistema e da Galeria Xiaomi, então alguns recursos podem parar de funcionar após uma atualização do sistema ou da Galeria.
- Fotos armazenadas só na nuvem, sem o original no aparelho, não podem ser permitidas e são ignoradas.
- Nenhum dado é coletado. O módulo só acessa o GitHub quando você toca em "Verificar atualizações" na página Configurações.

## Compilação

Requer JDK 17+ e o Android SDK. Execute `gradle assembleRelease`. Se nenhuma configuração de assinatura for encontrada, a chave debug é usada.

## Licença

Publicado sob [GPL-3.0](https://github.com/GXGLoveYoimiya/HyperPickerFix/blob/main/LICENSE). Sem vínculo com a Xiaomi.
