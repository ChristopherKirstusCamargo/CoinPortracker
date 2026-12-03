# CoinPortracker 14.0.0 — plano de design ("Noir Glass")

Objetivo: uma mudança visual extrema, mas coerente, em todas as telas, sem tocar em dados, cálculos ou recursos.
Regras fixas: preto e branco, escuro, sóbrio, minimalista; vidro com desfoque real; molas fluidas; interruptores
desligados continuam com aparência ativa (cinza só quando desabilitado); nenhum texto de desenvolvedor na interface.

## 1. O que a pesquisa trouxe

### Apple Liquid Glass (iOS 26, HIG "Materials" e WWDC25 "Meet Liquid Glass")
- O vidro é a **camada funcional** (navegação e controles) que flutua sobre o conteúdo; o conteúdo usa materiais
  padrão. Não encher a camada de conteúdo de vidro → no app: vidro com desfoque real no dock, nos controles
  flutuantes e nos chips sobre o banner; cartões usam "material padrão" (fosco, sem blur por item) para manter 120 Hz.
- Variante *regular* (desfoca + ajusta luminância, para texto) e *clear* (mais transparente, sobre mídia, com
  escurecimento de ~35% se o fundo for claro) → chips sobre GIF/foto usam a variante clear com véu escuro.
- Lente/refração: borda que concentra luz; realce especular que segue a geometria; ao crescer, o vidro fica
  "mais grosso" (sombra mais funda) → borda especular direcional (topo-esquerda clara → base escura), faixa de luz
  interna no topo e na base, contorno externo fino escuro.
- Cor é rara: tinta só em ações primárias/estado; o resto monocromático → acento branco; verde/vermelho só
  para lucro/prejuízo.

### X (app) — linguagem visual
- Canvas preto puro (Lights Out #000) ou "Dim"; divisórias de 1 px #2F3336; texto branco e metadados cinza #71767B;
  hierarquia por peso (títulos 17–20/700, corpo 15/400), sem decoração; densidade de informação.
- Movimento curto e funcional (100–300 ms), micro-interações com escala + háptico, contadores que "rolam".
- Aplicação: paleta neutra (sem tom azul/violeta), hairlines no lugar de caixas onde der, títulos fortes,
  seleção em cápsula branca com texto preto (como os filtros do X), ícones de contorno → preenchidos quando ativos.

### Material You / Material 3 Expressive
- Movimento por **molas**: tokens *spatial* (posição/tamanho/forma, podem passar do alvo) e *effects*
  (opacidade/cor, amortecimento 1.0, nunca passam do alvo). Expressive: spatial default ζ 0.8 / k 380,
  fast ζ 0.6 / k 800, slow ζ 0.8 / k 200; effects default ζ 1 / k 1600, fast ζ 1 / k 3800, slow ζ 1 / k 800.
- Morfologia de forma: componentes mudam de forma ao serem tocados/selecionados.
- Cor dinâmica: o app é monocromático por regra do projeto, então a cor dinâmica do sistema **não** é usada
  na interface; ela aparece só no ícone temático (camada monocromática do ícone adaptativo).

### Fluidez (Compose)
- Ler estado animado só nas fases de layout/desenho (`graphicsLayer {}`, `offset {}`, `drawBehind {}`),
  `drawWithCache` para pincéis, nada de alocação por quadro, release com R8 + Baseline Profile (profileinstaller
  já incluso), listas com `key`/`contentType`, voltar preditivo (`enableOnBackInvokedCallback` já ligado; as
  transições pop do NavHost acompanham o gesto), shared elements já usados em ativo/posição.
- Desfoque real: `RenderEffect` (API 31+) via biblioteca Haze 1.5.4 (compatível com Compose 1.7 do projeto);
  abaixo da API 31 usa véu translúcido (fallback automático), minSdk 26 preservado.

## 2. Sistema "Noir Glass"

| Token | Grafite (padrão) | AMOLED | Claro |
|---|---|---|---|
| Fundo | #0A0A0B | #000000 | #F2F2F3 |
| Cartão | #141416 | #0D0D0E | #FFFFFF |
| Elevado | #1C1C1F | #161618 | #E9E9EB |
| Hairline | #2A2B2E | #232325 | #DADADD |
| Texto | #F5F5F7 | #F5F5F7 | #0A0A0B |
| Secundário | #A1A1A6 | #A1A1A6 | #5A5A60 |
| Acento | branco | branco | preto |
| Lucro / Prejuízo | #34C77B / #F2555A | idem | #0E8F52 / #D02F3A |

- Gráficos: linha branca (preta no claro) com preenchimento em degradê; alocação em escala de cinzas com
  intervalos entre fatias.
- Tipografia: Inter / Inter Display; saldo com tracking apertado; títulos de tela 22/700 estilo X.
- Formas: cantos contínuos maiores (cartão 28 dp, dock 36 dp, chips em cápsula).
- Vidro: `liquidGlass` monocromático com borda especular direcional, faixa de luz interna e contorno escuro;
  `glassBackdrop` (Haze) com desfoque real para dock e chips sobre o banner.
- Interruptores: ligado = trilho branco + polegar preto; desligado (ativo) = trilho transparente com contorno
  branco forte e polegar branco; desabilitado = cinza 38%.
- Movimento: `Motion.spatial*` e `Motion.effects*` com os tokens Expressive; troca de tela com deslize por mola
  + fade por mola sem overshoot; lente do dock que estica na direção do movimento (efeito "líquido") e assenta.

## 3. Por tela
- **Início**: banner com chips em vidro clear desfocando a mídia; saldo maior e mais limpo; ações
  Receber/Contábil/Mercado/Carteiras em botões circulares de vidro; gráfico monocromático; cartões foscos.
- **Ativos / Análise / Atividade / Ajustes**: cabeçalhos estilo X, filtros em cápsula branca deslizante,
  listas em vidro recuado com hairlines, rosca em escala de cinzas.
- **Dock**: flutuante, desfoque real do conteúdo que passa por baixo, lente branca translúcida que estica.
- **Detalhe de ativo, Posição, Lucro e prejuízo, Contábil, Carteiras, Receber, Mercado, Alertas, Metas,
  Banner, Web Host, Segurança, Sobre**: herdam o sistema (vidro, chips, interruptores, tipografia, paleta).
- **Ícone**: refeito do zero em vetor: C em pincelada branca com seta ascendente sobre preto
  (adaptativo + monocromático + PNG 512).
