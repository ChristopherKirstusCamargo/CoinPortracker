# Painel no PC — dashboard somente leitura (v15.0.1)

O Web Host mostra o portfólio completo do CoinPortracker no navegador de um computador, tablet ou outro celular **da mesma rede Wi-Fi**. Quem serve o painel é o próprio celular, sem nuvem, sem conta, sem túnel e sem serviço pago. O painel é **somente leitura**: todos os controles ficam no app.

## Passo a passo
1. Conecte o celular e o computador à mesma rede Wi-Fi (ou ligue o roteador do celular e conecte o computador a ele).
2. No app: **Ajustes › Painel no PC › Ligar painel**. No Android 13+, permita as notificações: uma notificação fixa mostra que o painel está ligado e tem o botão **Parar**.
3. A tela mostra um **QR**, um **código** de 8 caracteres (vale 5 minutos, uso único) e o **endereço**, por exemplo `http://192.168.0.10:8787/`.
   - Computador: abra o endereço no navegador e digite o código.
   - Celular/tablet: leia o QR com a câmera (o código já vai junto).
   - Pelo nome: `http://coinportracker.local:8787/` também funciona na maioria das redes.
4. Com "Aprovar cada novo aparelho" ligado (padrão), toque em **Aprovar** no app ou na notificação.
5. Pronto. O painel atualiza sozinho a cada 15 segundos enquanto a aba está visível.

Para trocar de computador, gere um novo código. Para tirar o acesso de alguém, use **Desconectar**, **Bloquear IP** ou **Encerrar todas as sessões**.

## O que o painel mostra (10 visões)
- **Logos das moedas:** SOL, BTC e os demais ativos conhecidos aparecem com o mesmo ícone do app (arquivos locais em `/icons/…`, só GET). Sem imagem, um círculo com as iniciais. Os ícones entram em todas as visões que listam um ativo.
- **Patrimônio:** total, variação 24 h, resultado real, resumo, gráfico com tooltip (1D, 1S, 1M, 1A, Tudo) e principais ativos.
- **Gráficos:** patrimônio por período, resultado e alocação lado a lado (`/api/v1/chart`).
- **Alocação:** rosca SVG por ativo, rede ou carteira (`/api/v1/allocation`).
- **Ativos:** tabela ordenável com busca e gaveta de detalhes (`/api/v1/asset`).
- **Carteiras:** saldos, redes, resultado e status por carteira (`/api/v1/wallets`).
- **Atividade:** histórico com busca e filtro por tipo (`/api/v1/activity`).
- **Lucro e prejuízo:** resultado real, não realizado, realizado e staking, por ativo (`/api/v1/pnl`).
- **Contábil:** custo das compras, Bens e Direitos em 31/12, origem do custo, vendas por mês e rendimentos de staking (`/api/v1/accounting`).
- **Metas:** meta de patrimônio e progresso (`/api/v1/goals`).
- **Staking:** contas, principal, recompensas e APR (`/api/v1/staking`).
- **Extras:** exportação CSV local, atalhos de teclado (`1–9`, `0`, `/`, `R`, `H`, `Esc`) e máscara local de privacidade. O layout se adapta a monitores largos, notebooks e tablets.

### Somente leitura, garantido por teste
A API `/api/v1/*` aceita apenas `GET`. Qualquer `POST`, `PUT`, `PATCH` ou `DELETE` recebe `405` com `Allow: GET`. Os únicos `POST` do servidor são `/auth/pair` e `/auth/logout`, que tratam só da sessão do navegador. Não há controle no painel que altere carteiras, ajustes ou dados do celular. O `WebHostReadOnlyTest` verifica isso em cada versão.

Com **Ocultar valores** ligado no app (ou no painel), todo valor sai mascarado e o gráfico só exibe a forma normalizada.

## Ajustes (no app)
| Ajuste | Padrão | Efeito |
|---|---|---|
| Manter conexão ativa | ligado | `PARTIAL_WAKE_LOCK` + `WifiLock` para não cair com a tela desligada |
| Velocidade de atualização | 5 s | intervalo entre atualizações (2 s, 5 s, 10 s ou 30 s) |
| Tema do terminal web | Obsidian | `Obsidian`, `Midnight` ou `Aurora` |
| Ocultar valores no PC | desligado | mascara saldos ao abrir o terminal |
| Exibir Carteiras / Atividade | ligado | controla a visibilidade das abas no navegador |
| Aprovar cada novo aparelho | ligado | além do código, você confirma no celular |
| Sessão dura | 1 dia | 1 h, 8 h, 1 dia ou 7 dias |
| Prender a sessão ao IP | ligado | se o computador mudar de IP, precisa parear de novo |
| Desligar sozinho sem acessos | 1 h | nunca, 15 min, 1 h ou 4 h |
| Nome coinportracker.local | ligado | anúncio mDNS na rede local |
| Permitir Tailscale | desligado | aceita acesso pela sua rede Tailscale |
| Porta | 8787 | 8787, 8080 ou 9090 |

## Segurança
- **Só a rede local:** o servidor só atende conexões que chegam por Wi-Fi, roteador do celular ou cabo/USB, vindas de endereços privados. Dados móveis e VPNs comuns são recusados.
- **Pareamento:** código de uso único com validade curta e aprovação no celular. Cinco erros bloqueiam o IP por 15 minutos (o tempo dobra a cada reincidência); 20 erros invalidam o código.
- **Sessões:** token aleatório de 256 bits em cookie `HttpOnly` e `SameSite=Strict`. O celular guarda só o hash SHA-256. As sessões expiram e podem ser revogadas.
- **Navegador:** Content-Security-Policy estrita, sem iframes, sem cache, sem referrer, Host e Origin conferidos e API só de leitura.
- **Sem criptografia na rede local:** a conexão é **HTTP**. Quem controla a mesma rede pode ler o tráfego, então use só redes de confiança. O app não usa certificado próprio, porque o navegador mostraria um alerta de risco, e nunca chama a conexão de "segura".

## Tailscale (opcional)
Para acessar fora de casa, ou para ter tráfego cifrado:
1. Instale o Tailscale (gratuito para uso pessoal) no celular e no computador, com a mesma conta.
2. No app, ligue **Permitir Tailscale** e ligue o painel (ou desligue e ligue de novo).
3. No computador, abra `http://<IP 100.x do celular>:8787/`. O endereço também aparece na tela do Web Host.

O tráfego vai cifrado pelo WireGuard do Tailscale. O CoinPortracker não usa túneis públicos nem serviços pagos.

## Consumo
O servidor atende até 48 conexões simultâneas (16 por IP, timeout de 20 s, resposta `503` se lotado), mantém sincronização leve em segundo plano enquanto ligado e armazena o gráfico em cache por 30 segundos (por período, moeda e modo privacidade). Sem acessos, o painel desliga sozinho no tempo escolhido.

## Limites
- O nome `coinportracker.local` depende de a rede deixar passar multicast. Se não abrir, use o IP.
- Redes de visitantes e algumas redes corporativas isolam os aparelhos entre si. Nelas o painel não abre.
- O Web Host não foi testado em aparelho físico neste ambiente. A validação foi por testes na JVM, incluindo um servidor real em socket local.
