<div align="center">

<img src="app/src/main/assets/web/icon.svg" width="92" alt="CoinPortracker Logo" />

# CoinPortracker

**Portfólio cripto privado, somente leitura (watch-only) e open source para Android.**

![Version](https://img.shields.io/badge/vers%C3%A3o-13.0.0-4DF2D8?style=flat-square&labelColor=0B0E1A)
![Android](https://img.shields.io/badge/Android-8.0%2B-60A5FA?style=flat-square&labelColor=0B0E1A)
![Stack](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-8B5CF6?style=flat-square&labelColor=0B0E1A)
![License](https://img.shields.io/badge/Licen%C3%A7a-Apache--2.0-34D399?style=flat-square&labelColor=0B0E1A)
![Privacy](https://img.shields.io/badge/Watch--Only-Local--First-0B0E1A?style=flat-square&labelColor=131B33)

> 🇺🇸 [English](#english)

</div>

---

## O que é o CoinPortracker

O **CoinPortracker** acompanha todas as suas carteiras, redes e posições de staking em um só lugar — **sem conta, sem nuvem, sem anúncios e sem nunca pedir frase-semente ou chave privada**.

- **Watch-only de verdade:** você informa apenas endereços públicos. Chaves privadas e frases de 12/24 palavras são bloqueadas na entrada.
- **Local-first e cifrado:** tudo fica armazenado localmente com **SQLCipher (AES-256)** protegido pelo **Android Keystore**.
- **Direto da blockchain:** saldos, histórico on-chain, preços e staking vêm de endpoints públicos via HTTPS.
- **Visual Liquid Glass (v10):** superfícies translúcidas em camadas com bordas especulares direcionais, dock flutuante com lente líquida, grade bento e gráficos cúbicos suaves — inspirado em **iOS Liquid Glass**, **One UI 8**, **Android Material 3 Expressive**, **Phantom**, **Trust Wallet**, **Uniswap** e **Trezor**.

---

## Novidades da versão 13.0.0

- **Banner (GIF/foto) corrigido:** ao aumentar a altura do banner no Início, a arte expande livremente acima e o saldo permanece ancorado na parte inferior sobre um degradê de leitura suave (tanto no Início quanto na prévia ao vivo em Ajustes).

## Novidades da versão 12.0.0

- **Fluidez 120 Hz & Animações sempre ativas:** removido o `"Modo de baixo consumo"` e qualquer opção de desativar animações; `Motion.kt`, `Glass.kt` (`drawWithCache`) e `BottomBar` (`graphicsLayer`) foram otimizados para transições por mola e rolagem fluida sem engasgos.
- **Auditoria visual tela a tela:** corrigida a colisão do anel de Meta no Início (`GoalCard`), adicionado degradê suave no `PnlChart` e pontas arredondadas no `Donut`, corrigido o layout de redes em `Adicionar carteira` (`FlowRow` em pílulas), adicionados gradientes por token em `TokenIcon`, agrupamento por dia em `InsetGlassGroup` na `Atividade`, e controles `CpSwitch`/`RadioDot`/`SliderRow` com acento índigo luminoso.

## Novidades da versão 11.0.0

- **Ajustes limpos e agrupados:** 4 blocos coesos (`Portfólio`, `Aparência e mídia`, `Conexão e PC`, `Segurança e app`), sem seção de `"Dev"` exposta e sem controles manuais de intervalo — o saldo atualiza automaticamente na abertura com mínimo consumo de banda via WebSocket + ticks rápidos.
- **Web Host (PC) de nível executivo:** terminal web Liquid Glass com 7 abas (`Visão Geral`, `Ativos` + gaveta de detalhes, `Lucro & Prejuízo`, `Carteiras`, `Alocação` em rosca SVG, `Staking`, `Atividade`), exportação CSV, 3 temas (`Obsidian`, `Midnight`, `Aurora`), `WakeLock` + `WifiLock` e nova tela `WebHostScreen` no celular.
- **Nova identidade visual:** logo geométrico suave (`BrandMark` e ícones do launcher) e iconografia arredondada em todo o app.

## Novidades da versão 10.0.0

### Precisão de P&L, Lucro, Perda e Números
- **Staking ao vivo no Resultado real:** recompensas de SOL em stake agora são valorizadas pela cotação ao vivo de SOL (em vez de preço histórico fixo), mantendo `Resultado = valor atual − investido − rendimentos` consistente em todas as telas.
- **Gráfico reconciliado com o Resultado real:** a curva do gráfico desconta os rendimentos de staking excluídos do P&L para terminar exatamente em `invested + result`, evitando sinais contraditórios entre curva e destaque.
- **Moeda consistente nos gráficos (`BRL` × `USD`):** séries rebased em reais nunca exibem prefixo `US$` ao alternar a moeda ou arrastar o gráfico.
- **Desempenho por período dinâmico:** no Início, alternar entre `1D`, `1S`, `1M`, `1A` e `Tudo` atualiza o destaque com o ganho de mercado do período (e TWR %) junto ao resumo `Total vs investido`.
- **Precisão sub-intervalo no motor histórico:** `HistoryEngine` subdivide intervalos nos instantes exatos de depósitos, saques e swaps para capturar corretamente a variação de preço pós-movimento sem gerar ganho fantasma.
- **Rateio por ativo, carteira e rede:** cálculo de preço médio em posições com staking descontando recompensas, P&L proporcional por carteira e por rede no rateio, e inclusão do custo realizado de swaps no denominador do retorno total.
- **Inspeção interativa (scrub) em Lucro e prejuízo:** arrastar sobre o gráfico na tela dedicada exibe data, valor, P&L no ponto e retorno percentual.
- **Correções de formatação e Web Host:** proteção contra `NaN`/`Infinity`, sinais e rótulos dinâmicos (`Lucro` / `Perda` / `Resultado` alinhados ao arredondamento bancário de 2 casas) e correção do APR de staking no `WebSnapshot` (sem multiplicação indevida por 100×).

### Design Liquid Glass & UX Moderna
- **Sistema `Glass.kt`:** quatro níveis de vidro (`HERO`, `CARD`, `INNER`, `PILL`) com gradientes translúcidos, reflexo superior e bordas especulares direcionais sem desfoque sobre o texto.
- **Três temas refinados:** **Escuro** (Obsidian Glass), **Preto** (OLED Smoked Glass) e **Claro** (Porcelana One UI 8), além de aura atmosférica sutil por sentimento (alta/queda) que respeita o modo de baixo consumo.
- **Dock flutuante Liquid Glass:** barra inferior suspensa com lente líquida animada por mola expressiva.
- **Gráficos e rosca evoluídos:** curvas cúbicas suaves em `LineChart` e `PnlChart`, preenchimentos em degradê, marcador de scrub com halo e `Donut` com paleta fintech de 10 cores.
- **Cartões e listas modernos:** grade bento com altura uniforme, `InsetGlassGroup` para listas de ativos, botões de ação estilo Phantom e rótulos claros em todo o app.

---

## Funcionalidades principais

| Área | O que faz |
|---|---|
| **Início** | Patrimônio total com dígitos em rolo (`SlotText`), variação 24 h, pílula de Resultado real, ações rápidas, gráfico interativo (`1D`–`Tudo`), maiores altas/quedas e banner com GIF/vídeo/foto. |
| **Ativos & Posição total** | Lista agrupada por ativo, rede, carteira e ocultos; toque para abrir preço médio, histórico e a **Posição total** (soma saldo livre, stake nativo e outras carteiras + cartão quadrado 1080×1080 com GIF). |
| **Lucro e prejuízo** | Resultado real (principal × valor atual), scrub no gráfico, reconciliação com staking (`Total c/ staking`), lucro máximo, devolvido, maior queda, desempenho por período e por ativo. |
| **Análise** | Rosca interativa por ativo, rede e carteira, melhores/piores ativos desde a compra e resumo de staking. |
| **Carteiras** | Suporte watch-only para **Bitcoin, Solana, Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Avalanche, Litecoin, Dogecoin, Tron, XRP, Cardano, TON, Stellar, Cosmos, Near, Sui e Aptos**, além de carteiras manuais. |
| **Atividade** | Histórico on-chain classificado (entradas, saídas, swaps, rendimentos e transferências entre contas próprias), busca e filtros. |
| **Contábil** | Livro de operações manuais, importação/exportação CSV/JSON e informe fiscal com regras editáveis. |
| **Web Host (PC)** | Terminal web Liquid Glass com 7 abas (`Visão Geral`, `Ativos` + gaveta de detalhes, `Lucro & Prejuízo`, `Carteiras`, `Alocação` em rosca SVG, `Staking`, `Atividade`), CSV, 3 temas e pareamento por QR/código. |
| **Ajustes & Privacidade** | 4 blocos organizados (`Portfólio`, `Aparência e mídia`, `Conexão e PC`, `Segurança e app`), sincronização em tempo real automática na abertura e SQLCipher + Keystore + backup `.cptbk` cifrado. |

---

## Instalar pelo APK (v13.0.0)

> [!IMPORTANT]
> O APK oficial da **13.0.0** foi assinado com uma chave RSA 4096 de uso único, destruída após a assinatura. Se você já usa a **12.0.0** ou anterior, exporte o backup completo criptografado, desinstale a versão antiga, instale a **13.0.0** e restaure o backup.

1. Baixe [`release/CoinPortracker.apk`](release/CoinPortracker.apk) (ou da release `v13.0.0`).
2. **Confira o SHA-256 do arquivo** contra [`release/CoinPortracker.apk.sha256`](release/CoinPortracker.apk.sha256):
   ```text
   240886940e78ed1a269a98a6b9ec42236b8cb4c88147fc98c98f7753b6a26932  CoinPortracker.apk
   ```
3. **Confira o certificado de assinatura** (`apksigner verify --print-certs CoinPortracker.apk`):
   - **DN:** `CN=CoinPortracker 13.0.0, O=CoinPortracker, C=BR`
   - **SHA-256:** `9caa7d8b6853e7bbe77a7c0509c9d39cd294df95e7c29c8184dc9635dcbb6e11`
   - **SHA-1:** `e42a40e19ddd3bf23eb08942fb437bdac81a0339`
4. No Android **8.0+**, permita instalar apps desconhecidos se solicitado e conclua a instalação.

---

## Compilar do código-fonte

Requisitos: **JDK 17** e **Android SDK 35**.

```bash
git clone https://github.com/ChristopherKirstusCamargo/CoinPortracker.git
cd CoinPortracker
echo "sdk.dir=/caminho/para/android-sdk" > local.properties
./gradlew testDebugUnitTest      # suíte completa de testes unitários
./gradlew assembleDebug          # APK de debug
./gradlew assembleRelease        # APK de release (usa debug signing se não houver keystore.properties)
```

Testes opcionais: `-Plive=true` (consultas reais às redes) e `-Pshots=true` (renderização de capturas de tela na JVM).

---

## Documentação

- [Design Liquid Glass (v10)](docs/DESIGN_V10.md)
- [Método do P&L](docs/PNL_METHOD.md)
- [Arquitetura](docs/ARCHITECTURE.md)
- [APIs e limites](docs/APIS.md)
- [Segurança](docs/SECURITY.md) & [SECURITY.md](SECURITY.md)
- [Web Host](docs/WEBHOST.md)
- [Regras fiscais](docs/TAX_RULES.md)
- [Super-resolução local](docs/SUPER_RESOLUTION.md)
- [Ativos binários](docs/BINARY_ASSETS.md)
- [Changelog completo](CHANGELOG.md)

**Licença:** [Apache-2.0](LICENSE)

---

## English

**CoinPortracker** is a private, **watch-only**, open-source crypto portfolio tracker for Android built with Kotlin and Jetpack Compose (**v13.0.0**).

- **Watch-only & Local-first:** paste public addresses only; private keys and seed phrases are rejected. All data stays encrypted locally using SQLCipher (AES-256) and Android Keystore. No account, no ads, no telemetry.
- **v13.0.0 Banner Layout Fix:** anchored the Hero balance block (`Patrimônio total`, 24h change, `Resultado real`) to the bottom of the banner (`Arrangement.SpaceBetween`) with a refined bottom-focused `BannerFade`, so increasing GIF/photo height expands the artwork cleanly above without shifting the balance into the middle.
- **v12.0.0 120Hz Fluidity, Always-On Animations & Visual Audit:** removed low-power toggle and animation-disable options; recalibrated `Motion.kt` with spring physics, `Glass.kt` with `drawWithCache` zero-allocation rendering, `BottomBar` with `graphicsLayer` sliding lens, fixed `GoalCard` placement, gradient `PnlChart`, rounded `Donut`, `FlowRow` network pills in `AddWalletScreen`, vibrant `TokenIcon` gradients, and day-grouped `InsetGlassGroup` activity.

### Install & Verify (v13.0.0)
- **APK:** [`release/CoinPortracker.apk`](release/CoinPortracker.apk)
- **APK SHA-256:** `240886940e78ed1a269a98a6b9ec42236b8cb4c88147fc98c98f7753b6a26932`
- **Signing Cert SHA-256:** `9caa7d8b6853e7bbe77a7c0509c9d39cd294df95e7c29c8184dc9635dcbb6e11`
- **Signing Cert SHA-1:** `e42a40e19ddd3bf23eb08942fb437bdac81a0339`

If upgrading from **12.0.0** or earlier, export an encrypted full backup first, uninstall the old app, install **13.0.0**, and restore.

### Build & Test
```bash
./gradlew testDebugUnitTest
./gradlew assembleRelease
```

Licensed under [Apache-2.0](LICENSE).
