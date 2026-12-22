// 走势缩略图与 K 线主图。
import { html, fmt } from '../common/core.js';

const css = n => getComputedStyle(document.documentElement).getPropertyValue(n).trim();
/** 解析 var() 引用后的实际颜色。 */
const color = n => { const v = css(n), m = v.match(/^var\((--[\w-]+)\)$/); return m ? css(m[1]) : v; };

export function spark(values) {
  if (values.length < 2) return '';
  const lo = Math.min(...values), hi = Math.max(...values), span = hi - lo || 1;
  const pts = values.map((v, i) => `${(i / (values.length - 1) * 106 + 2).toFixed(1)},${(27 - (v - lo) / span * 24).toFixed(1)}`).join(' ');
  return html`<svg class="spark" viewBox="0 0 110 30" role="img" aria-label="近 ${values.length} 日走势"><polyline points="${pts}" fill="none" stroke="var(--${values.at(-1) >= values[0] ? 'up' : 'down'})" stroke-width="1.6" stroke-linejoin="round"/></svg>`;
}

const LINES = { ma: [['MA5', 'ma5', '--s1'], ['MA10', 'ma10', '--s2'], ['MA20', 'ma20', '--s3'], ['MA60', 'ma60', '--s4']], boll: [['上轨', 'upper', '--s2'], ['中轨', 'middle', '--s1'], ['下轨', 'lower', '--s3']] };

let chart;
export function disposeChart() { chart?.dispose(); chart = null; }

export function drawStock(el, r, { overlay, sub, days }) {
  disposeChart();
  chart = echarts.init(el);
  const up = color('--up'), down = color('--down'), text = css('--muted'), line = css('--line'), surface = css('--surface');
  const dates = r.bars.map(b => b.date), isUp = r.bars.map(b => b.close >= b.open), L = r.lines;
  const mk = (name, data, c, axis = 0) => ({ name, type: 'line', data, xAxisIndex: axis, yAxisIndex: axis, showSymbol: false, lineStyle: { width: 1.5, color: c }, itemStyle: { color: c }, emphasis: { disabled: true } });
  const over = LINES[overlay].map(([n, k, c]) => mk(n, overlay === 'ma' ? L[k] : L.boll[k], css(c)));
  const subs = {
    macd: [mk('DIF', L.macd.dif, css('--s1'), 2), mk('DEA', L.macd.dea, css('--s2'), 2),
      { name: 'MACD 柱', type: 'bar', xAxisIndex: 2, yAxisIndex: 2, barMaxWidth: 6, data: L.macd.hist.map(v => ({ value: v, itemStyle: { color: v >= 0 ? up : down } })) }],
    rsi: [{ ...mk('RSI14', L.rsi14, css('--s1'), 2), markLine: { silent: true, symbol: 'none', lineStyle: { color: text, type: 'dashed' }, label: { color: text, position: 'insideEndTop' }, data: [{ yAxis: 70 }, { yAxis: 30 }] } }],
    kdj: [mk('K', L.kdj.k, css('--s1'), 2), mk('D', L.kdj.d, css('--s2'), 2), mk('J', L.kdj.j, css('--s3'), 2)],
  }[sub];
  // 同一天的多个形态合并成一个标记，悬停可看全部
  const byDate = Map.groupBy ? Map.groupBy(r.patterns, p => p.date) : r.patterns.reduce((m, p) => m.set(p.date, [...(m.get(p.date) || []), p]), new Map());
  const marks = [...byDate].map(([d, ps]) => {
    const bar = r.bars[dates.indexOf(d)], bull = ps[0].bias === 'BULLISH';
    return { coord: [d, bull ? bar.low : bar.high], symbol: 'triangle', symbolSize: 9, symbolRotate: bull ? 0 : 180, symbolOffset: [0, bull ? 10 : -10], itemStyle: { color: bull ? up : down } };
  });
  const axis = (i, show) => ({ type: 'category', data: dates, gridIndex: i, axisLine: { lineStyle: { color: line } }, axisTick: { show: false }, axisLabel: { show, color: text }, axisPointer: { label: { show } } });
  const y = (i, extra) => ({ scale: true, gridIndex: i, splitNumber: i ? 2 : 5, axisLabel: { color: text }, splitLine: { lineStyle: { color: line } }, ...extra });
  const row = (name, v, c) => html`<div style="display:flex;justify-content:space-between;gap:18px"><span><i style="display:inline-block;width:8px;height:8px;border-radius:2px;margin-right:6px;background:${c}"></i>${name}</span><b class="num">${v}</b></div>`;
  chart.setOption({
    animation: false,
    aria: { enabled: true, label: { description: `${r.name} 日 K 线图，含成交量和 ${sub.toUpperCase()} 指标` } },
    legend: { top: 0, left: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 3, textStyle: { color: text }, data: [...over, ...subs].map(s => s.name) },
    axisPointer: { link: [{ xAxisIndex: 'all' }], label: { backgroundColor: css('--accent'), color: css('--accent-text') } },
    grid: [{ left: 8, right: 64, top: 34, height: '52%' }, { left: 8, right: 64, top: '62%', height: '10%' }, { left: 8, right: 64, top: '75%', height: '14%' }],
    xAxis: [axis(0, false), axis(1, false), axis(2, true)],
    yAxis: [y(0, { position: 'right' }), y(1, { position: 'right', min: 0, axisLabel: { color: text, formatter: v => v >= 1e8 ? v / 1e8 + '亿' : v / 1e4 + '万' } }), y(2, { position: 'right' })],
    dataZoom: [{ type: 'inside', xAxisIndex: [0, 1, 2], startValue: Math.max(0, dates.length - days), endValue: dates.length - 1 },
      { type: 'slider', xAxisIndex: [0, 1, 2], bottom: 4, height: 18, textStyle: { color: text }, borderColor: line }],
    tooltip: {
      trigger: 'axis', confine: true, backgroundColor: surface, borderColor: line, textStyle: { color: css('--text'), fontSize: 13 }, axisPointer: { type: 'cross' },
      formatter: ps => {
        const i = ps[0].dataIndex, b = r.bars[i], prev = r.bars[i - 1], c = isUp[i] ? up : down;
        const pct = prev ? (b.close / prev.close - 1) * 100 : 0;
        return String(html`<b>${b.date}</b>${row('开盘', fmt(b.open), c)}${row('最高', fmt(b.high), c)}${row('最低', fmt(b.low), c)}${row('收盘', fmt(b.close), c)}${row('涨跌', (pct > 0 ? '+' : '') + fmt(pct) + '%', pct >= 0 ? up : down)}${row('成交量', fmt(b.volume / 1e4, 1) + '万', c)}
          ${ps.filter(p => p.seriesType === 'line' && p.value !== null && p.value !== undefined).map(p => row(p.seriesName, fmt(p.value), p.color))}
          ${(byDate.get(b.date) || []).map(p => row('形态', p.name, p.bias === 'BULLISH' ? up : down))}`);
      },
    },
    series: [
      // 阳线空心、阴线实心：不依赖颜色也能区分涨跌
      { name: 'K 线', type: 'candlestick', data: r.bars.map(b => [b.open, b.close, b.low, b.high]), barMaxWidth: 14, itemStyle: { color: surface, color0: down, borderColor: up, borderColor0: down, borderWidth: 1.3 }, markPoint: { data: marks, label: { show: false }, silent: true } },
      ...over,
      { name: '成交量', type: 'bar', xAxisIndex: 1, yAxisIndex: 1, barMaxWidth: 10, data: r.bars.map((b, i) => ({ value: b.volume, itemStyle: { color: isUp[i] ? up : down, opacity: .55 } })) },
      ...subs,
    ],
  });
}
addEventListener('resize', () => chart?.resize());
