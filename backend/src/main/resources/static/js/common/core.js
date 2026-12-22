// 接口调用、模板转义和界面小工具。
export const state = { user: null, config: null };

class Html extends String {}
const esc = v => String(v).replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const render = v => v instanceof Html ? v : Array.isArray(v) ? v.map(render).join('') : v === null || v === undefined || v === false ? '' : esc(v);
/** 模板中的所有变量都会转义，只有嵌套的 html`` 片段原样输出。 */
export const html = (s, ...v) => new Html(s.reduce((a, p, i) => a + render(v[i - 1]) + p));
/** 外部链接只允许 http(s)。 */
export const safeUrl = u => /^https?:\/\//i.test(u) ? u : '#';

const store = {
  get: k => { try { return localStorage.getItem(k); } catch { return null; } },
  set: (k, v) => { try { v === null ? localStorage.removeItem(k) : localStorage.setItem(k, v); } catch { /* 隐私模式下忽略 */ } },
};
export const prefs = store;
export const token = { get: () => store.get('token'), set: v => store.set('token', v) };

export async function api(path, method = 'GET', body) {
  const headers = {};
  if (token.get()) headers.Authorization = 'Bearer ' + token.get();
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  let res;
  try {
    res = await fetch('/api' + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch {
    throw new Error('网络连接失败，请稍后重试');
  }
  if (res.status === 401 && token.get() && path !== '/auth/login') {
    token.set(null);
    state.user = null;
    location.hash = '#/login';
    throw new Error('登录已过期，请重新登录');
  }
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { /* 非 JSON 响应 */ }
  if (!res.ok) throw new Error(data?.detail || (res.status === 403 ? '没有权限执行此操作' : `请求失败（${res.status}）`));
  return data;
}

export const can = p => !!state.user?.permissions.includes(p);
export const refreshUser = async () => { state.user = await api('/auth/me'); return state.user; };
/** 站内地址是否有对应页面，由 app.js 注册。 */
let pageFinder = () => false;
export const hasPage = path => pageFinder(path);
export const registerPages = finder => { pageFinder = finder; };
/** 通知导航重新渲染，例如权限或未读数变化。 */
export const navChanged = () => dispatchEvent(new Event('navchange'));

let timer;
export function toast(text) {
  const el = document.getElementById('toast');
  el.textContent = text;
  el.classList.add('show');
  clearTimeout(timer);
  timer = setTimeout(() => el.classList.remove('show'), 3000);
}

/** 绑定表单提交：禁用按钮防止重复提交，错误显示在表单内的 .error。 */
export function onSubmit(form, fn) {
  form.addEventListener('submit', async e => {
    e.preventDefault();
    const err = form.querySelector('.error'), buttons = form.querySelectorAll('button');
    err.textContent = '';
    buttons.forEach(b => b.disabled = true);
    try { await fn(Object.fromEntries(new FormData(form)), form); } catch (x) { err.textContent = x.message; } finally { buttons.forEach(b => b.disabled = false); }
  });
}
/** 绑定按钮点击，出错时以提示显示。 */
export function onClick(root, selector, fn) {
  root.querySelectorAll(selector).forEach(b => b.addEventListener('click', async e => {
    e.stopPropagation();
    b.disabled = true;
    try { await fn(b, e); } catch (x) { toast(x.message); } finally { b.disabled = false; }
  }));
}

export const fmt = (n, d = 2) => n === null || n === undefined ? '–' : n.toLocaleString('zh-CN', { minimumFractionDigits: d, maximumFractionDigits: d });
export const signed = (n, d = 2) => n === null || n === undefined ? '–' : (n > 0 ? '+' : n < 0 ? '−' : '') + fmt(Math.abs(n), d);
export const tone = n => n > 0 ? 'up' : n < 0 ? 'down' : '';
export const when = t => !t ? '–' : new Date(t).toLocaleString('zh-CN', { timeZone: state.user?.timeZone, month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false });
// 套餐到期日按填写的日期保存和显示，不随时区变化
export const expiryOf = t => t.slice(0, 10);
export const dateOf = t => !t ? '–' : new Date(t).toLocaleDateString('zh-CN', { timeZone: state.user?.timeZone });
export const empty = text => html`<div class="empty">${text}</div>`;

export const zones = selected => {
  const all = Intl.supportedValuesOf ? Intl.supportedValuesOf('timeZone') : ['Asia/Shanghai', 'Pacific/Auckland', 'America/New_York', 'UTC'];
  return [...new Set([selected, 'Asia/Shanghai', 'Asia/Hong_Kong', 'Pacific/Auckland', 'America/New_York', ...all])].filter(Boolean)
    .map(z => html`<option ${z === selected ? html`selected` : ''}>${z}</option>`);
};

export function applyTheme() {
  const t = prefs.get('theme') || 'auto', dark = t === 'dark' || (t === 'auto' && matchMedia('(prefers-color-scheme: dark)').matches);
  document.documentElement.dataset.theme = dark ? 'dark' : 'light';
  document.documentElement.dataset.updown = prefs.get('updown') || 'red';
}

export const pressed = v => v ? 'true' : 'false';
export const seg = (name, options, value) => html`<div class="seg" data-seg="${name}">${options.map(([k, t]) => html`<button type="button" data-value="${k}" aria-pressed="${pressed(String(k) === String(value))}">${t}</button>`)}</div>`;
export const onSeg = (root, name, fn) => root.querySelectorAll(`[data-seg="${name}"] button`).forEach(b => b.addEventListener('click', () => {
  b.parentElement.querySelectorAll('button').forEach(x => x.setAttribute('aria-pressed', pressed(x === b)));
  fn(b.dataset.value);
}));
