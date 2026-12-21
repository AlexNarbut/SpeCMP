// «Проверка состояния»: компактный режим программирования и вход в диагностику CAN / выходов — варианты на выбор
// владельца (бриф design/briefs/check-state-compact.md). Экран — CheckStateScreen из CheckState.jsx с пропсами
// progV / diagV; здесь — прототип (CscProtoDemo) и холст сравнения (CscStatesDemo).

const CSC_WINDOWS = {
  compact: { w: 412, h: 915, label: "Телефон 412×915" },
  landscape: { w: 915, h: 412, label: "Ландшафт 915×412" },
  medium: { w: 800, h: 1280, label: "Планшет 800×1280" },
  expanded: { w: 1280, h: 800, label: "Планшет 1280×800" },
};
const CSC_SCENARIOS = {
  normal: { label: "Норма", props: { mode: "advanced", preset: "S2" } },
  program: { label: "Программирование", props: { mode: "advanced", preset: "S6p" } },
  "program-exit": { label: "Выключаем", props: { mode: "advanced", preset: "S6p", progExit: true } },
  service: { label: "Режим ТО", props: { mode: "advanced", preset: "S6" } },
  "program-fast": { label: "Быстрый монтаж", props: { mode: "quick", preset: "F1", patch: (d) => { d.prog = true; d.event = "Режим программирования включён"; } } },
  "no-diag": { label: "Без диагностики", props: { mode: "advanced", preset: "S6p", diagOff: true } },
  offline: { label: "Нет данных", props: { mode: "advanced", preset: "S10", patch: (d) => { d.prog = true; } } },
};
const CSC_PROG = { now: "Сейчас", a: "P-a строка", b: "P-b пилюля" };
const CSC_DIAG = { d1: "D1 вкладки", d2: "D2 шапка", d3: "D3 низ", d4: "D4 кнопка", d5: "D5 панель" };
const CSC_LARGE = { "--t-paragraph1-size": "28px", "--t-paragraph1-line": "36px", "--t-paragraph2-size": "24px", "--t-paragraph2-line": "31px", "--t-paragraph3-size": "21px", "--t-paragraph3-line": "27px", "--t-mono0-size": "36px", "--t-mono0-line": "40px", "--t-headline1-size": "36px", "--t-headline1-line": "40px", "--t-headline2-size": "28px", "--t-headline2-line": "32px", "--t-headline3-size": "24px", "--t-headline3-line": "28px", "--t-additional0-size": "21px", "--t-additional0-line": "25px", "--t-additional1-size": "18px", "--t-additional1-line": "22px" };

// CheckState.jsx — обычный скрипт с глобалами на window; x-import исполняет только этот файл, поэтому подключаем сами.
const cscReady = window.CheckStateScreen ? Promise.resolve() : fetch("./CheckState.jsx").then((r) => r.text()).then((src) => {
  new Function("React", window.Babel.transform(src, { presets: ["react"] }).code)(React);
});
function useCscReady() {
  const [ok, setOk] = React.useState(!!window.CheckStateScreen);
  const [err, setErr] = React.useState(null);
  React.useEffect(() => { cscReady.then(() => setOk(true)).catch((e) => setErr(String(e))); }, []);
  return [ok, err];
}
const cscQ = (k) => new URLSearchParams(location.search).get(k);

function CscScreen({ sc = "program", prog = "a", diag = "d1", win = "compact", theme = "light", font = "normal", open = null, scale = 1, label }) {
  const W = CSC_WINDOWS[win] || CSC_WINDOWS.compact;
  const S = CSC_SCENARIOS[sc] || CSC_SCENARIOS.program;
  const inner = (
    <div data-theme={theme} style={{ width: W.w, height: W.h, background: "var(--background)", color: "var(--on-background)", fontFamily: "var(--font-sans)", ...(font === "large" ? CSC_LARGE : null), ...(scale !== 1 ? { transform: `scale(${scale})`, transformOrigin: "top left" } : null) }}>
      <window.CheckStateScreen key={[sc, prog, diag, win, open].join()} {...S.props} progV={prog} diagV={diag} open={open} onBack={() => window.psGo && window.psGo("check-state")} />
    </div>
  );
  if (scale === 1) return inner;
  return (
    <div aria-label={label} style={{ width: Math.round(W.w * scale), height: Math.round(W.h * scale), overflow: "hidden", borderRadius: "var(--r-card-medium-radius)", border: "1px solid var(--border-highlight)", flex: "0 0 auto" }}>{inner}</div>
  );
}

function CscSeg({ title, items, value, onChange }) {
  return (
    <div style={{ display: "flex", alignItems: "center", gap: "var(--space-4)", padding: "var(--space-4)", borderRadius: "var(--r-card-small-radius)", background: "var(--background-surface-card)", border: "1px solid var(--border-highlight)" }}>
      <span style={{ padding: "0 var(--space-8)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, color: "var(--foreground-on-dark-secondary-default)" }}>{title}</span>
      {Object.entries(items).map(([k, l]) => (
        <button key={k} type="button" aria-pressed={value === k} onClick={() => onChange(k)} style={{ minHeight: "var(--touch-min)", padding: "0 var(--space-12)", border: 0, borderRadius: "var(--r-buttons-radius)", cursor: "pointer", fontFamily: "var(--font-sans)", fontSize: "var(--t-paragraph3-size)", fontWeight: 700, background: value === k ? "var(--background-surface-primary)" : "transparent", color: value === k ? "var(--foreground-on-light-primary-default)" : "var(--foreground-on-dark-primary-default)" }}>{l}</button>
      ))}
    </div>
  );
}

function CscProtoDemo() {
  const [ok, err] = useCscReady();
  const [sc, setSc] = React.useState(cscQ("state") || cscQ("scenario") || "program");
  const [prog, setProg] = React.useState(cscQ("prog") || "a");
  const [diag, setDiag] = React.useState(cscQ("diag") || "d4");
  const [win, setWin] = React.useState(cscQ("window") || cscQ("win") || "compact");
  const [theme, setTheme] = React.useState(cscQ("theme") || "light");
  const [font, setFont] = React.useState(cscQ("font") || "normal");
  const bare = cscQ("bare") === "1" || cscQ("bare") === "true";
  const open = cscQ("open");
  const note = diag === "d5" && (win === "compact" || win === "landscape") ? "D5 — только для окон от 600: на телефоне и в ландшафте вместо неё D4 (кнопка «Диагностика»)."
    : (diag === "d1" || diag === "d3") && win === "landscape" ? "Низкое окно без вкладок: D1 и D3 здесь показаны как D4." : null;
  return (
    <div data-theme={theme} style={{ minHeight: "100vh", boxSizing: "border-box", display: "flex", flexDirection: "column", alignItems: "center", gap: "var(--space-16)", padding: bare ? 0 : "var(--space-24) var(--space-16)", background: "var(--background-surface-medium-highlight)", fontFamily: "var(--font-sans)", color: "var(--foreground-on-dark-primary-default)" }}>
      {!bare && (
        <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-8)", justifyContent: "center", maxWidth: 1320 }}>
          <CscSeg title="Режим" items={CSC_PROG} value={prog} onChange={setProg} />
          <CscSeg title="Диагностика" items={CSC_DIAG} value={diag} onChange={setDiag} />
          <CscSeg title="Состояние" items={Object.fromEntries(Object.entries(CSC_SCENARIOS).map(([k, v]) => [k, v.label]))} value={sc} onChange={setSc} />
          <CscSeg title="Окно" items={Object.fromEntries(Object.entries(CSC_WINDOWS).map(([k, v]) => [k, v.label]))} value={win} onChange={setWin} />
          <CscSeg title="Тема" items={{ light: "Светлая", dark: "Тёмная" }} value={theme} onChange={setTheme} />
          <CscSeg title="Шрифт" items={{ normal: "Обычный", large: "150 %" }} value={font} onChange={setFont} />
          <a href="CheckStateCompactStates.dc.html" style={{ alignSelf: "center", padding: "0 var(--space-8)", fontSize: "var(--t-paragraph2-size)", fontWeight: 700, color: "var(--foreground-on-dark-primary-default)" }}>Все варианты рядом →</a>
        </div>
      )}
      {!bare && note && <div role="note" style={{ maxWidth: 720, padding: "var(--space-12) var(--space-16)", borderRadius: "var(--r-card-small-radius)", background: "var(--info-highlight)", fontSize: "var(--t-paragraph2-size)", fontWeight: 500 }}>{note}</div>}
      {err && <div role="alert">Не загрузился CheckState.jsx: {err}. Откройте через http-сервер от корня репозитория.</div>}
      {ok && <div style={{ borderRadius: bare ? 0 : "var(--r-card-large-radius)", overflow: "hidden", border: bare ? "none" : "1px solid var(--border-highlight)" }}><CscScreen sc={sc} prog={prog} diag={diag} win={win} theme={theme} font={font} open={open} /></div>}
    </div>
  );
}

const CSC_PROS = {
  now: ["Знакомо, заметно издалека.", "~150 dp: вкладки и пульт уходят ниже, статус охраны не виден."],
  a: ["56 dp вместо ~150; режим и «Выключить» в одной строке над вкладками — видно на любой вкладке.", "Карточки «Снято с охраны · на связи» нет, пока режим включён (как и сейчас); кнопка S в строке ниже плиток пульта."],
  b: ["Плашки нет совсем, карточка охраны на месте; «Выкл. прогр.» — плиткой среди команд.", "Пилюля теснит заголовок в шапке; «охрана не работает» — только в шите по пилюле; плитка сдвигает остальные команды."],
  d1: ["CAN и выходы в одно касание, не уходя с экрана.", "Четыре вкладки на 412 — прокрутка вкладок; команды CAN не видны вместе с машиной."],
  d2: ["Ноль места, доступно с любой вкладки.", "Иконки без подписей; с пилюлей P-b шапка переполнена; переход на отдельный экран."],
  d3: ["Крупные цели под большим пальцем, четыре раздела равноправны.", "Нижняя панель 80 dp отнимает высоту у пульта; CmpNavigationBar в приложении сейчас нигде нет."],
  d4: ["Один вход рядом с «Все команды», шапку и вкладки не трогает.", "Два касания (кнопка → шит → раздел); плитка удлиняет колонку пульта."],
  d5: ["На планшете CAN и выходы рядом с машиной — реакцию видно сразу.", "Только от 600: на телефоне и в ландшафте — D4."],
};
function CscCell({ title, pros, children }) {
  return (
    <figure style={{ margin: 0, display: "flex", flexDirection: "column", gap: "var(--space-8)", width: "min-content" }}>
      <figcaption style={{ fontSize: "var(--t-headline3-size)", lineHeight: "var(--t-headline3-line)", fontWeight: 700 }}>{title}</figcaption>
      {children}
      {pros && (
        <div style={{ display: "flex", flexDirection: "column", gap: "var(--space-4)", fontSize: "var(--t-paragraph3-size)", lineHeight: "var(--t-paragraph3-line)", fontWeight: 500 }}>
          <span><b>Получаем:</b> {pros[0]}</span>
          <span style={{ color: "var(--foreground-on-dark-secondary-default)" }}><b>Платим:</b> {pros[1]}</span>
        </div>
      )}
    </figure>
  );
}
function CscSection({ title, lead, children }) {
  return (
    <section style={{ display: "flex", flexDirection: "column", gap: "var(--space-16)" }}>
      <div>
        <h2 style={{ margin: 0, fontSize: "var(--t-title2-size)", lineHeight: "var(--t-title2-line)" }}>{title}</h2>
        {lead && <p style={{ margin: "var(--space-8) 0 0", maxWidth: 960, fontSize: "var(--t-paragraph2-size)", lineHeight: "var(--t-paragraph2-line)", fontWeight: 500, color: "var(--foreground-on-dark-secondary-default)" }}>{lead}</p>}
      </div>
      <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-24)", alignItems: "flex-start" }}>{children}</div>
    </section>
  );
}
function CscStatesDemo() {
  const [ok, err] = useCscReady();
  const P = 0.62, T = 0.42, L = 0.6;
  return (
    <div data-theme="light" style={{ minHeight: "100vh", boxSizing: "border-box", padding: "var(--space-32) var(--space-32) var(--space-56)", display: "flex", flexDirection: "column", gap: "var(--space-56)", background: "var(--background-surface-medium-highlight)", color: "var(--foreground-on-dark-primary-default)", fontFamily: "var(--font-sans)" }}>
      <header>
        <h1 style={{ margin: 0, fontSize: "var(--t-title1-size)", lineHeight: "var(--t-title1-line)" }}>Проверка состояния: режим программирования и вход в диагностику</h1>
        <p style={{ margin: "var(--space-8) 0 0", maxWidth: 960, fontSize: "var(--t-paragraph2-size)", lineHeight: "var(--t-paragraph2-line)", fontWeight: 500 }}>Варианты на выбор владельца, не утверждено. Экраны живые (блок присылает данные раз в 3 с). Прототип с переключателями — <a href="CheckStateCompact.dc.html" style={{ color: "var(--foreground-on-dark-primary-default)" }}>CheckStateCompact.dc.html</a>.</p>
      </header>
      {err && <div role="alert">Не загрузился CheckState.jsx: {err}</div>}
      {ok && (
        <React.Fragment>
          {["light", "dark"].map((th) => (
            <CscSection key={th} title={`1. Режим программирования · телефон · ${th === "light" ? "светлая" : "тёмная"}`} lead={th === "light" ? "Сейчас — плашка ~150 dp вместо карточки статуса. P-a сжимает её в строку 56 dp, P-b убирает в пилюлю шапки и плитку пульта." : null}>
              {["now", "a", "b"].map((p) => (
                <CscCell key={p} title={CSC_PROG[p]} pros={th === "light" ? CSC_PROS[p] : null}>
                  <div data-theme={th} style={{ display: "contents" }}><CscScreen sc="program" prog={p} diag="none" theme={th} scale={P} label={`${CSC_PROG[p]}, ${th}`} /></div>
                </CscCell>
              ))}
              {th === "light" && <CscCell title="P-b · шит по пилюле"><CscScreen sc="program" prog="b" diag="none" open="mode-sheet" scale={P} /></CscCell>}
            </CscSection>
          ))}
          <CscSection title="2. Состояния режима · телефон" lead="Выключение (спиннер, блок перезагружается), режим ТО (тон info), быстрый монтаж (выход сам — без «Выключить»), нет данных от блока.">
            {["a", "b"].map((p) => ["program-exit", "service", "program-fast", "offline"].map((sc) => (
              <CscCell key={p + sc} title={`${p === "a" ? "P-a" : "P-b"} · ${CSC_SCENARIOS[sc].label}`}><CscScreen sc={sc} prog={p} diag="none" scale={0.5} /></CscCell>
            )))}
          </CscSection>
          <CscSection title="3. Вход в диагностику CAN и выходов · телефон" lead="Сверху — вход на экране (режим P-a), снизу — что открывается. D5 на телефоне невозможна — показана как D4.">
            {Object.keys(CSC_DIAG).map((dk) => (
              <CscCell key={dk} title={CSC_DIAG[dk] + (dk === "d5" ? " → на телефоне D4" : "")} pros={CSC_PROS[dk]}><CscScreen sc="program" prog="a" diag={dk} scale={0.5} /></CscCell>
            ))}
          </CscSection>
          <CscSection title="3a. Что открывается · телефон">
            <CscCell title="D1 · вкладка CAN"><CscScreen sc="program" prog="a" diag="d1" open="tab-can" scale={0.5} /></CscCell>
            <CscCell title="D2 · экран «Диагностика CAN»"><CscScreen sc="program" prog="a" diag="d2" open="diag-can" scale={0.5} /></CscCell>
            <CscCell title="D3 · раздел «Выходы»"><CscScreen sc="program" prog="a" diag="d3" open="tab-outputs" scale={0.5} /></CscCell>
            <CscCell title="D4 · шит «Диагностика»"><CscScreen sc="program" prog="a" diag="d4" open="diag-sheet" scale={0.5} /></CscCell>
            <CscCell title="P-b + D2 · шапка"><CscScreen sc="program" prog="b" diag="d2" scale={0.5} /></CscCell>
          </CscSection>
          {[["medium", "две панели"], ["expanded", "три колонки"]].map(([w, n]) => (
            <CscSection key={w} title={`4. Вход в диагностику · ${CSC_WINDOWS[w].label} (${n})`} lead={w === "medium" ? "Две панели: D1 и D5 совпадают — CAN и выходы вкладками правой панели рядом с машиной." : "Три колонки: D1 — вкладками средней колонки (вместо «Подробно»), D5 — вкладками колонки команд."}>
              {Object.keys(CSC_DIAG).map((dk) => (
                <CscCell key={dk} title={CSC_DIAG[dk]}><CscScreen sc="program" prog="a" diag={dk} win={w} open={dk === "d1" || dk === "d5" ? "tab-can" : dk === "d3" ? "nav-can" : dk === "d4" ? "diag-sheet" : null} scale={T} /></CscCell>
              ))}
            </CscSection>
          ))}
          <CscSection title="5. Низкое окно · телефон-ландшафт 915×412" lead="Вкладок нет: D1, D3, D5 — как D4; D2 — иконки в шапке рядом со статусом.">
            {["a", "b"].map((p) => ["d2", "d4"].map((dk) => (
              <CscCell key={p + dk} title={`${p === "a" ? "P-a" : "P-b"} · ${CSC_DIAG[dk]}`}><CscScreen sc="program" prog={p} diag={dk} win="landscape" scale={L} /></CscCell>
            )))}
          </CscSection>
        </React.Fragment>
      )}
    </div>
  );
}

Object.assign(window, { CscProtoDemo, CscStatesDemo });
