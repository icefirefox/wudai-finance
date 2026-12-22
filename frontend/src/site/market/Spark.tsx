/** 走势缩略图。 */
export function Spark({ values }: { values: number[] }) {
  if (values.length < 2) return null;
  const lo = Math.min(...values), span = Math.max(...values) - lo || 1;
  const points = values.map((v, i) => `${(i / (values.length - 1) * 106 + 2).toFixed(1)},${(27 - (v - lo) / span * 24).toFixed(1)}`).join(' ');
  return <svg className="spark" viewBox="0 0 110 30" role="img" aria-label={`近 ${values.length} 日走势`}><polyline points={points} fill="none" stroke={`var(--${values.at(-1)! >= values[0] ? 'up' : 'down'})`} strokeWidth="1.6" strokeLinejoin="round" /></svg>;
}
