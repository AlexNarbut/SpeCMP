// Холст «сейчас / предложение» для ограничения ширины плиток команд в раскладке «две панели».
// Предложение: правая панель не шире двух плиток по tileMax, остаток ширины — левой панели («живое»: статус, машина).

function scGeom(w, h, hinge, tileMax, cmdMax, quick) {
  const L = layoutV2(w, h);
  if (L === "desk") {
    const l0 = w >= 1240 ? 340 : 300, r0 = w >= 1240 ? 400 : 340;
    const rightW = cmdMax && !quick ? Math.min(r0, cmdMax) : r0;
    const leftW = l0 + (r0 - rightW);
    const car = rightW === r0 ? 170 : Math.round(Math.max(170, Math.min(leftW * 0.6, (h - 380) * 0.522)));
    return { L, leftW, rightW, cols: 1, tile: rightW - 24, car };
  }
  if (L !== "split") return { L };
  const half = w / 2;
  const cap = tileMax && hinge !== "v";
  const rightW = cap ? Math.min(w - half, 2 * tileMax + 8 + 32) : w - half;
  const leftW = w - rightW;
  const cols = cap ? (rightW - 32 >= 2 * 140 + 8 ? 2 : 1) : half >= 400 ? 2 : 1;
  const tile = Math.round((rightW - 32 - 8 * (cols - 1)) / cols);
  const old = Math.min(200, half * 0.46);
  const car = Math.round(cap ? Math.max(old, Math.min(320, leftW * 0.6, (h - 420) * 0.522)) : old);
  return { L, leftW: Math.round(leftW), rightW: Math.round(rightW), cols, tile, car };
}

const SC_LAYOUT = { split: "две панели", desk: "три колонки", low: "низкое окно", compact: "вкладки" };

function scLine(g) {
  if (g.L === "desk") return `Три колонки: слева ${g.leftW} dp, машина ${g.car} dp · команды справа ${g.rightW} dp, плитка ${g.tile} dp`;
  if (g.L !== "split") return `Раскладка «${SC_LAYOUT[g.L]}» — изменение её не касается.`;
  return `Слева ${g.leftW} dp, машина ${g.car} dp · справа ${g.rightW} dp, ${g.cols} ${g.cols === 1 ? "колонка" : "колонки"} по ${g.tile} dp`;
}

function ScFrame({ dev, mode, dark, k, tileMax, cmdMax }) {
  const s = dev.s;
  return (
    <div className="dev" style={{ width: dev.w * s, height: dev.h * s, boxSizing: "content-box" }}>
      <div className="scr" style={{ width: dev.w * s, height: dev.h * s }}>
        <div data-theme={dark ? "dark" : undefined} style={{ width: dev.w, height: dev.h, transform: `scale(${s})`, transformOrigin: "top left", background: "var(--background)" }}>
          <window.CheckStateScreen key={k + dev.id + mode + (tileMax || 0) + "-" + (cmdMax || 0)} mode={mode} layoutV="v2" tileMax={tileMax} cmdMax={cmdMax} hingeAt={dev.hinge === "v" ? dev.w / 2 : undefined} onBack={() => {}} />
        </div>
      </div>
      {dev.hinge === "v" && <div className="hinge v" style={{ left: 10 + (dev.w * s) / 2 }} />}
      {dev.hinge === "h" && <div className="hinge h" style={{ top: 10 + (dev.h * s) / 2 }} />}
    </div>
  );
}

function ScBlock({ dev, mode, show, dark, k, tileMax, cmdMax }) {
  const quick = mode === "quick";
  const now = scGeom(dev.w, dev.h, dev.hinge, undefined, undefined, quick);
  const next = scGeom(dev.w, dev.h, dev.hinge, tileMax, cmdMax, quick);
  const same = (now.L !== "split" && now.L !== "desk") || (now.leftW === next.leftW && now.cols === next.cols);
  const label = mode === "quick" ? "Быстрый монтаж" : "Расширенный монтаж";
  return (
    <section>
      <h2>{dev.label}</h2>
      <div className="notes">
        <div className="note bad"><b>Сейчас</b>{scLine(now)}{dev.note ? <div style={{ marginTop: 6 }}>{dev.note}</div> : null}</div>
        <div className="note good"><b>Предложение</b>{same ? "Без изменений." : scLine(next)}</div>
      </div>
      <div className="row">
        {(show !== "new" || same) && <figure><figcaption><span className="tag now">{same ? "Сейчас = предложение" : "Сейчас"}</span>{label}</figcaption><ScFrame dev={dev} mode={mode} dark={dark} k={k} /></figure>}
        {show !== "now" && !same && <figure><figcaption><span className="tag new">Предложение</span>{label} · {next.L === "desk" ? `команды ≤ ${cmdMax} dp` : `плитка ≤ ${tileMax} dp`}</figcaption><ScFrame dev={dev} mode={mode} dark={dark} k={k} tileMax={tileMax} cmdMax={cmdMax} /></figure>}
      </div>
    </section>
  );
}

function ScSeg({ items, value, onChange }) {
  return <div className="seg">{items.map(([key, l]) => <button key={key} className={value === key ? "on" : ""} onClick={() => onChange(key)}>{l}</button>)}</div>;
}

function SplitCapCanvas({ title, lead, devices }) {
  const q = new URLSearchParams(location.search);
  const [mode, setMode] = React.useState(q.get("mode") || "advanced");
  const [show, setShow] = React.useState("both");
  const [dark, setDark] = React.useState(q.get("theme") === "dark");
  const [tileMax, setTileMax] = React.useState(Number(q.get("tile")) || 160);
  const [cmdMax, setCmdMax] = React.useState(Number(q.get("cmd")) || 260);
  const [k, setK] = React.useState(0);
  return (
    <div className="wrap">
      <div>
        <h1>{title}</h1>
        <p className="lead">{lead}</p>
      </div>
      <div className="toolbar">
        <ScSeg items={[["advanced", "Расширенный монтаж"], ["quick", "Быстрый монтаж"]]} value={mode} onChange={setMode} />
        <ScSeg items={[["both", "Сейчас и предложение"], ["now", "Только сейчас"], ["new", "Только предложение"]]} value={show} onChange={setShow} />
        <ScSeg items={[["l", "Светлая"], ["d", "Тёмная"]]} value={dark ? "d" : "l"} onChange={(v) => setDark(v === "d")} />
        <ScSeg items={[[140, "Плитка ≤ 140"], [160, "≤ 160"], [180, "≤ 180"]]} value={tileMax} onChange={setTileMax} />
        <ScSeg items={[[220, "Колонка команд ≤ 220"], [260, "≤ 260"], [300, "≤ 300"]]} value={cmdMax} onChange={setCmdMax} />
        <span className="demo">Действие в машине:</span>
        <ScSeg items={[["door_fl", "Водит. дверь"], ["hood", "Капот"], ["trunk", "Багажник"], ["ign", "Зажигание"]]} value={null} onChange={(z) => window.dispatchEvent(new CustomEvent("cs-demo", { detail: z }))} />
        <div className="seg"><button onClick={() => setK((x) => x + 1)}>↻ Сброс</button></div>
      </div>
      {devices.map((dev) => <ScBlock key={dev.id} dev={dev} mode={mode} show={show} dark={dark} k={k} tileMax={tileMax} cmdMax={cmdMax} />)}
    </div>
  );
}

window.SplitCapCanvas = SplitCapCanvas;
