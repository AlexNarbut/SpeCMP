// «Проверка состояния» — концепт К2 «Что изменилось» (design/briefs/check-state-compact/concepts.md).
// Экран отвечает «блок увидел?»: машина — сводка, под ней живая лента изменений, ниже все зоны; команды — шит-полка.
// Части экрана (силуэт, пропеллер, температуры, кнопки пульта, шиты, пилюля P-b) берутся из CheckState.jsx без правок:
// исходник подключается здесь же и отдаёт внутренние части в window.K2_CS.

const K2_WINDOWS = {
  compact: { w: 412, h: 915, label: "Телефон 412×915" },
  landscape: { w: 915, h: 412, label: "Ландшафт 915×412" },
  medium: { w: 800, h: 1280, label: "Планшет 800×1280" },
  expanded: { w: 1280, h: 800, label: "Планшет 1280×800" },
};
const K2_LARGE = { "--t-paragraph1-size": "28px", "--t-paragraph1-line": "36px", "--t-paragraph2-size": "24px", "--t-paragraph2-line": "31px", "--t-paragraph3-size": "21px", "--t-paragraph3-line": "27px", "--t-mono0-size": "36px", "--t-mono0-line": "40px", "--t-mono2-size": "21px", "--t-mono2-line": "27px", "--t-headline1-size": "36px", "--t-headline1-line": "40px", "--t-headline2-size": "28px", "--t-headline2-line": "32px", "--t-headline3-size": "24px", "--t-headline3-line": "28px", "--t-additional0-size": "21px", "--t-additional0-line": "25px", "--t-additional1-size": "18px", "--t-additional1-line": "22px" };
const K2_ACTS = [["door_fl", "Дверь"], ["hood", "Капот"], ["brake", "Тормоз"], ["ign", "Зажигание"]];

const k2Ready = window.K2_CS ? Promise.resolve() : fetch("./CheckState.jsx").then((r) => r.text()).then((src) => {
  const exp = "\n;window.K2_CS = { Vehicle, VehicleH, Ico, CmdSquare, CommandsPanel, ZonesList, ModePill, ModeSheet, AllCommandsSheet, DangerSheet, DiagBody, DiagEntryRow, DiagScreen, ZONES, ZMAP, toneOf, zVal, isAlarm, baseData, EFFECT, commandsFor, modeOf, HoldCtx, MarkCtx, TempCtx, PinCtx, IdleCtx, DIAGS, stripItems, CMD_LABEL, holdText };";
  new Function("React", window.Babel.transform(src + exp, { presets: ["react"] }).code)(React);
});
function useK2Ready() {
  const [ok, setOk] = React.useState(!!window.K2_CS);
  const [err, setErr] = React.useState(null);
  React.useEffect(() => { k2Ready.then(() => setOk(true)).catch((e) => setErr(String(e))); }, []);
  return [ok, err];
}
const k2Q = (k) => new URLSearchParams(location.search).get(k);

(function k2Styles() {
  if (document.getElementById("k2-anim")) return;
  const s = document.createElement("style");
  s.id = "k2-anim";
  s.textContent = "@keyframes k2Flash{0%{opacity:.55}100%{opacity:0}}" +
    "[data-part=k2-row]{transition:background var(--motion-standard),box-shadow var(--motion-standard)}" +
    "@media (prefers-reduced-motion: reduce){.k2-anim{animation:none!important;opacity:0!important}[data-part=k2-row],[data-part=k2-shelf]{transition:none!important}}";
  document.head.appendChild(s);
})();

const K2_HIGHLIGHT_MS = 2000;
const K2_TONE = {
  neutral: { bg: "var(--background-surface-highlight)", ic: "var(--foreground-on-dark-secondary-default)", hl: "var(--background-surface-medium-highlight)", ring: "var(--border-primary)" },
  brand: { bg: "var(--brand-primary-highlight)", ic: "var(--brand-primary-default)", hl: "var(--brand-primary-highlight)", ring: "var(--brand-primary-default)" },
  warning: { bg: "var(--warning-highlight)", ic: "var(--warning-default)", hl: "var(--warning-highlight)", ring: "var(--warning-default)" },
  error: { bg: "var(--error-highlight)", ic: "var(--error-default)", hl: "var(--error-highlight)", ring: "var(--error-default)" },
};
const zoneTone = (t) => ({ alarm: "error", active: "brand" }[t] || "neutral");

// Что изменилось между двумя ответами блока — строки ленты.
function k2Diff(a, b) {
  const C = window.K2_CS, out = [];
  if (a.guard !== b.guard) out.push({ k: "guard", icon: b.guard === "disarmed" ? "lock_open" : "lock", label: "Охрана", val: b.guard === "disarmed" ? "Снята" : "Включена", tone: b.guard === "disarmed" ? "neutral" : "brand" });
  if (a.prog !== b.prog) out.push({ k: "prog", icon: "li:program_mode", label: "Режим программирования", val: b.prog ? "Включён" : "Выключен", tone: b.prog ? "warning" : "neutral" });
  if (a.service !== b.service) out.push({ k: "service", icon: "li:service_mode", label: "Режим ТО", val: b.service ? "Включён" : "Выключен", tone: b.service ? "warning" : "neutral" });
  if (a.engine.state !== b.engine.state) out.push({ k: "engine", icon: "li:engine_start", label: "Двигатель", val: b.engine.state === "off" ? "Заглушен" : "Запущен", tone: b.engine.state === "off" ? "neutral" : "brand" });
  C.ZONES.forEach((z) => { if (a.z[z.k] !== b.z[z.k]) out.push({ k: z.k, icon: z.icon, label: z.label, val: C.zVal(z.k, b.z[z.k]), tone: zoneTone(C.toneOf(b.z[z.k])) }); });
  return out;
}

const K2_STATES = {
  normal: { label: "Норма", setup: () => ({ feed: [["guard", 240], ["handbrake", 300]] }) },
  program: { label: "Программирование", setup: (d) => { d.prog = true; return { feed: [["prog", 35], ["guard", 300]] }; } },
  doors: { label: "Двери и тормоз", setup: (d) => { d.z.door_fl = "on"; d.z.hood = "on"; d.z.brake = "on"; return { feed: [["hood", 1, 1], ["door_fl", 3, 1], ["brake", 14], ["guard", 240]] }; } },
  alarm: { label: "Тревога", setup: (d) => { d.guard = "armed"; d.z.trunk = "alarm"; d.z.shock = "main"; return { feed: [["trunk", 1, 1], ["shock", 2, 1], ["guard", 90]] }; } },
  engine: { label: "Двигатель", setup: (d) => { Object.assign(d.engine, { state: "on", auto: "running", left: 582, total: 600, rpm: 820 }); d.z.ign = "on"; Object.assign(d.power, { volt: 14.2, tEngine: 64 }); return { feed: [["engine", 2, 1], ["ign", 3, 1], ["guard", 300]] }; } },
  offline: { label: "Нет данных", setup: () => ({ feed: [["guard", 240], ["handbrake", 300]], stale: 14 }) },
};

function k2Init(st) {
  const C = window.K2_CS, d = C.baseData();
  const S = (K2_STATES[st] || K2_STATES.normal).setup(d);
  const now = Date.now();
  const base = C.baseData();
  const feed = S.feed.map(([k, ago, fresh], i) => {
    const prev = JSON.parse(JSON.stringify(d));
    if (k === "guard") prev.guard = d.guard === "disarmed" ? "armed" : "disarmed";
    else if (k === "prog") prev.prog = !d.prog;
    else if (k === "engine") prev.engine.state = d.engine.state === "off" ? "on" : "off";
    else prev.z[k] = d.z[k] === base.z[k] && C.ZMAP[k] ? (d.z[k] === "on" ? "off" : "on") : base.z[k];
    const row = k2Diff(prev, d).find((r) => r.k === k);
    return { ...row, id: `i${i}`, at: now - ago * 1000, init: !!fresh };
  });
  return { d, feed, staleS: S.stale || 0 };
}

const k2Ago = (ms) => { const s = Math.max(1, Math.round(ms / 1000)); return s < 60 ? `${s} с` : s < 3600 ? `${Math.floor(s / 60)} мин` : `${Math.floor(s / 3600)} ч`; };

function K2Row({ r, now, freeze, dense, stale }) {
  const C = window.K2_CS, t = K2_TONE[r.tone] || K2_TONE.neutral;
  const fresh = now - r.at < K2_HIGHLIGHT_MS || (freeze && r.init);
  const old = stale || now - r.at > 60000;
  return (
    <div data-part="k2-row" role="listitem" aria-label={`${r.label}: ${r.val}, ${k2Ago(now - r.at)} назад`}
      style={{ position: "relative", overflow: "hidden", minHeight: dense ? "var(--touch-min)" : 56, boxSizing: "border-box", display: "flex", alignItems: "center", gap: "var(--space-12)", padding: "var(--space-4) var(--space-12) var(--space-4) var(--space-8)", borderRadius: "var(--r-list-item-radius)", background: fresh ? t.hl : "transparent", boxShadow: fresh ? `inset 0 0 0 2px ${t.ring}` : "none" }}>
      {fresh && !freeze && <span key={r.id} className="k2-anim" aria-hidden="true" style={{ position: "absolute", inset: 0, background: t.ring, animation: `k2Flash ${K2_HIGHLIGHT_MS}ms ease-out both`, pointerEvents: "none" }} />}
      <span style={{ position: "relative", width: 40, height: 40, flex: "0 0 auto", borderRadius: "var(--r-card-small-radius)", background: old ? "var(--background-surface-highlight)" : t.bg, display: "grid", placeItems: "center" }}>
        <C.Ico icon={r.icon} size={24} color={old ? "var(--foreground-on-dark-secondary-default)" : t.ic} />
      </span>
      <span style={{ position: "relative", flex: 1, minWidth: 0, display: "flex", flexWrap: "wrap", alignItems: "baseline", columnGap: "var(--space-8)" }}>
        <span style={{ fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700, color: old ? "var(--foreground-on-dark-secondary-default)" : "var(--foreground-on-dark-primary-default)" }}>{r.label}</span>
        <span style={{ fontSize: "var(--t-paragraph2-size)", lineHeight: "var(--t-paragraph2-line)", fontWeight: 500, color: old ? "var(--foreground-on-dark-secondary-default)" : "var(--foreground-on-dark-primary-default)" }}>{r.val.toLowerCase()}</span>
      </span>
      <span style={{ position: "relative", flex: "0 0 auto", fontVariantNumeric: "tabular-nums", fontSize: "var(--t-paragraph3-size)", lineHeight: "var(--t-paragraph3-line)", fontWeight: 500, color: "var(--foreground-on-dark-secondary-default)", whiteSpace: "nowrap" }}>{fresh && now - r.at < 1500 ? "сейчас" : k2Ago(now - r.at)}</span>
    </div>
  );
}

function K2Feed({ feed, now, freeze, stale, staleS, max = 5 }) {
  const { CmpText, CmpIcon } = window.PandoraSpecDesignSystem_b8d6e1;
  const [all, setAll] = React.useState(false);
  const rows = all ? feed : feed.slice(0, max);
  return (
    <section data-part="k2-feed" aria-label="Что изменилось" style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)", padding: "var(--space-8)", borderRadius: "var(--r-card-medium-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <div style={{ display: "flex", alignItems: "center", gap: "var(--space-8)", minHeight: 40, padding: "0 var(--space-8)" }}>
        <CmpText variant="headline2" style={{ flex: 1 }}>Сейчас</CmpText>
        {stale ? <CmpIcon icon="sync_problem" size={20} color="var(--foreground-on-dark-secondary-default)" /> : <span aria-hidden="true" style={{ width: 8, height: 8, borderRadius: "var(--r-round-radius)", background: "var(--success-default)" }} />}
        <CmpText variant="paragraph3" color="var(--foreground-on-dark-secondary-default)">{stale ? `нет данных ${staleS} с` : "блок на связи"}</CmpText>
      </div>
      {stale && (
        <div role="status" style={{ display: "flex", gap: "var(--space-12)", alignItems: "center", padding: "var(--space-12)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-highlight)" }}>
          <CmpText variant="paragraph2">Блок не присылает состояние — новые изменения не появятся. Поднесите телефон ближе.</CmpText>
        </div>
      )}
      <div role="list" style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
        {rows.map((r) => <K2Row key={r.id} r={r} now={now} freeze={freeze} stale={stale} />)}
      </div>
      {feed.length > max && (
        <button type="button" onClick={() => setAll(!all)} style={{ alignSelf: "flex-start", minHeight: "var(--touch-min)", padding: "0 var(--space-12)", border: 0, borderRadius: "var(--r-buttons-radius)", background: "transparent", color: "var(--foreground-on-dark-primary-default)", fontFamily: "var(--font-sans)", fontSize: "var(--t-headline3-size)", fontWeight: 700, cursor: "pointer" }}>{all ? "Свернуть" : `Ещё ${feed.length - max}`}</button>
      )}
    </section>
  );
}

function K2Metric({ m }) {
  const C = window.K2_CS;
  return (
    <div style={{ minWidth: 0, boxSizing: "border-box", padding: "var(--space-8) var(--space-12)", borderRadius: "var(--r-card-small-radius)", background: m.on ? "var(--brand-primary-highlight)" : "var(--background-surface-highlight)", display: "flex", flexDirection: "column", gap: 2 }}>
      <span style={{ display: "flex", alignItems: "center", gap: "var(--space-8)" }}>
        <C.Ico icon={m.icon} size={24} color="var(--brand-primary-default)" />
        <span style={{ fontVariantNumeric: "tabular-nums", fontSize: "var(--t-headline2-size)", lineHeight: "var(--t-headline2-line)", fontWeight: 700, whiteSpace: "nowrap" }}>{m.v}</span>
      </span>
      <span style={{ fontSize: "var(--t-additional0-size)", lineHeight: "var(--t-additional0-line)", fontWeight: 500, color: "var(--foreground-on-dark-secondary-default)", whiteSpace: "nowrap" }}>{m.l}</span>
    </div>
  );
}

// Машина и главные показатели — сводка; температуры двигателя и салона — на силуэте.
function K2Summary({ d, carW, cols = 1, n = 4, row }) {
  const C = window.K2_CS;
  const ms = C.stripItems(d, true).slice(0, n);
  return (
    <div data-part="k2-summary" style={{ display: "flex", flexDirection: row ? "row" : "column", alignItems: row ? "center" : "stretch", gap: "var(--space-12)" }}>
      <div style={{ flex: "0 0 auto" }}><C.Vehicle d={d} width={carW} /></div>
      <div style={{ flex: 1, minWidth: 0, display: "grid", gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))`, gap: "var(--space-8)", alignContent: "center" }}>
        {ms.map((m) => <K2Metric key={m.l} m={m} />)}
      </div>
    </div>
  );
}

function K2StatusPill({ d, stale, short }) {
  const C = window.K2_CS;
  const al = C.isAlarm(d);
  const k = al ? "alarm" : d.guard === "disarmed" ? "off" : "on";
  const s = { off: ["lock_open", "Снято с охраны", "Снято", "var(--background-surface-highlight)"], on: ["lock", "На охране", "Охрана", "var(--brand-primary-highlight)"], alarm: ["notifications_active", "Тревога", "Тревога", "var(--error-highlight)"] }[k];
  return (
    <span role="status" data-part="status-pill" aria-label={`${s[1]}${stale ? ", нет данных" : ""}`} style={{ flex: "0 0 auto", minHeight: 40, display: "inline-flex", alignItems: "center", gap: "var(--space-8)", padding: "0 var(--space-12) 0 var(--space-8)", borderRadius: "var(--r-chips-radius)", background: s[3], color: "var(--foreground-on-dark-primary-default)", whiteSpace: "nowrap" }}>
      <C.Ico icon={stale ? "sync_problem" : s[0]} size={22} color={k === "alarm" ? "var(--error-default)" : k === "on" ? "var(--brand-primary-default)" : "var(--foreground-on-dark-primary-default)"} />
      <span style={{ fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700 }}>{short ? s[2] : s[1]}</span>
    </span>
  );
}

function K2DiagSquare({ k, onOpen, h = 72 }) {
  const C = window.K2_CS, { CmpIcon } = window.PandoraSpecDesignSystem_b8d6e1;
  return (
    <button type="button" data-part="diag-quick" onClick={() => onOpen(k)} aria-label={C.DIAGS[k].title}
      style={{ height: h, minWidth: 0, border: "1px solid var(--border-highlight)", borderRadius: "var(--r-card-medium-radius)", background: "var(--background-surface-card)", color: "var(--foreground-on-dark-primary-default)", display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", gap: 2, fontFamily: "var(--font-sans)", fontSize: "var(--t-additional0-size)", lineHeight: "var(--t-additional0-line)", fontWeight: 700, cursor: "pointer" }}>
      <CmpIcon icon={C.DIAGS[k].icon} size={30} color="var(--brand-primary-default)" />{k === "can" ? "CAN" : "Выходы"}
    </button>
  );
}

function K2CmdGrid({ cmds, cmdSt, disabled, onFire, onDanger, cols }) {
  const C = window.K2_CS;
  return (
    <div style={{ display: "grid", gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))`, gap: "var(--space-8)" }}>
      {cmds.map((c) => <C.CmdSquare key={c.k} c={c} st={cmdSt[c.k]} disabled={disabled} onFire={onFire} onDanger={onDanger} />)}
    </div>
  );
}

function K2SectionTitle({ children }) {
  return <div style={{ padding: "var(--space-8) var(--space-4) 0", fontSize: "var(--t-additional0-size)", lineHeight: "var(--t-additional0-line)", fontWeight: 700, letterSpacing: ".04em", textTransform: "uppercase", color: "var(--foreground-on-dark-secondary-default)" }}>{children}</div>;
}

// Содержимое развёрнутой полки (и шита «Ещё» в ландшафте): диагностика сверху, затем остальные команды.
function K2MoreBody({ rest, cmdSt, disabled, onFire, onDanger, onDiag, cols }) {
  const C = window.K2_CS;
  return (
    <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
      <K2SectionTitle>Диагностика</K2SectionTitle>
      <div style={{ display: "grid", gridTemplateColumns: cols > 2 ? "1fr 1fr" : "1fr", gap: "var(--space-8)" }}>
        {["can", "outputs"].map((k) => <C.DiagEntryRow key={k} k={k} onOpen={onDiag} />)}
      </div>
      <K2SectionTitle>Другие команды · удерживайте {C.holdText(1000)}</K2SectionTitle>
      <K2CmdGrid cmds={rest} cmdSt={cmdSt} disabled={disabled} onFire={onFire} onDanger={onDanger} cols={cols + 1} />
    </div>
  );
}

function K2Shelf({ open, onToggle, label, row, children }) {
  const { CmpIcon } = window.PandoraSpecDesignSystem_b8d6e1;
  return (
    <React.Fragment>
      {open && <div onClick={onToggle} aria-hidden="true" style={{ position: "absolute", inset: 0, zIndex: 5, background: "var(--background-overlay)" }} />}
      <div data-part="k2-shelf" style={{ position: "absolute", left: 0, right: 0, bottom: 0, zIndex: 6, maxHeight: open ? "86%" : undefined, display: "flex", flexDirection: "column", background: "linear-gradient(var(--background-surface-card), var(--background-surface-card)), var(--background-page-primary)", borderTop: "1px solid var(--border-highlight)", borderRadius: "var(--r-sheet-radius) var(--r-sheet-radius) 0 0", boxShadow: "var(--elevation-3)" }}>
        <button type="button" onClick={onToggle} aria-expanded={open} style={{ flex: "0 0 auto", minHeight: "var(--touch-min)", display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", gap: "var(--space-4)", border: 0, background: "transparent", color: "var(--foreground-on-dark-primary-default)", cursor: "pointer", fontFamily: "var(--font-sans)", padding: "var(--space-8) var(--space-16) var(--space-4)" }}>
          <span aria-hidden="true" style={{ width: 36, height: 4, borderRadius: "var(--r-round-radius)", background: "var(--border-primary)" }} />
          <span style={{ display: "inline-flex", alignItems: "center", gap: "var(--space-4)", fontSize: "var(--t-paragraph2-size)", lineHeight: "var(--t-paragraph2-line)", fontWeight: 700 }}>
            {open ? "Свернуть" : label}<CmpIcon icon={open ? "KeyboardArrowDown" : "KeyboardArrowUp"} size={22} />
          </span>
        </button>
        <div style={{ flex: "0 0 auto", padding: "0 var(--space-16) var(--space-12)" }}>{row}</div>
        {open && <div style={{ flex: "1 1 auto", minHeight: 0, overflow: "auto", padding: "0 var(--space-16) var(--space-24)", borderTop: "1px solid var(--border-highlight)" }}>{children}</div>}
      </div>
    </React.Fragment>
  );
}

function k2Layout(w, h) {
  if (h < 480 && w >= 600) return "low";
  if (w >= 1100) return "desk";
  if (w >= 600) return "split";
  return "compact";
}

function K2Screen({ st = "doors", win = "compact", open = null, freeze = false, device = { name: "Pandora DX-4GS", id: "107131" } }) {
  const C = window.K2_CS, DS = window.PandoraSpecDesignSystem_b8d6e1;
  const { CmpTopAppBar, CmpIconButton, CmpText, CmpSnackbar } = DS;
  const W = K2_WINDOWS[win] || K2_WINDOWS.compact;
  const L = k2Layout(W.w, W.h);
  const init = React.useMemo(() => k2Init(st), []);
  const [d, setD] = React.useState(init.d);
  const dRef = React.useRef(init.d); dRef.current = d;
  const [feed, setFeed] = React.useState(init.feed);
  const [now, setNow] = React.useState(Date.now());
  const [changed, setChanged] = React.useState({});
  const [cmdSt, setCmdSt] = React.useState({});
  const [shelf, setShelf] = React.useState(open === "shelf");
  const [modeSheet, setModeSheet] = React.useState(open === "mode-sheet");
  const [more, setMore] = React.useState(open === "more");
  const [diag, setDiag] = React.useState(open === "diag-can" ? "can" : open === "diag-outputs" ? "outputs" : null);
  const [danger, setDanger] = React.useState(null);
  const [snack, setSnack] = React.useState(null);
  const stale = init.staleS > 0;
  const seq = React.useRef(0), timers = React.useRef([]);
  const later = (fn, ms) => { timers.current.push(setTimeout(fn, ms)); };
  React.useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => { clearInterval(t); timers.current.forEach(clearTimeout); }; }, []);

  // Ответ блока: изменения применяются с задержкой, как при опросе состояния.
  const commit = (mut, extra) => {
    if (stale) return;
    later(() => {
      const prev = dRef.current, next = JSON.parse(JSON.stringify(prev));
      mut(next);
      let rows = k2Diff(prev, next);
      if (!rows.length && extra) rows = [extra];
      const at = Date.now();
      rows = rows.map((r) => ({ ...r, id: `n${++seq.current}`, at }));
      dRef.current = next; setD(next); setNow(at);
      setFeed((f) => [...rows.reverse(), ...f].slice(0, 30));
      const ch = Object.fromEntries(rows.map((r) => [r.k, 1]));
      setChanged(ch);
      later(() => setChanged((c) => (c === ch ? {} : c)), K2_HIGHLIGHT_MS);
    }, 900);
  };
  const toggleZone = (k) => commit((n) => {
    const z = C.ZMAP[k];
    if (z.cycle) { const i = z.cycle.indexOf(n.z[k]); n.z[k] = z.cycle[(i + 1) % z.cycle.length]; } else n.z[k] = C.toneOf(n.z[k]) === "rest" ? "on" : "off";
  });
  React.useEffect(() => { const h = (e) => toggleZone(e.detail); window.addEventListener("k2-act", h); return () => window.removeEventListener("k2-act", h); }, [stale]);

  const fire = (c) => {
    if (stale) return;
    setCmdSt((s) => ({ ...s, [c.k]: { st: "sending" } }));
    commit((n) => C.EFFECT[c.k] && C.EFFECT[c.k](n, {}), { k: "cmd-" + c.k, icon: c.icon, label: C.CMD_LABEL[c.k] || c.label, val: "Выполнено", tone: "neutral" });
    later(() => { setCmdSt((s) => ({ ...s, [c.k]: { st: "success" } })); setSnack(`Блок выполнил: ${C.CMD_LABEL[c.k] || c.label}`); }, 950);
    later(() => { setCmdSt((s) => { const x = { ...s }; delete x[c.k]; return x; }); setSnack(null); }, 3600);
  };
  const onDanger = (c) => { setMore(false); setShelf(false); setDanger(c.k); };
  const openDiag = (k) => { setShelf(false); setMore(false); setDiag(k); };

  const cmds = C.commandsFor(d, "advanced");
  const mo = C.modeOf(d);
  const lead = mo ? { ...(cmds.find((c) => c.k === mo.k) || { k: mo.k }), label: mo.offLabel, short: mo.short, icon: mo.offIcon } : null;
  const own = ["arm", "disarm", d.engine.state === "off" ? "start" : "stop", "service"].map((k) => cmds.find((c) => c.k === k)).filter(Boolean);
  const pult = lead ? [lead, ...own.filter((c) => c.k !== lead.k)].slice(0, 4) : own;
  const rest = cmds.filter((c) => !pult.some((p) => p.k === c.k));
  const alarm = C.isAlarm(d);
  const compactW = L === "compact";
  const pill = mo ? <C.ModePill m={mo} busy={!!(cmdSt[mo.k] && cmdSt[mo.k].st === "sending")} short={compactW} onClick={() => setModeSheet(true)} /> : <K2StatusPill d={d} stale={stale} short={compactW} />;
  const feedEl = <K2Feed feed={feed} now={now} freeze={freeze} stale={stale} staleS={init.staleS} max={L === "low" ? 4 : 5} />;
  const zonesEl = (
    <section aria-label="Все зоны" style={{ display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
      <K2SectionTitle>Все зоны</K2SectionTitle>
      <C.ZonesList d={d} changed={changed} tick={seq.current} onZone={toggleZone} wide={L === "desk"} />
    </section>
  );
  const sp = (n) => `var(--space-${n})`;
  const moreBody = (cols) => <K2MoreBody rest={rest} cmdSt={cmdSt} disabled={stale} onFire={fire} onDanger={onDanger} onDiag={openDiag} cols={cols} />;
  const shelfRow = (diagQuick) => (
    <div style={{ display: "grid", gridTemplateColumns: `repeat(${pult.length + (diagQuick ? 2 : 0)}, minmax(0, 1fr))`, gap: sp(8) }}>
      {pult.map((c) => <C.CmdSquare key={c.k} c={c} st={cmdSt[c.k]} disabled={stale} onFire={fire} onDanger={onDanger} />)}
      {diagQuick && ["can", "outputs"].map((k) => <K2DiagSquare key={k} k={k} onOpen={openDiag} />)}
    </div>
  );

  let body;
  if (L === "compact" || L === "split") {
    const carW = L === "compact" ? 164 : 210;
    body = (
      <React.Fragment>
        <div style={{ flex: 1, minHeight: 0, overflow: "auto" }}>
          <div style={{ display: L === "split" ? "grid" : "flex", gridTemplateColumns: "300px minmax(0, 1fr)", flexDirection: "column", gap: sp(16), alignItems: L === "split" ? "start" : "stretch", padding: `${sp(8)} ${sp(16)} 180px` }}>
            <div style={L === "split" ? { position: "sticky", top: 0 } : null}><K2Summary d={d} carW={carW} row={L === "compact"} cols={L === "split" ? 2 : 1} /></div>
            <div style={{ display: "flex", flexDirection: "column", gap: sp(16), minWidth: 0, width: "100%" }}>{feedEl}{zonesEl}</div>
          </div>
        </div>
        <K2Shelf open={shelf} onToggle={() => setShelf(!shelf)} label={L === "split" ? "Все команды" : "Все команды · CAN · выходы"} row={shelfRow(L === "split")}>{moreBody(L === "split" ? 3 : 2)}</K2Shelf>
      </React.Fragment>
    );
  } else if (L === "low") {
    body = (
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "300px minmax(0, 1fr) 188px", gap: sp(12), padding: `${sp(8)} ${sp(12)} ${sp(8)} ${sp(16)}` }}>
        <div style={{ minHeight: 0, overflow: "hidden" }}><K2Summary d={d} carW={140} row cols={1} n={4} /></div>
        <div style={{ minHeight: 0, overflow: "auto", display: "flex", flexDirection: "column", gap: sp(12), paddingBottom: sp(16) }}>{feedEl}{zonesEl}</div>
        <div style={{ minHeight: 0, display: "flex", flexDirection: "column", gap: sp(8) }}>
          <K2CmdGrid cmds={pult} cmdSt={cmdSt} disabled={stale} onFire={fire} onDanger={onDanger} cols={2} />
          <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: sp(8) }}>{["can", "outputs"].map((k) => <K2DiagSquare key={k} k={k} onOpen={openDiag} h={64} />)}</div>
          <button type="button" onClick={() => setMore(true)} style={{ minHeight: "var(--touch-min)", border: 0, borderRadius: "var(--r-buttons-radius)", background: "transparent", color: "var(--foreground-on-dark-primary-default)", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph2-size)", fontWeight: 700, cursor: "pointer" }}>Все команды</button>
        </div>
      </div>
    );
  } else {
    body = (
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "320px minmax(0, 1fr) 384px", gap: sp(24), padding: `${sp(16)} ${sp(32)} 0` }}>
        <div style={{ minHeight: 0, overflow: "auto" }}><K2Summary d={d} carW={230} cols={2} /></div>
        <div style={{ minHeight: 0, overflow: "auto", display: "flex", flexDirection: "column", gap: sp(16), paddingBottom: sp(24) }}>{feedEl}{zonesEl}</div>
        <aside aria-label="Команды и диагностика" style={{ minHeight: 0, overflow: "auto", display: "flex", flexDirection: "column", gap: sp(8), paddingBottom: sp(24) }}>
          <K2SectionTitle>Пульт · удерживайте {C.holdText(1000)}</K2SectionTitle>
          <K2CmdGrid cmds={[...pult, ...rest]} cmdSt={cmdSt} disabled={stale} onFire={fire} onDanger={onDanger} cols={3} />
          <K2SectionTitle>Диагностика</K2SectionTitle>
          {["can", "outputs"].map((k) => <C.DiagEntryRow key={k} k={k} onOpen={openDiag} />)}
        </aside>
      </div>
    );
  }

  return (
    <div data-screen-label="Проверка состояния · К2" style={{ position: "relative", height: "100%", display: "flex", flexDirection: "column", background: "var(--background-page-primary)", color: "var(--foreground-on-dark-primary-default)", overflow: "hidden" }}>
      <CmpTopAppBar title="Проверка состояния" subtitle={`${device.name} · ID ${device.id}`} navigationIcon={<CmpIconButton icon="ArrowBack" contentDescription="Назад" onClick={() => window.psGo && window.psGo("check-state")} />} actions={pill} />
      <C.HoldCtx.Provider value={1000}><C.MarkCtx.Provider value={true}><C.IdleCtx.Provider value={null}><C.TempCtx.Provider value="num"><C.PinCtx.Provider value={{ cmds: pult, d }}>
        {body}
        {modeSheet && mo && <C.ModeSheet m={mo} busy={!!(cmdSt[mo.k] && cmdSt[mo.k].st === "sending")} canOff onOff={() => { setModeSheet(false); fire({ k: mo.k, label: mo.offLabel, icon: mo.offIcon }); }} onClose={() => setModeSheet(false)} />}
        {more && <C.AllCommandsSheet title="Все команды" onClose={() => setMore(false)}>{moreBody(2)}</C.AllCommandsSheet>}
        {danger && <C.DangerSheet k={danger} d={d} onCancel={() => setDanger(null)} onConfirm={() => { const k = danger; setDanger(null); fire(cmds.find((c) => c.k === k) || { k }); }} />}
      </C.PinCtx.Provider></C.TempCtx.Provider></C.IdleCtx.Provider></C.MarkCtx.Provider></C.HoldCtx.Provider>
      {diag && <C.DiagScreen k={diag} device={device} wide={L !== "compact"} onBack={() => setDiag(null)} onSend={(t) => setSnack(`Блок выполнил: ${t}`)} />}
      {alarm && <span className="cs-anim" aria-hidden="true" style={{ position: "absolute", inset: 0, zIndex: 7, border: "6px solid var(--error-default)", pointerEvents: "none", animation: "csBorder 1s ease-in-out infinite" }} />}
      {snack && (
        <div style={{ position: "absolute", left: 12, right: 12, bottom: L === "compact" || L === "split" ? 176 : 16, zIndex: 10, display: "flex", justifyContent: "center" }}>
          <CmpSnackbar role="status" message={snack} style={{ width: "100%", maxWidth: 560, borderRadius: "var(--r-snackbar-radius)", minHeight: 56 }} />
        </div>
      )}
    </div>
  );
}

function K2Seg({ title, items, value, onChange }) {
  return (
    <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: "var(--space-4)", padding: "var(--space-4)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <span style={{ padding: "0 var(--space-8)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, color: "var(--foreground-on-dark-secondary-default)" }}>{title}</span>
      {Object.entries(items).map(([k, l]) => (
        <button key={k} type="button" aria-pressed={value === k} onClick={() => onChange(k)} style={{ minHeight: "var(--touch-min)", padding: "0 var(--space-12)", border: 0, borderRadius: "var(--r-buttons-radius)", cursor: "pointer", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, background: value === k ? "var(--background-surface-primary)" : "transparent", color: value === k ? "var(--foreground-on-light-primary-default)" : "var(--foreground-on-dark-primary-default)" }}>{l}</button>
      ))}
    </div>
  );
}

function K2ProtoDemo(props) {
  const [ok, err] = useK2Ready();
  const [st, setSt] = React.useState(k2Q("state") || props.state || props.scenario || "doors");
  const [win, setWin] = React.useState(k2Q("window") || k2Q("win") || props.window || props.win || "compact");
  const [theme, setTheme] = React.useState(k2Q("theme") || props.theme || "light");
  const [font, setFont] = React.useState(k2Q("font") || "normal");
  const bareQ = k2Q("bare") || props.bare;
  const bare = bareQ === "1" || bareQ === "true" || bareQ === true;
  const open = k2Q("open");
  const W = K2_WINDOWS[win] || K2_WINDOWS.compact;
  const act = (k) => window.dispatchEvent(new CustomEvent("k2-act", { detail: k }));
  return (
    <div data-theme={theme} style={{ minHeight: "100vh", boxSizing: "border-box", display: "flex", flexDirection: "column", alignItems: "center", gap: "var(--space-16)", padding: bare ? 0 : "var(--space-24) var(--space-16)", background: "var(--background-surface-medium-highlight)", fontFamily: "var(--font-sans)", color: "var(--foreground-on-dark-primary-default)" }}>
      {!bare && (
        <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-8)", justifyContent: "center", maxWidth: 1320 }}>
          <K2Seg title="Состояние" items={Object.fromEntries(Object.entries(K2_STATES).map(([k, v]) => [k, v.label]))} value={st} onChange={setSt} />
          <K2Seg title="Окно" items={Object.fromEntries(Object.entries(K2_WINDOWS).map(([k, v]) => [k, v.label]))} value={win} onChange={setWin} />
          <K2Seg title="Тема" items={{ light: "Светлая", dark: "Тёмная" }} value={theme} onChange={setTheme} />
          <K2Seg title="Шрифт" items={{ normal: "Обычный", large: "150 %" }} value={font} onChange={setFont} />
          <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: "var(--space-4)", padding: "var(--space-4)", borderRadius: "var(--r-card-small-radius)", background: "var(--brand-primary-highlight)" }}>
            <span style={{ padding: "0 var(--space-8)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700 }}>В машине (демо):</span>
            {K2_ACTS.map(([k, l]) => <button key={k} type="button" onClick={() => act(k)} style={{ minHeight: "var(--touch-min)", padding: "0 var(--space-12)", border: "1px solid var(--border-highlight)", borderRadius: "var(--r-buttons-radius)", cursor: "pointer", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, background: "var(--background-surface-card)", color: "var(--foreground-on-dark-primary-default)" }}>{l}</button>)}
          </div>
        </div>
      )}
      {err && <div role="alert">Не загрузился CheckState.jsx: {err}. Откройте через http-сервер от корня репозитория.</div>}
      {ok && (
        <div style={{ borderRadius: bare ? 0 : "var(--r-card-large-radius)", overflow: "hidden", border: bare ? "none" : "1px solid var(--border-highlight)" }}>
          <div data-theme={theme} style={{ width: W.w, height: W.h, background: "var(--background-page-primary)", fontFamily: "var(--font-sans)", ...(font === "large" ? K2_LARGE : null) }}>
            <K2Screen key={[st, win].join()} st={st} win={win} open={open} freeze={bare} />
          </div>
        </div>
      )}
    </div>
  );
}

Object.assign(window, { K2ProtoDemo });
