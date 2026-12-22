// 用户端共用的界面小组件。
import { type ButtonHTMLAttributes, type ReactNode, useState } from 'react';
import { create } from 'zustand';

/** 外部链接只允许 http(s)。 */
export const safeUrl = (u: string) => /^https?:\/\//i.test(u) ? u : '#';
export const tone = (n: number | null | undefined) => !n ? '' : n > 0 ? 'up' : 'down';
export const Empty = ({ children }: { children: ReactNode }) => <div className="empty">{children}</div>;

const useToast = create<{ text: string; show: boolean }>(() => ({ text: '', show: false }));
let timer: number;
export function toast(text: string) {
  useToast.setState({ text, show: true });
  clearTimeout(timer);
  timer = window.setTimeout(() => useToast.setState({ show: false }), 3000);
}
export function Toast() {
  const { text, show } = useToast();
  return <div id="toast" role="status" aria-live="polite" className={show ? 'show' : ''}>{text}</div>;
}

/** 执行异步操作的按钮：执行中禁用，出错时提示。 */
export function ActionButton({ action, className = 'btn', ...rest }: { action: () => Promise<unknown> | void } & ButtonHTMLAttributes<HTMLButtonElement>) {
  const [busy, setBusy] = useState(false);
  return <button type="button" className={className} disabled={busy} {...rest} onClick={async e => {
    e.stopPropagation();
    setBusy(true);
    try { await action(); } catch (x) { toast((x as Error).message); } finally { setBusy(false); }
  }} />;
}

/** 表单：提交中禁用按钮防止重复提交，错误显示在按钮上方。 */
export function Form({ submit, actions, children, className = 'stack' }: { submit: (f: Record<string, string>) => Promise<unknown>; actions: ReactNode; children?: ReactNode; className?: string }) {
  const [busy, setBusy] = useState(false), [error, setError] = useState('');
  return <form className={className} onSubmit={async e => {
    e.preventDefault();
    const values = Object.fromEntries(new FormData(e.currentTarget)) as Record<string, string>;
    setBusy(true);
    setError('');
    try { await submit(values); } catch (x) { setError((x as Error).message); } finally { setBusy(false); }
  }}>
    {children}
    <p className="error" role="alert">{error}</p>
    <fieldset className="actions" disabled={busy}>{actions}</fieldset>
  </form>;
}

/** 分段选择。 */
export function Seg<T extends string | number>({ options, value, onChange }: { options: [T, string][]; value: T; onChange: (v: T) => void }) {
  return <div className="seg">{options.map(([k, t]) => <button key={k} type="button" data-value={k} aria-pressed={k === value} onClick={() => onChange(k)}>{t}</button>)}</div>;
}

/** 加载中不显示内容，失败时显示原因。 */
export const LoadError = ({ error }: { error?: string }) => error ? <section className="card"><Empty>{error}</Empty></section> : null;

const allZones = Intl.supportedValuesOf('timeZone');
export const ZoneOptions = ({ selected }: { selected: string }) => <>{[...new Set([selected, 'Asia/Shanghai', 'Asia/Hong_Kong', 'Pacific/Auckland', 'America/New_York', ...allZones])].map(z => <option key={z}>{z}</option>)}</>;
