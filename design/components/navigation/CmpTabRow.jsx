import React, { useEffect, useRef, useState } from "react";
import { CmpIcon } from "../app-kit/CmpIcon.jsx";

/**
 * CmpTabRow — kit SegmentedTabs: translucent ink track (radius r-controls),
 * selected segment = ink fill + on-light text. Tab height 48, label headline3 UPPERCASE.
 * `scrollable` → horizontal scroll with auto-width segments; the selected segment smoothly scrolls to the center
 * (to the edge for first/last), and the content fades (var(--space-24)) on the sides with hidden segments.
 * `inset` — horizontal margin so the track aligns with content (default 16; 0 = full width).
 */
export function CmpTabRow({ tabs = [], selectedTabIndex = 0, onTabSelected, scrollable = false, inset = 16, style }) {
  const trackRef = useRef(null);
  const tabRefs = useRef([]);
  const shown = useRef(false);
  const [edges, setEdges] = useState({ start: false, end: false });
  const updateEdges = () => {
    const el = trackRef.current;
    if (!el) return;
    setEdges({ start: el.scrollLeft > 0, end: el.scrollLeft + el.clientWidth < el.scrollWidth - 1 });
  };
  useEffect(() => {
    if (!scrollable) return;
    const tab = tabRefs.current[selectedTabIndex];
    if (tab) tab.scrollIntoView({ inline: "center", block: "nearest", behavior: shown.current ? "smooth" : "auto" });
    shown.current = true;
    updateEdges();
  }, [scrollable, selectedTabIndex, tabs.length]);
  const fade = (on) => (on ? "transparent" : "black");
  const mask = scrollable
    ? `linear-gradient(to right, ${fade(edges.start)}, black var(--space-24), black calc(100% - var(--space-24)), ${fade(edges.end)})`
    : undefined;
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
        onScroll={scrollable ? updateEdges : undefined}
        role="tablist"
        style={{
          display: "flex", gap: "var(--space-4)", overflowX: scrollable ? "auto" : "hidden", scrollbarWidth: "none",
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
                flex: scrollable ? "0 0 auto" : "1 1 0", minWidth: 0, height: "var(--h-tab)", padding: "0 var(--space-16)",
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
