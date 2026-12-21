import * as React from "react";

export interface CmpTabItem {
  title: string;
  /** Optional catalog icon name. */
  icon?: string;
}

export interface CmpTabRowProps {
  tabs: CmpTabItem[];
  selectedTabIndex?: number;
  onTabSelected?: (index: number) => void;
  /** Scrollable (non-equal width) vs fixed. */
  scrollable?: boolean;
  /**
   * Adaptive row (implies scrollable): each segment is at least this wide (px or CSS length) or its label width.
   * All fit → free width is shared equally; don't fit → scroll, the selected one slides into view, edges fade.
   * Recommended 88 (token `--tab-min-width` = 88 → `CmpSize.tabMinWidth` is pending).
   */
  minTabWidth?: number | string;
  /** Horizontal margin, px or CSS length. Default 16; 0 = full width. */
  inset?: number | string;
  style?: React.CSSProperties;
}

/** In-screen tabs. Fixed, scrollable or adaptive (`minTabWidth`); selected segment = ink fill. */
export declare function CmpTabRow(props: CmpTabRowProps): JSX.Element;
