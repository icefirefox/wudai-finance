export interface Quote { id: number; symbol: string; name: string; demo: boolean; watched: boolean; close: number | null; changePct: number | null; date: string | null; spark: number[] }
export interface Bar { date: string; open: number; high: number; low: number; close: number; volume: number }
export type Series = (number | null)[];
export interface Pattern { date: string; name: string; bias: 'BULLISH' | 'BEARISH'; detail: string }
export interface Analysis {
  name: string; symbol: string; exchange: string; currency: string | null; asOf: string; bars: Bar[]; patterns: Pattern[];
  signals: { label: string; value: string; note: string; tone: string }[];
  lines: {
    ma5: Series; ma10: Series; ma20: Series; ma60: Series; rsi14: Series;
    boll: { upper: Series; middle: Series; lower: Series }; macd: { dif: Series; dea: Series; hist: Series }; kdj: { k: Series; d: Series; j: Series };
  };
}
