# Design v10 — Liquid Glass & UX Expressiva

Sistema visual inspirado em **iOS Liquid Glass**, **Samsung One UI 7/8**, **Android Material 3 Expressive**, **Phantom**, **Trust Wallet**, **Uniswap** e **Trezor**.

## Camadas de vidro (`ui/theme/Glass.kt`)
- **`GlassTier`** (`HERO`, `CARD`, `INNER`, `PILL`): controla opacidade do preenchimento, intensidade do reflexo superior e contraste da borda direcional sem aplicar blur sobre texto.
- **`Modifier.liquidGlass(shape, tier, accentTint)`**: aplica sombra suave, gradiente translúcido, brilho especular nos 42% superiores e borda linear direcional (`glassBorderTop` → `glassBorderBottom`).
- **`AmbientAura`**: brilho radial sutil atrás de cabeçalhos principais, com transição de cor por sentimento e desativado automaticamente em `LocalLowPower`.
- **`InsetGlassGroup`**: contêiner em vidro recuado para listas de ativos e detalhamentos com divisores `Hairline`.

## Temas e Paleta (`ui/theme/Theme.kt`)
- **Escuro (`NAVY`):** Obsidian Glass (`#07080D`, cartões `#181C2B` → `#0F121D`, acento íris `#8B7CFF`, ganho `#22E58B`, perda `#FF4D6A`).
- **Preto (`AMOLED`):** OLED Smoked Glass (`#000000`, cartões `#10121A` → `#08090E`).
- **Claro (`LIGHT`):** Porcelana One UI 8 (`#F1F4F9`, cartões `#FFFFFF` → `#F7F9FD`, tinta `#0D1117`, acento `#5B4CE6`).
- **Paleta de alocação:** 10 cores fintech (`Palette.chart` / `Palette.chartLight`) usadas no `Donut` e nas legendas da `AnalysisScreen`.

## Componentes e Gráficos
- **Dock flutuante (`AppRoot.kt`):** barra inferior suspensa (`RoundedCornerShape(34.dp)`) com lente líquida deslizante animada por mola.
- **Kit (`Kit.kt`):** `CpCard` com `accentTint`, `ActionButton` em squircle de vidro, `ChangePill` em cápsula circular com borda luminosa, `RangeChips` e `Segments` com trilho em vidro.
- **Gráficos (`Charts.kt`):** curvas cúbicas suaves em `LineChart` e `PnlChart` (mantendo degraus em lacunas > 3× o passo mediano), preenchimento em degradê vertical, marcador de scrub com halo e `Donut` com destaque na fatia selecionada.
