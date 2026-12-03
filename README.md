<div align="center">

<img src="design/icon/ic_launcher_512.png" width="112" alt="Ícone do CoinPortracker" />

# CoinPortracker

**Portfólio cripto privado, somente leitura (watch-only) e open source para Android.**

![Versão](https://img.shields.io/badge/vers%C3%A3o-14.0.0-F5F5F7?style=flat-square&labelColor=0A0A0B)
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

## Novidades da 14.0.0 — "Noir Glass"

Redesenho completo da interface, sem mudar dados, cálculos ou recursos.

- **Preto, grafite e branco** nos três temas (`Escuro`, `Preto`, `Claro`). Verde e vermelho ficam reservados a lucro e prejuízo.
- **Vidro com desfoque real** no dock flutuante e nos chips sobre o banner (`RenderEffect` no Android 12+, véu translúcido no Android 8–11).
- **Dock reconstruído** com lente que estica na direção do movimento e assenta por mola.
- **Movimento com molas do Material 3 Expressive** em toda a navegação, sem regressão de fluidez.
- **Gráficos monocromáticos**, rosca de alocação em escala de cinzas, seletores em cápsula e interruptores legíveis em qualquer estado.
- **Ícone novo**, em vetor: "C" em pincelada com seta ascendente, adaptativo e com camada para ícones temáticos.

Detalhes em [CHANGELOG.md](CHANGELOG.md).

<div align="center">
<img src="docs/screenshots/lucro_prejuizo.jpg" width="200" alt="Lucro e prejuízo" />&nbsp;
<img src="docs/screenshots/ativo_detalhe.jpg" width="200" alt="Detalhe do ativo" />&nbsp;
<img src="docs/screenshots/ajustes.jpg" width="200" alt="Ajustes" />&nbsp;
<img src="docs/screenshots/inicio_tema_claro.jpg" width="200" alt="Tema claro" />
</div>

## Funcionalidades

| Área | O que faz |
|---|---|
| **Início** | Patrimônio total, variação em 24 h, Resultado real, atalhos `Receber`, `Contábil`, `Mercado` e `Carteiras`, gráfico interativo (`1D`–`Tudo`), Metas e banner com foto, GIF ou vídeo. |
| **Ativos** | Lista por ativo, rede, carteira e ocultos; preço médio, histórico e Posição total de cada ativo. |
| **Lucro e prejuízo** | Resultado calculado a partir do **Preço do portfólio** informado, com rendimentos de staking mostrados à parte, desempenho por período e por ativo. |
| **Análise** | Rosca de alocação por ativo, rede e carteira, melhores e piores ativos e resumo de staking. |
| **Atividade** | Histórico on-chain classificado (entradas, saídas, swaps, rendimentos, transferências entre contas próprias), com busca e filtros. |
| **Carteiras** | Watch-only para Bitcoin, Solana, Ethereum, Base, Arbitrum, Optimism, Polygon, BNB Chain, Avalanche, Litecoin, Dogecoin, Tron, XRP, Cardano, TON, Stellar, Cosmos, Near, Sui e Aptos, além de carteiras manuais. |
| **Contábil** | Livro de operações, importação e exportação CSV/JSON e informe de Bens e Direitos com regras fiscais editáveis. |
| **Alertas** | Alertas de preço e de variação do portfólio processados no próprio aparelho. |
| **Web Host (PC)** | Painel somente leitura no navegador da rede local, com pareamento por QR ou código. |
| **Segurança e backup** | Bloqueio por biometria, proteção de tela, ocultar saldos e backup completo criptografado (`.cptbk`) que restaura carteiras, histórico, staking, mídia, ajustes e regras fiscais. |

## Instalação

> [!IMPORTANT]
> A 14.0.0 é assinada com a chave de release do projeto. As versões 10.0.0 a 13.0.0 usaram chaves de uso único, então o Android não instala a 14.0.0 por cima delas. Antes de atualizar, exporte o **backup completo criptografado** em *Ajustes → Segurança e backup*, desinstale a versão antiga, instale a 14.0.0 e restaure o backup.

1. Baixe `CoinPortracker.apk` na [release mais recente](https://github.com/ChristopherKirstusCamargo/CoinPortracker/releases/latest) ou em [`release/`](release/CoinPortracker.apk).
2. Confira o SHA-256 contra [`release/CoinPortracker.apk.sha256`](release/CoinPortracker.apk.sha256):
   ```text
   05f3e7cc0704da3cdf118095a384b70c293db758deb51d5721c3177eaa090ccc  CoinPortracker.apk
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
- [Segurança](docs/SECURITY.md) · [Política de segurança](SECURITY.md) · [Web Host](docs/WEBHOST.md)
- [Regras fiscais](docs/TAX_RULES.md) · [Super-resolução local](docs/SUPER_RESOLUTION.md) · [Ativos binários](docs/BINARY_ASSETS.md)
- [Licenças de terceiros](docs/licenses) · [Changelog](CHANGELOG.md)

## Contribuição

Issues e pull requests são bem-vindos. Antes de abrir um PR, rode `./gradlew testDebugUnitTest lintDebug`. Vulnerabilidades devem ser reportadas conforme o [SECURITY.md](SECURITY.md).

Licenciado sob [Apache-2.0](LICENSE).

---

## English

**CoinPortracker** is a private, watch-only, open-source crypto portfolio tracker for Android, built with Kotlin and Jetpack Compose.

- **Watch-only and local-first:** public addresses only; private keys and seed phrases are rejected. Data stays on the device, encrypted with SQLCipher (AES-256) and the Android Keystore. No account, no ads, no telemetry.
- **14.0.0 "Noir Glass":** a complete redesign in black, graphite and white; real backdrop blur on the floating dock and banner chips (RenderEffect on Android 12+, translucent fallback on 8–11); Material 3 Expressive spring motion; monochrome charts; a new vector app icon with a themed-icon layer.

### Install and verify

- **APK:** [latest release](https://github.com/ChristopherKirstusCamargo/CoinPortracker/releases/latest) or [`release/CoinPortracker.apk`](release/CoinPortracker.apk)
- **APK SHA-256:** `05f3e7cc0704da3cdf118095a384b70c293db758deb51d5721c3177eaa090ccc`
- **Signing certificate SHA-256:** `567740b090706df5666afbc63c02b1ed484d9bf152d3338c35c2ec8197b3d85c`

Versions 10.0.0–13.0.0 were signed with single-use keys. To upgrade, export the encrypted full backup, uninstall, install 14.0.0 and restore.

### Build and test

```bash
./gradlew testDebugUnitTest lintDebug assembleRelease
```

Licensed under [Apache-2.0](LICENSE).
