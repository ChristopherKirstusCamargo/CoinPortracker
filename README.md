<div align="center">

<img src="design/icon/ic_launcher_512.png" width="112" alt="Ícone do CoinPortracker" />

# CoinPortracker

**Portfólio cripto privado, somente leitura (watch-only) e open source para Android.**

![Versão](https://img.shields.io/badge/vers%C3%A3o-15.0.2-F5F5F7?style=flat-square&labelColor=0A0A0B)
![Android](https://img.shields.io/badge/Android-8.0%2B-F5F5F7?style=flat-square&labelColor=0A0A0B)
![Stack](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-F5F5F7?style=flat-square&labelColor=0A0A0B)
![Licença](https://img.shields.io/badge/Licen%C3%A7a-Apache--2.0-F5F5F7?style=flat-square&labelColor=0A0A0B)

[Baixar APK](https://github.com/ChristopherKirstusCamargo/CoinPortracker/releases/latest) · [Changelog](CHANGELOG.md) · [English](#english)

<br/>

<img src="docs/screenshots/inicio.jpg" width="200" alt="Início" />&nbsp;
<img src="docs/screenshots/ativos.jpg" width="200" alt="Ativos" />&nbsp;
<img src="docs/screenshots/analise.jpg" width="200" alt="Análise" />&nbsp;
<img src="docs/screenshots/atividade.jpg" width="200" alt="Atividade" />

</div>

---

## Visão geral

O CoinPortracker reúne carteiras, redes e posições de staking em um só lugar, **sem conta, sem nuvem, sem anúncios e sem pedir frase-semente ou chave privada**.

- **Watch-only:** apenas endereços públicos. Chaves privadas e frases de 12/24 palavras são recusadas na entrada.
- **Local-first e cifrado:** os dados ficam no aparelho, em **SQLCipher (AES-256)** com chave protegida pelo **Android Keystore**.
- **Direto da fonte:** saldos, histórico on-chain, cotações e staking vêm de endpoints públicos via HTTPS, sem servidor intermediário.
- **Sem telemetria:** nenhum dado de uso sai do aparelho.

## Novidades da 15.0.2

- **Estabilidade em alta volatilidade:** eliminada a alternância entre cotações ao vivo (Kraken) e cache atrasado (DefiLlama) em movimentos bruscos de mercado (>8%–12%), com banda morta de `0,01%` e flush suavizado de `2 s` no WebSocket.
- **Gráfico de 30 dias & Resultado real:** corrigido o travamento em `R$ 0,00` quando a série histórica falha e garantido o recálculo imediato ao alterar `"Quanto você pagou"`.

## Novidades da 15.0.1

- **Painel no PC:** os logos de SOL, BTC e dos demais ativos conhecidos aparecem em todas as visões, com as mesmas imagens do app (arquivos locais, funcionam offline). Quando não há ícone, o painel mostra um círculo com as iniciais.

## Novidades da 15.0.0

- **Contábil completo:** Resumo, Aquisições, Vendas, Rendimentos, Declaração e Exportar. As compras saem automaticamente das entradas on-chain, pelo preço histórico do dia (marcadas como *estimado*). Um extrato CSV de corretora pode ser importado para ter o custo exato.
- **Regras brasileiras:** custo médio, Bens e Direitos em 31/12, vendas mensais com isenção de R$ 35 mil, apuração no formato do GCAP e rendimentos de staking. Transferências entre carteiras próprias e saques ou envios de corretora não contam como compra nem venda.
- **Gráficos precisos:** o toque é imediato, sem toque longo. O cursor encaixa no ponto mais próximo, com tique háptico leve, e o arraste vertical continua rolando a página.
- **Dock mais alto**, com ícones mais fortes e lente por mola que estica com a velocidade.
- **Saldo sempre na base do banner**, em qualquer altura.
- **Ajustes** com nomes curtos e blocos mais limpos.
- **Cartão de compartilhamento** redesenhado, com modo discreto e exportação em 2160×2700.
- **Painel no PC:** dashboard de mesa somente leitura com dez visões.

Detalhes em [CHANGELOG.md](CHANGELOG.md).

<div align="center">
<img src="docs/screenshots/contabil.jpg" width="200" alt="Contábil" />&nbsp;
<img src="docs/screenshots/contabil_aquisicoes.jpg" width="200" alt="Aquisições" />&nbsp;
<img src="docs/screenshots/ajustes.jpg" width="200" alt="Ajustes" />&nbsp;
<img src="docs/screenshots/cartao.jpg" width="200" alt="Cartão de compartilhamento" />
<br/><br/>
<img src="docs/screenshots/painel_pc.jpg" width="820" alt="Painel no PC" />
</div>

### Contábil: de onde vem o custo

| Fonte | Quando é usada | Precisão |
|---|---|---|
| **Corretora** | Compra presente em um extrato CSV importado | Exata (valor do extrato) |
| **Blockchain** | Entrada on-chain sem compra correspondente no extrato | Estimada: preço histórico × câmbio do dia |
| **Staking** | Recompensa recebida | Estimada pelo preço do dia, declarada como rendimento |
| **Saldo inicial** | Posição que o histórico não explica | Estimada |

Se o **Valor investido** estiver preenchido, os lotes estimados são ajustados para somar esse total, e os lotes de extrato não mudam. O restante do app (Início, Ativos, Lucro e prejuízo) continua usando o Valor investido como base do resultado, porque ele não depende de o histórico on-chain estar completo. O Resumo do Contábil mostra a conciliação entre as duas bases.

**Extratos aceitos:** Binance (ordens spot e "Comprar cripto") e Coinbase têm leitura dedicada. Mercado Bitcoin, Foxbit e outras corretoras são lidas pelo mapeamento genérico de colunas (data, ativo ou par, lado, quantidade, preço ou total, taxa), em português ou inglês. Os extratos ficam no aparelho e entram no backup criptografado.

> O informe é uma ajuda para a declaração e não substitui um contador nem o programa da Receita Federal.

## Funcionalidades

| Área | O que faz |
|---|---|
| **Início** | Patrimônio total, variação em 24 h, Resultado real, atalhos `Receber`, `Contábil`, `Mercado` e `Carteiras`, gráfico interativo (`1D`–`Tudo`), Metas e banner com foto, GIF ou vídeo. |
| **Ativos** | Lista por ativo, rede, carteira e ocultos; preço médio, histórico e Posição total de cada ativo. |
| **Lucro e prejuízo** | Resultado calculado a partir do **Valor investido** informado, com rendimentos de staking mostrados à parte, desempenho por período e por ativo. |
| **Análise** | Rosca de alocação por ativo, rede e carteira, melhores e piores ativos e resumo de staking. |
| **Atividade** | Histórico on-chain classificado (entradas, saídas, swaps, rendimentos, transferências entre contas próprias), com busca e filtros. |
| **Carteiras** | Watch-only para Bitcoin, Solana, Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Avalanche, Litecoin, Dogecoin, Tron, XRP, Cardano, TON, Stellar, Cosmos, Near, Sui e Aptos, além de carteiras manuais. |
| **Contábil** | Lotes pela blockchain e por extrato de corretora, custo médio, vendas mensais com isenção, GCAP, staking, Bens e Direitos e exportação CSV/PDF. |
| **Alertas** | Alertas de preço e de variação do portfólio processados no próprio aparelho. |
| **Painel no PC** | Dashboard de mesa somente leitura na rede local (Patrimônio, Gráficos, Alocação, Ativos, Carteiras, Atividade, Lucro e prejuízo, Contábil, Metas, Staking), com pareamento por QR ou código. |
| **Segurança e backup** | Bloqueio por biometria, proteção de tela, ocultar saldos e backup completo criptografado (`.cptbk`) que restaura carteiras, histórico, staking, mídia, ajustes e regras fiscais. |

## Instalação

> [!IMPORTANT]
> A 15.0.2 usa a mesma chave de release da 15.0.1, da 15.0.0 e da 14.0.0 e instala por cima delas. As versões 10.0.0 a 13.0.0 usaram chaves de uso único. Se você usa uma delas, exporte o **backup completo criptografado** em *Ajustes → Segurança e backup*, desinstale, instale a 15.0.2 e restaure o backup.

1. Baixe `CoinPortracker.apk` na [release mais recente](https://github.com/ChristopherKirstusCamargo/CoinPortracker/releases/latest) ou em [`release/`](release/CoinPortracker.apk).
2. Confira o SHA-256 contra [`release/CoinPortracker.apk.sha256`](release/CoinPortracker.apk.sha256):
   ```text
   e8da2e4c64951aaa1695d928d0d3eabd505b40cabc7382d299ad2b8adaa383b8  CoinPortracker.apk
   ```
3. Confira o certificado (`apksigner verify --print-certs CoinPortracker.apk`):
   - SHA-256: `567740b090706df5666afbc63c02b1ed484d9bf152d3338c35c2ec8197b3d85c`
   - SHA-1: `e4c213e85fd214d44620c17a1037b41c86b97425`
4. Instale no Android 8.0 ou superior, permitindo a instalação de apps desconhecidos se solicitado.

## Compilar do código-fonte

Requisitos: **JDK 17** e **Android SDK 35**.

```bash
git clone https://github.com/ChristopherKirstusCamargo/CoinPortracker.git
cd CoinPortracker
echo "sdk.dir=/caminho/para/android-sdk" > local.properties
./gradlew testDebugUnitTest   # testes unitários
./gradlew lintDebug           # lint
./gradlew assembleRelease     # APK de release (assinatura de debug se não houver keystore.properties)
```

Testes opcionais: `-Plive=true` consulta as redes reais; `-Pshots=true -PshotsDir=<pasta>` renderiza as capturas de tela na JVM.

## Arquitetura e design

- Kotlin, Jetpack Compose e Material 3; Room + SQLCipher; WorkManager para sincronização e alertas.
- Sistema visual em [`ui/theme`](app/src/main/java/com/coinportracker/ui/theme): `Theme.kt` (paleta e tipografia), `Glass.kt` (materiais de vidro), `Motion.kt` (tokens de mola).
- Ícone gerado por script em [`design/icon`](design/icon) (SVG, PNG 512 px e prévia em máscaras):

<img src="design/icon/preview.png" width="520" alt="Prévias do ícone" />

## Documentação

- [Design Noir Glass (v14)](docs/DESIGN_V14.md) · [Arquitetura](docs/ARCHITECTURE.md) · [Método do P&L](docs/PNL_METHOD.md) · [APIs e limites](docs/APIS.md)
- [Segurança](docs/SECURITY.md) · [Política de segurança](SECURITY.md) · [Painel no PC](docs/WEBHOST.md)
- [Regras fiscais](docs/TAX_RULES.md) · [Super-resolução local](docs/SUPER_RESOLUTION.md) · [Ativos binários](docs/BINARY_ASSETS.md)
- [Licenças de terceiros](docs/licenses) · [Changelog](CHANGELOG.md)

## Contribuição

Issues e pull requests são bem-vindos. Antes de abrir um PR, rode `./gradlew testDebugUnitTest lintDebug`. Vulnerabilidades devem ser reportadas conforme o [SECURITY.md](SECURITY.md).

Licenciado sob [Apache-2.0](LICENSE).

---

## English

**CoinPortracker** is a private, watch-only, open-source crypto portfolio tracker for Android, built with Kotlin and Jetpack Compose.

- **Watch-only and local-first:** public addresses only; private keys and seed phrases are rejected. Data stays on the device, encrypted with SQLCipher (AES-256) and the Android Keystore. No account, no ads, no telemetry.
- **15.0.2:** unified the live-quote sanity threshold at `35%` across HTTP and Kraken WebSocket (stopping ±R$ 100–300 ping-pong oscillation against stale DefiLlama cache during flash crashes), added a `0.01%` stream deadband and `2 s` flush throttle, prevented `"Mercado em 30 dias"` from freezing at `R$ 0.00` when historical series fail, and ensured editing `"Quanto você pagou"` immediately recalculates charts.
- **15.0.1:** logos das moedas no painel no PC (SOL, BTC e demais ativos conhecidos), com fallback de iniciais.
- **15.0.0:**
  - A full accounting area: lots are derived from on-chain inflows at historical prices (estimated), with optional exchange CSV import for exact cost (Binance and Coinbase, plus a generic mapping for Mercado Bitcoin, Foxbit and others). It recognizes transfers between your own wallets and applies Brazilian average-cost rules (Bens e Direitos, the monthly R$ 35k exemption, GCAP, staking income).
  - Precise, immediate chart scrubbing with nearest-point snapping.
  - A taller dock with a velocity-stretched spring lens.
  - The balance stays pinned to the bottom of the banner at any height.
  - Renamed settings.
  - A redesigned share card with a discreet mode and 2160×2700 export.
  - A read-only desktop dashboard with ten views on the local network.
- **14.0.0 "Noir Glass":** a complete redesign in black, graphite and white, with real backdrop blur and spring motion.

### Install and verify

- **APK:** [latest release](https://github.com/ChristopherKirstusCamargo/CoinPortracker/releases/latest) or [`release/CoinPortracker.apk`](release/CoinPortracker.apk)
- **APK SHA-256:** `e8da2e4c64951aaa1695d928d0d3eabd505b40cabc7382d299ad2b8adaa383b8`
- **Signing certificate SHA-256:** `567740b090706df5666afbc63c02b1ed484d9bf152d3338c35c2ec8197b3d85c`

15.0.2 is signed with the same release key as 15.0.1, 15.0.0 and 14.0.0 and installs over them. Versions 10.0.0–13.0.0 used single-use keys. To upgrade from those, export the encrypted full backup, uninstall, install 15.0.2 and restore.

### Build and test

```bash
./gradlew testDebugUnitTest lintDebug assembleRelease
```

Licensed under [Apache-2.0](LICENSE).
