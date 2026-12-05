# Changelog

## 15.0.2 — 05/12/2026

**Estabilidade de cotações em alta volatilidade & gráfico de 30 dias.** Corrige a oscilação de saldo em quedas/altas bruscas, evita que `"Mercado em 30 dias"` trave em `R$ 0,00` e garante recálculo imediato ao alterar `"Quanto você pagou"`.

**Assinatura**
- Mesma chave de release da 15.0.1, 15.0.0 e 14.0.0 (certificado SHA-256 `567740b090706df5666afbc63c02b1ed484d9bf152d3338c35c2ec8197b3d85c`), então instala por cima da 15.0.1 (e das anteriores da série 14/15) sem desinstalar.
- SHA-256 do APK: `e8da2e4c64951aaa1695d928d0d3eabd505b40cabc7382d299ad2b8adaa383b8`.

**Correções**
- **Fim da oscilação ping-pong de saldo:** ampliado o limite de sanidade em [ChainPortfolioRepository.kt](app/src/main/java/com/coinportracker/data/ChainPortfolioRepository.kt) para `35%` (`MAX_LIVE_DIFF`) tanto no sync HTTP quanto no WebSocket da Kraken, impedindo que quedas/altas bruscas (>8%–12%) fiquem alternando entre a cotação ao vivo e o cache atrasado do DefiLlama.
- **Menos ruído na interface:** adicionada banda morta de `0,01%` (`MIN_STREAM_DELTA`) em `noteStreamPrices` e intervalo de `2 s` no flush do WebSocket em [ChainWatch.kt](app/src/main/java/com/coinportracker/onchain/ChainWatch.kt).
- **Mercado em 30 dias protegido:** em [HistoryRepository.kt](app/src/main/java/com/coinportracker/data/HistoryRepository.kt), quando a API histórica falha ou retorna vazia, o gráfico não exibe mais `R$ 0,00 (0,00%)` falso e recua para as fotos salvas do patrimônio.
- **Recálculo imediato ao editar total pago:** [MainViewModel.kt](app/src/main/java/com/coinportracker/ui/MainViewModel.kt) agora reage diretamente a `investedTotal` e `investedSince` e limpa o cache de séries no pull-to-refresh manual.

## 15.0.1 — 03/12/2026

**Painel no PC com logos das moedas.** Correção visível no dashboard de mesa: SOL, BTC e os demais ativos conhecidos passam a aparecer com o mesmo ícone já usado no app.

**Assinatura**
- Mesma chave de release da 15.0.0 e da 14.0.0 (certificado SHA-256 `567740b090706df5666afbc63c02b1ed484d9bf152d3338c35c2ec8197b3d85c`), então instala por cima da 15.0.0 (e da 14.0.0) sem desinstalar.
- SHA-256 do APK: `9ae944c9b8da67d5e26e23a51a7ed3eaabf292c8adc61b3408087aba5ddcfc4c`.

**Painel no PC**
- Logos de Solana, Bitcoin e dos outros nativos e tokens frequentes (ETH, USDC, USDT, JUP, stETH, ARB e as redes do app) vêm de arquivos locais, as mesmas imagens CoinGecko já usadas no aplicativo, e funcionam offline.
- Os ícones aparecem no Patrimônio, nos Ativos, na alocação, no Contábil, na Atividade, no lucro e prejuízo, no Staking, nas carteiras (marca da rede) e na gaveta de detalhes.
- Quando não há imagem embutida, o painel mostra um círculo com as iniciais do ativo, no mesmo espírito do fallback do app.
- Os logos são servidos só por GET em `/icons/…`. A API de dados continua apenas com GET, e o painel permanece somente leitura, sem controles.

## 15.0.0 — 03/12/2026

**Por que 15.0.0 (versão maior):** o Contábil passa a ter um subsistema novo, com lotes derivados da blockchain, importação de extratos de corretora, tabela de transferências e seis seções. O painel no PC vira um dashboard de mesa com dez visões, e os Ajustes mudam de nome em várias telas. Os dados atuais continuam compatíveis e o backup restaura normalmente. Como o volume de mudanças visíveis é grande, a versão sobe o número maior em vez de ser uma 14.1.

**Assinatura**
- Mesma chave de release da 14.0.0 (certificado SHA-256 `567740b090706df5666afbc63c02b1ed484d9bf152d3338c35c2ec8197b3d85c`), então instala por cima da 14.0.0 sem desinstalar.
- SHA-256 do APK: `de39097b8c1d0195152ba50c62d9d7be780a586932ce2dfce8c596954f48a338`.

**Contábil como área contábil de verdade**
- Seis seções: **Resumo**, **Aquisições**, **Vendas**, **Rendimentos**, **Declaração** e **Exportar**.
- **Lotes automáticos pela blockchain:** cada entrada on-chain de BTC ou SOL (e dos demais ativos acompanhados) vira um lote de compra, avaliado pelo preço histórico (USD) da hora da entrada vezes o câmbio USD/BRL do dia. Esses lotes aparecem marcados como **estimado**.
- **Importação de extrato (opcional) para custo exato:** aceita CSV da Binance (ordens spot, formato novo e antigo, e "Comprar cripto") e da Coinbase. Para Mercado Bitcoin, Foxbit e outras corretoras, usa um mapeamento genérico de colunas em português ou inglês (data, par/ativo, lado, quantidade, preço/total, taxa). Nada é digitado à mão, e linhas repetidas são ignoradas na reimportação.
- **Transferências reconhecidas:** movimentos entre carteiras próprias, saques da corretora para a carteira (casados com a compra importada, tolerância de 3%) e envios para a corretora (até 30 dias antes de uma venda). Nenhum deles conta como compra ou venda, e o saque herda o custo exato da compra.
- **Custo médio pelas regras brasileiras:** Bens e Direitos em 31/12 pelo custo de aquisição, vendas mensais com isenção de R$ 35.000,00 (soma de todos os criptoativos no mês), apuração de ganho no formato do GCAP e rendimentos de staking por ano.
- **Conciliação:** o Resumo compara o custo dos lotes com o **Valor investido** informado. Quando há valor investido, os lotes estimados são reescalados para fechar o total, e os lotes de extrato nunca mudam. A posição que o histórico não explica entra como "Saldo inicial · estimado".
- Exportação CSV e PDF com a coluna "Fonte" (Corretora, Blockchain, Staking, Saldo inicial), a seção "Transferências" e o resumo de custos. Os extratos importados entram no backup criptografado.
- **Base do resultado no resto do app:** Início, Ativos e Lucro e prejuízo continuam usando o **Valor investido**. Ele é o total que você declara ter aportado e não depende de o histórico on-chain estar completo. Os lotes servem à parte fiscal, e o Resumo mostra a diferença entre as duas bases.

**Gráficos com toque preciso**
- O scrub começa sem espera de toque longo. Um arraste horizontal curto (35% da folga padrão) ou manter o dedo parado por 90 ms já ativa o cursor, e o arraste vertical continua rolando a página.
- O cursor encaixa no ponto mais próximo pelo eixo x (busca binária), com valor e data exatos.
- O desenho fica no `drawWithCache` com caminhos pré-calculados. O índice do cursor é lido só na fase de desenho, então não há recomposição nem alocação por quadro.
- Tique háptico leve a cada troca de ponto, limitado a um a cada 30 ms.
- Vale para todos os gráficos: Início, detalhe do ativo, Lucro e prejuízo e Análise (na rosca, tocar numa fatia destaca a fatia).

**Início**
- O bloco do saldo fica ancorado na base do banner em qualquer altura, com um layout próprio (`BottomPinnedPanel`) no lugar de `Arrangement.SpaceBetween`. Um teste confere a posição para alturas de 120 a 420 dp.

**Dock**
- Mais alto (76 dp), ícones preenchidos maiores e rótulos em negrito.
- A lente em cápsula se move por mola mais elástica e estica conforme a velocidade, relaxando perto do destino.
- Vibração leve ao trocar de aba.

**Ajustes**
- A estrutura foi mantida, com nomes curtos e padrão, sem textos explicativos de desenvolvedor.
- Blocos com títulos em caixa alta, ícones e linhas mais altas.
- Novos nomes:
  - Aparência
  - Banner
  - Galeria do banner
  - Valor investido
  - Atualização
  - Alertas
  - Compartilhar
  - Painel no PC
  - Redes e dados
  - Provedores RPC
  - Cotações
  - Tokens
  - Cache e rede
  - Status das APIs
  - Importar e exportar ajustes
  - Avançado

**Cartão de compartilhamento**
- Redesenho Noir Glass: painel de vidro com borda e brilho, marca do app, tipografia limpa, rosca com pontas arredondadas, legenda com linhas finas e pílulas de rede.
- Novo **Modo discreto** que oculta os percentuais, além da opção existente de mostrar ou não o valor.
- Exportação em 2160×2700 px.

**Painel no PC (somente leitura)**
- Dashboard de mesa com dez visões: Patrimônio, Gráficos (1D a Tudo), Alocação, Ativos, Carteiras, Atividade, Lucro e prejuízo, Contábil, Metas e Staking.
- Layout responsivo e tema Noir. Atalhos de teclado de 0 a 9.
- Estritamente somente leitura: a API aceita só GET, sem controles que alterem algo no celular.
- A segurança existente foi mantida: pareamento, sessões, apenas rede local, lista de hosts, CSP e limites de requisição.

**Testes**
- `ChartScrubTest`: ponto mais próximo (equivalência com busca linear), mapeamento com margens, decisor de gesto, arraste horizontal, rolagem vertical, toque parado e fatias da rosca.
- `BottomPinnedPanelTest`: o saldo fica na base em todas as alturas.
- `AccountingTest`: formatos CSV, deduplicação, lotes históricos, transferências próprias, saque com custo exato, envio antes da venda e câmbio.
- `WebHostReadOnlyTest`: todos os métodos de escrita respondem 405, a API conhecida é só leitura e o front-end só envia POST para pareamento e saída.
- `V15UiTest`: dock e nomes dos Ajustes.

## 14.0.0 — 03/12/2026

**Assinatura**
- APK oficial assinado com a chave de release do projeto (`release.jks`, mantida fora do repositório). Certificado: SHA-256 `567740b090706df5666afbc63c02b1ed484d9bf152d3338c35c2ec8197b3d85c` · SHA-1 `e4c213e85fd214d44620c17a1037b41c86b97425`.
- SHA-256 do APK: `c0276e74327d0b3c770ce6589b2d4a44f84a806684d1b60126fb882836d02b2c`.
- As versões 10.0.0 a 13.0.0 foram assinadas com chaves de uso único. Por isso, quem usa uma delas precisa exportar o backup completo criptografado, desinstalar, instalar a 14.0.0 e restaurar o backup. Versões futuras assinadas com esta mesma chave poderão ser instaladas por cima da 14.0.0.

**Redesenho completo "Noir Glass"**
- Nova paleta neutra em preto, grafite e branco nos três temas (`Escuro`, `Preto` e `Claro`). Verde e vermelho ficam só para lucro e prejuízo; logos de tokens e redes continuam com as cores originais, como conteúdo.
- Vidro com desfoque real (`RenderEffect`, Android 12+, via [Haze](https://github.com/chrisbanes/haze)) no dock flutuante e nos chips sobre o banner. No Android 8 a 11 o vidro usa um véu translúcido equivalente.
- Material de vidro (`liquidGlass`) monocromático, com borda especular direcional, faixa de luz interna e contorno escuro fino. Cartões usam material fosco em cache, sem desfoque por item, para manter a rolagem a 120 Hz.
- Dock reconstruído: cápsula de 68 dp que desfoca o conteúdo passando por baixo, lente que estica na direção do movimento e assenta por mola, e ícone preenchido com rótulo em negrito na aba ativa. O conteúdo das abas reserva o espaço do dock.
- Início: chips de resultado e de moeda em vidro claro sobre o GIF ou a foto. Os botões Receber, Contábil, Mercado e Carteiras viram botões circulares de vidro, e o gráfico fica monocromático.
- Gráficos de linha em branco (preto no tema claro) com degradê. Rosca de alocação em escala de cinzas com tons distintos; anel de Metas monocromático.
- Seletores em cápsula branca com texto preto e indicador deslizante por mola; cabeçalhos das abas com títulos maiores.
- Interruptores: ligado = trilho claro com polegar escuro; desligado = polegar claro com contorno forte, ainda com aparência de ativo; cinza apenas quando desabilitado.
- Ajustes com badges de categoria monocromáticos em vidro.

**Movimento**
- Tokens de mola do Material 3 Expressive em `Motion.kt` (`spatialFast`, `spatial`, `spatialSlow`, `effects*`), com resposta igual ou mais rápida que a 13.0.0 em todos os casos.
- Troca de abas com fade e leve escala, telas internas com deslize, escala e fade por mola; entrada escalonada das listas com escala sutil; pressão dos botões mais firme.

**Ícone novo**
- Refeito do zero em vetor: "C" em pincelada branca com seta ascendente sobre preto. Ícone adaptativo (frente, fundo e camada monocromática para ícones temáticos do Android 13+), dentro da zona segura, PNGs legados em todas as densidades, PNG 512 px para loja e SVGs em [`design/icon`](design/icon), junto com os scripts que o geram.

**Números do período e textos**
- O destaque "Mercado em …" (Início) e "Desempenho de mercado …" (Lucro e prejuízo) passam a calcular o ganho do período selecionado (1D, 1S, 1M, 1A, Tudo) mesmo quando a série de ganho não veio preenchida, em vez de exibir R$ 0,00 com o gráfico se movendo.
- Rodapé do gráfico e textos de staking/aportes reescritos em linguagem de produto ("Não inclui aportes de … nem staking de …"), sem jargão de desenvolvimento.

**Testes**
- `NoirGlassTest`: contraste de texto, legibilidade de lucro e prejuízo, cromia neutra, escala de alocação, estados dos interruptores, tokens de movimento sem regressão, camadas e zona segura do ícone, uso do desfoque real.
- `DockHostTest` (espaço reservado, abas e navegação pelo dock) e `SwitchRowTest` (estado anunciado e alternância).
- Capturas de tela renderizadas com renderizador por hardware no Robolectric, para incluir o desfoque.

## 13.0.0 — 03/12/2026

**Assinatura de uso único**
- APK oficial assinado com chave RSA 4096 gerada só para esta build (`CN=CoinPortracker 13.0.0, O=CoinPortracker, C=BR`), destruída em seguida.
- SHA-256 do APK: `240886940e78ed1a269a98a6b9ec42236b8cb4c88147fc98c98f7753b6a26932`.
- Certificado: SHA-256 `9caa7d8b6853e7bbe77a7c0509c9d39cd294df95e7c29c8184dc9635dcbb6e11` · SHA-1 `e42a40e19ddd3bf23eb08942fb437bdac81a0339`.
- Quem já usa a 12.0.0 ou anterior precisa exportar o backup completo criptografado, desinstalar, instalar a 13.0.0 e restaurar.

**Banner (GIF/foto) com saldo ancorado na base**
- Em [HomeScreen.kt](app/src/main/java/com/coinportracker/ui/screens/HomeScreen.kt), o bloco do saldo (`Patrimônio total`, variação 24h e `Resultado real`) agora fica ancorado na parte inferior do banner (`Arrangement.SpaceBetween` com `heightIn(min = heightDp)`), permitindo aumentar a altura do GIF ou foto sem deslocar o saldo para o meio da imagem.
- Ajustado o degradê de leitura em `BannerFade` ([Banner.kt](app/src/main/java/com/coinportracker/ui/components/Banner.kt)) para manter o topo da mídia limpo e dar contraste ao saldo na base.
- Alinhada a prévia ao vivo em [SettingsScreens.kt](app/src/main/java/com/coinportracker/ui/screens/SettingsScreens.kt) para refletir a posição inferior do saldo ao ajustar a altura.

## 12.0.0 — 03/12/2026

**Assinatura de uso único**
- APK oficial assinado com chave RSA 4096 gerada só para esta build (`CN=CoinPortracker 12.0.0, O=CoinPortracker, C=BR`), destruída em seguida.
- SHA-256 do APK: `82f8d9fd633094ce376a01fc9723b43265ffd1b2799f93dd99f94d0596c8ee70`.
- Certificado: SHA-256 `df19972b9817017d76303057d814cc37cf0d5a678a6a96243eedaebf678fc615` · SHA-1 `9f09a887af94c93e07a4a38b41086aa390216216`.
- Quem já usa a 11.0.0 ou anterior precisa exportar o backup completo criptografado, desinstalar, instalar a 12.0.0 e restaurar.

**Fluidez a 120 Hz & Animações sempre ativas**
- Removido completamente o `"Modo de baixo consumo"` da interface (`Tema e animações` e `Sincronização`) e bloqueada a desativação de animações: `NumberAnim.NONE`, `ScreenAnim.NONE`, `LocalReducedMotion` e interruptores de desligamento de gráficos/listas foram removidos ou convertidos em animações ativas.
- Motor `Motion.kt` recalibrado para 120 Hz com física por molas (`spring`), transições de abas imediatas sem flash em branco, e `reveal` / `staggeredEntrance` leves em GPU.
- `BottomBar` em `AppRoot.kt` migrada para `graphicsLayer { translationX }` sem passagens de layout por quadro, com lente Liquid Glass em destaque ciano/índigo.
- `Glass.kt` otimizado com `drawWithCache` (zero alocações de `Brush` por quadro) e `CpCard` sem `animateContentSize` em listas roláveis.

**Polimento visual completo (auditoria tela a tela)**
- **Início & Metas (`HomeScreen.kt`, `GoalUi.kt`):** removida a sobreposição do `GoalRing` sobre o cartão `PnlCard` (agora exibido como cartão dedicado `GoalCard` com anel em degradê ciano-violeta).
- **Gráficos (`Charts.kt`):** `PnlChart` com preenchimento em degradê vertical suave (sem bloco plano) e `Donut` com extremidades arredondadas (`StrokeCap.Round`) e espaçamento limpo.
- **Carteiras (`WalletsV2.kt`):** corrigido o texto esmagado de `"Avalanche"` em `AddWalletScreen` com `FlowRow` de pílulas Liquid Glass; cartões de carteiras com tintura por rede e ícones espaçados.
- **Ativos (`Kit.kt`):** `TokenIcon` com gradientes vibrantes por token e anel especular; `RangeChips` com cápsula deslizante por mola; `Segments` com `FitText` sem cortes.
- **Atividade & Contábil (`ActivityScreen.kt`, `AccountingScreen.kt`):** filtros compactos, transações agrupadas por dia em `InsetGlassGroup` com ícones squircle coloridos por tipo, e ícones nos botões de exportação CSV/PDF.
- **Controles (`SettingsScreens.kt`, `AnimationsScreen.kt`):** `CpSwitch`, `RadioDot` e `SliderRow` atualizados com acento índigo luminoso.

## 11.0.0 — 02/12/2026

**Assinatura de uso único**
- APK oficial assinado com chave RSA 4096 gerada só para esta build (`CN=CoinPortracker 11.0.0, O=CoinPortracker, C=BR`), destruída em seguida.
- SHA-256 do APK: `efbe9fd36df3c1780514125be6574b63a61174fe8a511459c7390b4ca7df161f`.
- Certificado: SHA-256 `f60c989a18307158f3988e30f1f95f304094399e996b84df1edee5d31bcda1ba` · SHA-1 `b2b9fd2272bfa89d9b001f7188af0c676234b7b7`.
- Quem já usa a 10.0.0 ou anterior precisa exportar o backup completo criptografado, desinstalar, instalar a 11.0.0 e restaurar.

**Configurações reorganizadas e sincronização instantânea**
- Nova organização dos Ajustes em 4 blocos coesos (`Portfólio`, `Aparência e mídia`, `Conexão e PC`, `Segurança e app`) com ícones em badges squircle translúcidos e divisores sutis.
- Removida a seção `"Atualização do saldo"` (e os seletores manuais de 30s/60s e `"Saldo ao vivo"`): o aplicativo passa a atualizar em tempo real por padrão ao abrir, combinando WebSocket (`ChainWatch`) com ticks rápidos e evitando requisições REST redundantes quando o stream já entregou cotações recentes.
- Removido o bloco `"Avançado (Dev)"` dos ajustes visíveis ao usuário: recursos úteis de rede/preço/diagnóstico foram movidos para `"Fontes e redes"` e `"Regras fiscais"` foi integrado em `"Preço do portfólio"`.
- `"Tema e animações"` unifica tema visual, animações e `"Modo de baixo consumo"`.

**Web Host (PC) completo e estável**
- Novo terminal web Liquid Glass (7 visualizações: Visão Geral, Ativos com gaveta lateral de detalhes, Lucro & Prejuízo, Carteiras, Alocação com rosca SVG interativa, Staking e Atividade), gráfico cúbico com tooltip ao passar o mouse, exportação CSV, troca de tema (`Obsidian`, `Midnight`, `Aurora`), atalhos de teclado e máscara local de privacidade — mantendo acesso estritamente somente leitura e CSP rigorosa.
- Estabilidade reforçada no Android: `WAKE_LOCK` + `WifiLock` em `WebHostService`, sincronização contínua em segundo plano enquanto o painel estiver ativo, limites ampliados no `WebServer` (48 conexões / 16 por IP / 20s / resposta `503`), `chartCache` por moeda/privacidade e nova tela `WebHostScreen` com controles completos.

**Identidade visual & Ícones**
- Novo logo geométrico suave (`BrandMark`, `icon.svg`, `ic_launcher*`, `splash_mark.png`) com fundo `#FF0B0E1A` e atualização da iconografia arredondada no app.

## 10.0.0 — 02/12/2026

**Assinatura de uso único**
- APK oficial assinado com chave RSA 4096 gerada só para esta build (`CN=CoinPortracker 10.0.0, O=CoinPortracker, C=BR`), destruída em seguida.
- SHA-256 do APK: `b9b09dab184f1d1879e3e5c2c0e26d529bbedb0481b536c0dbfbfbe69ea9e7c1`.
- Certificado: SHA-256 `757c34951cbd4d983c2a485b71b61a71b62565f6e169d8cbef22af59b1545727` · SHA-1 `1e771fb2d821c4bc7c15259411e1a7f88670a6f4`.
- Quem já usa a 9.0.0 ou anterior precisa exportar o backup completo criptografado, desinstalar, instalar a 10.0.0 e restaurar.

**Precisão de P&L, lucro, perda e números**
- Recompensas de staking (`StakeView.rewardsUsd`) agora acompanham o preço ao vivo de SOL no `PortfolioHub` e em `HistoryRepository`, eliminando divergências no Resultado real.
- `RealPnlCalc.line()` desconta `yieldUsd` para que o fim da curva do gráfico coincida exatamente com `invested + result`.
- `PortfolioChart` e `ChartData` carregam a moeda real da série (`currency`), evitando valores rebased em BRL exibidos com prefixo `US$`.
- `ChartCard` no Início atualiza o destaque por período (`1D`–`Tudo`) com o retorno de mercado (TWR %) junto ao resumo `Total vs investido`.
- `HistoryEngine.reconstruct()` subdivide intervalos nos instantes exatos de movimentações para capturar variações pós-aporte sem ganho fantasma.
- `HoldingsPnlCalc.allocate()` calcula o preço médio sobre o principal (sem o rendimento de staking), distribui P&L proporcional por carteira e por rede e expõe `excludedYield`. `CostEstimator` passa a registrar `realizedCostUsd` para o denominador de `totalPct`.
- Guardas contra `NaN`/`Infinity` em `pctOf`/`upOf` e `Aggregator`, sinais alinhados ao arredondamento bancário de 2 casas, rótulos dinâmicos (`Lucro` / `Perda` / `Resultado`), reconciliação `Total c/ staking`, scrub interativo em `PnlScreen` e correção do APR de staking no `WebSnapshot` (sem 100× extra).

**Design Liquid Glass & UX**
- Novo sistema `Glass.kt` (`GlassTier`, `Modifier.liquidGlass`, `AmbientAura`, `InsetGlassGroup`) e paletas refinadas em `Theme.kt` (Obsidian Glass escuro, OLED Smoked Glass preto e Porcelana One UI 8 claro).
- Dock inferior flutuante Liquid Glass com lente líquida deslizante (`AppRoot.kt`), botões de ação estilo Phantom, pílulas luminosas, trilho de intervalos e segmentos em vidro (`Kit.kt`).
- Curvas cúbicas suaves em `LineChart` e `PnlChart`, preenchimentos em degradê, marcador de scrub com halo e `Donut` com paleta fintech de 10 cores (`Charts.kt`).
- Telas `HomeScreen`, `PnlScreen`, `HoldingsScreen`, `AnalysisScreen`, `AssetScreen` e `WalletsV2` reformuladas com grades bento de altura uniforme e listas em vidro recuado.

**Limpeza**
- Removidos logs, relatórios e resumos obsoletos de v3/v4/v5 em `docs/` e adicionada regra `previews/` no `.gitignore`.

## 9.0.0 — 26/11/2026 (versão final)

**Assinatura de uso único**
- Esta é a versão final publicada, no lugar da 8.0.0. O APK foi assinado com uma chave nova, gerada só para esta build (RSA 4096, `CN=CoinPortracker Final, O=CoinPortracker, C=BR`). A chave e a senha foram destruídas depois da assinatura. Não existe cópia.
- O SHA-256 do APK é `4d3b254985292cfcb6bdfcd22b475c0b40734c4b9522fb5ea896f62e2cbad5b8`. O certificado (`CN=CoinPortracker Final, O=CoinPortracker, C=BR`) tem SHA-256 `885b71f1152f3a56d1fa6df30f7a090a7f14147542f175162b64097de5ef0f94` e SHA-1 `64d457b0dced45f25a5ffb47394cc1bafcbdc993`. Os mesmos valores estão na release `v9.0.0`.
- Quem já tem a 8.0.0 não consegue atualizar por cima: a assinatura é outra. Exporte o backup completo, desinstale, instale a 9.0.0 e restaure.

**Cartão e posição, refeitos**
- O cartão passou a ser quadrado (1080×1080): logo, quantidade grande e a assinatura num bloco só, com a imagem ou o GIF preenchendo o fundo. Não é mais um pôster alto com um vazio no meio.
- Dá para escolher uma imagem parada ou um GIF do aparelho. Com GIF, o arquivo compartilhado e o salvo na galeria saem animados (no máximo 2 segundos, 10 quadros por segundo, 720 px, para o arquivo não estourar).
- A quantidade na posição e no cartão mostra no máximo 1 casa, sempre para baixo: 10,19 aparece como 10,1 e nunca como 10,2. Um saldo positivo menor que 0,1 aparece como "< 0,1". O valor exato continua numa linha menor da tela.

## 8.0.0 — 26/11/2026 (versão final)

**Assinatura de uso único**
- Esta é a versão final publicada, no lugar da 7.0.0. O APK foi assinado com uma chave nova, gerada só para esta build (RSA 4096, `CN=CoinPortracker Final, O=CoinPortracker, C=BR`). A chave e a senha foram destruídas depois da assinatura. Não existe cópia com o autor nem no repositório, então ninguém pode publicar outra atualização com a mesma identidade.
- Qualquer APK com outro certificado não é este original. O SHA-256 do APK é `2f6c409817f8cf02597e809ebeec3358e6376cf1482bcf183222d0fdc44b3905`. O certificado (`CN=CoinPortracker Final, O=CoinPortracker, C=BR`) tem SHA-256 `bd60fd566b085c892816dba0a0fd0125a24f0da5e6133263386f23fc69abd6be` e SHA-1 `741e93d4868cacdf8e40b23c19973b960da07d34`. Os mesmos valores estão na release `v8.0.0`.
- Quem já tem a 7.0.0 não consegue atualizar por cima: a assinatura é outra. Exporte o backup completo, desinstale a 7.0.0, instale a 8.0.0 e restaure o backup.

**Posição total**
- Em Ativos, tocar um ativo abre a posição inteira daquele ativo: saldo livre, stake nativo e o que estiver em outras carteiras, somados na mesma unidade. O detalhe continua em Preço e gráfico.
- Abaixo do total, a divisão por carteira (livre e em stake) e o staking líquido. mSOL, jitoSOL, stETH e os demais só entram na quantidade do ativo-base quando o app já tem uma taxa de conversão verificável. Sem essa taxa, a linha aparece em "Fora do total", com o aviso, e não altera o número.
- Nada é estimado. Saldo desatualizado, leitura parcial ou saldo mantido de uma leitura anterior leva a mesma marca que o restante do app.
- Cartão para compartilhar, 1080×1350 (4:5): logo, quantidade em tipo grande e um nome em fonte de assinatura (Great Vibes, OFL, embutida). O valor em reais ou dólares fica desligado por padrão. O nome fica salvo nos ajustes e entra no backup. O cartão não leva endereço, carteira nem rede. Dá para enviar pelo compartilhamento do Android e salvar na galeria.

## 7.0.0 — 26/11/2026 (versão final)

**Assinatura de uso único**
- Esta é a versão final publicada. O APK foi assinado com uma chave nova, gerada só para esta build (RSA 4096, `CN=CoinPortracker Final`). A chave e a senha foram destruídas depois da assinatura. Não existe cópia com o autor nem no repositório, então ninguém pode publicar outra atualização com a mesma identidade.
- Qualquer APK com outro certificado não é este original. O SHA-256 do arquivo e os fingerprints SHA-256 e SHA-1 do certificado estão na release `v7.0.0`.
- Quem já tem a 6.0.0 não consegue atualizar por cima: a assinatura é outra. Exporte o backup completo, desinstale a 6.0.0, instale a 7.0.0 e restaure o backup.

**Saldos e cotações deixam de dividir o mesmo relógio**
- O ciclo automático não espera mais 5 minutos para reler a blockchain. No modo ao vivo a quantidade confirmada é consultada a cada 12–30 s (conforme carteiras e redes); nos intervalos de 30 s e 60 s, a cada ciclo escolhido; em baixo consumo, a cada 5 min. A cotação continua mais frequente e recalcula o patrimônio sem reler as carteiras.
- Falha total não avança o horário da última sincronização bem-sucedida e não troca saldo válido por zero. Leitura de tokens incompleta preserva os tokens anteriores. O texto da Início distingue "atualizando", "em cache", limite do provedor, sem conexão e atualização parcial.
- Avisos reais, só em primeiro plano: Solana (`logsSubscribe`), Bitcoin (mempool.space), Litecoin (litecoinspace.org), EVM (`newHeads`, no máximo uma leitura da rede a cada 12 s), XRP (`subscribe`) e Stellar (stream da Horizon). O aviso não é saldo — dispara a leitura HTTP. Redes sem canal público nos provedores atuais seguem no polling.
- Kraken cobre mais pares (XRP, LTC, ADA e outros) e, no host oficial, um ticker WebSocket. Cotação fora de faixa é descartada. O DefiLlama, no ciclo rápido, não é chamado mais de uma vez a cada 30 s.
- O modo "Saldo ao vivo" não desenha mais passos intermediários de patrimônio. O número é o valor calculado; a animação dos dígitos continua só visual.

**Mercado**
- Máxima e mínima de 7 dias convertem a sparkline da CoinGecko, que vem em USD mesmo quando o preço está em reais. XRP a R$ 5,46 deixava de mostrar máxima "R$ 0,99".

**Visual**
- Cartões em vidro escuro (camada, borda fina, brilho, sombra curta) sem desfoque em cada cartão.
- Barra inferior virou uma cápsula flutuante, acima da barra de gestos, com indicador da aba. As cinco rotas, o estado e o toque para voltar ao topo continuam os mesmos.

## 6.0.0 — 19/11/2026

**Web Host — o portfólio no navegador do computador**
- Novo em Ajustes › Web Host: liga um painel somente leitura na rede Wi-Fi local, servido pelo próprio celular (sem nuvem, sem túnel, sem serviço pago).
- Pareamento por QR ou código de 8 caracteres (vale 5 min, uso único) e aprovação no celular (na tela ou pela notificação).
- Sessões com token aleatório de 256 bits, guardado só como hash SHA-256, que expiram (1 h, 8 h, 1 dia ou 7 dias). Opcionalmente presas ao IP. Você desconecta, bloqueia ou desbloqueia aparelhos e encerra todas as sessões.
- Proteções: limite de requisições e de tentativas (5 erros bloqueiam o IP por 15 min, em dobro a cada reincidência; 20 erros invalidam o código), Host e Origin conferidos (contra DNS rebinding e CSRF), CSP estrita, sem iframes, sem cache e sem referrer. A API só aceita leitura (GET).
- Só redes locais: Wi-Fi, roteador do celular e cabo/USB. Dados móveis e VPNs comuns são recusados. Tailscale é opcional, desligado por padrão e documentado no "?".
- Serviço em primeiro plano com notificação fixa e botão Parar. Desliga sozinho sem acessos (15 min, 1 h ou 4 h; padrão 1 h) e nunca liga por conta própria.
- Endereço por IP e por nome (coinportracker.local, via mDNS, quando a rede permite). Se o IP muda, o endereço novo aparece na hora.
- Painel AMOLED: patrimônio, 24 h, investido, resultado real, realizado e não realizado, gráfico (1D a Tudo), ativos com busca e ordenação, alocação por ativo, rede e carteira, staking e atividade com filtros. Os números são os mesmos do app, e "Ocultar saldos" vale também no navegador.
- Prévia do painel dentro do app, sem rede.
- A conexão na rede local é HTTP, sem criptografia, e o app diz isso em todo lugar.

**Atividade refeita**
- Causa raiz da Atividade vazia: quando a primeira leitura da Solana voltava sem nenhuma transação, o estado ficava "completo" sem referência e nada mais era lido. Agora a leitura recomeça sozinha.
- Mais de 100 transações novas entre duas leituras deixavam um trecho do meio sem ler. Agora ele é lido na sincronização seguinte.
- Carregando, erro por rede (com o motivo em português e "Tentar de novo"), "sem histórico público gratuito", filtros sem resultado e vazio de verdade agora têm cada um sua tela. A lista enche aos poucos durante a leitura.
- Puxar para atualizar lê o histórico na hora (antes podia esperar 30 min). Movimentos sem data aparecem em "Sem data". Transações de contrato sem detalhes são relidas.

**Backup completo**
- O backup agora inclui tudo: carteiras, operações, histórico on-chain, staking (recompensas e épocas), fotos e GIFs da Rolagem (com a escolhida e as cópias HD), o banner único, todos os ajustes (inclusive os do Web Host), regras fiscais e configurações Dev.
- Ficam de fora, por segurança: a chave de API do CoinGecko e os aparelhos pareados do Web Host.
- Formato novo (cifrado em blocos AES-256-GCM, PBKDF2 com 310.000 iterações), gravado em fluxo, sem carregar mídias na memória. A integridade de cada arquivo é conferida por SHA-256. Backups de versões mais novas são recusados com aviso.
- A restauração não apaga nada: mostra um resumo e só acrescenta o que falta. Carteiras já existentes são reconhecidas, e mídias repetidas não duplicam. Os ajustes anteriores ficam guardados em "Desfazer ajustes da restauração". Backups antigos (.cptbk da 1.0 à 5.1.5) continuam abrindo.

**GIFs e mídia**
- GIFs do banner e da Rolagem tocam com o decodificador animado do sistema (Android 9+), sem o arquivo inteiro na memória e sem decodificar quadro a quadro na thread principal. Isso elimina travadas.
- "Melhorar resolução" não estoura mais a memória com GIFs grandes: há limite de decodificação e o cache libera quadros já usados.
- Prévia de compartilhar com buffer duplo, sem corrida entre desenho e tela e sem alocar a cada quadro.
- Limpeza única dos vídeos antigos da Rolagem, ocultos desde a 5.1.5. Os arquivos, as cópias HD e as miniaturas são removidos, com aviso do espaço liberado; os originais da galeria não são tocados. Restos de recortes de vídeo antigos também são limpos.

**Revisão geral**
- A leitura de arquivos escolhidos (detecção de vídeo) saiu da thread principal no Banner e no Compartilhar, eliminando o risco de ANR com provedores lentos.
- Testes antigos que ainda esperavam vídeo na Rolagem foram corrigidos.
- Novos testes cobrem pareamento, bloqueio, expiração e hash de sessão, roteador (só GET, Host/Origin, CSRF, cabeçalhos), leitor HTTP (limites), servidor real em socket, redes permitidas, mDNS, painel com saldos ocultos, cifra em fluxo (senha errada, adulteração, corte, anexo), backup completo, junção sem apagar, histórico da Solana (vazio, lacuna, nó alternativo) e estados da Atividade.

## 5.1.5 — 13/11/2026
- Rolagem de banner só com GIFs e fotos: a opção de vídeo saiu da tela da Rolagem e do seletor da Início. Vídeos já salvos ficam ocultos, sem afetar nada. O banner único continua aceitando vídeo.

## 5.1.4 — 13/11/2026
- Rolagem de banner: acabou o limite de 2 vídeos. Adicione quantos quiser, ainda com até 1 minuto cada e na maior resolução possível (até 1080p). O uso de armazenamento continua aparecendo na tela.
- Correção: adicionar vídeo travava/fechava o app. A cópia agora roda fora da tela, em blocos (sem carregar o vídeo na memória). Vídeo de até 1 minuto usado inteiro entra como está (sem recodificar, qualidade original). Se a recodificação falhar, o original é guardado, e qualquer erro vira aviso em vez de fechar o app.

## 5.1.3 — 13/11/2026
Seletor do banner muito mais fluido.
- A janela nasce do ponto onde você tocou (escala em mola), com o escurecido e o desfoque subindo juntos. Ao fechar, ela volta pelo mesmo caminho, suave.
- Abas GIF / Foto / Vídeo na grade, com a pílula branca deslizando em mola até a aba escolhida. A grade troca de lado conforme a direção.
- Cascata item a item, linha a linha: cada miniatura entra com mola (escala de 85% a 100%), fade e leve subida.
- Rolando, as linhas que saem e as que chegam pelas bordas somem e aparecem com fade e escala mais suaves, calculados só no desenho (sem recompor a cada quadro).
- Toque com retorno: a miniatura afunda ao encostar e volta com mola. O ✓ da mídia em uso aparece com um "pop".
- Ao escolher, a miniatura voa da grade até o banner (que já trocou por baixo) e a janela se desfaz.
- As miniaturas são pré-carregadas em segundo plano para o seletor já abrir cheio.
- Correção: a Início, a prévia em "Banner, GIF e vídeo" e o HD agora usam a mesma mídia (a escolhida no seletor), e a escolha fica salva ao reabrir o app. Com a Rolagem ativa, Galeria e Arquivos adicionam a mídia à Rolagem e já a deixam em uso. A tela do Banner mostra qual item da Rolagem está em uso, e tocar numa linha da Rolagem também a escolhe.
- "Melhorar resolução" vale também para a Rolagem: a mídia escolhida é melhorada em segundo plano (com o mesmo progresso de antes) e troca sozinha quando fica pronta. Trocar a escolha melhora a nova. Ao desligar, as cópias HD são apagadas e tudo volta ao original (os originais nunca são alterados). No baixo consumo, nada é melhorado.
- A tela cheia da 5.1.2 foi mantida. As Animações (velocidade, transição "Nenhuma", itens surgindo) e o baixo consumo continuam valendo (sem voo nem cascata quando desligados).

## 5.1.2 — 13/11/2026
- Seletor do banner: o escurecido e o desfoque agora cobrem a tela inteira, inclusive a barra de status no topo e a barra de navegação (antes ficava uma faixa clara em cima). Animações iguais.

## 5.1.1 — 13/11/2026
Rolagem de banner: seletor por toque.
- Limites maiores: até 200 GIFs e 200 fotos (vídeos continuam 2, até 1 minuto).
- Na Início, um toque no banner abre uma janela grande no centro, com o fundo desfocado. Primeiro você escolhe o tipo (GIF, Foto ou Vídeo; a pergunta é pulada se só houver um tipo) e depois toca na mídia desejada numa grade com GIFs animados e nitidez original. O banner troca na hora, com transição suave.
- A grade surge linha a linha. Ao rolar, as linhas que saem e as que entram aparecem e somem suavemente.
- O arraste lateral do banner foi substituído pelo toque. O toque duplo no saldo continua ocultando e mostrando o valor.
- Novo cartão em Ajustes com um dedo tocando o banner. A lista de mídias aguenta 200 + 200 sem travar.
- As mídias são cópias guardadas no próprio app, na qualidade original: continuam funcionando mesmo se você apagar da galeria.
- Os ajustes de Animações (velocidade, transição "Nenhuma", itens surgindo) e o modo de baixo consumo valem também para o seletor.

## 5.1.0 — 13/11/2026
Nova Rolagem de banner.
- Ajustes → Rolagem de banner (bloco novo logo abaixo do Banner, em tela própria): até 20 GIFs, 20 fotos e 2 vídeos. No topo, um cartão com uma mão minimalista arrastando para o lado.
- GIFs e fotos: adicionar, remover e mudar a ordem (setas para subir e descer). Vídeos: adicionar e remover, até 1 minuto cada (usa o mesmo recorte de vídeo), na maior resolução possível até 1080p.
- Ao chegar no limite, o app avisa ("Limite de 20 GIFs atingido.") e não deixa adicionar mais.
- Na Início, arraste o banner para o lado para trocar de mídia, com transição suave. A ordem é GIFs, depois fotos, depois vídeos; cada tipo pode sair da sequência.
- Fluidez: só a mídia visível e a vizinha ficam carregadas, com imagens reduzidas; só a mídia parada toca vídeo ou anima GIF, e as outras são liberadas.
- Os textos sobre o banner, "Ocultar textos sobre o banner", os ajustes de aparência do Banner e as Animações continuam valendo. No modo de baixo consumo, tudo fica parado (sem vídeo nem GIF animado).
- O banner que você já usava entra como primeiro item da rolagem. A rolagem começa desligada, então a Início fica igual até você ligá-la ou adicionar mídia.
- As mídias ficam no armazenamento privado do app (o uso aparece na tela) e não vão para o backup; a ordem e as escolhas ficam salvas nos ajustes.

## 5.0.1 — 13/11/2026
Foco em animações e nas correções vistas no celular.
- Nova tela Ajustes → Animações: estilo dos números (Rolar dígitos, Contagem suave, Desfoque, Deslizar, Sem animação) com prévia ao vivo, duração, curva (Suave, Mola, Linear, Expressivo), transição entre telas (Deslizar, Fade, Escala, Nenhuma) e velocidade, desenho dos gráficos e velocidade, itens surgindo, vibração, velocidade geral e Restaurar padrão. O padrão é idêntico à 5.0. Com o modo de baixo consumo ligado, as animações continuam desligadas.
- Números com algarismos de largura fixa em todos os estilos; só o número é redesenhado.
- Resultado igual em Início, Análise e Ativos desde a abertura: as recompensas de staking salvas são carregadas na hora (antes, nos primeiros segundos, elas contavam como lucro).
- Análise: a Alocação mostra o valor de cada item (antes "R$ 0,00"); a variação 24 h em Melhores e piores não é mais cortada.
- Mercado usa a mesma cotação ao vivo do Início e de Ativos para as moedas que você tem (BTC −3,59% em todas as telas).
- Atividade: o filtro Rendimento lista as recompensas de staking (acumulado e por época); o nome da carteira tem linha própria.
- Carteiras: a mesma carteira cadastrada duas vezes aparece uma vez só (a repetida é arquivada, sem apagar dados).
- Alertas: o interruptor pede a permissão de notificações e, se ela foi negada de vez, abre as configurações de notificação do app e liga ao voltar.
- Banner: botões sem quebra de linha; "Melhorar resolução" explica quando está pausado. Interruptores desligados não parecem mais desabilitados.
- "Estimar preço médio pela blockchain" explica o que faz com o total pago informado.
- Tela Dev com título que cabe ("Avançado (Dev)"); plurais corretos ("4 ligadas", "1 operação importada").

## 5.0.0 — 13/11/2026
Versão de revisão: nenhuma função nova. Revisão completa do código, correção de bugs, segurança, cálculos, layout e fontes, sem tirar nenhuma animação.
- P&L e histórico: o passado agora é convertido para reais pelo câmbio de cada dia (não pelo de hoje). Isso corrige o "-15%" de desempenho, o "Lucro máximo" de R$ 1.056 e a "Maior queda" de 16% que não existiam. Transferências entre carteiras não contam como lucro. "Devolvido do lucro" nunca aparece com "+".
- Custo por ativo sai do rateio do total pago e a soma bate com o Resultado real. APR do stake de SOL pela duração real da época (~4,5%, antes 2,2%). Taxa do Bitcoin não é mais descontada duas vezes. Tokens SPL somados por mint.
- Contábil: mover SOL para o stake ou entre carteiras próprias não aparece mais como venda; recompensas de stake como rendimento. O informe é montado fora da thread principal (rolagem sem travar).
- Alertas: alerta em R$ não é mais comparado com preço em US$; alerta não dispara duas vezes; notificação sem valores quando Ocultar saldos/bloqueio estão ligados.
- Segurança: bloqueio sem "piscar" saldos na abertura e sem ser burlado após o Android encerrar o app; Proteger tela ligado desde a abertura; tela Dev aceita só HTTPS público (sem rede local/IP interno); regras fiscais e backups validados (backup com chave privada/seed é recusado); arquivos lidos com limite de tamanho; endereço copiado marcado como sensível.
- Rede: chamadas canceláveis, limite de tamanho de resposta, failover mais robusto, endpoints mortos trocados (Ethereum, NEAR) e reservas novas (Aptos, Cosmos). Top 100 do Mercado sem ativos tokenizados (ex.: "FIGR_HELOC").
- Layout e fontes: textos sem corte em todas as telas, inclusive com fonte grande (130%/200%); colunas do Mercado sem colisão; sparkline das stablecoins lisa (faixa mínima de 3%); zero sempre em cinza e sem sinal; percentuais absurdos limitados (">+99.999%"); nota explicativa do P&L removida; acessibilidade da barra inferior, ações e interruptores.
- Fluidez: sem redesenho contínuo à toa no puxar para atualizar; saldo ao vivo recompõe só o número; gráfico sem realocação ao arrastar; FitText mais leve; banner HD resolvido fora da thread principal.
- Dev: importação de regras fiscais recusada agora mostra o motivo.
- versionCode 8. Mesma chave das versões anteriores: instala por cima.

## 4.1.0 — 13/11/2026
- Alertas locais de preço (acima/abaixo) e de variação do portfólio no dia (±X%), com notificação no aparelho (Android 13+: permissão POST_NOTIFICATIONS).
- Atividade: entradas, saídas, swaps e rendimentos, com filtro por carteira, tipo e ativo; o detalhe abre o explorador.
- P&L do staking: o principal em stake entra no resultado; só o rendimento fica de fora, em «Rendimentos de staking».
- Área Contábil / Informe de rendimentos no lugar de Compartilhar na home: livro de aquisição, Bens e Direitos em 31/12 (grupo 08), alienações mensais com isenção de R$ 35.000, rendimentos de staking, exportação CSV e PDF. Regras versionadas e editáveis em Avançado (Dev). Não substitui um contabilista.
- Metas: valor alvo em Ajustes e anel 0–100% só no Início.
- Modo de baixo consumo: desligado por padrão, só no interruptor (nunca automático). Desliga animações, vídeo/GIF e o upscale, e atualiza com menos frequência.
- Compartilhar portfólio saiu do Início e de Ajustes; fica no bloco Alocação da Análise.
- Análise usa o mesmo Resultado do Início (Investido / Valor / Resultado). Carteiras sem o «R$ 0,00» vazio. Ocultos com estado vazio limpo. Ações da home: Receber, Contábil, Mercado, Carteiras. Gráfico com principal plano no total pago e destaque alinhado ao Resultado. Textos de staking e «Avançado (Dev)» sem corte.
- Ajustes: Segurança e privacidade unificados (sem «Proteger tela» e «Ocultar saldos» repetidos); exportar posição CSV foi para o Contábil; o aviso «Sem conta, anúncios ou rastreamento» foi para Sobre.
- versionCode 7. Mesma chave das versões anteriores: instala por cima.

## 4.0.0 — 13/11/2026
- **Receber** no Início, ao lado de Carteira: escolhe o ativo (só os que você já tem endereço no portfólio), depois o endereço se houver mais de um; QR offline, copiar o endereço cru (“Copiado”) e o menu de compartilhar. URI padrão (bitcoin:, litecoin:, dogecoin:, solana:, ethereum: com chain id EIP-681, web+stellar, ton://, web+cardano; demais redes usam o endereço cru). Rótulo “Rede: …”. Continua só observação: sem chave, sem assinar. Derivação a partir de xpub não entra nesta versão.
- **Vídeo de fundo** no banner do Início e no cartão de compartilhar, no mesmo seletor de GIF/foto. Recorte no aplicativo (linha do tempo, até 60 s), transcode em segundo plano (~720p, sem áudio, teto de tamanho) e reprodução muda em loop, com pausa fora da tela. Sem upscale de IA em vídeo. O cartão pode sair em MP4 com o vídeo atrás; se o encodificador falhar, usa um quadro estático.
- **Configurações avançadas (Dev)** em Ajustes: fontes por rede (RPC/indexador, ordem, ligar/desligar, Testar com latência, failover, restaurar padrão), fontes de preço (ordem, espelhos no formato já suportado, Testar), redes EVM e tokens personalizados com validação, timeouts, atalho para o intervalo de atualização, limpar cache, diagnóstico (fontes com falha + registros com endereços recortados), exportar/importar a configuração em arquivo e atalho para o backup cifrado já existente. Desfazer e restaurar por seção ou tudo, com confirmação no que apaga. Sem plugins, sem execução de código, sem chave privada — só dados. O botão “?” abre um manual offline em pt-BR.
- Tokens personalizados em redes EVM que o aplicativo já conhece entram no portfólio. O saldo de uma cadeia EVM totalmente nova (só a que você cadastrou) ainda não aparece na lista; a rede fica salva, testável e vai no export.
- versionCode 6. Mesma chave das versões anteriores: instala por cima.


## 3.2.0 — 13/11/2026
- P&L refeito: "Investido (do seu bolso)", "Valor atual" e "Resultado" separados; "Perda sobre o aporte" quando abaixo do pago; "Lucro máximo" e "Devolvido do lucro" quando acima. Períodos 1D/1S/1M/1A mostram só o desempenho de mercado (efeito de preço + rendimentos, % ponderado no tempo): aporte ou carteira nova nunca vira lucro/prejuízo. "Tudo" bate com o Resultado real do topo. Causa do −R$ 1.643: docs/PNL_METHOD.md.
- Gráfico: linha do valor + linha tracejada do investido, área verde acima / vermelha abaixo; lacunas viram degrau (sem retas falsas); começa quando as posições começam (poeira/airdrop não estica a linha); troca de período animada (morph).
- Preço do portfólio: só os campos; "Estimar pela blockchain" em "Avançado"; Salvar só com mudança e confirmação "Salvo ✓".
- Melhorar resolução: status (Na fila / Melhorando 45% / Pausado / Pronto / Usando original), tempo decorrido e estimado, antes × depois arrastável, selo "HD" no banner. ~3,4× menos trabalho nas fotos (blocos 256, margem medida) e 2× máx. até a largura da tela; GIF processa só quadros únicos e desiste cedo se a estimativa passar de ~2 min; NNAPI quando validado contra a CPU; pausa com economia de bateria/celular quente; prazos 20 s (foto) e ~2 min (GIF) com reserva Lanczos.
- Redes: Polygon corrigido (RPCs funcionando, POL nativo sem duplicar). Novas: Avalanche C-Chain, Litecoin (com histórico), Dogecoin, Stellar (XLM + trustlines), Tron (TRX + USDT/USDC), XRP Ledger (+ trustlines), Cardano, TON, Cosmos Hub, Near, Sui, Aptos. Detecção automática com checksum; Sui × Aptos pede a rede e confirmação (o formato é igual ao de chave privada).
- Números rolando: param sempre num dígito inteiro (sem meio glifo sobreposto) mesmo com atualização a cada 1 s.
- Ícone do ativo "voa" da lista para o detalhe (elemento compartilhado); respeita "Remover animações".

## 3.1.0 — 13/11/2026
- Saldo: toque duplo oculta/mostra (sem o ícone de olho).
- Mercado: cada moeda abre um detalhe; preço e capitalização preenchidos; nomes longos numa linha só.
- Só blockchain: operações manuais, carteira manual e importação removidas da interface. Novo bloco "Preço do portfólio" (valor total pago, moeda, desde quando) e P&L real (resultado, pior/melhor momento, queda máxima).
- Atualização: um único agendador para preços (1 min ou ao vivo), cotações ao vivo da Kraken com checagem contra DefiLlama; corrigido o saldo congelado ao sair do modo suave.
- Compartilhar: Banner, Galeria (qualquer foto ou GIF, inclusive dos Arquivos), Sólido, Degradê; prévia animada; tela adaptativa (lado a lado em telas largas) com botões fixos; rodapé "Alocação da carteira · sem valores / coinportracker" removido do cartão.
- Melhorar resolução (opcional, desligado): super-resolução por IA no aparelho (Real-ESRGAN compacto via LiteRT, em blocos), em segundo plano; Lanczos-3 só como reserva.
- Números enormes: "R$ 1,23 bi", "R$ 4,57 tri", "qua"; valores encolhem para caber (inclusive com fonte do sistema maior).
- Textos explicativos enxugados; prévia do Compartilhar sem alocar bitmaps a cada quadro; bibliotecas nativas comprimidas no APK.

## 3.0.0 — 13/11/2026
**Lucro e prejuízo de verdade**
- Gráfico Evolução mostra o valor real do portfólio no tempo, reconstruído das transações on-chain (cada ativo só conta a partir de quando entrou). Fim das quedas de −25 % inventadas.
- Resultado do período (1D/1S/1M/1A/Tudo) = variação − aportes líquidos; aportes, retiradas e rendimentos aparecem separados.
- Preço médio estimado automaticamente pelo preço de mercado de cada entrada, com fonte e confiança (Alta/Média/Baixa); continua editável.
- Nova tela Lucro e prejuízo: período, desde a compra (não realizado, realizado, rendimentos), por ativo com origem do preço médio, Staking e DeFi, "Como calculamos".
- Recompensas de staking nativo da Solana lidas da conta de stake (SOL e R$, APR, última época). Corrige "Rendimentos R$ 0,00".
- Banco v3 (migração automática): estado do histórico por carteira/rede e fotografias do valor.

**Interface**
- Ajustes em blocos: Aparência, Moeda, Banner e GIF, Carteiras, Preço médio e custos, Atualização do saldo, Compartilhar, Segurança e backup, Privacidade, Mercado e staking manual, Sobre.
- Correção do botão Início (causa raiz na navegação entre abas) + tocar de novo na aba rola até o topo.
- Números em rolo reescritos: célula de largura fixa, recorte por dígito, sem sobreposição nem overshoot, sentido conforme sobe/desce.
- Cartões surgem com animação discreta ao rolar; leve paralaxe no GIF do topo; fontes um pouco mais encorpadas.
- "Ocultar textos sobre o GIF" (desligado por padrão). Data/valor ao arrastar o gráfico ficam dentro do cartão do gráfico.
- "Saldo ao vivo (suave)" (desligado por padrão): preços reais a cada 15 s e passos de 1 s entre valores reais; pausa fora da tela.
- Compartilhar portfólio: cartão monocromático com alocação em % (rosca ou barras, top 3/5/8, redes), sem valores por padrão; fundo GIF (exporta GIF animado), foto, sólido ou degradê; menu de compartilhar e salvar na galeria.
- Design: linha de ativo com preço inteiro (sem "R$ 400…"), cartões de carteira sem colisão nome/valor, cabeçalho "3 carteiras · 5 redes", "Lucro total" legível, seletor de tema alinhado ("Escuro/Preto/Claro"), tema claro revisado.

**Segurança**
- FileProvider não exportado só para a pasta temporária do cartão; miniatura de "recentes" oculta com bloqueio ou proteção de tela (Android 13+); revisão documentada em docs/SECURITY.md.

## 2.0.0 — 12/11/2026
Watch-only multi-rede automático, novo visual monocromático, banner GIF, P&L por ativo com preço médio informado.

## 1.0.0 — 12/11/2026
Primeira versão: livro de operações, P&L, análises, backup criptografado, bloqueio.
