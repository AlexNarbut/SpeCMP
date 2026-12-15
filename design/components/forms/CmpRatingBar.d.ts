import * as React from "react";

export interface CmpRatingBarProps {
  /** 0 — не выбрано, 1–5 — выбранная оценка (только целые). */
  value?: number;
  onValueChange?: (value: number) => void;
  /** large — 48dp звезда в зоне 56dp (экран отзыва); compact — 28dp в зоне 48dp. */
  size?: "large" | "compact";
  /** Подписи для 1–5 (показываются под звёздами и как aria-label). */
  labels?: [string, string, string, string, string];
  /** Подпись до выбора, напр. «Оцените приложение». */
  placeholder?: string;
  /** Текст ошибки — заменяет подпись, контур звёзд красится в --error. */
  error?: string;
  disabled?: boolean;
  ariaLabel?: string;
  style?: React.CSSProperties;
}

/** Оценка звёздами 1–5. Радиогруппа, стрелки/Home/End, hover-превью на desktop. Цвет — --rating-default. */
export declare function CmpRatingBar(props: CmpRatingBarProps): JSX.Element;
