(function () {
  "use strict";

  // 15.0: painel de mesa somente leitura (nenhuma ação altera dados do celular)
  const VIEW_TITLES = {
    overview: "Patrimônio",
    charts: "Gráficos",
    allocation: "Alocação",
    assets: "Ativos",
    wallets: "Carteiras",
    activity: "Atividade",
    pnl: "Lucro e prejuízo",
    accounting: "Contábil",
    goals: "Metas",
    staking: "Staking",
  };
  const VIEWS = ["overview", "charts", "allocation", "assets", "wallets", "activity", "pnl", "accounting", "goals", "staking"];
  const PALETTE = ["#F5F5F7", "#C9C9CF", "#9E9EA6", "#7A7A82", "#5E5E66", "#E5E5EA", "#B0B0B8", "#8C8C94", "#6E6E76", "#4A4A52"];
  const RANGES = ["D1", "W1", "M1", "Y1", "ALL"];
  const RANGE_LABEL = { D1: "1D", W1: "1S", M1: "1M", Y1: "1A", ALL: "Tudo" };

  const state = {
    view: "overview",
    range: "M1",
    allocMode: "byAsset",
    sortKey: "sort",
    sortAsc: false,
    search: "",
    actKind: "",
    localHide: localStorage.getItem("cpt_hide") === "1",
    theme: localStorage.getItem("cpt_theme") || "",
    meta: null,
    summary: null,
    assets: null,
    allocation: null,
    staking: null,
    wallets: null,
    pnl: null,
    chart: null,
    activity: null,
    accounting: null,
    goals: null,
    pollToken: null,
    failCount: 0,
    timer: null,
  };

  const $ = (id) => document.getElementById(id);
  const el = (tag, cls, text) => {
    const n = document.createElement(tag);
    if (cls) n.className = cls;
    if (text !== undefined && text !== null) n.textContent = String(text);
    return n;
  };

  /** Logo do ativo (arquivo local do host) com círculo das iniciais se a imagem falhar ou não existir. */
  function coinMark(symbol, icon, cls) {
    const wrap = el("div", "sym-avatar" + (cls ? " " + cls : ""));
    const raw = String(symbol || "").trim();
    const letters = (raw.replace(/[^A-Za-z0-9]/g, "") || "?").slice(0, raw.length <= 3 ? raw.length : 2).toUpperCase();
    wrap.appendChild(el("span", "sym-fallback", letters));
    if (icon) {
      const img = document.createElement("img");
      img.className = "sym-logo";
      img.alt = raw;
      img.src = icon;
      img.decoding = "async";
      img.referrerPolicy = "no-referrer";
      img.onload = () => wrap.classList.add("has-logo");
      img.onerror = () => { img.remove(); wrap.classList.remove("has-logo"); };
      wrap.appendChild(img);
    }
    return wrap;
  }

  function assetCell(symbol, name, icon, sub) {
    const sc = el("div", "sym-cell");
    sc.appendChild(coinMark(symbol, icon));
    const info = el("div");
    info.appendChild(el("div", "", symbol || "—"));
    if (name || sub) {
      const m = el("div", "muted", name || sub);
      m.style.fontSize = "11.5px";
      info.appendChild(m);
    }
    sc.appendChild(info);
    return sc;
  }

  function showToast(msg) {
    const t = $("toast");
    t.textContent = msg;
    t.classList.remove("hidden");
    clearTimeout(t._tid);
    t._tid = setTimeout(() => t.classList.add("hidden"), 2600);
  }

  function applyTheme() {
    document.documentElement.setAttribute("data-theme", "noir");
  }

  function mask(v) {
    if (state.localHide || (state.meta && state.meta.hideValues)) return "••••••";
    return v === undefined || v === null ? "—" : String(v);
  }

  async function req(url, opts = {}) {
    const ctrl = new AbortController();
    const tid = setTimeout(() => ctrl.abort(), 8000);
    try {
      const headers = Object.assign({ "X-Requested-With": "cpt" }, opts.headers || {});
      const res = await fetch(url, Object.assign({}, opts, { headers, signal: ctrl.signal, credentials: "same-origin" }));
      clearTimeout(tid);
      if (res.status === 401) {
        enterGate();
        throw new Error("unauthorized");
      }
      if (!res.ok) {
        const j = await res.json().catch(() => ({}));
        const err = new Error(j.error || "Erro HTTP " + res.status);
        err.status = res.status;
        err.data = j;
        throw err;
      }
      return await res.json();
    } catch (e) {
      clearTimeout(tid);
      throw e;
    }
  }

  function enterGate(msg) {
    clearTimeout(state.timer);
    $("shell").classList.add("hidden");
    $("gate").classList.remove("hidden");
    if (msg) $("pairMsg").textContent = msg;
    const hash = location.hash || "";
    const m = hash.match(/p=([^&]+)/);
    if (m && m[1]) {
      $("code").value = decodeURIComponent(m[1]);
      history.replaceState(null, "", location.pathname);
    }
  }

  function enterShell() {
    $("gate").classList.add("hidden");
    $("shell").classList.remove("hidden");
    applyTheme();
  }

  async function pollApproval() {
    if (!state.pollToken) return;
    try {
      const r = await req("/auth/status?poll=" + encodeURIComponent(state.pollToken));
      if (r.status === "approved") {
        state.pollToken = null;
        enterShell();
        await refreshAll(true);
        return;
      }
      if (r.status === "denied") {
        state.pollToken = null;
        $("pairMsg").textContent = "Acesso recusado no celular.";
        return;
      }
      setTimeout(pollApproval, 1500);
    } catch (_) {
      setTimeout(pollApproval, 2500);
    }
  }

  async function handlePair(e) {
    e.preventDefault();
    const code = $("code").value.replace(/\s+/g, "");
    if (!code) return;
    $("pairBtn").disabled = true;
    $("pairMsg").textContent = "Conectando…";
    try {
      const r = await fetch("/auth/pair", {
        method: "POST",
        headers: { "Content-Type": "application/json", "X-Requested-With": "cpt" },
        body: JSON.stringify({ code }),
        credentials: "same-origin",
      });
      const j = await r.json().catch(() => ({}));
      if (r.status === 200) {
        enterShell();
        await refreshAll(true);
      } else if (r.status === 202 && j.poll) {
        state.pollToken = j.poll;
        $("pairMsg").textContent = "Aprove a conexão na notificação do celular…";
        pollApproval();
      } else {
        $("pairMsg").textContent = j.error || "Não foi possível parear.";
      }
    } catch (_) {
      $("pairMsg").textContent = "Sem resposta do celular. Verifique o Wi-Fi.";
    } finally {
      $("pairBtn").disabled = false;
    }
  }

  function setConn(ok) {
    const pill = $("connPill");
    const banner = $("netBanner");
    const retry = $("retryBtn");
    if (ok) {
      pill.textContent = "Conectado";
      pill.className = "conn-pill ok";
      banner.classList.add("hidden");
      retry.classList.add("hidden");
    } else {
      pill.textContent = "Reconectando…";
      pill.className = "conn-pill warn";
      banner.classList.remove("hidden");
      retry.classList.remove("hidden");
    }
  }

  async function refreshAll(withHeavy = false) {
    try {
      const tasks = [
        req("/api/v1/meta").then((d) => { state.meta = d; applyTheme(); }),
        req("/api/v1/summary").then((d) => { state.summary = d; }),
        req("/api/v1/assets").then((d) => { state.assets = d; }),
      ];
      if (withHeavy || state.view === "accounting" || state.view === "overview") {
        tasks.push(req("/api/v1/accounting").then((d) => { state.accounting = d; }).catch(() => {}));
      }
      if (withHeavy || state.view === "goals" || state.view === "overview") {
        tasks.push(req("/api/v1/goals").then((d) => { state.goals = d; }).catch(() => {}));
      }
      if (withHeavy || !state.chart || state.view === "overview" || state.view === "charts") {
        tasks.push(req("/api/v1/chart?range=" + state.range).then((d) => { state.chart = d; }));
      }
      if (withHeavy || state.view === "allocation" || state.view === "overview" || state.view === "charts") {
        tasks.push(req("/api/v1/allocation").then((d) => { state.allocation = d; }));
      }
      if (withHeavy || state.view === "staking") {
        tasks.push(req("/api/v1/staking").then((d) => { state.staking = d; }));
      }
      if (withHeavy || state.view === "wallets") {
        tasks.push(req("/api/v1/wallets").then((d) => { state.wallets = d; }));
      }
      if (withHeavy || state.view === "pnl" || state.view === "charts") {
        tasks.push(req("/api/v1/pnl").then((d) => { state.pnl = d; }));
      }
      if (withHeavy || state.view === "activity") {
        const aq = new URLSearchParams({ limit: "60" });
        if (state.actKind) aq.set("kind", state.actKind);
        if (state.search) aq.set("q", state.search);
        tasks.push(req("/api/v1/activity?" + aq.toString()).then((d) => { state.activity = d; }));
      }
      await Promise.all(tasks);
      state.failCount = 0;
      setConn(true);
      if (state.meta) {
        $("navWallets").classList.toggle("hidden", state.meta.showWallets === false);
        $("navActivity").classList.toggle("hidden", state.meta.showActivity === false);
        $("liveBadge").lastElementChild.textContent = "AO VIVO · " + (state.meta.refreshSec || 5) + "s";
      }
      render();
    } catch (e) {
      if (e.message === "unauthorized") return;
      state.failCount++;
      setConn(false);
    } finally {
      scheduleNext();
    }
  }

  function scheduleNext() {
    clearTimeout(state.timer);
    const baseMs = ((state.meta && state.meta.refreshSec) ? state.meta.refreshSec : 5) * 1000;
    const waitMs = state.failCount > 0 ? Math.min(30000, 2000 * Math.pow(2, Math.min(state.failCount, 4))) : baseMs;
    state.timer = setTimeout(() => refreshAll(false), waitMs);
  }

  function badge(text, dir) {
    const cls = dir === "up" ? "badge up" : dir === "down" ? "badge down" : "badge neu";
    return el("span", cls, text || "—");
  }

  function buildChart(chartData) {
    const wrap = el("div", "chart-box");
    const pts = (chartData && chartData.points) || [];
    if (pts.length < 2) {
      wrap.appendChild(el("div", "muted", "Sem dados suficientes para este período."));
      return wrap;
    }
    const W = 720, H = 210, P = 14;
    const ys = pts.map((p) => p[1]);
    const minY = Math.min(...ys), maxY = Math.max(...ys);
    const spanY = (maxY - minY) || 1;
    const coords = pts.map((p, i) => [
      P + (i / (pts.length - 1)) * (W - P * 2),
      H - P - ((p[1] - minY) / spanY) * (H - P * 2),
      p[0],
      p[1],
    ]);

    let d = `M ${coords[0][0].toFixed(1)} ${coords[0][1].toFixed(1)}`;
    for (let i = 1; i < coords.length; i++) {
      const p0 = coords[i - 1], p1 = coords[i];
      const cx = ((p0[0] + p1[0]) / 2).toFixed(1);
      d += ` C ${cx} ${p0[1].toFixed(1)}, ${cx} ${p1[1].toFixed(1)}, ${p1[0].toFixed(1)} ${p1[1].toFixed(1)}`;
    }
    const area = d + ` L ${coords[coords.length - 1][0].toFixed(1)} ${H - P} L ${coords[0][0].toFixed(1)} ${H - P} Z`;
    const isUp = ys[ys.length - 1] >= ys[0];
    const strokeCol = isUp ? "var(--accent)" : "var(--down)";

    const ns = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(ns, "svg");
    svg.setAttribute("viewBox", `0 0 ${W} ${H}`);
    svg.setAttribute("preserveAspectRatio", "none");

    const defs = document.createElementNS(ns, "defs");
    const lg = document.createElementNS(ns, "linearGradient");
    lg.setAttribute("id", "cgrad");
    lg.setAttribute("x1", "0"); lg.setAttribute("y1", "0"); lg.setAttribute("x2", "0"); lg.setAttribute("y2", "1");
    const s1 = document.createElementNS(ns, "stop");
    s1.setAttribute("offset", "0%"); s1.setAttribute("stop-color", strokeCol); s1.setAttribute("stop-opacity", "0.34");
    const s2 = document.createElementNS(ns, "stop");
    s2.setAttribute("offset", "100%"); s2.setAttribute("stop-color", strokeCol); s2.setAttribute("stop-opacity", "0.0");
    lg.append(s1, s2); defs.appendChild(lg); svg.appendChild(defs);

    const pArea = document.createElementNS(ns, "path");
    pArea.setAttribute("d", area); pArea.setAttribute("fill", "url(#cgrad)");
    const pLine = document.createElementNS(ns, "path");
    pLine.setAttribute("d", d); pLine.setAttribute("fill", "none"); pLine.setAttribute("stroke", strokeCol); pLine.setAttribute("stroke-width", "2.6");
    const guide = document.createElementNS(ns, "line");
    guide.setAttribute("y1", String(P)); guide.setAttribute("y2", String(H - P));
    guide.setAttribute("stroke", "rgba(255,255,255,0.22)"); guide.setAttribute("stroke-dasharray", "3 3"); guide.style.display = "none";
    const dot = document.createElementNS(ns, "circle");
    dot.setAttribute("r", "4.5"); dot.setAttribute("fill", strokeCol); dot.style.display = "none";

    svg.append(pArea, pLine, guide, dot);
    wrap.appendChild(svg);

    const tip = el("div", "chart-tip hidden");
    wrap.appendChild(tip);

    svg.addEventListener("mousemove", (ev) => {
      const rect = svg.getBoundingClientRect();
      const ratio = Math.max(0, Math.min(1, (ev.clientX - rect.left) / rect.width));
      const idx = Math.round(ratio * (coords.length - 1));
      const pt = coords[idx];
      guide.setAttribute("x1", pt[0].toFixed(1)); guide.setAttribute("x2", pt[0].toFixed(1));
      guide.style.display = "";
      dot.setAttribute("cx", pt[0].toFixed(1)); dot.setAttribute("cy", pt[1].toFixed(1));
      dot.style.display = "";
      const dt = new Date(pt[2]).toLocaleString("pt-BR", { day: "2-digit", month: "short", hour: "2-digit", minute: "2-digit" });
      const valStr = chartData.normalized || state.localHide ? "••••••" : pt[3].toLocaleString("pt-BR", { maximumFractionDigits: 2 }) + " " + (chartData.currency || "");
      tip.textContent = `${dt} · ${valStr}`;
      tip.classList.remove("hidden");
    });
    svg.addEventListener("mouseleave", () => {
      guide.style.display = "none"; dot.style.display = "none"; tip.classList.add("hidden");
    });
    return wrap;
  }

  function renderOverview() {
    const frag = document.createDocumentFragment();
    const s = state.summary || {};
    const heroGrid = el("div", "hero-grid");

    // Total Balance + Chart Card
    const hero = el("section", "glass card");
    const head = el("div", "card-head");
    head.appendChild(el("span", "card-title", "Patrimônio total (" + (s.currency || "BRL") + ")"));
    const rbar = el("div", "range-bar");
    RANGES.forEach((rg) => {
      const b = el("button", "range-btn" + (state.range === rg ? " active" : ""), RANGE_LABEL[rg] || rg);
      b.onclick = async () => {
        state.range = rg;
        state.chart = await req("/api/v1/chart?range=" + rg).catch(() => state.chart);
        render();
      };
      rbar.appendChild(b);
    });
    head.appendChild(rbar);
    hero.appendChild(head);
    hero.appendChild(el("div", "hero-val", mask(s.total)));
    const sub = el("div", "hero-sub");
    sub.appendChild(badge((s.change24hPct || "—") + " (24h)", s.change24hDir));
    sub.appendChild(el("span", s.change24hDir === "up" ? "up" : s.change24hDir === "down" ? "down" : "muted", mask(s.change24h)));
    if (s.result) {
      sub.appendChild(el("span", "muted", "· Resultado real:"));
      sub.appendChild(badge(mask(s.result) + " (" + (s.resultPct || "—") + ")", s.resultDir));
    }
    hero.appendChild(sub);
    hero.appendChild(buildChart(state.chart));
    heroGrid.appendChild(hero);

    // Quick Summary Side Card
    const side = el("section", "glass card");
    const sh = el("div", "card-head");
    sh.appendChild(el("span", "card-title", "Resumo"));
    side.appendChild(sh);
    const sg = el("div", "stat-grid");
    const stats = [
      ["Valor investido", mask(s.invested || "—")],
      ["Não realizado", mask(s.unrealized || "—")],
      ["Realizado", mask(s.realized || "—")],
      ["Staking", mask(s.stakingRewards || "—")],
      ["Ativos", String(s.assets ?? 0)],
      ["Carteiras", String(s.wallets ?? 0)],
    ];
    stats.forEach(([lbl, val]) => {
      const box = el("div", "stat-box");
      box.append(el("div", "lbl", lbl), el("div", "val", val));
      sg.appendChild(box);
    });
    side.appendChild(sg);
    heroGrid.appendChild(side);
    frag.appendChild(heroGrid);

    // Top Assets Preview
    frag.appendChild(buildAssetsCard(8));
    return frag;
  }

  function buildAssetsCard(limit) {
    const card = el("section", "glass card");
    const head = el("div", "card-head");
    head.appendChild(el("span", "card-title", limit ? "Principais Ativos" : "Todos os Ativos"));
    if (limit) {
      const more = el("button", "btn btn-ghost sm", "Ver todos →");
      more.onclick = () => switchView("assets");
      head.appendChild(more);
    }
    card.appendChild(head);

    const raw = (state.assets && state.assets.items) || [];
    const q = state.search.trim().toLowerCase();
    let list = q ? raw.filter((a) => a.symbol.toLowerCase().includes(q) || a.name.toLowerCase().includes(q) || (a.networks || []).some((n) => n.toLowerCase().includes(q))) : raw.slice();
    list.sort((a, b) => {
      const av = a[state.sortKey] ?? "";
      const bv = b[state.sortKey] ?? "";
      if (typeof av === "number" && typeof bv === "number") return state.sortAsc ? av - bv : bv - av;
      return state.sortAsc ? String(av).localeCompare(String(bv)) : String(bv).localeCompare(String(av));
    });
    if (limit) list = list.slice(0, limit);

    const wrap = el("div", "table-wrap");
    const tbl = el("table");
    const thead = el("thead");
    const hr = el("tr");
    const cols = [
      ["symbol", "Ativo", false],
      ["price", "Preço", true],
      ["amount", "Saldo", true],
      ["sort", "Valor", true],
      ["change24h", "24h", true],
      ["pnl", "P&L", true],
      ["share", "Peso", true],
    ];
    cols.forEach(([k, lbl, isNum]) => {
      const th = el("th", isNum ? "num" : "", lbl + (state.sortKey === k ? (state.sortAsc ? " ↑" : " ↓") : ""));
      th.onclick = () => {
        if (state.sortKey === k) state.sortAsc = !state.sortAsc;
        else { state.sortKey = k; state.sortAsc = false; }
        render();
      };
      hr.appendChild(th);
    });
    thead.appendChild(hr);
    tbl.appendChild(thead);

    const tbody = el("tbody");
    if (!list.length) {
      const tr = el("tr");
      const td = el("td", "muted", "Nenhum ativo encontrado.");
      td.colSpan = 7;
      tr.appendChild(td);
      tbody.appendChild(tr);
    } else {
      list.forEach((a) => {
        const tr = el("tr", "clickable");
        tr.onclick = () => openAssetDrawer(a.key);

        const tdSym = el("td");
        tdSym.appendChild(assetCell(a.symbol, a.name, a.icon));

        const tdPrice = el("td", "num", a.price);
        const tdAmt = el("td", "num", mask(a.amount));
        const tdVal = el("td", "num", mask(a.value));
        const tdChg = el("td", "num");
        tdChg.appendChild(badge(a.change24h, a.change24hDir));
        const tdPnl = el("td", "num");
        tdPnl.appendChild(el("span", a.pnlDir === "up" ? "up" : a.pnlDir === "down" ? "down" : "muted", mask(a.pnl)));
        const tdShare = el("td", "num muted", a.share);

        tr.append(tdSym, tdPrice, tdAmt, tdVal, tdChg, tdPnl, tdShare);
        tbody.appendChild(tr);
      });
    }
    tbl.appendChild(tbody);
    wrap.appendChild(tbl);
    card.appendChild(wrap);
    return card;
  }

  function renderPnl() {
    const frag = document.createDocumentFragment();
    const p = state.pnl || {};
    const kpis = el("div", "kpi-grid");
    const items = [
      ["Resultado Real", p.real ? mask(p.real.result) : mask(p.total), p.real ? p.real.resultPct : p.totalPct],
      ["Investido (Líquido)", p.real ? mask(p.real.invested) : mask(p.openCost), "Base de custo"],
      ["Não Realizado", mask(p.unrealized), "Posições abertas"],
      ["Realizado + Staking", mask(p.realized), "Yield: " + mask(p.staking)],
    ];
    items.forEach(([t, v, sub]) => {
      const c = el("div", "glass card");
      c.append(el("div", "card-title", t), el("div", "kpi-val", v), el("div", "kpi-sub", sub || ""));
      kpis.appendChild(c);
    });
    frag.appendChild(kpis);

    const card = el("section", "glass card");
    const head = el("div", "card-head");
    head.appendChild(el("span", "card-title", "Desempenho por Ativo"));
    card.appendChild(head);
    const wrap = el("div", "table-wrap");
    const tbl = el("table");
    const thead = el("thead");
    const hr = el("tr");
    ["Ativo", "Valor Atual", "Custo Aberto", "Preço Médio", "P&L Total"].forEach((h, idx) => {
      hr.appendChild(el("th", idx > 0 ? "num" : "", h));
    });
    thead.appendChild(hr);
    tbl.appendChild(thead);
    const tbody = el("tbody");
    ((p && p.items) || []).forEach((it) => {
      const tr = el("tr", "clickable");
      tr.onclick = () => openAssetDrawer(it.key);
      tr.append(
        (() => { const td = el("td"); td.appendChild(assetCell(it.symbol, it.name, it.icon)); return td; })(),
        el("td", "num", mask(it.value)),
        el("td", "num muted", mask(it.cost)),
        el("td", "num muted", it.avgCost || "—"),
        el("td", "num " + (it.pnlDir === "up" ? "up" : it.pnlDir === "down" ? "down" : ""), mask(it.pnl) + " (" + it.pnlPct + ")")
      );
      tbody.appendChild(tr);
    });
    tbl.appendChild(tbody);
    wrap.appendChild(tbl);
    card.appendChild(wrap);
    frag.appendChild(card);
    return frag;
  }

  function renderWallets() {
    const card = el("section", "glass card");
    const head = el("div", "card-head");
    head.appendChild(el("span", "card-title", "Carteiras Monitoradas"));
    card.appendChild(head);
    const items = (state.wallets && state.wallets.items) || [];
    const wrap = el("div", "table-wrap");
    const tbl = el("table");
    const hr = el("tr");
    ["Carteira", "Tipo / Endereço", "Redes", "Saldo", "P&L", "Status"].forEach((h, i) => {
      hr.appendChild(el("th", (i === 3 || i === 4) ? "num" : "", h));
    });
    const thead = el("thead"); thead.appendChild(hr); tbl.appendChild(thead);
    const tbody = el("tbody");
    items.forEach((w) => {
      const tr = el("tr");
      const tdNets = el("td");
      const cr = el("div", "chip-row");
      (w.networks || []).forEach((n, i) => {
        const chip = el("span", "chip chip-net");
        chip.appendChild(coinMark(n, (w.icons || [])[i], "sym-avatar-sm"));
        chip.appendChild(document.createTextNode(n));
        cr.appendChild(chip);
      });
      tdNets.appendChild(cr);
      const tdSt = el("td");
      tdSt.appendChild(badge(w.error ? "Erro" : "OK", w.error ? "down" : "up"));
      tr.append(
        el("td", "", w.name),
        el("td", "muted", w.kind + " · " + w.address),
        tdNets,
        el("td", "num", mask(w.value)),
        el("td", "num " + (w.pnlDir === "up" ? "up" : w.pnlDir === "down" ? "down" : ""), mask(w.pnl)),
        tdSt
      );
      tbody.appendChild(tr);
    });
    tbl.appendChild(tbody);
    wrap.appendChild(tbl);
    card.appendChild(wrap);
    return card;
  }

  function renderAllocation() {
    const card = el("section", "glass card");
    const head = el("div", "card-head");
    head.appendChild(el("span", "card-title", "Distribuição do Portfólio"));
    const tabs = el("div", "range-bar");
    [["byAsset", "Por ativo"], ["byNetwork", "Por rede"], ["byWallet", "Por carteira"]].forEach(([m, lbl]) => {
      const b = el("button", "range-btn" + (state.allocMode === m ? " active" : ""), lbl);
      b.onclick = () => { state.allocMode = m; render(); };
      tabs.appendChild(b);
    });
    head.appendChild(tabs);
    card.appendChild(head);

    const list = (state.allocation && state.allocation[state.allocMode]) || [];
    const wrap = el("div", "alloc-wrap");
    const ns = "http://www.w3.org/2000/svg";
    const svg = document.createElementNS(ns, "svg");
    svg.setAttribute("viewBox", "0 0 180 180");
    svg.setAttribute("width", "200");
    svg.setAttribute("height", "200");

    const R = 68, C = 2 * Math.PI * R;
    let offset = 0;
    list.forEach((s, idx) => {
      const frac = Math.max(0, Math.min(1, s.share || 0));
      const len = frac * C;
      const circ = document.createElementNS(ns, "circle");
      circ.setAttribute("cx", "90"); circ.setAttribute("cy", "90"); circ.setAttribute("r", String(R));
      circ.setAttribute("fill", "none");
      circ.setAttribute("stroke", PALETTE[idx % PALETTE.length]);
      circ.setAttribute("stroke-width", "22");
      circ.setAttribute("stroke-dasharray", `${len.toFixed(2)} ${(C - len).toFixed(2)}`);
      circ.setAttribute("stroke-dashoffset", String(-offset));
      circ.setAttribute("transform", "rotate(-90 90 90)");
      svg.appendChild(circ);
      offset += len;
    });

    const legend = el("div", "alloc-legend");
    list.forEach((s, idx) => {
      const row = el("div", "alloc-row");
      const sw = el("span", "swatch");
      sw.style.background = PALETTE[idx % PALETTE.length];
      const lab = el("span", "alloc-lab");
      lab.appendChild(coinMark(s.label, s.icon, "sym-avatar-sm"));
      lab.appendChild(el("span", "", s.label));
      row.append(sw, lab, el("span", "muted", (s.share * 100).toFixed(1) + "%"), el("span", "", mask(s.value)));
      legend.appendChild(row);
    });

    wrap.append(svg, legend);
    card.appendChild(wrap);
    return card;
  }

  function renderStaking() {
    const card = el("section", "glass card");
    const head = el("div", "card-head");
    const title = el("span", "card-title card-title-row");
    title.appendChild(coinMark("SOL", state.staking && state.staking.icon));
    title.appendChild(document.createTextNode("Staking Solana"));
    head.appendChild(title);
    head.appendChild(badge("Rendimento: " + mask((state.staking && state.staking.total) || "—"), "up"));
    card.appendChild(head);

    const items = (state.staking && state.staking.items) || [];
    const wrap = el("div", "table-wrap");
    const tbl = el("table");
    const hr = el("tr");
    ["Conta", "Principal", "Recompensas", "Valor", "APR", "Épocas"].forEach((h, i) => {
      hr.appendChild(el("th", i >= 1 ? "num" : "", h));
    });
    const thead = el("thead"); thead.appendChild(hr); tbl.appendChild(thead);
    const tbody = el("tbody");
    if (!items.length) {
      const tr = el("tr"); const td = el("td", "muted", "Nenhuma conta de staking encontrada."); td.colSpan = 6; tr.appendChild(td); tbody.appendChild(tr);
    } else {
      items.forEach((st) => {
        const tr = el("tr");
        tr.append(
          el("td", "", st.account),
          el("td", "num", mask(st.principal)),
          el("td", "num up", mask(st.rewards)),
          el("td", "num", mask(st.rewardsValue)),
          el("td", "num", st.apr),
          el("td", "num muted", String(st.epochs))
        );
        tbody.appendChild(tr);
      });
    }
    tbl.appendChild(tbody); wrap.appendChild(tbl); card.appendChild(wrap);
    return card;
  }

  function renderActivity() {
    const card = el("section", "glass card");
    const head = el("div", "card-head");
    head.appendChild(el("span", "card-title", "Histórico de Atividade"));
    const filters = el("div", "range-bar");
    [["", "Tudo"], ["TRANSFER", "Transferências"], ["SWAP", "Swaps"], ["STAKE", "Staking"]].forEach(([k, lbl]) => {
      const b = el("button", "range-btn" + (state.actKind === k ? " active" : ""), lbl);
      b.onclick = () => { state.actKind = k; refreshAll(true); };
      filters.appendChild(b);
    });
    head.appendChild(filters);
    card.appendChild(head);

    const items = (state.activity && state.activity.items) || [];
    const wrap = el("div", "table-wrap");
    const tbl = el("table");
    const hr = el("tr");
    ["Tipo", "Ativo", "Quantidade", "Rede", "Carteira", "Data"].forEach((h, i) => {
      hr.appendChild(el("th", i === 2 ? "num" : "", h));
    });
    const thead = el("thead"); thead.appendChild(hr); tbl.appendChild(thead);
    const tbody = el("tbody");
    items.forEach((tx) => {
      const tr = el("tr");
      const dt = tx.time ? new Date(tx.time).toLocaleString("pt-BR", { day: "2-digit", month: "2-digit", hour: "2-digit", minute: "2-digit" }) : "—";
      tr.append(
        el("td", "", tx.label),
        (() => { const td = el("td"); td.appendChild(assetCell(tx.symbol, tx.network, tx.icon)); return td; })(),
        el("td", "num", mask(tx.amount)),
        el("td", "muted", tx.network),
        el("td", "muted", tx.wallet),
        el("td", "muted", dt)
      );
      tbody.appendChild(tr);
    });
    tbl.appendChild(tbody); wrap.appendChild(tbl); card.appendChild(wrap);
    return card;
  }

  async function openAssetDrawer(key) {
    try {
      const d = await req("/api/v1/asset?id=" + encodeURIComponent(key));
      $("drawerSym").textContent = d.symbol;
      $("drawerName").textContent = d.name;
      const markHost = $("drawerMark");
      markHost.textContent = "";
      markHost.appendChild(coinMark(d.symbol, d.icon, "sym-avatar-lg"));
      const body = $("drawerBody");
      body.textContent = "";

      const sg = el("div", "stat-grid");
      [
        ["Valor", mask(d.value)],
        ["Saldo", mask(d.amount)],
        ["Preço", d.price],
        ["Variação 24h", d.change24h],
        ["P&L Total", mask(d.pnl) + " (" + d.pnlPct + ")"],
        ["Custo Aberto", mask(d.cost)],
        ["Preço Médio", d.avgCost || "—"],
      ].forEach(([l, v]) => {
        const b = el("div", "stat-box");
        b.append(el("div", "lbl", l), el("div", "val", v));
        sg.appendChild(b);
      });
      body.appendChild(sg);

      const nets = el("div", "chip-row");
      (d.networks || []).forEach((n) => nets.appendChild(el("span", "chip", n)));
      body.appendChild(nets);

      if (d.activity && d.activity.length) {
        body.appendChild(el("div", "card-title", "Atividade Recente"));
        d.activity.forEach((tx) => {
          const r = el("div", "stat-box");
          r.append(el("div", "val", mask(tx.amount) + " " + d.symbol), el("div", "lbl", tx.network + " · " + tx.wallet));
          body.appendChild(r);
        });
      }
      $("drawerBackdrop").classList.remove("hidden");
      $("drawer").classList.remove("hidden");
    } catch (_) {
      showToast("Não foi possível carregar os detalhes do ativo.");
    }
  }

  function closeDrawer() {
    $("drawerBackdrop").classList.add("hidden");
    $("drawer").classList.add("hidden");
  }

  function exportCsv() {
    const rows = (state.assets && state.assets.items) || [];
    if (!rows.length) return showToast("Sem dados para exportar.");
    const lines = ["Simbolo,Nome,Saldo,Preco,Valor,24h,PnL,Peso"];
    rows.forEach((a) => {
      const esc = (v) => '"' + String(v ?? "").replace(/"/g, '""') + '"';
      lines.push([a.symbol, a.name, mask(a.amount), a.price, mask(a.value), a.change24h, mask(a.pnl), a.share].map(esc).join(","));
    });
    const blob = new Blob([lines.join("\n")], { type: "text/csv;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url; a.download = "coinportracker-ativos.csv";
    a.click();
    URL.revokeObjectURL(url);
    showToast("CSV exportado.");
  }

  function switchView(v) {
    state.view = v;
    $("viewTitle").textContent = VIEW_TITLES[v] || "Painel";
    document.querySelectorAll(".nav-item").forEach((b) => b.classList.toggle("active", b.dataset.view === v));
    render();
    refreshAll(false);
  }

  function render() {
    const root = $("content");
    root.textContent = "";
    if (state.view === "overview") root.appendChild(renderOverview());
    else if (state.view === "assets") root.appendChild(buildAssetsCard(0));
    else if (state.view === "pnl") root.appendChild(renderPnl());
    else if (state.view === "wallets") root.appendChild(renderWallets());
    else if (state.view === "allocation") root.appendChild(renderAllocation());
    else if (state.view === "staking") root.appendChild(renderStaking());
    else if (state.view === "activity") root.appendChild(renderActivity());
    else if (state.view === "charts") root.appendChild(renderCharts());
    else if (state.view === "accounting") root.appendChild(renderAccounting());
    else if (state.view === "goals") root.appendChild(renderGoals());
  }

  function rangeBar() {
    const rbar = el("div", "range-bar");
    RANGES.forEach((rg) => {
      const b = el("button", "range-btn" + (state.range === rg ? " active" : ""), RANGE_LABEL[rg]);
      b.onclick = async () => {
        state.range = rg;
        state.chart = await req("/api/v1/chart?range=" + rg).catch(() => state.chart);
        render();
      };
      rbar.appendChild(b);
    });
    return rbar;
  }

  function kpi(lbl, val, sub, dir) {
    const k = el("div", "kpi");
    k.appendChild(el("div", "lbl", lbl));
    k.appendChild(el("div", "val" + (dir === "up" ? " up" : dir === "down" ? " down" : ""), val));
    if (sub) k.appendChild(el("div", "sub", sub));
    return k;
  }

  function card(title, cls) {
    const c = el("section", "glass card " + (cls || ""));
    const h = el("div", "card-head");
    h.appendChild(el("span", "card-title", title));
    c.appendChild(h);
    return c;
  }

  function table(headers, rows, numCols) {
    const t = el("table", "grid");
    const thead = el("thead"); const tr = el("tr");
    headers.forEach((h, i) => tr.appendChild(el("th", numCols.includes(i) ? "num" : "", h)));
    thead.appendChild(tr); t.appendChild(thead);
    const tb = el("tbody");
    rows.forEach((r) => {
      const row = el("tr");
      r.forEach((v, i) => {
        const td = el("td", numCols.includes(i) ? "num" : "");
        if (v instanceof Node) td.appendChild(v);
        else td.textContent = v == null ? "" : String(v);
        row.appendChild(td);
      });
      tb.appendChild(row);
    });
    t.appendChild(tb);
    return t;
  }

  function renderCharts() {
    const s = state.summary || {};
    const g = el("div", "view-grid");
    const main = card("Patrimônio · " + (RANGE_LABEL[state.range] || ""), "span-12");
    main.firstChild.appendChild(rangeBar());
    const ch = buildChart(state.chart); ch.classList.add("tall");
    main.appendChild(el("div", "hero-val", mask(s.total)));
    main.appendChild(ch);
    g.appendChild(main);
    const pc = card("Resultado", "span-6");
    const row = el("div", "kpi-row");
    row.appendChild(kpi("Resultado real", mask(s.result || "—"), s.resultPct || "", s.resultDir));
    row.appendChild(kpi("24 h", mask(s.change24h || "—"), s.change24hPct || "", s.change24hDir));
    pc.appendChild(row);
    g.appendChild(pc);
    const al = card("Alocação", "span-6");
    const list = (state.allocation && state.allocation.byAsset) || [];
    list.slice(0, 6).forEach((a) => {
      const r = el("div", "kv-row");
      const lab = el("span", "alloc-lab");
      lab.appendChild(coinMark(a.label, a.icon, "sym-avatar-sm"));
      lab.appendChild(el("span", "", a.label || "—"));
      r.appendChild(lab);
      r.appendChild(el("span", "muted", ((a.share || 0) * 100).toFixed(1) + "% · " + mask(a.value)));
      al.appendChild(r);
    });
    g.appendChild(al);
    return g;
  }

  function renderAccounting() {
    const a = state.accounting;
    const g = el("div", "view-grid");
    if (!a) { const c = card("Contábil", "span-12"); c.appendChild(el("div", "muted", "Carregando…")); g.appendChild(c); return g; }
    const top = el("div", "kpi-row span-12");
    top.appendChild(kpi("Custo das compras", mask(a.lotsCost), a.exactCost && a.imported ? "Exato por extrato: " + mask(a.exactCost) : "Estimado pela blockchain"));
    top.appendChild(kpi("Valor investido", mask(a.invested), "Base do resultado no app"));
    top.appendChild(kpi("Vendas no ano", mask(a.soldYear), "Isenção mensal " + (a.exemption || "")));
    top.appendChild(kpi("Imposto sugerido", mask(a.taxYear), "Ganho " + mask(a.gainYear)));
    g.appendChild(top);
    const h = card("Bens e Direitos · 31/12/" + a.year, "span-8");
    h.appendChild(table(["Ativo", "Código", "Quantidade", "Custo"], (a.holdings || []).map((x) => {
      const cell = el("div", "sym-cell");
      cell.appendChild(coinMark(x.symbol, x.icon));
      cell.appendChild(el("span", "", x.symbol + (x.estimated ? " · estimado" : "")));
      return [cell, x.code, mask(x.qty), mask(x.cost)];
    }), [2, 3]));
    if (!(a.holdings || []).length) h.appendChild(el("div", "muted", "Sem posição com custo."));
    g.appendChild(h);
    const src = card("Origem do custo", "span-4");
    (a.sources || []).forEach((x) => {
      const r = el("div", "kv-row");
      r.appendChild(el("span", "", x.source + " · " + x.lots + " lote" + (x.lots === 1 ? "" : "s")));
      r.appendChild(el("span", x.exact ? "tag" : "muted", mask(x.cost)));
      src.appendChild(r);
    });
    src.appendChild(el("p", "ro-note", "Transferências reconhecidas: " + (a.transfers || 0)));
    g.appendChild(src);
    const m = card("Vendas por mês", "span-6");
    m.appendChild(table(["Mês", "Vendido", "Ganho", "Situação"], (a.months || []).map((x) => [x.month, mask(x.sold), mask(x.gain), x.exempt ? "Isento" : "DARF " + mask(x.tax)]), [1, 2]));
    if (!(a.months || []).length) m.appendChild(el("div", "muted", "Nenhuma venda."));
    g.appendChild(m);
    const st = card("Rendimentos de staking", "span-6");
    st.appendChild(table(["Ano", "Recebimentos", "Total"], (a.staking || []).map((x) => [String(x.year), String(x.count), mask(x.total)]), [1, 2]));
    if (!(a.staking || []).length) st.appendChild(el("div", "muted", "Nenhum rendimento."));
    g.appendChild(st);
    return g;
  }

  function renderGoals() {
    const go = state.goals;
    const g = el("div", "view-grid");
    const c = card("Meta de patrimônio", "span-12");
    if (!go || !go.set) {
      c.appendChild(el("div", "muted", "Nenhuma meta definida. Defina no celular em Ajustes › Metas."));
      g.appendChild(c); return g;
    }
    const row = el("div", "kpi-row");
    row.appendChild(kpi("Meta", mask(go.target)));
    row.appendChild(kpi("Patrimônio", mask(go.total)));
    row.appendChild(kpi("Progresso", go.pct || "—"));
    row.appendChild(kpi("Falta", mask(go.remaining)));
    c.appendChild(row);
    const tr = el("div", "goal-track"); const fill = el("div", "goal-fill");
    fill.style.width = Math.max(0, Math.min(100, (go.progress || 0) * 100)).toFixed(1) + "%";
    tr.appendChild(fill);
    c.appendChild(el("div", "", ""));
    c.appendChild(tr);
    g.appendChild(c);
    return g;
  }

  // Event bindings
  $("pairForm").addEventListener("submit", handlePair);
  $("logoutBtn").addEventListener("click", async () => {
    await fetch("/auth/logout", { method: "POST", headers: { "X-Requested-With": "cpt" }, credentials: "same-origin" }).catch(() => {});
    enterGate("Sessão encerrada.");
  });
  $("hideBtn").addEventListener("click", () => {
    state.localHide = !state.localHide;
    localStorage.setItem("cpt_hide", state.localHide ? "1" : "0");
    $("hideBtn").textContent = state.localHide ? "Mostrar" : "Ocultar";
    render();
  });
  $("exportBtn").addEventListener("click", exportCsv);
  $("syncBtn").addEventListener("click", () => refreshAll(true));
  $("retryBtn").addEventListener("click", () => refreshAll(true));
  $("searchInput").addEventListener("input", (e) => {
    state.search = e.target.value;
    if (state.view === "activity") refreshAll(false); else render();
  });
  $("drawerClose").addEventListener("click", closeDrawer);
  $("drawerBackdrop").addEventListener("click", closeDrawer);
  document.querySelectorAll(".nav-item").forEach((b) => b.addEventListener("click", () => switchView(b.dataset.view)));

  document.addEventListener("keydown", (e) => {
    if (e.target.tagName === "INPUT") {
      if (e.key === "Escape") e.target.blur();
      return;
    }
    if (e.key >= "0" && e.key <= "9") switchView(VIEWS[e.key === "0" ? 9 : Number(e.key) - 1]);
    else if (e.key === "/") { e.preventDefault(); $("searchInput").focus(); }
    else if (e.key.toLowerCase() === "r") refreshAll(true);
    else if (e.key.toLowerCase() === "h") $("hideBtn").click();
    else if (e.key === "Escape") closeDrawer();
  });

  // Boot
  (async function boot() {
    $("hideBtn").textContent = state.localHide ? "Mostrar" : "Ocultar";
    try {
      await req("/api/v1/summary").then((d) => { state.summary = d; });
      enterShell();
      await refreshAll(true);
    } catch (_) {
      enterGate();
    }
  })();
})();
