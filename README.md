# Nyart v2.0.0 🎨✨

Estúdio de desenho e pintura **100% gratuito, leve e offline** para Android (otimizado para tablet **Redmi Pad 2** em paisagem e retrato) e navegador **Web/PC** (`/web`), com interface fofa e organizada em português (rosa, lilás e menta, modos claro e escuro).

---

## ✨ Novidades da v2.0.0

### ✏️ Fluxo Principal: Foto → Extrair Desenho de Linha (Branco / Preto / Médio)
- Ao adicionar uma foto da **Galeria** ou **Câmera**, o Nyart pergunta automaticamente: **"Extrair desenho de linha?"**.
- Escolhendo **Sim**, abre a tela de extração ao vivo sobre xadrez transparente com **3 controles deslizantes**:
  - **Branco** (diminua até o papel ficar branco puro/transparente),
  - **Preto** (aumente se a linha estiver fraca),
  - **Médio** (equilíbrio em ~50%).
- Ao confirmar no botão **✓**:
  1. Ficam **apenas as linhas pretas sobre fundo transparente** (papel removido) numa camada superior chamada **`Linha`**.
  2. Uma camada transparente **`Pintura`** é criada e **selecionada automaticamente logo abaixo** da `Linha`, pronta para colorir sem pintar por cima do traço.
  3. O **Balde Inteligente** já fica configurado para usar a **`Camada Linha como limite`**.

### 🖌️ 12 Pincéis com Miniatura Real do Traço + Borrachas + Formas Inteligentes
- **12 pincéis**: Caneta de pena, Caneta digital, Lápis, Pincel macio, Pincel de óleo, Carvão, Giz, Marcador, Aerógrafo, Carimbo Coração, Carimbo Estrela e Carimbo Flor — cada um exibindo a **miniatura desenhada do próprio traço**.
- **Borracha dura e suave** com controle real de **espessura** e **opacidade**.
- **Estabilizador de traço ajustável (`0..10`)**.
- **Formas Inteligentes (QuickShape)**: desenhe uma linha, círculo/elipse ou retângulo à mão livre e **segure a ponta parada por ~0,45s** para encaixar numa forma geométrica perfeita!

### 🧰 13 Ferramentas + Estúdio Completo para Pintar e Aprender a Desenhar
- **Pincel, Borracha, Borrar (esfumar), Desfoque, Balde Inteligente** (`Camada Linha como limite` / `Todas as camadas` / `Só camada atual`), **Conta-gotas, Varinha Mágica, Laço, Transformar camada** (mover, escalar e girar com prévia ao vivo + ✓/✕), **Texto** (fontes variadas, negrito/itálico e **contorno**), **Formas** (7 miniaturas desenhadas: Linha, Retângulo, Elipse, Triângulo, Estrela, Coração e Seta), **Adesivos** e **Molduras/Quadrinhos** (5 estilos com miniaturas).
- **Janela de Referência Flutuante**: abra uma imagem de referência arrastável para copiar/estudar **sem entrar na arte exportada**, com zoom, espelhar, modo **Preto e Branco** (estudo de luz/sombra) e **conta-gotas direto na referência**.
- **Réguas & Simetria**: Espelho H, Espelho V, Espelho 4×, Radial 6×, Radial 8× e Régua Reta.
- **Filtros ao vivo**: Extrair linha, Brilho/Contraste/Saturação/Matiz, Desfoque, Contorno, Pixelizar, Remover fundo e Inverter cores.
- **Tela**: Redimensionar (largura × altura personalizada), girar ±90° e espelhar a tela inteira.

### 📚 Camadas Completas + Transparência e Opacidade em Tudo
- Painel de **Camadas sempre visível na lateral direita** em tablets/paisagem (e botão claro **Camadas** em telas estreitas).
- **Travar camada** (cadeado), **Bloqueio Alfa (`α Lock`)**, **Recorte / Clipping (`↴`)**, **6 modos de mistura** (`Normal`, `Multiplicar`, `Clarear (Tela)`, `Sobrepor`, `Escurecer`, `Iluminar`), opacidade, reordenar subir/descer, duplicar, importar foto, espelhar H/V, inverter, transformar, mesclar, achatar, limpar e excluir.
- **Fundo Transparente (xadrez), Branco ou Colorido** ao criar e a qualquer momento no editor; exportação **PNG preserva transparência real**.

### ☰ Menu Organizado & Desfazer/Refazer na Barra Principal
- **Desfazer** e **Refazer** grandes e sempre visíveis na barra principal.
- **Menu organizado** com: **Guardar imagem (PNG transparente / JPG)**, **Salvar**, **Salvar como...** (com nome e formato escolhidos), **Adicionar foto (Galeria/Câmera)**, **Duplicar projeto**, **Excluir projeto**, **Janela de Referência**, **Tela** e **Configurações**.

---

## 📦 Build Android e Web

- **Android (`com.nyart.app`, `versionName 2.0.0`, `versionCode 3`)**: compatível com instalação por cima da `v1.0.1` usando a mesma assinatura debug.
- **GitHub Actions**: tags `v*` geram o APK `Nyart-vX.Y.Z.apk` e criam a Release; o workflow de Pages publica a pasta `/web`.
- **Versão Web/PC**: abra `/web/index.html` ou acesse via GitHub Pages.
