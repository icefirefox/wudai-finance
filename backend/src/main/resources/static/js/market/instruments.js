// 证券下拉选项，供多个页面使用。
import { html } from '../common/core.js';

export const instrumentOptions = (list, selected) => html`<option value="">不指定</option>${list.map(i => html`<option value="${i.id}" ${String(i.id) === String(selected) ? html`selected` : ''}>${i.symbol} ${i.name}</option>`)}`;
