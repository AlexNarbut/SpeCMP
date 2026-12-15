import * as React from "react";
/**
 * Accent — main action of a screen/flow and dialog confirmation (blue, brand-primary).
 * Primary — ink fill, service buttons (not the main action).
 * Secondary — ink step + border: secondary actions; «Повторить» on an error screen/state (in an error dialog — Accent).
 * Tertiary — no fill, minor actions. Danger — destructive.
 */
export type CmpButtonType = "Primary" | "Accent" | "Secondary" | "Tertiary" | "Danger";
export type CmpButtonSize = "S" | "M" | "L" | "XL";
export interface CmpButtonProps {
  text?: string;
  onClick?: () => void;
  disabled?: boolean;
  /** Hides the label (width kept) and shows a spinner. */
  loading?: boolean;
  icon?: string;
  /** Required, no default: pick by the button's role (see CmpButtonType). */
  type: CmpButtonType;
  /** S 48 · M 52 · L 52 (default) · XL 56 (--h-button-*). */
  size?: CmpButtonSize;
  fullWidth?: boolean;
  children?: React.ReactNode;
  style?: React.CSSProperties;
}
export declare function CmpButton(props: CmpButtonProps): JSX.Element;
