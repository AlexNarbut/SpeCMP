import React from "react";
import { CmpText } from "../app-kit/CmpText.jsx";

const TONES = {
  neutral: ["var(--background-surface-highlight)", "var(--foreground-on-dark-primary-default)", "var(--foreground-on-dark-secondary-default)"],
  outline: ["transparent", "var(--foreground-on-dark-secondary-default)", "var(--foreground-on-dark-secondary-default)"],
  brand: ["var(--brand-primary-highlight)", "var(--brand-primary-default)", "var(--brand-primary-default)"],
  success: ["var(--success-highlight)", "var(--success-default)", "var(--success-default)"],
  warning: ["var(--warning-highlight)", "var(--warning-default)", "var(--warning-default)"],
  error: ["var(--error-highlight)", "var(--error-default)", "var(--error-default)"],
  info: ["var(--info-highlight)", "var(--info-default)", "var(--info-default)"],
};

/**
 * CmpTag — status tag: h-tag 32, radius r-tags, 1px border, `*-highlight` fill, additional0 caps.
 * `plain` — no fill, border, height or side padding: 8px dot in the tone color + text in primary ink.
 */
export function CmpTag({ text, tone = "neutral", plain = false, uppercase = true, style }) {
  const [fill, content, dot] = TONES[tone] || TONES.neutral;
  if (plain) {
    return (
      <span style={{ display: "inline-flex", alignItems: "center", gap: "var(--space-8)", whiteSpace: "nowrap", flex: "none", ...style }}>
        <span aria-hidden="true" style={{ width: "var(--space-8)", height: "var(--space-8)", flex: "none", borderRadius: "var(--r-round-radius)", background: dot }} />
        <CmpText variant="additional0" uppercase={uppercase} color="var(--foreground-on-dark-primary-default)">{text}</CmpText>
      </span>
    );
  }
  return (
    <span
      style={{
        display: "inline-flex", alignItems: "center", gap: "var(--space-4)", minHeight: "var(--h-tag)", boxSizing: "border-box",
        padding: "0 var(--space-12)", borderRadius: "var(--r-tags-radius)", border: "var(--w-tags-width) solid var(--border-highlight)",
        background: fill, whiteSpace: "nowrap", flex: "none", ...style,
      }}
    >
      <CmpText variant="additional0" uppercase={uppercase} color={content}>{text}</CmpText>
    </span>
  );
}
