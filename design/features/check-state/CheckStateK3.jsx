// «Проверка состояния» — концепт К3 «Приборная панель» (design/briefs/check-state-compact/concepts.md).
// Телефон: статус и показатели — одна строка-панель под шапкой, в центре машина и колонка команд, разделы
// «Пульт · Подробно · Диагностика» — сегментом внизу. Режим программирования — P-b (пилюля в шапке → шит,
// «Выкл. прогр.» плиткой). Широкие окна — раскладки v2, «Диагностика» — раздел правой панели / третьей колонки.
// Части экрана (машина, плитки команд, зоны, шиты) берём из CheckState.jsx, не меняя его.

const K3_WINDOWS = {
  compact: { w: 412, h: 915, label: "Телефон 412×915" },
  landscape: { w: 915, h: 412, label: "Ландшафт 915×412" },
  medium: { w: 800, h: 1280, label: "Планшет 800×1280" },
  expanded: { w: 1280, h: 800, label: "Планшет 1280×800" },
};
const K3_STATES = {
  normal: { label: "Норма", preset: "S2" },
  program: { label: "Программирование", preset: "S6p" },
  doors: { label: "Двери открыты", preset: "S3" },
  alarm: { label: "Тревога", preset: "S5" },
  engine: { label: "Двигатель", preset: "S7" },
  offline: { label: "Нет данных", preset: "S10" },
};
const K3_TABS = { pult: "Пульт", details: "Подробно", diag: "Диагностика" };
const K3_LARGE = { "--t-paragraph1-size": "28px", "--t-paragraph1-line": "36px", "--t-paragraph2-size": "24px", "--t-paragraph2-line": "31px", "--t-paragraph3-size": "21px", "--t-paragraph3-line": "27px", "--t-mono0-size": "36px", "--t-mono0-line": "40px", "--t-headline1-size": "36px", "--t-headline1-line": "40px", "--t-headline2-size": "28px", "--t-headline2-line": "32px", "--t-headline3-size": "24px", "--t-headline3-line": "28px", "--t-additional0-size": "21px", "--t-additional0-line": "25px", "--t-additional1-size": "18px", "--t-additional1-line": "22px" };

// CheckState.jsx — обычный скрипт с локальными частями; исполняем его копию в своей области и забираем нужные части.
const K3_PARTS = "ZONES,HERO,isAlarm,makeInit,clone,EFFECT,commandsFor,CMD_LABEL,idleCommand,idleOff,layoutV2,Hero,Card,Skel,Flash,Ico,Vehicle,VehicleH,ActiveChips,MetricStrip,CmdSquare,CommandsPanel,ZonesGrid,EngineCard,LinkCard,ExtraGroups,AllCommandsSheet,DangerSheet,IdleSheet,ModePill,ModeSheet,modeOf,DiagScreen,DIAGS,DIAG_OUTS,HoldCtx,MarkCtx,TempCtx,StatusPill,PaneTabs,fmt,baseData,ZMAP,BIG,Modal,CsTextBtn";
const k3Ready = window.K3_CS ? Promise.resolve() : fetch("./CheckState.jsx").then((r) => r.text()).then((src) => {
  const code = window.Babel.transform(src, { presets: ["react"] }).code;
  window.K3_CS = new Function("React", `${code}\nreturn {${K3_PARTS}};`)(React);
});
function useK3Ready() {
  const [ok, setOk] = React.useState(!!window.K3_CS);
  const [err, setErr] = React.useState(null);
  React.useEffect(() => { k3Ready.then(() => setOk(true)).catch((e) => setErr(String(e))); }, []);
  return [ok, err];
}
const k3Q = (k) => new URLSearchParams(location.search).get(k);

function useK3Size() {
  const ref = React.useRef(null);
  const [sz, setSz] = React.useState([0, 0]);
  React.useLayoutEffect(() => {
    const el = ref.current; if (!el) return undefined;
    const m = () => setSz([el.clientWidth, el.clientHeight]);
    const ro = new ResizeObserver(m); ro.observe(el); m();
    return () => ro.disconnect();
  }, []);
  return [ref, sz[0], sz[1]];
}

// Строка-панель: статус охраны + три главных показателя; касание — шит «Состояние» со всеми показателями.
function K3Panel({ d, stale, secs, changed, tick, onOpen }) {
  const C = window.K3_CS; const DS = window.PandoraSpecDesignSystem_b8d6e1;
  const alarm = C.isAlarm(d); const h = C.HERO[alarm ? "alarm" : d.guard];
  const e = d.engine, p = d.power;
  const items = [
    p.volt != null && { v: `${p.volt.toFixed(1)} В`, l: "Сеть", ck: "volt" },
    e.state !== "off" && e.rpm ? { v: C.fmt(e.rpm), l: "об/мин", ck: "rpm" } : p.fuel != null && { v: `${p.fuel} %`, l: "Топливо" },
    p.tOut != null && { v: `${p.tOut} °C`, l: "Снаружи" },
  ].filter(Boolean).slice(0, 3);
  const title = stale ? "Нет данных" : alarm ? "Тревога" : e.auto === "running" ? "Автозапуск" : h.title;
  const sub = stale ? `${secs} с` : e.auto === "running" ? `осталось ${Math.floor(e.left / 60)} мин` : secs < 2 ? "только что" : `${secs} с назад`;
  const bg = stale ? "var(--background-surface-highlight)" : h.bg, fg = stale ? "var(--foreground-on-dark-primary-default)" : h.fg;
  return (
    <button type="button" data-part="k3-panel" onClick={onOpen} aria-label={`${title}. Все показатели`}
      style={{ width: "100%", minHeight: "var(--h-list-item)", boxSizing: "border-box", display: "flex", alignItems: "stretch", gap: "var(--space-4)", padding: "var(--space-4)", border: "1px solid var(--border-highlight)", borderRadius: "var(--r-card-medium-radius)", background: "var(--background-surface-card)", color: "var(--foreground-on-dark-primary-default)", cursor: "pointer", fontFamily: "var(--font-sans)", textAlign: "left" }}>
      <span style={{ position: "relative", overflow: "hidden", flex: "0 1 128px", minWidth: 0, display: "flex", alignItems: "center", gap: "var(--space-8)", padding: "var(--space-8) var(--space-8) var(--space-8) var(--space-12)", borderRadius: "var(--r-card-small-radius)", background: bg, color: fg }}>
        {alarm && <span className="cs-anim" style={{ position: "absolute", inset: 0, background: fg, animation: "csBlink 1s ease-in-out infinite", pointerEvents: "none" }} />}
        <C.Flash on={!!changed.guard} k={tick} radius={12} />
        <span style={{ position: "relative", flex: "0 0 auto", display: "grid", placeItems: "center" }}>
          {e.auto === "running" && !stale && !alarm ? <C.Ico icon="li:autostart" size={24} color={fg} /> : <DS.CmpIcon icon={stale ? "sync_problem" : alarm ? "notifications_active" : h.icon} size={24} color={fg} />}
          {!stale && <span key={tick} className="cs-anim" aria-label="На связи" style={{ position: "absolute", right: -3, top: -3, width: 8, height: 8, borderRadius: "var(--r-round-radius)", background: "var(--success)", boxShadow: `0 0 0 2px ${bg}`, animation: "csDot .6s ease-out 1" }} />}
        </span>
        <span style={{ position: "relative", minWidth: 0, display: "flex", flexDirection: "column" }}>
          <span style={{ fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700 }}>{title}</span>
          <span style={{ fontSize: "var(--t-additional1-size)", lineHeight: "var(--t-additional1-line)", fontWeight: 700, opacity: 0.85, whiteSpace: "nowrap" }}>{sub}</span>
        </span>
      </span>
      {items.map((m) => (
        <span key={m.l} style={{ position: "relative", flex: "1 1 0", minWidth: 0, display: "flex", flexDirection: "column", justifyContent: "center", padding: "0 0 0 var(--space-4)", opacity: stale ? 0.5 : 1 }}>
          <C.Flash on={!!(m.ck && changed[m.ck])} k={tick} radius={10} />
          <span style={{ position: "relative", fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700, fontVariantNumeric: "tabular-nums", whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>{m.v}</span>
          <span style={{ position: "relative", fontSize: "var(--t-additional1-size)", lineHeight: "var(--t-additional1-line)", fontWeight: 700, color: "var(--foreground-on-dark-secondary-default)", whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>{m.l}</span>
        </span>
      ))}
      <span style={{ flex: "0 0 auto", display: "grid", placeItems: "center" }}><DS.CmpIcon icon="ChevronRight" size={20} color="var(--foreground-on-dark-secondary-default)" /></span>
    </button>
  );
}

// Раздел «Диагностика»: CAN и выходы — две крупные строки с кратким итогом; касание — экран раздела.
function K3DiagRow({ k, sum, tone, onOpen }) {
  const C = window.K3_CS; const DS = window.PandoraSpecDesignSystem_b8d6e1; const g = C.DIAGS[k];
  return (
    <button type="button" data-part={`k3-diag-${k}`} onClick={() => onOpen(k)} aria-label={`${g.title}. ${sum}`}
      style={{ width: "100%", minHeight: "var(--h-button-xl)", boxSizing: "border-box", display: "flex", alignItems: "center", gap: "var(--space-16)", padding: "var(--space-16) var(--space-12) var(--space-16) var(--space-16)", border: "1px solid var(--border-highlight)", borderRadius: "var(--r-card-medium-radius)", background: "var(--background-surface-card)", color: "var(--foreground-on-dark-primary-default)", cursor: "pointer", textAlign: "left", fontFamily: "var(--font-sans)" }}>
      <span style={{ width: 56, height: 56, flex: "0 0 auto", borderRadius: "var(--r-card-small-radius)", background: "var(--brand-primary-highlight)", display: "grid", placeItems: "center" }}><DS.CmpIcon icon={g.icon} size={32} color="var(--brand-primary-default)" /></span>
      <span style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
        <DS.CmpText variant="headline2">{g.title}</DS.CmpText>
        <span style={{ display: "flex", alignItems: "center", gap: "var(--space-8)" }}>
          <span aria-hidden="true" style={{ width: 10, height: 10, flex: "0 0 auto", borderRadius: "var(--r-round-radius)", background: tone === "ok" ? "var(--success-default)" : "transparent", border: tone === "ok" ? "none" : "2px solid var(--foreground-on-dark-secondary-default)", boxSizing: "border-box" }} />
          <DS.CmpText variant="paragraph2" color="var(--foreground-on-dark-secondary-default)">{sum}</DS.CmpText>
        </span>
      </span>
      <DS.CmpIcon icon="ChevronRight" size={24} color="var(--foreground-on-dark-secondary-default)" />
    </button>
  );
}
function K3Diag({ d, stale, changed, tick, side, onOpen }) {
  const C = window.K3_CS; const DS = window.PandoraSpecDesignSystem_b8d6e1;
  const outs = C.DIAG_OUTS.length, used = C.DIAG_OUTS.filter(([, f]) => f !== "Не назначен").length;
  const can = stale ? ["Нет свежих данных от блока", "off"] : d.can ? [`Есть данные · пробег ${C.fmt(d.can.mileage)} км`, "ok"] : ["Нет данных по CAN", "off"];
  return (
    <div data-part="k3-diag" style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>
      <K3DiagRow k="can" sum={can[0]} tone={can[1]} onOpen={onOpen} />
      <K3DiagRow k="outputs" sum={`${outs} выходов · назначено ${used}`} tone="ok" onOpen={onOpen} />
      {!side && (
        <C.Card title="Сейчас на машине" pad={12}><C.ActiveChips d={d} changed={changed} tick={tick} /></C.Card>
      )}
      <div style={{ display: "flex", gap: "var(--space-12)", alignItems: "flex-start", padding: "var(--space-4)" }}>
        <DS.CmpIcon icon="Info" size={24} color="var(--foreground-on-dark-secondary-default)" />
        <DS.CmpText variant="paragraph2" color="var(--foreground-on-dark-secondary-default)">{side ? "Команда уходит на блок сразу — реакцию машины видно слева." : "Команда уходит на блок сразу. Открытые двери, замки и свет видно здесь и на «Пульте»."}</DS.CmpText>
      </div>
    </div>
  );
}

// Центр «Пульта» на телефоне: машина вписана в свободную высоту, справа колонка своих кнопок.
function K3Pult({ d, changed, tick, keys, cmdSt, loading, onFire, onDanger, onAll }) {
  const C = window.K3_CS;
  const [ref, w, h] = useK3Size();
  const carW = Math.max(120, Math.min(w - 104, (h - 56) * 0.522));
  return (
    <div ref={ref} style={{ flex: 1, minHeight: 0, display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>
      <div style={{ display: "grid", gridTemplateColumns: "minmax(0,1fr) 96px", gap: "var(--space-8)", alignItems: "start" }}>
        <div style={{ opacity: loading ? 0.3 : 1 }}>{w > 0 && <C.Vehicle d={d} temps={!loading} width={carW} />}</div>
        <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
          {keys.map((c) => <C.CmdSquare key={c.k} c={c} st={cmdSt[c.k]} disabled={loading} onFire={onFire} onDanger={onDanger} />)}
          <button type="button" onClick={onAll} style={{ minHeight: "var(--touch-min)", padding: "0 var(--space-8)", border: "none", borderRadius: "var(--r-buttons-radius)", background: "transparent", color: "var(--primary)", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph2-size)", fontWeight: 700, cursor: "pointer" }}>Все команды</button>
        </div>
      </div>
      <C.ActiveChips d={d} changed={changed} tick={tick} edge={14} />
    </div>
  );
}

function K3Screen({ sc = "program", tab0 = "pult", open = null, onBack = () => {} }) {
  const C = window.K3_CS; const DS = window.PandoraSpecDesignSystem_b8d6e1;
  const { CmpTopAppBar, CmpIconButton, CmpText, CmpTabRow, CmpSnackbar, CmpButton, CmpOutlinedButton } = DS;
  const { useState, useRef, useEffect } = React;
  const init = React.useMemo(() => C.makeInit((K3_STATES[sc] || K3_STATES.program).preset, "advanced"), []);
  const [rootRef, width, height] = useK3Size();
  const L2 = C.layoutV2(width, height);
  const wide = L2 !== "compact";
  const [tab, setTab] = useState(K3_TABS[tab0] ? tab0 : "pult");
  const [pane, setPane] = useState(tab0 === "diag" ? "diag" : tab0 === "details" ? "details" : "cmds");
  const [d, setD] = useState(init.data);
  const dRef = useRef(init.data); dRef.current = d;
  const queue = useRef([]);
  const [changed, setChanged] = useState(init.changed);
  const [tick, setTick] = useState(0);
  const [lastAt, setLastAt] = useState(() => Date.now() - init.staleMs);
  const [now, setNow] = useState(Date.now());
  const stale = init.staleMs > 0;
  const [cmdSt, setCmdSt] = useState({});
  const [snack, setSnack] = useState(null);
  const [sheet, setSheet] = useState(null);
  const [allOpen, setAllOpen] = useState(open === "all");
  const [modeSheet, setModeSheet] = useState(open === "mode-sheet");
  const [panelOpen, setPanelOpen] = useState(open === "panel");
  const [detailsOpen, setDetailsOpen] = useState(false);
  const [idleOpen, setIdleOpen] = useState(false);
  const [diagScr, setDiagScr] = useState(open === "diag-can" ? "can" : open === "diag-outputs" ? "outputs" : null);
  const [exitDlg, setExitDlg] = useState(false);
  const timers = useRef([]);
  const later = (fn, ms) => { const t = setTimeout(fn, ms); timers.current.push(t); return t; };
  useEffect(() => () => timers.current.forEach(clearTimeout), []);
  const showBlocked = (text) => { if (text) { setSnack({ text }); later(() => setSnack(null), 3000); } };

  const resolve = (k, ok) => {
    setCmdSt((c) => ({ ...c, [k]: { st: ok ? "success" : "error" } }));
    setSnack({ text: `Блок выполнил: ${C.CMD_LABEL[k]}` });
    later(() => setCmdSt((c) => { const n = { ...c }; delete n[k]; return n; }), 2600);
    later(() => setSnack(null), 4500);
  };
  const doTick = () => {
    const prev = dRef.current; const q = queue.current; queue.current = [];
    const next = C.clone(prev); const fired = [];
    q.forEach((it) => {
      if (it.cmd && Date.now() - it.at < 700) { queue.current.push(it); return; }
      if (it.cmd) { C.EFFECT[it.cmd](next, it); fired.push(it.cmd); }
      if (it.fn) it.fn(next);
    });
    if (next.engine.state !== "off" && next.engine.rpm) next.engine.rpm = 790 + Math.round(Math.random() * 50);
    const ch = {};
    C.ZONES.forEach((z) => { if (next.z[z.k] !== prev.z[z.k]) ch[z.k] = 1; });
    if (next.guard !== prev.guard) ch.guard = 1;
    if (next.power.volt !== prev.power.volt) ch.volt = 1;
    dRef.current = next;
    setD(next); setChanged(ch); setLastAt(Date.now()); setNow(Date.now()); setTick((t) => t + 1);
    fired.forEach((k) => resolve(k, true));
  };
  useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t); }, []);
  useEffect(() => {
    const t = setInterval(() => setD((x) => (x.engine.auto === "running" && x.engine.left > 0 ? { ...x, engine: { ...x.engine, left: x.engine.left - 1 } } : x)), 1000);
    return () => clearInterval(t);
  }, []);
  useEffect(() => { if (stale) return undefined; const t = setInterval(doTick, 3000); return () => clearInterval(t); }, []);

  const send = (c) => {
    if (cmdSt[c.k] && cmdSt[c.k].st === "sending") return;
    setCmdSt((s) => ({ ...s, [c.k]: { st: "sending" } }));
    queue.current.push({ cmd: c.k, at: Date.now() });
  };
  const fire = (c) => send(c);
  const onZone = (k) => {
    queue.current.push({ fn: (x) => {
      const z = C.ZMAP[k]; const v = x.z[k];
      let nv = z.cycle ? z.cycle[(z.cycle.indexOf(v) + 1) % z.cycle.length] : (v === "off" ? "on" : "off");
      if (x.guard !== "disarmed" && nv === "on" && !z.noAlarm) { nv = "alarm"; x.event = `Тревога: ${z.label.toLowerCase()}`; } else x.event = `${z.label}: ${String(z.vals[nv]).toLowerCase()}`;
      x.z[k] = nv;
    } });
  };
  const back = () => { if (d.prog || d.service) setExitDlg(true); else onBack(); };

  const secs = Math.max(0, Math.round((now - lastAt) / 1000));
  const cmds = C.commandsFor(d, "advanced");
  cmds.splice(cmds.findIndex((c) => c.k === "trunk"), 0, { ...C.idleCommand(d, stale, true), onOpen: () => setIdleOpen(true), onBlocked: () => showBlocked(C.idleOff(dRef.current, stale)) });
  const mo = C.modeOf(d);
  const moBusy = !!mo && !!(cmdSt[mo.k] && cmdSt[mo.k].st === "sending");
  const offMode = () => { if (mo) { setModeSheet(false); send({ k: mo.k }); } };
  const lead = mo ? { ...(cmds.find((c) => c.k === mo.k) || { k: mo.k }), label: mo.offLabel, short: mo.short, icon: mo.offIcon } : null;
  const allCmds = lead ? [lead, ...cmds.filter((c) => c.k !== lead.k)] : cmds;
  const keys0 = ["arm", "disarm", d.engine.state === "off" ? "start" : "stop", "trunk", "panic"].map((k) => cmds.find((c) => c.k === k)).filter(Boolean);
  const keys = lead ? [lead, ...keys0] : keys0;
  const alarm = C.isAlarm(d);
  const openDiag = (k) => setDiagScr(k);
  const sendDiag = (t) => { setSnack({ text: `Блок выполнил: ${t}` }); later(() => setSnack(null), 3000); };

  const details = (min) => (
    <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>
      <C.ZonesGrid d={d} changed={changed} tick={tick} onZone={onZone} min={min} />
      <C.EngineCard d={d} tick={tick} changed={changed} />
      <C.LinkCard d={d} />
      <C.ExtraGroups d={d} />
    </div>
  );
  const diag = <K3Diag d={d} stale={stale} changed={changed} tick={tick} side={L2 !== "compact"} onOpen={openDiag} />;
  const squares = (cols) => (
    <div style={{ display: "grid", gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))`, gap: "var(--space-8)" }}>
      {keys.map((c) => <C.CmdSquare key={c.k} c={c} st={cmdSt[c.k]} onFire={fire} onDanger={(x) => setSheet(x.k)} />)}
      <button type="button" onClick={() => setAllOpen(true)} style={{ height: 72, border: "1.5px solid var(--outline-variant)", borderRadius: "var(--r-card-medium-radius)", background: "transparent", color: "var(--primary)", display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", gap: "var(--space-4)", fontFamily: "var(--font-sans)", fontSize: "var(--t-additional0-size)", fontWeight: 700, cursor: "pointer" }}>
        <DS.CmpIcon icon="apps" size={30} color="var(--primary)" />Все команды
      </button>
    </div>
  );
  const tabKeys = Object.keys(K3_TABS);
  const seg = (inset) => (
    <CmpTabRow scrollable inset={inset} tabs={tabKeys.map((k) => ({ title: K3_TABS[k] }))} selectedTabIndex={tabKeys.indexOf(tab)} onTabSelected={(i) => setTab(tabKeys[i])} style={{ marginTop: "var(--space-8)", marginBottom: "var(--space-8)" }} />
  );
  const scrollCol = (children, extra) => <div style={{ minHeight: 0, overflow: "auto", paddingBottom: "var(--space-16)", ...extra }}><div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>{children}</div></div>;
  const hero = <C.Hero d={d} loading={false} stale={stale} secs={secs} tick={tick} flash={!!changed.guard} />;

  let body;
  if (L2 === "low") {
    // Телефон-ландшафт: машина слева всегда видна, справа раздел и сегмент разделов под пальцем.
    const rightW = Math.min(420, Math.round(width * 0.44));
    body = (
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: `minmax(0, 1fr) ${rightW}px`, gap: "var(--space-12)", padding: "var(--space-8) var(--space-12) 0" }}>
        {scrollCol(<React.Fragment>
          <C.VehicleH d={d} temps height={Math.max(110, Math.min(150, height - 250))} />
          <C.ActiveChips d={d} changed={changed} tick={tick} />
          <C.MetricStrip d={d} changed={changed} tick={tick} />
        </React.Fragment>, { paddingBottom: "var(--space-4)" })}
        <div style={{ minHeight: 0, display: "flex", flexDirection: "column" }}>
          <div style={{ flex: 1, minHeight: 0, overflow: "auto" }}>{tab === "pult" ? squares(3) : tab === "details" ? details(130) : diag}</div>
          {seg(0)}
        </div>
      </div>
    );
  } else if (L2 === "split") {
    // Планшет-портрет, раскладной: v2 — слева «живое», справа вкладки; «Диагностика» — третья вкладка.
    const half = width / 2; const cols = half >= 400 ? 2 : 1; const carW = Math.min(200, half * 0.46);
    const tabsR = [{ k: "cmds", title: "Команды" }, { k: "details", title: "Подробно" }, { k: "diag", title: "Диагностика" }];
    body = (
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: `${half}px minmax(0, 1fr)` }}>
        {scrollCol(<React.Fragment>
          {hero}
          <C.Card pad={12}>
            <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>
              <C.Vehicle d={d} temps width={carW} />
              <C.ActiveChips d={d} changed={changed} tick={tick} />
              <C.MetricStrip d={d} changed={changed} tick={tick} wrap />
            </div>
          </C.Card>
        </React.Fragment>, { padding: "var(--space-12) var(--space-16) var(--space-16)", borderRight: "1px solid var(--border-highlight)" })}
        <div style={{ minHeight: 0, display: "flex", flexDirection: "column" }}>
          <CmpTabRow scrollable inset={8} tabs={tabsR.map((t) => ({ title: t.title }))} selectedTabIndex={tabsR.findIndex((t) => t.k === pane)} onTabSelected={(i) => setPane(tabsR[i].k)} />
          {scrollCol(pane === "cmds" ? <C.CommandsPanel bare cols={cols} cmds={allCmds} cmdSt={cmdSt} onFire={fire} onDanger={(x) => setSheet(x.k)} /> : pane === "details" ? details(130) : diag, { padding: "var(--space-12) var(--space-16) var(--space-16)" })}
        </div>
      </div>
    );
  } else if (L2 === "desk") {
    // Планшет-ландшафт, desktop: v2 — машина | зоны | команды; «Диагностика» — раздел третьей колонки.
    const leftW = width >= 1240 ? 340 : 300, rightW = width >= 1240 ? 400 : 340;
    body = (
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: `${leftW}px minmax(0, 1fr) ${rightW}px`, gap: "var(--space-16)", padding: "var(--space-12) var(--space-16) 0", maxWidth: 1600, width: "100%", margin: "0 auto", boxSizing: "border-box" }}>
        {scrollCol(<React.Fragment>
          {hero}
          <C.Card pad={12}><div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}><C.Vehicle d={d} temps width={170} /><C.MetricStrip d={d} changed={changed} tick={tick} wrap /></div></C.Card>
        </React.Fragment>)}
        {scrollCol(<React.Fragment><C.Card pad={12}><C.ActiveChips d={d} changed={changed} tick={tick} /></C.Card>{details(150)}</React.Fragment>)}
        <div style={{ minHeight: 0, display: "flex", flexDirection: "column" }}>
          <C.PaneTabs tabs={[{ k: "cmds", title: "Команды" }, { k: "diag", title: "Диагностика" }]} value={pane === "diag" ? "diag" : "cmds"} onChange={setPane} />
          {scrollCol(pane === "diag" ? diag : <C.CommandsPanel bare cols={1} cmds={allCmds} cmdSt={cmdSt} onFire={fire} onDanger={(x) => setSheet(x.k)} />, { paddingTop: "var(--space-8)" })}
        </div>
      </div>
    );
  } else {
    body = (
      <React.Fragment>
        <div style={{ padding: "var(--space-4) var(--space-12) var(--space-8)" }}><K3Panel d={d} stale={stale} secs={secs} changed={changed} tick={tick} onOpen={() => setPanelOpen(true)} /></div>
        <div style={{ flex: 1, minHeight: 0, overflow: tab === "pult" ? "hidden" : "auto", display: "flex", flexDirection: "column", padding: "var(--space-4) var(--space-12) var(--space-12)" }}>
          {tab === "pult" ? <K3Pult d={d} changed={changed} tick={tick} keys={keys} cmdSt={cmdSt} onFire={fire} onDanger={(x) => setSheet(x.k)} onAll={() => setAllOpen(true)} /> : tab === "details" ? details(150) : diag}
        </div>
        <div data-part="k3-seg" style={{ borderTop: "1px solid var(--border-highlight)", background: "var(--background)" }}>{seg(8)}</div>
      </React.Fragment>
    );
  }

  const headActs = (
    <React.Fragment>
      {mo && <C.ModePill m={mo} busy={moBusy} short={!wide || L2 === "low"} onClick={() => setModeSheet(true)} />}
      {window.HfVoiceIcon && <window.HfVoiceIcon />}
    </React.Fragment>
  );
  return (
    <div ref={rootRef} data-screen-label="Проверка состояния · К3" style={{ position: "relative", height: "100%", display: "flex", flexDirection: "column", background: "var(--background)", color: "var(--on-background)", overflow: "hidden" }}>
      {L2 === "low" ? (
        <div style={{ flex: "0 0 auto", height: 56, display: "flex", alignItems: "center", gap: "var(--space-8)", padding: "0 var(--space-12) 0 var(--space-4)", borderBottom: "1px solid var(--border-highlight)" }}>
          <CmpIconButton icon="ArrowBack" contentDescription="Назад" onClick={back} />
          <div style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column" }}>
            <CmpText variant="titleMedium" weight={600} maxLines={1}>Проверка состояния</CmpText>
            <CmpText variant="bodySmall" color="var(--on-surface-variant)" maxLines={1}>Pandora DX-4GS · ID 107131</CmpText>
          </div>
          <C.StatusPill d={d} loading={false} stale={stale} secs={secs} />
          {headActs}
        </div>
      ) : <CmpTopAppBar title="Проверка состояния" subtitle="Pandora DX-4GS · ID 107131" navigationIcon={<CmpIconButton icon="ArrowBack" contentDescription="Назад" onClick={back} />} actions={headActs} />}
      <C.HoldCtx.Provider value={1000}><C.MarkCtx.Provider value={true}><C.TempCtx.Provider value="num">
        {body}
        {modeSheet && mo && <C.ModeSheet m={mo} busy={moBusy} canOff onOff={offMode} onClose={() => setModeSheet(false)} />}
        {panelOpen && (
          <C.AllCommandsSheet title="Состояние" onClose={() => setPanelOpen(false)}>
            <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>{hero}<C.MetricStrip d={d} changed={changed} tick={tick} wrap /><C.ActiveChips d={d} changed={changed} tick={tick} /></div>
          </C.AllCommandsSheet>
        )}
      </C.TempCtx.Provider></C.MarkCtx.Provider></C.HoldCtx.Provider>
      {diagScr && <C.DiagScreen k={diagScr} device={{ name: "Pandora DX-4GS", id: "107131" }} wide={wide} onBack={() => setDiagScr(null)} onSend={sendDiag} />}
      {detailsOpen && <C.AllCommandsSheet title="Подробно" onClose={() => setDetailsOpen(false)}>{details(140)}</C.AllCommandsSheet>}
      {alarm && <span className="cs-anim" style={{ position: "absolute", inset: 0, zIndex: 7, border: "6px solid var(--error)", pointerEvents: "none", animation: "csBorder 1s ease-in-out infinite" }} />}
      {snack && (
        <div style={{ position: "absolute", left: 12, right: 12, bottom: L2 === "compact" ? 88 : 16, zIndex: 7, display: "flex", justifyContent: "center" }}>
          <CmpSnackbar role="status" message={snack.text} style={{ width: "100%", borderRadius: "var(--r-card-small-radius)", minHeight: 56 }} />
        </div>
      )}
      {allOpen && <C.AllCommandsSheet onClose={() => setAllOpen(false)}><C.CommandsPanel bare cols={wide ? 3 : 2} cmds={allCmds} cmdSt={cmdSt} onFire={fire} onDanger={(x) => { setAllOpen(false); setSheet(x.k); }} /></C.AllCommandsSheet>}
      {idleOpen && <C.IdleSheet d={d} st={cmdSt.idle} stale={stale} compactH={height < 640} onWrite={() => send({ k: "idle" })} onClose={() => setIdleOpen(false)} />}
      {sheet && <C.DangerSheet k={sheet} d={d} onCancel={() => setSheet(null)} onConfirm={() => { const k = sheet; setSheet(null); send({ k }); }} />}
      {exitDlg && (
        <C.Modal icon="warning" tone="warn" title="Выйти из проверки?" text="Блок в режиме программирования — он не будет охранять. Выключить?" onDismiss={() => setExitDlg(false)}
          actions={<>
            <CmpButton type="Accent" text="Выключить и выйти" fullWidth style={C.BIG} onClick={() => { setExitDlg(false); if (mo) send({ k: mo.k }); later(onBack, 600); }} />
            <CmpOutlinedButton text="Оставить включённым" fullWidth style={C.BIG} onClick={() => { setExitDlg(false); onBack(); }} />
            <C.CsTextBtn text="Отмена" style={{ ...C.BIG, width: "100%" }} onClick={() => setExitDlg(false)} />
          </>} />
      )}
    </div>
  );
}

function K3Seg({ title, items, value, onChange }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: "var(--space-4)", padding: "var(--space-4)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <span style={{ padding: "0 var(--space-8)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, color: "var(--foreground-on-dark-secondary-default)" }}>{title}</span>
      {Object.entries(items).map(([k, l]) => (
        <button key={k} type="button" aria-pressed={value === k} onClick={() => onChange(k)} style={{ minHeight: "var(--touch-min)", padding: "0 var(--space-12)", border: 0, borderRadius: "var(--r-buttons-radius)", cursor: "pointer", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, background: value === k ? "var(--background-surface-primary)" : "transparent", color: value === k ? "var(--foreground-on-light-primary-default)" : "var(--foreground-on-dark-primary-default)" }}>{l}</button>
      ))}
    </div>
  );
}

function K3ProtoDemo(props) {
  const [ok, err] = useK3Ready();
  const [sc, setSc] = React.useState(k3Q("state") || props.state || props.scenario || "program");
  const [tab, setTab] = React.useState(k3Q("tab") || "pult");
  const [win, setWin] = React.useState(k3Q("window") || k3Q("win") || props.win || "compact");
  const [theme, setTheme] = React.useState(k3Q("theme") || props.theme || "light");
  const [font, setFont] = React.useState(k3Q("font") || "normal");
  const bare = k3Q("bare") === "1" || k3Q("bare") === "true";
  const open = k3Q("open");
  const W = K3_WINDOWS[win] || K3_WINDOWS.compact;
  return (
    <div data-theme={theme} style={{ minHeight: "100vh", boxSizing: "border-box", display: "flex", flexDirection: "column", alignItems: "center", gap: "var(--space-16)", padding: bare ? 0 : "var(--space-24) var(--space-16)", background: "var(--background-surface-medium-highlight)", fontFamily: "var(--font-sans)", color: "var(--foreground-on-dark-primary-default)" }}>
      {!bare && (
        <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-8)", justifyContent: "center", maxWidth: 1320 }}>
          <K3Seg title="Состояние" items={Object.fromEntries(Object.entries(K3_STATES).map(([k, v]) => [k, v.label]))} value={sc} onChange={setSc} />
          <K3Seg title="Раздел" items={K3_TABS} value={tab} onChange={setTab} />
          <K3Seg title="Окно" items={Object.fromEntries(Object.entries(K3_WINDOWS).map(([k, v]) => [k, v.label]))} value={win} onChange={setWin} />
          <K3Seg title="Тема" items={{ light: "Светлая", dark: "Тёмная" }} value={theme} onChange={setTheme} />
          <K3Seg title="Шрифт" items={{ normal: "Обычный", large: "150 %" }} value={font} onChange={setFont} />
        </div>
      )}
      {err && <div role="alert">Не загрузился CheckState.jsx: {err}. Откройте через http-сервер от корня репозитория.</div>}
      {ok && (
        <div style={{ borderRadius: bare ? 0 : "var(--r-card-large-radius)", overflow: "hidden", border: bare ? "none" : "1px solid var(--border-highlight)" }}>
          <div data-theme={theme} style={{ width: W.w, height: W.h, background: "var(--background)", color: "var(--on-background)", fontFamily: "var(--font-sans)", ...(font === "large" ? K3_LARGE : null) }}>
            <K3Screen key={[sc, tab, win, open].join()} sc={sc} tab0={tab} open={open} onBack={() => window.psGo && window.psGo("check-state")} />
          </div>
        </div>
      )}
    </div>
  );
}

Object.assign(window, { K3ProtoDemo, K3Screen });
