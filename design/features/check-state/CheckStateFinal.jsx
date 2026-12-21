// «Проверка состояния» — финальный макет по решениям владельца 2026-12-21 (README → «Решение 2026-12-21»).
// Экран — CheckStateScreen из CheckState.jsx: progV="sheet" (плашки нет, команда в режиме программирования → шит),
// diagV="tabs" (вкладки «Диагностика CAN» и «Диагностика выходов» в расширенном монтаже), tabMin — адаптивный CmpTabRow.
// Содержимое вкладок диагностики — встроенная панель по design/features/diagnostics (без своей шапки).

const { CmpText: FText, CmpIcon: FIcon, CmpButton: FButton, CmpCircularProgressIndicator: FSpin } = window.PandoraSpecDesignSystem_b8d6e1;

const CSF_WINDOWS = {
  compact: { w: 412, h: 915, label: "Телефон 412×915" },
  landscape: { w: 915, h: 412, label: "Ландшафт 915×412" },
  medium: { w: 800, h: 1280, label: "Планшет 800×1280" },
  expanded: { w: 1280, h: 800, label: "Планшет 1280×800" },
};
const CSF_STATES = {
  normal: { label: "Норма", adv: { preset: "S2" }, fast: { preset: "F1" } },
  program: { label: "Программирование", adv: { preset: "S6p" }, fast: { preset: "FP" } },
  "program-sheet": { label: "Шит «в режиме»", adv: { preset: "S6p", open: "prog-sheet" }, fast: { preset: "FP" } },
  "program-exit": { label: "Перезагрузка", adv: { preset: "S6p", open: "prog-sheet", progExit: true }, fast: { preset: "FP" } },
  alarm: { label: "Тревога", adv: { preset: "S5" }, fast: { preset: "F1", patch: (d) => { d.guard = "armed"; d.z.trunk = "alarm"; d.event = "Тревога: багажник"; } } },
  stale: { label: "Нет данных 27 с", adv: { preset: "S10l" }, fast: { preset: "S10l" } },
  "stale-sheet": { label: "Шит «нет данных»", adv: { preset: "S10l", open: "stale-sheet" }, fast: { preset: "S10l", open: "stale-sheet" } },
  "no-diag": { label: "Без диагностики", adv: { preset: "S2", diagOff: true }, fast: { preset: "F1" } },
  service: { label: "Режим ТО", adv: { preset: "S6" }, fast: { preset: "F1" } },
  offline: { label: "Нет связи", adv: { preset: "S15" }, fast: { preset: "S15" } },
};
const CSF_TABS = { pult: "Пульт", details: "Подробно", can: "CAN команды", outputs: "Выходы" };
const CSF_LARGE = { "--t-paragraph1-size": "28px", "--t-paragraph1-line": "36px", "--t-paragraph2-size": "24px", "--t-paragraph2-line": "31px", "--t-paragraph3-size": "21px", "--t-paragraph3-line": "27px", "--t-mono0-size": "36px", "--t-mono0-line": "40px", "--t-headline1-size": "36px", "--t-headline1-line": "40px", "--t-headline2-size": "28px", "--t-headline2-line": "32px", "--t-headline3-size": "24px", "--t-headline3-line": "28px", "--t-additional0-size": "21px", "--t-additional0-line": "25px", "--t-additional1-size": "18px", "--t-additional1-line": "22px" };
// Минимальная ширина вкладки (решение владельца 2026-12-21). Токена нет — нужен `--w-tab-min` = 88 (README).
const CSF_TAB_MIN = 88;

const csfReady = window.CheckStateScreen ? Promise.resolve() : fetch("./CheckState.jsx").then((r) => r.text()).then((src) => {
  new Function("React", window.Babel.transform(src, { presets: ["react"] }).code)(React);
});
const csfQ = (k) => new URLSearchParams(location.search).get(k);

// ── Встроенная диагностика: сам макет design/features/diagnostics (Diagnostics.dc.html?embed=1 — без шапки и демо-панели),
// а не копия: те же команды, удержание стёкол, время импульса, провод и Pin. Тема и крупный шрифт передаются внутрь.
const CSF_DIAG_TITLE = { can: "Диагностика CAN", outputs: "Диагностика выходов" };
// Кнопки, которые не команды блоку: время импульса, пресеты, «Без ограничения».
const csfNotCmd = (b) => b.hasAttribute("aria-pressed") || b.getAttribute("role") === "switch" || /^(Меньше|Больше|Ввести)/.test(b.getAttribute("aria-label") || "");
function CsfDiagFrame({ k, bleed = 0, wide, locked, onLocked }) {
  const ref = React.useRef(null), frameRef = React.useRef(null);
  const [h, setH] = React.useState(600);
  const [src, setSrc] = React.useState(null);
  const lockRef = React.useRef({ locked, onLocked }); lockRef.current = { locked, onLocked };
  React.useEffect(() => {
    const host = ref.current; if (!host) return;
    const th = (host.closest("[data-theme]") || document.documentElement).getAttribute("data-theme") || "light";
    setSrc(`../diagnostics/Diagnostics.dc.html?embed=1&screen=${k}&frame=${wide ? "medium" : "compact"}&theme=${th}`);
  }, [k, wide]);
  const onLoad = () => {
    const f = frameRef.current, doc = f && f.contentDocument; if (!doc) return;
    const cs = getComputedStyle(ref.current);
    Object.keys(CSF_LARGE).forEach((v) => { const x = cs.getPropertyValue(v).trim(); if (x) doc.documentElement.style.setProperty(v, x); });
    doc.documentElement.style.background = "transparent"; doc.body.style.background = "transparent";
    const guard = (e) => {
      const b = e.target.closest && e.target.closest("button");
      if (!b || !lockRef.current.locked || csfNotCmd(b)) return;
      e.stopPropagation(); e.preventDefault();
      if (e.type === "click") lockRef.current.onLocked();
    };
    ["pointerdown", "mousedown", "touchstart", "click"].forEach((t) => doc.addEventListener(t, guard, true));
    const fit = () => setH(Math.max(200, doc.body.scrollHeight));
    const ro = new ResizeObserver(fit); ro.observe(doc.body); fit();
  };
  return (
    <div ref={ref} data-part={`diag-${k}`} style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)", margin: `0 -${bleed}px` }}>
      <div style={{ padding: "0 var(--space-16)" }}><FText variant="headline1">{CSF_DIAG_TITLE[k]}</FText></div>
      {src && <iframe ref={frameRef} title={CSF_DIAG_TITLE[k]} src={src} onLoad={onLoad} style={{ width: "100%", height: h, border: 0, display: "block", background: "transparent" }} />}
    </div>
  );
}
// Команды CAN и выходов в режиме программирования выполняются, как в расширенном монтаже (решение владельца 2026-12-21);
// locked / onLocked оставлены на случай пересмотра.
const csfDiagPanel = (k, { bleed, cols }) => <CsfDiagFrame k={k} bleed={bleed} wide={cols > 1} />;

function CsfScreen({ state = "normal", tab = "pult", mount = "advanced", win = "compact", theme = "light", font = "normal" }) {
  const W = CSF_WINDOWS[win] || CSF_WINDOWS.compact;
  const S = CSF_STATES[state] || CSF_STATES.normal;
  const fast = mount === "fast";
  const P = fast ? S.fast : S.adv;
  const t = fast && (tab === "can" || tab === "outputs") ? "pult" : tab;
  return (
    <div data-theme={theme} style={{ width: W.w, height: W.h, background: "var(--background)", color: "var(--on-background)", fontFamily: "var(--font-sans)", ...(font === "large" ? CSF_LARGE : null) }}>
      <window.CheckStateScreen key={[state, t, mount, win, theme].join()} mode={fast ? "quick" : "advanced"} {...P} initTab={t === "pult" && fast ? null : t} progV="sheet" diagV="tabs" tabMin={CSF_TAB_MIN} diagPanel={csfDiagPanel} onBack={() => window.psGo && window.psGo("check-state")} />
    </div>
  );
}

function CsfSeg({ title, items, value, onChange }) {
  return (
    <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", gap: "var(--space-4)", padding: "var(--space-4)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <span style={{ padding: "0 var(--space-8)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, color: "var(--foreground-on-dark-secondary-default)" }}>{title}</span>
      {Object.entries(items).map(([k, l]) => (
        <button key={k} type="button" aria-pressed={value === k} onClick={() => onChange(k)} style={{ minHeight: "var(--touch-min)", padding: "0 var(--space-12)", border: 0, borderRadius: "var(--r-buttons-radius)", cursor: "pointer", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, background: value === k ? "var(--background-surface-primary)" : "transparent", color: value === k ? "var(--foreground-on-light-primary-default)" : "var(--foreground-on-dark-primary-default)" }}>{l}</button>
      ))}
    </div>
  );
}

function CsfProtoDemo(props) {
  const [ok, setOk] = React.useState(!!window.CheckStateScreen);
  const [err, setErr] = React.useState(null);
  React.useEffect(() => { csfReady.then(() => setOk(true)).catch((e) => setErr(String(e))); }, []);
  const pick = (k, alt, d) => csfQ(k) || (alt && csfQ(alt)) || props[k] || d;
  const [state, setState] = React.useState(pick("state", "scenario", "normal"));
  const [tab, setTab] = React.useState(pick("tab", null, "pult"));
  const [mount, setMount] = React.useState(pick("mount", null, "advanced"));
  const [win, setWin] = React.useState(csfQ("window") || csfQ("win") || props.window || props.win || "compact");
  const [theme, setTheme] = React.useState(pick("theme", null, "light"));
  const [font, setFont] = React.useState(pick("font", null, "normal"));
  const bare = csfQ("bare") === "1" || csfQ("bare") === "true" || props.bare === true;
  return (
    <div data-theme={theme} style={{ minHeight: "100vh", boxSizing: "border-box", display: "flex", flexDirection: "column", alignItems: "center", gap: "var(--space-16)", padding: bare ? 0 : "var(--space-24) var(--space-16)", background: "var(--background-surface-medium-highlight)", fontFamily: "var(--font-sans)", color: "var(--foreground-on-dark-primary-default)" }}>
      {!bare && (
        <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-8)", justifyContent: "center", maxWidth: 1320 }}>
          <CsfSeg title="Состояние" items={Object.fromEntries(Object.entries(CSF_STATES).map(([k, v]) => [k, v.label]))} value={state} onChange={setState} />
          <CsfSeg title="Вкладка" items={CSF_TABS} value={tab} onChange={setTab} />
          <CsfSeg title="Монтаж" items={{ advanced: "Расширенный", fast: "Быстрый" }} value={mount} onChange={setMount} />
          <CsfSeg title="Окно" items={Object.fromEntries(Object.entries(CSF_WINDOWS).map(([k, v]) => [k, v.label]))} value={win} onChange={setWin} />
          <CsfSeg title="Тема" items={{ light: "Светлая", dark: "Тёмная" }} value={theme} onChange={setTheme} />
          <CsfSeg title="Шрифт" items={{ normal: "Обычный", large: "150 %" }} value={font} onChange={setFont} />
        </div>
      )}
      {!bare && (state === "program" || state === "normal") && mount === "advanced" && <div role="note" style={{ maxWidth: 720, padding: "var(--space-12) var(--space-16)", borderRadius: "var(--r-card-small-radius)", background: "var(--info-highlight)", fontSize: "var(--t-paragraph2-size)", fontWeight: 500 }}>{state === "program" ? "Нажмите любую команду пульта — откроется шит «Блок в режиме программирования». Выйти из режима — там же или командой в «Все команды»." : "Вкладки диагностики — только в расширенном монтаже; в быстром монтаже их нет."}</div>}
      {err && <div role="alert">Не загрузился CheckState.jsx: {err}. Откройте через http-сервер от корня репозитория.</div>}
      {ok && <div style={{ borderRadius: bare ? 0 : "var(--r-card-large-radius)", overflow: "hidden", border: bare ? "none" : "1px solid var(--border-highlight)" }}><CsfScreen state={state} tab={tab} mount={mount} win={win} theme={theme} font={font} /></div>}
    </div>
  );
}

Object.assign(window, { CsfProtoDemo });
