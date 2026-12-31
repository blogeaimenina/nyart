# 🎨 Nyart — Ateliê de Pintura e Desenho (Android + Web + Nuvem Gratuita)

**Nyart** é um editor de pintura e desenho leve, fofo e organizado (paleta rosa, lilás e menta, com modos claro, escuro e automático), feito em **Kotlin + Jetpack Compose** para Android — otimizado para tablets como o **Redmi Pad 2** (paisagem e retrato) — acompanhado de uma **versão Web para PC (`/web`)** pronta para hospedar gratuitamente no GitHub Pages e **sincronização opcional gratuita na nuvem** com Google + Firebase.

---

## ✨ Funcionalidades

### 🖌️ Ferramentas de Desenho
- **Caneta**, **Lápis** (textura leve de grafite), **Pincel macio**, **Marcador** (ponta chanfrada e translúcida sem manchas de emenda), **Aerógrafo (spray)** e **Borracha**.
- **Balde de tinta** (flood fill scanline rápido), **Conta-gotas** (amostra a cor composta de todas as camadas).
- **Formas** com prévia ao vivo: linha, retângulo, círculo, triângulo, estrela e coração (preenchido ou só contorno).
- **Texto**: fontes do sistema (padrão, serifada, monoespaçada, cursiva), tamanho, cor, negrito e itálico — toque na tela para posicionar.
- **Adesivos / Emojis**: grade tocável para carimbar na tela com tamanho ajustável.
- **Cores & Pincel**: paleta fofa pronta + seletor **HSV** e **RGB** + sliders de espessura e opacidade com prévia ao vivo do traço.

### 📚 Camadas de Verdade (Bitmap `ARGB_8888`)
- Adicionar camada transparente ou com cor, excluir, duplicar, reordenar (subir/descer), mostrar/ocultar, travar/destravar, opacidade por camada, renomear, mesclar com a de baixo e achatar tudo.
- Miniaturas reais de cada camada.
- Fundo configurável: **Branco**, **Transparente (xadrez)** ou **Colorido**.
- Tamanhos de tela: `1080×1080`, `1080×1350`, `1920×1080`, `1080×1920`, `2048×1536` e **A4 (`1240×1754`)**.

### 🖼️ Importação, Recorte & Extração de Lineart
- Importar foto da **Galeria** (Android Photo Picker, zero permissão de armazenamento) ou da **Câmera** como nova camada ajustada à tela.
- **Tirar fundo**: remove o fundo por flood fill a partir das bordas com tolerância ajustável e suavização, gerando transparência real.
- **Extrair linha (Lineart)**: extrai contornos escuros com limiar de luminância ajustável e suavização para uma **nova camada transparente travada no topo**, com opção automática de criar uma **camada transparente de pintura logo abaixo** para colorir sem cobrir as linhas!

### ✋ Zoom, Trava e Rejeição de Palma (Caneta Genérica)
- Zoom com pinça de 2 dedos + arrastar com 2 dedos, botões `+/-`, **Ajustar à tela** e botão **Travar zoom** (congela a folha enquanto você pinta).
- Durante um traço de 1 dedo/caneta, a página **nunca** se move.
- **Rejeição de palma**: ignora contatos com área/tamanho grande (`touchMajor`/`size`), bloqueia toques secundários durante o traço, modo **Só caneta** (`TOOL_TYPE_STYLUS`/`ERASER`), sensibilidade ajustável e suporte à pressão quando o hardware oferece.
  > **Aviso honesto:** a rejeição de palma por software ajuda muito com canetas capacitivas genéricas, mas rejeição perfeita de palma exige uma caneta ativa nativa (como Redmi Smart Pen).

### 💾 Offline-First, Exportação e Nuvem Gratuita
- **100% offline sem login**: projetos salvos localmente em `filesDir` (PNG lossless por camada + `project.json`), salvamento automático de rascunho para o botão **Continuar**, exportação **PNG/JPG** na Galeria (`MediaStore`) e **Compartilhar** (`FileProvider`).
- **Nuvem gratuita opcional**: login com Google (Firebase Auth + Firestore no plano Spark gratuito) com fila offline e sincronização automática quando a internet volta.

---

## 📦 Como baixar o APK pelo GitHub Actions

1. Acesse a aba **Actions** do repositório no GitHub e abra o workflow **Build Nyart Android APK** mais recente (ou execute manualmente clicando em **Run workflow**).
2. Baixe o artefato **`Nyart-debug-apk`** no final da página e instale o arquivo `.apk` no seu tablet ou celular Android.
3. Sempre que você publicar uma tag iniciada com `v` (ex.: `v1.0.0`), o workflow cria automaticamente uma **Release** no GitHub com o APK anexado para download direto!
4. O projeto compila no GitHub Actions **mesmo sem `app/google-services.json`** (modo 100% offline garantido sem necessidade de segredos).

---

## ☁️ Como configurar o Firebase gratuito (Nuvem Android + PC)

1. Acesse [console.firebase.google.com](https://console.firebase.google.com/) e crie um projeto gratuito (plano **Spark**, sem cartão de crédito).
2. Ative **Authentication → Sign-in method → Google**.
3. Crie um banco **Cloud Firestore** no modo de produção e publique as regras de segurança incluídas em `firestore.rules` deste repositório.
4. **No Android**:
   - Em *Configurações do projeto → Seus apps*, adicione um app Android com o pacote **`com.nyart.app`**.
   - Cadastre o certificado SHA-1 da sua chave de assinatura (ou use o debug keystore).
   - Baixe o arquivo **`google-services.json`** e coloque em **`app/google-services.json`**.
5. **Na versão Web (PC)**:
   - Em *Configurações do projeto → Seus apps*, adicione um app **Web (`</>`)** e copie o objeto `firebaseConfig`.
   - Em *Authentication → Settings → Authorized domains*, adicione o domínio do seu GitHub Pages (ex.: `seu-usuario.github.io`).
   - Abra o Nyart Web, clique em **☁️ Nuvem**, cole o JSON do `firebaseConfig`, informe o ID do banco Firestore (`(default)` ou o ID do seu banco) e clique em **Salvar configuração**.

---

## 💻 Versão Web para PC (`/web` no GitHub Pages)

A pasta `/web` contém o **Nyart Web Studio** em **HTML/CSS/JavaScript puro (sem build)**.

### Publicar grátis no GitHub Pages
1. No GitHub, abra **Settings → Pages**.
2. Em **Source**, selecione **GitHub Actions**.
3. O workflow `.github/workflows/pages.yml` publicará automaticamente a pasta `/web` no endereço `https://<seu-usuario>.github.io/<seu-repositorio>/`.

### Diferenças honestas entre Android e Web
- **Rejeição de palma avançada**: no Android, o Nyart lê `touchMajor`, `size` e `TOOL_TYPE_STYLUS` direto do `MotionEvent` do sistema. Nos navegadores de PC/tablet, as APIs web não expõem os mesmos dados brutos de palma em todos os dispositivos, então a versão Web foca no uso com mouse, mesa digitalizadora (Pointer Events com pressão) e atalhos de teclado (`Espaço` para arrastar, `Ctrl+Z`/`Ctrl+Y`).
- **Armazenamento local**: no Android, projetos ficam em `filesDir` como PNGs nativos; na Web, ficam no **IndexedDB** do navegador, com opção extra de exportar/importar arquivos portáteis **`.nyart.json`**.
- **Câmera**: a versão Web usa o seletor de arquivos do navegador (`Importar`), enquanto o Android oferece Photo Picker + captura direta da câmera.
