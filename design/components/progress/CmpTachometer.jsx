import React from "react";

/**
 * CmpTachometer — стрелочный индикатор оборотов (живое значение с блока).
 * Шкала 240° (от 210° до −30°), 0…max. Дуга значения + стрелка + цифровое значение под осью.
 * value: number → показ; null → загрузка (без стрелки, скелетон числа).
 * zone: [from, to] — подсветка ожидаемого диапазона (например, холостой ход 600–1000).
 * marker: number — метка записанного значения (после «Записать»).
 */
const SWEEP = 240, START = 210;

export function CmpTachometer({ value = null, max = 6000, majorStep = 1000, midStep = 500, minorStep = 200, redFrom = 5000,
  zone = [600, 1000], zoneLabel = "обычный холостой ход", marker = null, unit = "об/мин", size = 340, style }) {
  const cx = 160, cy = 150, R = 128;
  const ang = (v) => ((START - SWEEP * Math.max(0, Math.min(v, max)) / max) * Math.PI) / 180;
  const pt = (v, r) => [cx + r * Math.cos(ang(v)), cy - r * Math.sin(ang(v))];
  const arc = (a, b, r) => {
    if (b <= a) return "";
    const [x1, y1] = pt(a, r), [x2, y2] = pt(b, r);
    return `M${x1} ${y1} A${r} ${r} 0 ${((b - a) / max) * SWEEP > 180 ? 1 : 0} 1 ${x2} ${y2}`;
  };
  const loading = value == null;
  const v = loading ? 0 : value;
  const ticks = [];
  for (let t = 0; t <= max; t += minorStep) {
    const big = t % majorStep === 0, mid = t % midStep === 0;
    const [x1, y1] = pt(t, R - 14), [x2, y2] = pt(t, R - (big ? 34 : mid ? 28 : 22));
    ticks.push(<line key={t} x1={x1} y1={y1} x2={x2} y2={y2} stroke={big || mid ? "var(--on-surface)" : "var(--border-tertiary)"} strokeWidth={big ? 4 : mid ? 3 : 2} strokeLinecap="round" />);
  }
  const [nx, ny] = pt(0, R - 22);
  return (
    <div role="meter" aria-label="Обороты двигателя" aria-valuemin={0} aria-valuemax={max} aria-valuenow={loading ? undefined : v}
      style={{ position: "relative", width: "100%", maxWidth: size, aspectRatio: "320 / 262", ...style }}>
      <svg viewBox="0 0 320 262" style={{ position: "absolute", inset: 0, width: "100%", height: "100%", overflow: "visible" }}>
        <path d={arc(0, max, R)} fill="none" stroke="var(--background-surface-highlight)" strokeWidth={16} strokeLinecap="round" />
        {redFrom != null && <path d={arc(redFrom, max, R)} fill="none" stroke="var(--error)" strokeWidth={16} opacity={0.28} />}
        {zone && <path d={arc(zone[0], zone[1], R + 18)} fill="none" stroke="var(--success-default)" strokeWidth={5} strokeLinecap="round" opacity={0.75} />}
        {ticks}
        {!loading && v > 0 && <path d={arc(0, v, R)} fill="none" stroke="var(--primary)" strokeWidth={16} strokeLinecap="round" />}
        {marker != null && !loading && (() => { const [a, b] = [pt(marker, R + 12), pt(marker, R + 28)]; return <line x1={a[0]} y1={a[1]} x2={b[0]} y2={b[1]} stroke="var(--on-surface)" strokeWidth={5} strokeLinecap="round" />; })()}
        {!loading && (
          <>
            <g style={{ transform: `rotate(${(SWEEP * Math.min(v, max)) / max}deg)`, transformOrigin: `${cx}px ${cy}px`, transition: "transform .45s cubic-bezier(.3,1.4,.5,1)" }}>
              <line x1={cx} y1={cy} x2={nx} y2={ny} stroke="var(--on-surface)" strokeWidth={5} strokeLinecap="round" />
            </g>
            <circle cx={cx} cy={cy} r={11} fill="var(--on-surface)" />
            <circle cx={cx} cy={cy} r={4} fill="var(--background-surface-card)" />
          </>
        )}
      </svg>
      {Array.from({ length: Math.floor(max / majorStep) + 1 }, (_, i) => i * majorStep).map((t) => {
        const [x, y] = pt(t, R - 54);
        return <span key={t} style={{ position: "absolute", left: `${(x / 320) * 100}%`, top: `${(y / 262) * 100}%`, transform: "translate(-50%,-50%)", font: "700 var(--t-paragraph3-size)/1 var(--font-sans)", color: "var(--on-surface-variant)", fontVariantNumeric: "tabular-nums" }}>{t}</span>;
      })}
      <div style={{ position: "absolute", left: 0, right: 0, bottom: 0, display: "flex", justifyContent: "center" }}>
        {loading
          ? <span aria-label="Ждём обороты" style={{ height: 52, width: 150, borderRadius: 12, background: "var(--background-surface-highlight)" }} />
          : <span style={{ display: "flex", alignItems: "baseline", gap: 8 }}>
              <span style={{ font: "700 52px/56px var(--font-sans)", letterSpacing: -1, color: v > 0 ? "var(--on-surface)" : "var(--on-surface-variant)", fontVariantNumeric: "tabular-nums" }}>{v}</span>
              <span style={{ font: "700 var(--t-headline2-size) var(--font-sans)", color: "var(--on-surface-variant)" }}>{unit}</span>
            </span>}
      </div>
    </div>
  );
}
