import React from "react";

/**
 * CmpRatingBar — оценка 1–5 целыми звёздами. Радиогруппа: Tab — фокус на группу,
 * ←/→ (↑/↓) — изменить, Home/End — 1/5. На desktop наведение подсвечивает звёзды до курсора.
 * Цвет заливки — токен --rating-default; ошибка — контур звёзд и подпись цвета --error.
 */
const SIZES = { large: { star: 48, hit: 56, gap: 4 }, compact: { star: 28, hit: 48, gap: 0 } };

export function CmpRatingBar({
  value = 0, onValueChange, size = "large", labels, placeholder = "", error = "",
  disabled = false, ariaLabel = "Оценка", style,
}) {
  const [hover, setHover] = React.useState(0);
  const [pressed, setPressed] = React.useState(0);
  const s = SIZES[size] || SIZES.large;
  const shown = disabled ? value : hover || value;
  const set = (n) => { if (!disabled && onValueChange) onValueChange(Math.max(1, Math.min(5, n))); };
  const onKey = (e) => {
    const k = e.key;
    if (k === "ArrowRight" || k === "ArrowUp") { e.preventDefault(); set((value || 0) + 1); }
    else if (k === "ArrowLeft" || k === "ArrowDown") { e.preventDefault(); set((value || 1) - 1); }
    else if (k === "Home") { e.preventDefault(); set(1); }
    else if (k === "End") { e.preventDefault(); set(5); }
  };
  const caption = error || (shown && labels ? labels[shown - 1] : placeholder);
  return (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: 8, ...style }}>
      <div role="radiogroup" aria-label={ariaLabel} aria-invalid={!!error || undefined} tabIndex={disabled ? -1 : 0}
        onKeyDown={onKey} onMouseLeave={() => setHover(0)}
        style={{ display: "flex", gap: s.gap, borderRadius: 16, outlineOffset: 4, opacity: disabled ? 0.5 : 1 }}>
        {[1, 2, 3, 4, 5].map((n) => {
          const on = n <= shown;
          return (
            <span key={n} role="radio" aria-checked={n === value} aria-label={labels ? labels[n - 1] : String(n)}
              onClick={() => set(n)} onMouseEnter={() => !disabled && setHover(n)}
              onPointerDown={() => !disabled && setPressed(n)} onPointerUp={() => setPressed(0)} onPointerLeave={() => setPressed(0)}
              style={{ width: s.hit, height: s.hit, borderRadius: s.hit / 2, display: "flex", alignItems: "center", justifyContent: "center",
                cursor: disabled ? "default" : "pointer", background: pressed === n ? "var(--rating-highlight)" : "transparent",
                transform: pressed === n ? "scale(.9)" : "none", transition: "transform 120ms ease-out" }}>
              <span className="material-icons" aria-hidden="true"
                style={{ fontSize: s.star, color: on ? "var(--rating-default)" : error ? "var(--error)" : "var(--on-surface-variant)" }}>
                {on ? "star" : "star_border"}
              </span>
            </span>
          );
        })}
      </div>
      {caption && (
        <span role={error ? "alert" : undefined}
          style={{ display: "flex", alignItems: "center", gap: 6, fontFamily: "var(--font-sans)", fontWeight: 700,
            fontSize: size === "large" ? "var(--t-headline2-size)" : "var(--t-headline3-size)",
            lineHeight: size === "large" ? "var(--t-headline2-line)" : "var(--t-headline3-line)",
            color: error ? "var(--error)" : shown ? "var(--on-surface)" : "var(--on-surface-variant)" }}>
          {error && <span className="material-icons" style={{ fontSize: 20 }}>error</span>}
          {caption}
        </span>
      )}
    </div>
  );
}
