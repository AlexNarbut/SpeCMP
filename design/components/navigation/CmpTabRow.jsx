import React, { useEffect, useRef, useState } from "react";
import { CmpIcon } from "../app-kit/CmpIcon.jsx";

/**
 * CmpTabRow — kit SegmentedTabs: translucent ink track (radius r-controls),
 * selected segment = ink fill + on-light text. Tab height 48, label headline3 UPPERCASE.
 * `scrollable` → horizontal scroll with auto-width segments; the selected segment smoothly scrolls to the center
 * (to the edge for first/last), and the content fades (var(--space-24)) on the sides with hidden segments.
 * `minTabWidth` → adaptive (implies scrollable): every segment is at least this wide (or its label, if wider);
 * when all fit, the free width is shared equally between segments; when not, the row scrolls as above.
 * `inset` — horizontal margin so the track aligns with content (default 16; 0 = full width).
 */
export function CmpTabRow({ tabs = [], selectedTabIndex = 0, onTabSelected, scrollable = false, minTabWidth, inset = 16, style }) {
  const scroll = scrollable || minTabWidth != null;
  const trackRef = useRef(null);
  const tabRefs = useRef([]);
  const shown = useRef(false);
  const [edges, setEdges] = useState({ start: false, end: false });
  const updateEdges = () => {
    const el = trackRef.current;
    if (!el) return;
    const start = el.scrollLeft > 0, end = el.scrollLeft + el.clientWidth < el.scrollWidth - 1;
    setEdges((e) => (e.start === start && e.end === end ? e : { start, end }));
  };
  // Доезд к выбранной — прокруткой трека, а не scrollIntoView: тот двигает и страницу вокруг.
  const reveal = (smooth) => {
    const el = trackRef.current, tab = tabRefs.current[selectedTabIndex];
    if (!el || !tab) return;
    const max = el.scrollWidth - el.clientWidth;
    if (max <= 0) return;
    const left = Math.max(0, Math.min(max, tab.offsetLeft - (el.clientWidth - tab.offsetWidth) / 2));
    el.scrollTo({ left, behavior: smooth ? "smooth" : "auto" });
  };
  useEffect(() => {
    if (!scroll) return;
    reveal(shown.current);
    shown.current = true;
    updateEdges();
  }, [scroll, selectedTabIndex, tabs.length, minTabWidth]);
  useEffect(() => {
    if (!scroll || typeof ResizeObserver === "undefined") return undefined;
    const ro = new ResizeObserver(() => { reveal(false); updateEdges(); });
    if (trackRef.current) ro.observe(trackRef.current);
    return () => ro.disconnect();
  }, [scroll, selectedTabIndex]);
  const fade = (on) => (on ? "transparent" : "black");
  const mask = scroll
    ? `linear-gradient(to right, ${fade(edges.start)}, black var(--space-24), black calc(100% - var(--space-24)), ${fade(edges.end)})`
    : undefined;
  const minW = minTabWidth == null ? 0 : typeof minTabWidth === "number" ? minTabWidth + "px" : minTabWidth;
  return (
    <div
      style={{
        padding: "var(--space-4)",
        background: "var(--background-surface-ultra-highlight)", border: "1px solid var(--border-highlight)",
        borderRadius: "calc(var(--r-controls-radius) + 4px)",
        margin: `var(--space-8) ${typeof inset === "number" ? inset + "px" : inset}`, flexShrink: 0,
        ...style,
      }}
    >
      <div
        ref={trackRef}
        onScroll={scroll ? updateEdges : undefined}
        role="tablist"
        style={{
          position: "relative", display: "flex", gap: "var(--space-4)", overflowX: scroll ? "auto" : "hidden", scrollbarWidth: "none",
          maskImage: mask, WebkitMaskImage: mask, transition: "mask-image var(--motion-fast)",
        }}
      >
        {tabs.map((t, i) => {
          const sel = i === selectedTabIndex;
          return (
            <button
              key={i}
              ref={(el) => { tabRefs.current[i] = el; }}
              type="button"
              role="tab"
              aria-selected={sel}
              onClick={() => onTabSelected && onTabSelected(i)}
              style={{
                flex: minTabWidth != null ? "1 0 auto" : scroll ? "0 0 auto" : "1 1 0", minWidth: minW, height: "var(--h-tab)", padding: "0 var(--space-16)",
                display: "inline-flex", alignItems: "center", justifyContent: "center", gap: "var(--space-8)",
                border: "none", borderRadius: "var(--r-controls-radius)", cursor: "pointer",
                background: sel ? "var(--background-surface-primary)" : "transparent",
                color: sel ? "var(--foreground-on-light-primary-default)" : "var(--foreground-on-dark-secondary-default)",
                fontFamily: "var(--font-sans)", fontSize: "var(--t-headline3-size)", fontWeight: 700, textTransform: "uppercase",
                whiteSpace: "nowrap", transition: "background 600ms, color 600ms",
              }}
            >
              {t.icon && <CmpIcon icon={t.icon} size={24} color="currentColor" />}
              <span style={{ overflow: "hidden", textOverflow: "ellipsis" }}>{t.title}</span>
            </button>
          );
        })}
      </div>
    </div>
  );
}
