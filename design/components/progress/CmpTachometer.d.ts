import type { CSSProperties } from "react";

export interface CmpTachometerProps {
  /** Текущие обороты. null — ждём первого ответа блока (стрелки нет, число — скелетон). */
  value: number | null;
  /** Верх шкалы, по умолчанию 6000. */
  max?: number;
  /** Шаг крупных делений с подписями, по умолчанию 1000. */
  majorStep?: number;
  /** Шаг средних делений, по умолчанию 500. */
  midStep?: number;
  /** Шаг мелких делений, по умолчанию 200. */
  minorStep?: number;
  /** Начало красной зоны, по умолчанию 5000; null — без неё. */
  redFrom?: number | null;
  /** Подсвеченный диапазон снаружи шкалы, по умолчанию [600, 1000]; null — без зоны. */
  zone?: [number, number] | null;
  zoneLabel?: string;
  /** Метка записанного значения (после успешной записи). */
  marker?: number | null;
  /** Единицы под числом, по умолчанию «об/мин». */
  unit?: string;
  /** Максимальная ширина, dp. По умолчанию 340 (телефон), 400 (планшет), 260 (низкое окно). */
  size?: number;
  style?: CSSProperties;
}

export declare function CmpTachometer(props: CmpTachometerProps): JSX.Element;
