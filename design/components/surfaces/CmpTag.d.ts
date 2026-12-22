import * as React from "react";
export interface CmpTagProps {
  text: React.ReactNode;
  tone?: "neutral" | "outline" | "brand" | "success" | "warning" | "error" | "info";
  /** No fill, border, height or side padding: dot in the tone color + text in primary ink. */
  plain?: boolean;
  uppercase?: boolean;
  style?: React.CSSProperties;
}
/** Status tag (Additional0 caps). */
export declare function CmpTag(props: CmpTagProps): JSX.Element;
