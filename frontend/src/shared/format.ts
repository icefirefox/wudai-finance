import { useSession } from './session';

const zone = () => useSession.getState().me?.timeZone;
/** 时间按用户设置的时区显示。 */
export const when = (t: string | null | undefined) => !t ? '–' : new Date(t).toLocaleString('zh-CN', { timeZone: zone(), month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false });
export const dateTime = (t: string | null | undefined) => !t ? '–' : new Date(t).toLocaleString('zh-CN', { timeZone: zone(), year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', hour12: false });
export const dateOf = (t: string | Date) => new Date(t).toLocaleDateString('zh-CN', { timeZone: zone() });
/** 套餐到期日按填写的日期保存和显示，不随时区变化。 */
export const expiryOf = (t: string) => t.slice(0, 10);

export const fmt = (n: number | null | undefined, d = 2) => n === null || n === undefined ? '–' : n.toLocaleString('zh-CN', { minimumFractionDigits: d, maximumFractionDigits: d });
export const signed = (n: number | null | undefined, d = 2) => n === null || n === undefined ? '–' : (n > 0 ? '+' : n < 0 ? '−' : '') + fmt(Math.abs(n), d);
