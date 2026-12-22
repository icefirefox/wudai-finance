// 资讯条目，供多个页面使用。
import { html, safeUrl, when } from '../common/core.js';

const SENTIMENT = { POSITIVE: '偏利好', NEGATIVE: '偏利空', NEUTRAL: '中性' };
export const articleItem = a => html`<article class="item">
  <a class="title" href="${safeUrl(a.url)}" target="_blank" rel="noopener noreferrer">${a.title}</a>
  ${a.summary || a.excerpt ? html`<p class="small">${a.summary || a.excerpt}</p>` : ''}
  <div class="row small muted"><span>${a.source}</span><span>${when(a.publishedAt)}</span>
    ${a.importance >= 4 ? html`<span class="tag on">重要</span>` : ''}
    ${a.sentiment ? html`<span class="tag">${SENTIMENT[a.sentiment]}</span>` : ''}
    ${a.symbols.map(s => html`<span class="tag">${s}</span>`)}</div>
</article>`;
