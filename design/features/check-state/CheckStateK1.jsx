// «Проверка состояния» — концепт К1 «Машина — это экран» (design/briefs/check-state-compact/concepts.md).
// Вкладок и карточки статуса нет: статус — пилюлей в шапке (режим программирования — P-b), состояние — на силуэте,
// касание зоны машины — шит зон; 4 главных показателя под машиной; команды — док внизу, «Ещё» — диагностика CAN /
// выходов, «Подробно» и остальные команды. Части экрана — из CheckState.jsx (файл не меняется, см. k1Ready).

const K1_WINDOWS = {
  compact: { w: 412, h: 915, label: "Телефон 412×915" },
  landscape: { w: 915, h: 412, label: "Ландшафт 915×412" },
  medium: { w: 800, h: 1280, label: "Планшет 800×1280" },
  expanded: { w: 1280, h: 800, label: "Планшет 1280×800" },
};
const K1_STATES = {
  normal: { label: "Норма", preset: "S2" },
  program: { label: "Программирование", preset: "S6p" },
  doors: { label: "Дверь и капот", preset: "S2", patch: (d) => { d.z.door_fl = "on"; d.z.hood = "on"; d.event = "Капот: открыт"; }, changed: { door_fl: 1, hood: 1 } },
  alarm: { label: "Тревога", preset: "S5" },
  engine: { label: "Запущен", preset: "S7" },
  offline: { label: "Нет данных", preset: "S10" },
};
const K1_LARGE = { "--t-paragraph1-size": "28px", "--t-paragraph1-line": "36px", "--t-paragraph2-size": "24px", "--t-paragraph2-line": "31px", "--t-paragraph3-size": "21px", "--t-paragraph3-line": "27px", "--t-mono0-size": "36px", "--t-mono0-line": "40px", "--t-headline1-size": "36px", "--t-headline1-line": "40px", "--t-headline2-size": "28px", "--t-headline2-line": "32px", "--t-headline3-size": "24px", "--t-headline3-line": "28px", "--t-additional0-size": "21px", "--t-additional0-line": "25px", "--t-additional1-size": "18px", "--t-additional1-line": "22px" };

// CheckState.jsx — обычный скрипт с глобалами на window. Внутренние части экрана наружу не отданы, а файл правим не мы:
// исполняем его исходник сами и дописываем в конец строку, которая отдаёт нужные функции в window.__csK1.
const K1_PARTS = "makeInit, ZONES, ZMAP, GROUPS, toneOf, isAlarm, zVal, EFFECT, clone, fmt, mmss, Vehicle, CmdSquare, commandsFor, shortLabel, pinnedCmds, PIN_DEFAULT, CMD_LABEL, modeOf, ModePill, ModeSheet, AllCommandsSheet, CommandsPanel, ZoneRow, ZonesList, EngineCard, LinkCard, ExtraGroups, DiagScreen, DIAGS, Ico, Flash, Banner, DangerSheet, IdleSheet, idleCommand, idleOff, HoldCtx, TempCtx, MarkCtx";
const k1Ready = fetch("./CheckState.jsx").then((r) => r.text()).then((src) => {
  const code = window.Babel.transform(src + `\n;window.__csK1 = { ${K1_PARTS} };`, { presets: ["react"] }).code;
  new Function("React", code)(React);
});
function useK1Ready() {
  const [ok, setOk] = React.useState(!!window.__csK1);
  const [err, setErr] = React.useState(null);
  React.useEffect(() => { k1Ready.then(() => setOk(true)).catch((e) => setErr(String(e))); }, []);
  return [ok, err];
}
const k1Q = (k) => new URLSearchParams(location.search).get(k);
const P = () => window.__csK1;
const { CmpTopAppBar, CmpIconButton, CmpText, CmpIcon, CmpTabRow, CmpSnackbar, CmpCircularProgressIndicator } = window.PandoraSpecDesignSystem_b8d6e1;

// ── Живые данные блока (тик 3 с), как в CheckStateScreen, но без вкладок и чек-листа ──
function useK1Sim(sc) {
  const I = P();
  const init = React.useMemo(() => {
    const S = K1_STATES[sc] || K1_STATES.normal;
    const o = I.makeInit(S.preset, "advanced");
    if (S.patch) S.patch(o.data);
    if (S.changed) o.changed = S.changed;
    return o;
  }, []);
  const [d, setD] = React.useState(init.data);
  const dRef = React.useRef(init.data); dRef.current = d;
  const queue = React.useRef([]);
  const [changed, setChanged] = React.useState(init.changed);
  const [tick, setTick] = React.useState(0);
  const stale = init.staleMs > 0;
  const [lastAt, setLastAt] = React.useState(() => Date.now() - init.staleMs);
  const [now, setNow] = React.useState(Date.now());
  const [cmdSt, setCmdSt] = React.useState({});
  const [snack, setSnack] = React.useState(null);
  const timers = React.useRef([]);
  const later = (fn, ms) => { const t = setTimeout(fn, ms); timers.current.push(t); return t; };
  React.useEffect(() => () => timers.current.forEach(clearTimeout), []);
  const say = (text) => { setSnack({ text, at: Date.now() }); later(() => setSnack((x) => (x && x.text === text ? null : x)), 3500); };
  const doTick = () => {
    const prev = dRef.current, next = I.clone(prev), q = queue.current, fired = [];
    queue.current = [];
    q.forEach((it) => {
      if (it.cmd && Date.now() - it.at < 700) { queue.current.push(it); return; }
      if (it.cmd) { I.EFFECT[it.cmd](next, it); fired.push(it.cmd); }
      if (it.fn) it.fn(next);
    });
    if (next.engine.state !== "off" && next.engine.rpm) next.engine.rpm = 790 + Math.round(Math.random() * 50);
    const ch = {};
    I.ZONES.forEach((z) => { if (next.z[z.k] !== prev.z[z.k]) ch[z.k] = 1; });
    if (next.engine.rpm !== prev.engine.rpm) ch.rpm = 1;
    dRef.current = next; setD(next); setChanged(ch); setLastAt(Date.now()); setTick((t) => t + 1);
    fired.forEach((k) => {
      setCmdSt((c) => ({ ...c, [k]: { st: "success" } }));
      say(`Блок выполнил: ${I.CMD_LABEL[k] || k}`);
      later(() => setCmdSt((c) => { const n = { ...c }; delete n[k]; return n; }), 2600);
    });
  };
  React.useEffect(() => { const t = setInterval(() => setNow(Date.now()), 1000); return () => clearInterval(t); }, []);
  React.useEffect(() => {
    const t = setInterval(() => setD((x) => (x.engine.auto === "running" && x.engine.left > 0 ? { ...x, engine: { ...x.engine, left: x.engine.left - 1 } } : x)), 1000);
    return () => clearInterval(t);
  }, []);
  React.useEffect(() => { if (stale) return undefined; const t = setInterval(doTick, 3000); return () => clearInterval(t); }, []);
  const send = (c) => {
    if (cmdSt[c.k] && cmdSt[c.k].st === "sending") return;
    setCmdSt((s) => ({ ...s, [c.k]: { st: "sending" } }));
    queue.current.push({ cmd: c.k, at: Date.now(), v: dRef.current.engine.rpm });
  };
  // В демо касание строки зоны = действие в машине (открыл дверь, нажал тормоз) — блок увидит на следующем тике.
  const act = (k) => queue.current.push({ fn: (x) => {
    const z = I.ZMAP[k], v = x.z[k];
    let nv = z.cycle ? z.cycle[(z.cycle.indexOf(v) + 1) % z.cycle.length] : v === "off" ? "on" : "off";
    if (x.guard !== "disarmed" && nv === "on" && !z.noAlarm) nv = "alarm";
    x.event = `${z.label}: ${String(z.vals[nv]).toLowerCase()}`;
    x.z[k] = nv;
  } });
  return { d, changed, tick, stale, secs: Math.max(0, Math.round((now - lastAt) / 1000)), cmdSt, send, act, snack, say };
}

function useBox() {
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

// ── Статус в шапке: охрана / тревога / нет данных; режим программирования и ТО — ModePill (P-b) ──
function k1Guard(d, stale, secs) {
  const I = P();
  if (stale) return { tone: "warning", icon: "Warning", title: `Нет данных ${secs} с`, short: `${secs} с` };
  if (I.isAlarm(d)) return { tone: "error", icon: "li:alarm", title: "Тревога", short: "Тревога" };
  if (d.guard !== "disarmed") return { tone: "success", icon: "li:active_arm", title: "На охране", short: "Охрана" };
  return { tone: null, icon: "li:active_disarm", title: "Снято с охраны", short: "Снято" };
}
function K1GuardPill({ g, short }) {
  const bg = g.tone ? `var(--${g.tone}-highlight)` : "var(--background-surface-highlight)";
  return (
    <span role="status" data-part="guard-pill" aria-label={g.title} style={{ flex: "0 1 auto", minWidth: 0, minHeight: "var(--touch-min)", boxSizing: "border-box", display: "inline-flex", alignItems: "center", gap: "var(--space-8)", padding: "0 var(--space-12) 0 var(--space-8)", border: `1px solid ${g.tone ? `color-mix(in srgb, var(--${g.tone}-default) 40%, transparent)` : "var(--border-highlight)"}`, borderRadius: "var(--r-chips-radius)", background: bg, color: "var(--foreground-on-dark-primary-default)" }}>
      <P_Ico icon={g.icon} size={22} color={g.tone ? `var(--${g.tone}-default)` : "var(--foreground-on-dark-primary-default)"} />
      <span style={{ fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700, whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>{short ? g.short : g.title}</span>
    </span>
  );
}
const P_Ico = (p) => React.createElement(P().Ico, p);

// ── Машина: силуэт крупно + зоны касания поверх. Касание — шит зон нужной группы. ──
// Области в долях поля силуэта 522×1000 (нос сверху): капот, четыре двери по бокам, салон (органы управления), багажник.
const K1_AREAS = [
  { k: "hood", g: "body", z: ["hood"], at: [20, 4, 60, 20] },
  { k: "door_fl", g: "body", z: ["door_fl"], at: [0, 27, 30, 23] },
  { k: "door_rl", g: "body", z: ["door_rl"], at: [0, 50, 30, 23] },
  { k: "door_fr", g: "body", z: ["door_fr"], at: [70, 27, 30, 23] },
  { k: "door_rr", g: "body", z: ["door_rr"], at: [70, 50, 30, 23] },
  { k: "cabin", g: "ctl", z: ["ign", "brake", "handbrake", "neutral", "lights"], at: [30, 30, 40, 40], label: "Органы управления" },
  { k: "trunk", g: "body", z: ["trunk"], at: [20, 78, 60, 20] },
];
function K1Car({ d, changed, tick, w, turned, onOpen }) {
  const I = P();
  const h = Math.round((w * 1000) / 522);
  const car = (
    <div style={{ position: "relative", width: w, height: h }}>
      <I.Vehicle d={d} width={w} labelRot={turned ? -90 : 0} />
      {K1_AREAS.map((a) => {
        const tones = a.z.map((k) => I.toneOf(d.z[k]));
        const tn = tones.includes("alarm") ? "alarm" : tones.includes("active") ? "active" : "rest";
        const ch = a.z.some((k) => changed[k]);
        const label = a.label ? `${a.label}: ${a.z.filter((k) => I.toneOf(d.z[k]) !== "rest").map((k) => I.ZMAP[k].label.toLowerCase()).join(", ") || "всё выключено"}` : `${I.ZMAP[a.k].label}: ${String(I.zVal(a.k, d.z[a.k])).toLowerCase()}`;
        return (
          <button key={a.k} type="button" data-zone={a.k} aria-label={label} onClick={() => onOpen(a.g)}
            style={{ position: "absolute", left: a.at[0] + "%", top: a.at[1] + "%", width: a.at[2] + "%", height: a.at[3] + "%", padding: 0, border: 0, borderRadius: "var(--r-card-small-radius)", background: "transparent", cursor: "pointer" }}>
            {ch && <span key={tick} className="cs-anim" style={{ position: "absolute", inset: 0, borderRadius: "var(--r-card-medium-radius)", background: tn === "alarm" ? "var(--error-default)" : "var(--brand-primary-default)", animation: "csFlash 1.8s ease-out both", pointerEvents: "none" }} />}
          </button>
        );
      })}
    </div>
  );
  if (!turned) return car;
  // Ландшафт: машина на боку, носом вправо — поворачиваем силуэт вместе с зонами касания.
  return (
    <div style={{ position: "relative", width: h, height: w }}>
      <div style={{ position: "absolute", left: (h - w) / 2, top: (w - h) / 2, width: w, height: h, transform: "rotate(90deg)" }}>{car}</div>
    </div>
  );
}
function K1CarBox({ sim, turned, onOpen }) {
  const [ref, bw, bh] = useBox();
  const w = turned ? Math.min(bh, (bw * 522) / 1000) : Math.min(bw, (bh * 522) / 1000);
  return (
    <div ref={ref} style={{ flex: "1 1 0", minHeight: 0, minWidth: 0, display: "grid", placeItems: "center" }}>
      {w > 0 && <K1Car d={sim.d} changed={sim.changed} tick={sim.tick} w={Math.floor(w)} turned={turned} onOpen={onOpen} />}
    </div>
  );
}

// Под машиной: что сейчас не в покое — строкой кнопок (≥ 48, ведут в шит группы); справа всегда «Все зоны».
function K1Chips({ sim, onOpen, all = true }) {
  const I = P(), { d, changed, tick } = sim;
  const act = I.ZONES.filter((z) => I.toneOf(d.z[z.k]) !== "rest" || changed[z.k]);
  return (
    <div style={{ display: "flex", alignItems: "center", gap: "var(--space-8)", minHeight: "var(--touch-min)" }}>
      <div style={{ flex: 1, minWidth: 0, display: "flex", alignItems: "center", gap: "var(--space-8)", overflowX: "auto", scrollbarWidth: "none", WebkitMaskImage: "linear-gradient(to right, var(--foreground-on-dark-primary-default) calc(100% - 12px), transparent)", maskImage: "linear-gradient(to right, var(--foreground-on-dark-primary-default) calc(100% - 12px), transparent)" }}>
        {!act.length && <span style={{ display: "inline-flex", alignItems: "center", gap: "var(--space-8)", whiteSpace: "nowrap" }}><CmpIcon icon="CheckCircle" size={22} color="var(--success-default)" /><CmpText variant="paragraph2">Закрыто, датчики в норме</CmpText></span>}
        {act.map((z) => {
          const tn = I.toneOf(d.z[z.k]), ch = !!changed[z.k];
          return (
            <button key={z.k} type="button" onClick={() => onOpen(z.grp)} style={{ position: "relative", flex: "0 0 auto", minHeight: "var(--touch-min)", display: "inline-flex", alignItems: "center", gap: "var(--space-8)", padding: "0 var(--space-12) 0 var(--space-8)", border: `1px solid ${tn === "alarm" ? "color-mix(in srgb, var(--error-default) 40%, transparent)" : "var(--border-highlight)"}`, borderRadius: "var(--r-card-small-radius)", background: tn === "alarm" ? "var(--error-highlight)" : "var(--background-surface-highlight)", color: "var(--foreground-on-dark-primary-default)", cursor: "pointer", whiteSpace: "nowrap", fontFamily: "var(--font-sans)" }}>
              <I.Flash on={ch} k={tick} radius="var(--r-card-small-radius)" color={tn === "alarm" ? "var(--error-default)" : "var(--brand-primary-default)"} />
              <CmpIcon icon={z.icon} size={20} color={tn === "alarm" ? "var(--error-default)" : tn === "active" ? "var(--brand-primary-default)" : "var(--foreground-on-dark-secondary-default)"} />
              <span style={{ position: "relative", fontSize: "var(--t-paragraph2-size)", lineHeight: "var(--t-paragraph2-line)", fontWeight: 500 }}>{z.short || z.label} · <b style={{ fontWeight: 700 }}>{String(I.zVal(z.k, d.z[z.k])).toLowerCase()}</b></span>
            </button>
          );
        })}
      </div>
      {all && <button type="button" data-part="all-zones" onClick={() => onOpen("body")} style={{ flex: "0 0 auto", minHeight: "var(--touch-min)", display: "inline-flex", alignItems: "center", gap: "var(--space-4)", padding: "0 var(--space-4) 0 var(--space-12)", border: 0, borderRadius: "var(--r-buttons-radius)", background: "transparent", color: "var(--foreground-on-dark-primary-default)", cursor: "pointer", fontFamily: "var(--font-sans)", fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700, whiteSpace: "nowrap" }}>
        Все зоны<CmpIcon icon="ChevronRight" size={24} color="var(--foreground-on-dark-primary-default)" />
      </button>}
    </div>
  );
}

// 4 главных показателя. Двигатель работает — обороты (и таймер автозапуска) встают первыми, вытесняя последние.
function k1Metrics(d) {
  const I = P(), e = d.engine, p = d.power;
  return [
    e.auto === "running" && { icon: "li:autostart", v: I.mmss(e.left), l: "Автозапуск", on: true },
    e.state !== "off" && e.rpm != null && { icon: "li:speed", v: I.fmt(e.rpm), l: "об/мин", ck: "rpm" },
    p.volt != null && { icon: "li:voltage", v: p.volt.toFixed(1) + " В", l: "Сеть" },
    p.tOut != null && { icon: "li:out_temp", v: p.tOut + " °C", l: "Снаружи" },
    p.fuel != null && { icon: "li:fuel", v: p.fuel + " %", l: "Топливо" },
    d.speed != null && { icon: "li:vehicle_speed", v: d.speed + " км/ч", l: "Скорость" },
  ].filter(Boolean).slice(0, 4);
}
function K1Metrics({ sim, min = 84, cols, row }) {
  const I = P();
  if (row) return (
    <div data-part="metrics" style={{ display: "grid", gridTemplateColumns: `repeat(auto-fit, minmax(${min}px, 1fr))`, gap: "var(--space-8)" }}>
      {k1Metrics(sim.d).map((m) => (
        <div key={m.l} style={{ position: "relative", minWidth: 0, minHeight: "var(--h-button-xl)", boxSizing: "border-box", padding: "var(--space-4) var(--space-8)", borderRadius: "var(--r-card-small-radius)", background: m.on ? "var(--brand-primary-highlight)" : "var(--background-surface-highlight)", display: "flex", alignItems: "center", gap: "var(--space-4)" }}>
          <I.Flash on={m.ck && !!sim.changed[m.ck]} k={sim.tick} radius="var(--r-card-small-radius)" color="var(--brand-primary-default)" />
          <I.Ico icon={m.icon} size={24} color="var(--brand-primary-default)" />
          <span style={{ position: "relative", fontVariantNumeric: "tabular-nums", fontSize: "var(--t-headline2-size)", lineHeight: "var(--t-headline2-line)", fontWeight: 700, whiteSpace: "nowrap" }}>{m.v}</span>
          <span style={{ position: "relative", marginLeft: "auto", fontSize: "var(--t-additional0-size)", lineHeight: "var(--t-additional0-line)", fontWeight: 500, color: "var(--foreground-on-dark-secondary-default)", whiteSpace: "nowrap", overflow: "hidden", textOverflow: "ellipsis" }}>{m.l}</span>
        </div>
      ))}
    </div>
  );
  return (
    <div data-part="metrics" style={{ display: "grid", gridTemplateColumns: cols ? `repeat(${cols}, minmax(0, 1fr))` : `repeat(auto-fit, minmax(${min}px, 1fr))`, gap: "var(--space-8)" }}>
      {k1Metrics(sim.d).map((m) => (
        <div key={m.l} style={{ position: "relative", minWidth: 0, boxSizing: "border-box", padding: "var(--space-8) var(--space-12)", borderRadius: "var(--r-card-small-radius)", background: m.on ? "var(--brand-primary-highlight)" : "var(--background-surface-highlight)", display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
          <I.Flash on={m.ck && !!sim.changed[m.ck]} k={sim.tick} radius="var(--r-card-small-radius)" color="var(--brand-primary-default)" />
          <span style={{ position: "relative", display: "flex", alignItems: "center", gap: "var(--space-4)" }}>
            <I.Ico icon={m.icon} size={22} color="var(--brand-primary-default)" />
            <span style={{ fontVariantNumeric: "tabular-nums", fontSize: "var(--t-headline2-size)", lineHeight: "var(--t-headline2-line)", fontWeight: 700, whiteSpace: "nowrap" }}>{m.v}</span>
          </span>
          <span style={{ position: "relative", fontSize: "var(--t-additional0-size)", lineHeight: "var(--t-additional0-line)", fontWeight: 500, color: "var(--foreground-on-dark-secondary-default)", whiteSpace: "nowrap" }}>{m.l}</span>
        </div>
      ))}
    </div>
  );
}

// Плитка «Ещё» / «Все команды» — того же размера, что кнопки пульта.
function K1MoreTile({ text, onClick }) {
  return (
    <button type="button" data-part="more" onClick={onClick} style={{ height: 72, boxSizing: "border-box", border: "1px solid var(--border-highlight)", borderRadius: "var(--r-card-medium-radius)", background: "transparent", color: "var(--foreground-on-dark-primary-default)", display: "flex", flexDirection: "column", alignItems: "center", justifyContent: "center", gap: "var(--space-4)", fontFamily: "var(--font-sans)", fontSize: "var(--t-additional0-size)", lineHeight: "var(--t-additional0-line)", fontWeight: 700, cursor: "pointer" }}>
      <CmpIcon icon="apps" size={30} color="var(--brand-primary-default)" />{text}
    </button>
  );
}
function K1Row({ icon, title, text, onClick, part }) {
  return (
    <button type="button" data-part={part} onClick={onClick} style={{ width: "100%", minHeight: "var(--h-list-item)", display: "flex", alignItems: "center", gap: "var(--space-16)", padding: "var(--space-12) var(--space-12) var(--space-12) var(--space-16)", border: "1px solid var(--border-highlight)", borderRadius: "var(--r-list-item-radius)", background: "var(--background-surface-card)", color: "var(--foreground-on-dark-primary-default)", cursor: "pointer", textAlign: "left", fontFamily: "var(--font-sans)" }}>
      <span style={{ width: 48, height: 48, flex: "0 0 auto", borderRadius: "var(--r-card-small-radius)", background: "var(--brand-primary-highlight)", display: "grid", placeItems: "center" }}><CmpIcon icon={icon} size={28} color="var(--brand-primary-default)" /></span>
      <span style={{ flex: 1, minWidth: 0, display: "flex", flexDirection: "column" }}>
        <CmpText variant="paragraph1">{title}</CmpText>
        {text && <CmpText variant="paragraph3" color="var(--foreground-on-dark-secondary-default)">{text}</CmpText>}
      </span>
      <CmpIcon icon="ChevronRight" size={24} color="var(--foreground-on-dark-secondary-default)" />
    </button>
  );
}
const k1Diag = (k) => ({ can: { icon: "lan", title: "Диагностика CAN", text: "Команды штатным системам машины" }, outputs: { icon: "cable", title: "Диагностика выходов", text: "Импульс на выходы блока" } }[k]);
function K1Section({ title, children }) {
  return (
    <section style={{ display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
      <CmpText variant="additional0" color="var(--foreground-on-dark-secondary-default)" style={{ textTransform: "uppercase" }}>{title}</CmpText>
      {children}
    </section>
  );
}

// Шит зон: три группы вкладками, строки — те же, что на «Подробно» (касание в демо — действие в машине).
const K1_GROUPS = [["body", "Кузов"], ["ctl", "Органы"], ["sens", "Датчики"]];
function K1ZoneSheet({ sim, g0, onClose }) {
  const I = P();
  const [g, setG] = React.useState(g0 || "body");
  const idx = K1_GROUPS.findIndex((x) => x[0] === g);
  return (
    <I.AllCommandsSheet title={I.GROUPS.find((x) => x.k === g).title} onClose={onClose}>
      <div data-part="zone-sheet" style={{ display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
        <CmpTabRow tabs={K1_GROUPS.map((x) => ({ title: x[1] }))} selectedTabIndex={idx} onTabSelected={(i) => setG(K1_GROUPS[i][0])} inset={0} />
        <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
          {I.ZONES.filter((z) => z.grp === g).map((z) => <I.ZoneRow key={z.k} z={z} v={sim.d.z[z.k]} changed={!!sim.changed[z.k]} tick={sim.tick} onClick={() => sim.act(z.k)} />)}
        </div>
      </div>
    </I.AllCommandsSheet>
  );
}

// ── Экран К1 ──
function K1Screen({ sc = "normal", win = "compact", open = null, device = { name: "Pandora DX-4GS", id: "107131" } }) {
  const I = P();
  const sim = useK1Sim(sc);
  const { d, cmdSt, send, stale, secs } = sim;
  const W = K1_WINDOWS[win] || K1_WINDOWS.compact;
  const [zoneG, setZoneG] = React.useState(open === "zone-doors" ? "body" : open === "zone-ctl" ? "ctl" : open === "zone-sens" ? "sens" : null);
  const [more, setMore] = React.useState(open === "more");
  const [details, setDetails] = React.useState(open === "details");
  const [modeSheet, setModeSheet] = React.useState(open === "mode-sheet");
  const [diag, setDiag] = React.useState(open === "diag-can" ? "can" : open === "diag-outputs" ? "outputs" : null);
  const [danger, setDanger] = React.useState(null);
  const [idleOpen, setIdleOpen] = React.useState(false);
  const closeMoreThen = (fn) => { setMore(false); fn(); };

  const cmds = I.commandsFor(d, "advanced");
  cmds.splice(cmds.findIndex((c) => c.k === "trunk"), 0, { ...I.idleCommand(d, stale, true), onOpen: () => closeMoreThen(() => setIdleOpen(true)), onBlocked: () => sim.say(I.idleOff(d, stale)) });
  const mo = I.modeOf(d);
  const moBusy = !!mo && !!(cmdSt[mo.k] && cmdSt[mo.k].st === "sending");
  const lead = mo ? { ...(cmds.find((c) => c.k === mo.k) || { k: mo.k }), label: mo.offLabel, short: mo.short, icon: mo.offIcon } : null;
  const pins = I.pinnedCmds(I.PIN_DEFAULT, cmds, sim.say).map((c) => ({ ...c, short: I.shortLabel(c, d) || c.short }));
  const ordered = lead ? [lead, ...pins.filter((c) => c.k !== lead.k)] : pins;
  const lowH = win === "landscape";
  const wideCol = win === "expanded";
  // Док: 6 мест вместе с «Ещё»; режим программирования встаёт первым и вытесняет последнюю свою кнопку в «Ещё».
  const dock = wideCol ? ordered : ordered.slice(0, 5);
  const rest = cmds.filter((c) => !dock.some((x) => x.k === c.k));
  const fire = (c) => send(c);
  const onDanger = (c) => closeMoreThen(() => setDanger(c.k));
  const tiles = dock.map((c) => <I.CmdSquare key={c.k} c={c} st={cmdSt[c.k]} onFire={fire} onDanger={onDanger} />);
  const g = k1Guard(d, stale, secs);
  const short = win === "compact";
  const pill = mo && !stale
    ? <I.ModePill m={mo} busy={moBusy} short={short} onClick={() => setModeSheet(true)} />
    : <K1GuardPill g={g} short={short} />;
  const banner = stale && <I.Banner tone="neutral" icon="sync_problem" title={`Данные не обновляются ${secs} с`} text="Связь с блоком есть, но он не присылает состояние. Подождите или поднесите телефон ближе." />;
  const carBox = <K1CarBox sim={sim} turned={lowH} onOpen={setZoneG} />;
  const chips = <K1Chips sim={sim} onOpen={setZoneG} all={win === "compact" || lowH} />;
  const diagRows = ["can", "outputs"].map((k) => <K1Row key={k} part={`diag-${k}`} {...k1Diag(k)} onClick={() => closeMoreThen(() => setDiag(k))} />);
  const detailsBody = (
    <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>
      <I.ZonesList d={d} changed={sim.changed} tick={sim.tick} onZone={sim.act} />
      <I.EngineCard d={d} tick={sim.tick} changed={sim.changed} />
      <I.LinkCard d={d} />
      <I.ExtraGroups d={d} />
    </div>
  );
  const pad = win === "compact" || lowH ? "var(--space-16)" : "var(--space-24)";

  let body;
  if (lowH) {
    body = (
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "148px minmax(0, 1fr) 336px", gap: "var(--space-16)", padding: `var(--space-8) ${pad} var(--space-12)` }}>
        <div style={{ minHeight: 0, overflow: "auto" }}><K1Metrics sim={sim} cols={1} /></div>
        <div style={{ minHeight: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>{banner}{carBox}{chips}</div>
        <div style={{ minHeight: 0, overflow: "auto", display: "grid", gridTemplateColumns: "repeat(3, minmax(0, 1fr))", gap: "var(--space-8)", alignContent: "end" }}>{tiles}<K1MoreTile text="Ещё" onClick={() => setMore(true)} /></div>
      </div>
    );
  } else if (wideCol) {
    body = (
      <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "minmax(0, 1fr) 420px 312px", gap: "var(--space-24)", padding: `var(--space-8) ${pad} var(--space-16)` }}>
        <div style={{ minHeight: 0, display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>{banner}{carBox}{chips}<K1Metrics sim={sim} cols={4} /></div>
        <div data-part="zones-col" style={{ minHeight: 0, overflow: "auto" }}>{detailsBody}</div>
        <div style={{ minHeight: 0, overflow: "auto", display: "flex", flexDirection: "column", gap: "var(--space-16)" }}>
          <K1Section title="Команды">
            <div style={{ display: "grid", gridTemplateColumns: "repeat(2, minmax(0, 1fr))", gap: "var(--space-8)" }}>{tiles}<K1MoreTile text="Все команды" onClick={() => setMore(true)} /></div>
          </K1Section>
          <K1Section title="Диагностика">{diagRows}</K1Section>
        </div>
      </div>
    );
  } else if (win === "medium") {
    body = (
      <React.Fragment>
        <div style={{ flex: 1, minHeight: 0, display: "grid", gridTemplateColumns: "minmax(0, 1fr) 360px", gap: "var(--space-24)", padding: `var(--space-8) ${pad} var(--space-12)` }}>
          <div style={{ minHeight: 0, display: "flex", flexDirection: "column", gap: "var(--space-12)" }}>{banner}{carBox}{chips}<K1Metrics sim={sim} min={120} /></div>
          <div data-part="zones-col" style={{ minHeight: 0, overflow: "auto" }}>{detailsBody}</div>
        </div>
        <div data-part="dock" style={{ display: "grid", gridTemplateColumns: "repeat(6, minmax(0, 1fr))", gap: "var(--space-8)", padding: `var(--space-12) ${pad} var(--space-16)`, borderTop: "1px solid var(--border-highlight)" }}>{tiles}<K1MoreTile text="Ещё" onClick={() => setMore(true)} /></div>
      </React.Fragment>
    );
  } else {
    body = (
      <React.Fragment>
        <div style={{ flex: 1, minHeight: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)", padding: `0 ${pad} var(--space-8)` }}>{banner}{carBox}{chips}<K1Metrics sim={sim} row min={160} /></div>
        <div data-part="dock" style={{ display: "grid", gridTemplateColumns: "repeat(3, minmax(0, 1fr))", gap: "var(--space-8)", padding: `var(--space-12) ${pad} var(--space-16)`, borderTop: "1px solid var(--border-highlight)" }}>{tiles}<K1MoreTile text="Ещё" onClick={() => setMore(true)} /></div>
      </React.Fragment>
    );
  }

  return (
    <div data-screen-label="Проверка состояния · К1" style={{ position: "relative", width: "100%", height: "100%", display: "flex", flexDirection: "column", background: "var(--background-page-primary)", color: "var(--foreground-on-dark-primary-default)", overflow: "hidden", fontFamily: "var(--font-sans)" }}>
      <CmpTopAppBar title="Проверка состояния" subtitle={`${device.name} · ID ${device.id}`} navigationIcon={<CmpIconButton icon="ArrowBack" contentDescription="Назад" onClick={() => window.psGo && window.psGo("check-state")} />} actions={pill} style={short ? { paddingRight: "var(--space-12)" } : null} />
      <I.HoldCtx.Provider value={1000}><I.MarkCtx.Provider value={true}><I.TempCtx.Provider value="num">
        {body}
        {zoneG && <K1ZoneSheet sim={sim} g0={zoneG} onClose={() => setZoneG(null)} />}
        {more && (
          <I.AllCommandsSheet title={wideCol ? "Все команды" : "Ещё"} onClose={() => setMore(false)}>
            <div data-part="more-sheet" style={{ display: "flex", flexDirection: "column", gap: "var(--space-20)" }}>
              {!wideCol && <K1Section title="Диагностика">{diagRows}</K1Section>}
              {!wideCol && win !== "medium" && <K1Section title="Состояние"><K1Row part="details" icon="List" title="Подробно" text="Зоны, двигатель, связь, доп. данные" onClick={() => closeMoreThen(() => setDetails(true))} /></K1Section>}
              <K1Section title="Команды"><I.CommandsPanel bare cols={win === "compact" ? 2 : 3} cmds={wideCol ? cmds : rest} cmdSt={cmdSt} onFire={fire} onDanger={onDanger} /></K1Section>
            </div>
          </I.AllCommandsSheet>
        )}
        {details && <I.AllCommandsSheet title="Подробно" onClose={() => setDetails(false)}>{detailsBody}</I.AllCommandsSheet>}
        {modeSheet && mo && <I.ModeSheet m={mo} busy={moBusy} canOff onOff={() => { setModeSheet(false); send({ k: mo.k }); }} onClose={() => setModeSheet(false)} />}
        {idleOpen && <I.IdleSheet d={d} st={cmdSt.idle} stale={stale} compactH={W.h < 640} onWrite={() => send({ k: "idle" })} onClose={() => setIdleOpen(false)} />}
        {danger && <I.DangerSheet k={danger} d={d} onCancel={() => setDanger(null)} onConfirm={() => { const k = danger; setDanger(null); send({ k }); }} />}
      </I.TempCtx.Provider></I.MarkCtx.Provider></I.HoldCtx.Provider>
      {diag && <I.DiagScreen k={diag} device={device} wide={win !== "compact"} onBack={() => setDiag(null)} onSend={(t) => sim.say(`Блок выполнил: ${t}`)} />}
      {I.isAlarm(d) && <span className="cs-anim" style={{ position: "absolute", inset: 0, zIndex: 7, border: "6px solid var(--error-default)", pointerEvents: "none", animation: "csBorder 1s ease-in-out infinite" }} />}
      {sim.snack && (
        <div style={{ position: "absolute", left: "var(--space-12)", right: "var(--space-12)", bottom: "var(--space-16)", zIndex: 10, display: "flex", justifyContent: "center" }}>
          <CmpSnackbar message={sim.snack.text} style={{ width: "100%", maxWidth: 560, borderRadius: "var(--r-snackbar-radius)" }} />
        </div>
      )}
    </div>
  );
}

// «Сейчас» — экран из приложения (CheckStateScreen, плашка режима как в коде) в том же окне и состоянии, для сравнения.
function K1Now({ sc, win, theme, font, scale = 1 }) {
  const W = K1_WINDOWS[win] || K1_WINDOWS.compact, S = K1_STATES[sc] || K1_STATES.normal;
  return (
    <figure style={{ margin: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
      <figcaption style={{ fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700 }}>Сейчас (в приложении)</figcaption>
      <div style={{ width: W.w * scale, height: W.h * scale, overflow: "hidden", borderRadius: "var(--r-card-large-radius)", border: "1px solid var(--border-highlight)" }}>
        <div data-theme={theme} style={{ width: W.w, height: W.h, transform: scale !== 1 ? `scale(${scale})` : null, transformOrigin: "top left", background: "var(--background)", color: "var(--on-background)", fontFamily: "var(--font-sans)", ...(font === "large" ? K1_LARGE : null) }}>
          <window.CheckStateScreen key={[sc, win].join()} mode="advanced" preset={S.preset} patch={S.patch} progV="now" />
        </div>
      </div>
    </figure>
  );
}

function K1Seg({ title, items, value, onChange }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: "var(--space-4)", padding: "var(--space-4)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <span style={{ padding: "0 var(--space-8)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, color: "var(--foreground-on-dark-secondary-default)" }}>{title}</span>
      {Object.entries(items).map(([k, l]) => (
        <button key={k} type="button" aria-pressed={value === k} onClick={() => onChange(k)} style={{ minHeight: "var(--touch-min)", padding: "0 var(--space-12)", border: 0, borderRadius: "var(--r-buttons-radius)", cursor: "pointer", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, background: value === k ? "var(--background-surface-primary)" : "transparent", color: value === k ? "var(--foreground-on-light-primary-default)" : "var(--foreground-on-dark-primary-default)" }}>{l}</button>
      ))}
    </div>
  );
}

function CheckStateK1Demo() {
  const [ok, err] = useK1Ready();
  const [sc, setSc] = React.useState(k1Q("state") || k1Q("scenario") || "normal");
  const [win, setWin] = React.useState(k1Q("window") || k1Q("win") || "compact");
  const [theme, setTheme] = React.useState(k1Q("theme") || "light");
  const [font, setFont] = React.useState(k1Q("font") || "normal");
  const [now, setNow] = React.useState(k1Q("now") === "1" ? "on" : "off");
  const bare = k1Q("bare") === "1" || k1Q("bare") === "true";
  const open = k1Q("open");
  const W = K1_WINDOWS[win] || K1_WINDOWS.compact;
  const screen = ok && (
    <div data-shot="screen" data-theme={theme} style={{ width: W.w, height: W.h, flex: "0 0 auto", overflow: "hidden", borderRadius: bare ? 0 : "var(--r-card-large-radius)", border: bare ? "none" : "1px solid var(--border-highlight)", background: "var(--background-page-primary)", ...(font === "large" ? K1_LARGE : null) }}>
      <K1Screen key={[sc, win, open].join()} sc={sc} win={win} open={open} />
    </div>
  );
  return (
    <div data-theme={theme} style={{ minHeight: "100vh", boxSizing: "border-box", display: "flex", flexDirection: "column", alignItems: "center", gap: "var(--space-16)", padding: bare ? 0 : "var(--space-24) var(--space-16)", background: "var(--background-surface-medium-highlight)", fontFamily: "var(--font-sans)", color: "var(--foreground-on-dark-primary-default)" }}>
      {!bare && (
        <React.Fragment>
          <div style={{ maxWidth: 1000, textAlign: "center", display: "flex", flexDirection: "column", gap: "var(--space-4)" }}>
            <CmpText variant="title2">К1 «Машина — это экран»</CmpText>
            <CmpText variant="paragraph2" color="var(--foreground-on-dark-secondary-default)">Концепт на выбор владельца, не утверждено. Касание машины или строки зоны — шит зон (в демо касание строки — действие в машине); «Ещё» — диагностика CAN и выходов, «Подробно», остальные команды.</CmpText>
          </div>
          <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-8)", justifyContent: "center", maxWidth: 1320 }}>
            <K1Seg title="Сравнить" items={{ off: "Только К1", on: "Сейчас + К1" }} value={now} onChange={setNow} />
            <K1Seg title="Состояние" items={Object.fromEntries(Object.entries(K1_STATES).map(([k, v]) => [k, v.label]))} value={sc} onChange={setSc} />
            <K1Seg title="Окно" items={Object.fromEntries(Object.entries(K1_WINDOWS).map(([k, v]) => [k, v.label]))} value={win} onChange={setWin} />
            <K1Seg title="Тема" items={{ light: "Светлая", dark: "Тёмная" }} value={theme} onChange={setTheme} />
            <K1Seg title="Шрифт" items={{ normal: "Обычный", large: "150 %" }} value={font} onChange={setFont} />
          </div>
        </React.Fragment>
      )}
      {err && <div role="alert">Не загрузился CheckState.jsx: {err}. Откройте через http-сервер от корня репозитория.</div>}
      {!bare && now === "on" && ok ? (
        <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-24)", justifyContent: "center", alignItems: "flex-start" }}>
          <K1Now sc={sc} win={win} theme={theme} font={font} />
          <figure style={{ margin: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)" }}>
            <figcaption style={{ fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700 }}>К1</figcaption>
            {screen}
          </figure>
        </div>
      ) : screen}
    </div>
  );
}

Object.assign(window, { CheckStateK1Demo });
