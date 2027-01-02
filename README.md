# Nyart v2.3.1 💗  Ao clicar em Pincel/lápis/borracha etc. na lateral, os tipos abrem ao lado da ferramenta (não só embaixo), no design rosinha, com camadas escondidas e menu atualizado. Publicado por cima no mesmo link plain: https://blogeaimenina.github.io/nyart/  ---  # Nyart v2.2.0 💗

Baixar o APK (link direto):
https://github.com/blogeaimenina/nyart/releases/download/v2.3.1/Nyart-v2.3.1.apk

Design anterior bonitinho rosa/roxo de volta (painel como estava), com laterais recolhíveis de ferramentas e de camadas em miniatura, cor de fundo da camada, + camada, cadeado, opacidade, excluir, adicionar foto com extrair linhas (pintar na camada de baixo), olhinho, pincel/lápis/tinteiro/borracha e vários tipos de caneta, espessura/opacidade/cor e botão Atualizar app dentro do app.

Nuvem honesta: os desenhos ficam no aparelho; a sincronização em nuvem (Firebase) só funciona quando configurada e com login, senão tudo continua local. Backup/compartilhar usa os arquivos e apps que você escolher. Atualizar abre a página da versão mais nova e o Android confirma a instalação.

---

# Nyart v2.1.0 🎨

App de desenhar e pintar **grátis, leve e em português**, para Android e PC/web. Feito para ser simples de mexer: o desenho ocupa a tela e as ferramentas ficam **recolhidas na lateral** — só abrem quando tocas num ícone.

## 📥 Baixar / abrir

- **Android (APK):** https://github.com/blogeaimenina/nyart/releases/download/v2.3.1/Nyart-v2.3.1.apk
- **PC / web:** https://blogeaimenina.github.io/nyart/

## ✨ O que mudou na 2.1.0

- Menu e ferramentas recolhidos numa barrinha lateral; canvas livre, sem painéis sempre abertos a ocupar a tela.
- **Camadas claras:** botões grandes **➕ Camada nova**, **➕ Adicionar outra camada**, **🖼️ Adicionar foto** e **🗑️ Excluir camada**; miniatura de cada camada, 👁️ mostrar/ocultar, 🔒 trancar, opacidade, subir/descer, duplicar, juntar e fundo **branco / transparente / colorido**.
- **Ferramentas:** pincel, lápis de esboço, borracha, balde/tinteiro, conta-gotas, borrar, desfoque, varinha, laço, transformar, filtro, caneta especial, vetor/formas, texto, divisor de quadros e tela (enquadrar, espelhar, rodar, tamanhos).
- **26 pincéis** com miniatura do traço, por categorias (Lápis, Caneta, Pintura, Aquarela, Especial), com espessura, opacidade, estabilizador e ponta no início/fim do traço.
- **Aprender a desenhar:** estabilizador, camada de esboço leve, simetria (vertical, horizontal, as duas, radial), régua reta, grade, referência flutuante, extrair linha **Branco / Preto / Médio**, **Linha acima / Pintura abaixo** e balde que **para na linha**.
- **Menu:** desenho novo, guardar, salvar foto PNG, salvar como, adicionar foto, duplicar, excluir, meus desenhos, desfazer/refazer e zoom de pinça com 2 dedos.

## ☁️ Nuvem — estado honesto

**A nuvem NÃO sincroniza ainda.** Não há projeto Firebase ligado ao app: falta criar o projeto gratuito, ativar login e base de dados, pôr a configuração (`google-services.json` / config web) e as regras de segurança. Sem isso, nada é enviado para a internet.

Por agora, os desenhos guardam **neste aparelho/navegador** e há **exportar/importar cópia de segurança** em ficheiro no menu.

## ⚠️ Limites honestos

- Palma da mão: se uma caneta for detetada, toques de um dedo são ignorados. Sem caneta, o aparelho não distingue palma de dedo — não é rejeição de palma profissional.
- Vetor são formas simples (linha, retângulo, estrela…), não curvas editáveis ponto a ponto.
- Limpar os dados do app/navegador pode apagar desenhos guardados: exporta cópia ou foto PNG.
- **Não foi testado no tablet da Tanny.**

## 🛠️ Como é feito

Um único ficheiro leve (`web/index.html`) serve a versão web/PC e vai dentro do APK Android. Publicação automática e gratuita com GitHub Actions + GitHub Pages. Sem nada pago.
