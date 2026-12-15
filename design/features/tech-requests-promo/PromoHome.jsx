// PromoHome — главный экран для песочницы «Заявки на техпомощь».
// Как сейчас — HomeScreens.HomeScreen без изменений. Решение (v=B) собрано из тех же блоков
// (HomeTopBar, MainActionCard, ToolCard, useHomeMode); переопределена только раскладка контента,
// потому что HomeContent берёт список инструментов из своего модуля:
// плитки заявок в сетке нет, в конце инструментов — строка «Нужна помощь с настройкой?».

const PH_HS = window.HomeScreens;

const PH_REQ = PH_HS.TOOLS.find((t) => t.key === "requests");
const PH_REST = PH_HS.TOOLS.filter((t) => t.key !== "requests");
const PH_REQ_ROW = { ...PH_REQ, title: "Нужна помощь с настройкой?", desc: "Оставьте заявку на техпомощь — специалист перезвонит" };

function phGrid(mode) {
  const compact = mode === "compact";
  return {
    compact,
    mainCols: compact ? 1 : 2,
    toolCols: mode === "large" ? 4 : mode === "expanded" ? 3 : mode === "medium" ? 2 : 1,
    pad: compact ? 16 : mode === "medium" ? 24 : 32,
    maxW: mode === "large" || mode === "expanded" ? 1040 : "none",
    toolLayout: compact ? "row" : "grid",
  };
}

function PhContent({ mode }) {
  const g = phGrid(mode);
  const { MainActionCard, ToolCard, MAIN_ACTIONS } = PH_HS;
  return (
    <div style={{ flex: 1, minHeight: 0, overflow: "auto" }}>
      <div style={{ maxWidth: g.maxW, margin: "0 auto", padding: `${g.pad}px ${g.pad}px ${g.pad + 8}px`, display: "flex", flexDirection: "column", gap: g.compact ? 16 : 24, boxSizing: "border-box" }}>
        <div style={{ display: "grid", gridTemplateColumns: `repeat(${g.mainCols}, 1fr)`, gap: g.compact ? 12 : 16 }}>
          {MAIN_ACTIONS.map((item) => <MainActionCard key={item.key} item={item} onClick={() => {}} />)}
        </div>
        <div style={{ display: "grid", gridTemplateColumns: `repeat(${g.toolCols}, 1fr)`, gap: 12 }}>
          {PH_REST.map((item) => <ToolCard key={item.key} item={item} layout={g.toolLayout} onClick={() => {}} />)}
          <div style={{ gridColumn: "1 / -1", marginTop: 12 }}>
            <ToolCard item={PH_REQ_ROW} layout="row" onClick={() => {}} />
          </div>
        </div>
      </div>
    </div>
  );
}

function PhScreen() {
  const [rootRef, mode] = PH_HS.useHomeMode();
  return (
    <div ref={rootRef} style={{ position: "relative", height: "100%", width: "100%", display: "flex", flexDirection: "column", overflow: "hidden", background: "var(--background)", color: "var(--on-background)" }}>
      <style>{".ps-focusable:focus-visible { outline: 2px solid var(--primary); outline-offset: 2px; }"}</style>
      <PH_HS.HomeTopBar compactStatus={mode === "compact"} onMenu={() => {}} />
      <PhContent mode={mode} />
    </div>
  );
}

window.PromoRender = ({ v, dark }) =>
  v === "base"
    ? <PH_HS.HomeScreen dark={dark} onNav={() => {}} />
    : <PhScreen />;
