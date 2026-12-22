import { token } from './storage';

let onExpired = () => {};
/** 登录过期时的处理，由 session 注册。 */
export const setExpiredHandler = (f: () => void) => { onExpired = f; };

export async function http<T = void>(path: string, method = 'GET', body?: unknown): Promise<T> {
  const headers: Record<string, string> = {}, current = token.get();
  if (current) headers.Authorization = 'Bearer ' + current;
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  let res: Response;
  try {
    res = await fetch('/api' + path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  } catch {
    throw new Error('网络连接失败，请稍后重试');
  }
  if (res.status === 401 && current && path !== '/auth/login') {
    onExpired();
    throw new Error('登录已过期，请重新登录');
  }
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { /* 非 JSON 响应 */ }
  if (!res.ok) throw new Error(data?.detail || (res.status === 403 ? '没有权限执行此操作' : `请求失败（${res.status}）`));
  return data as T;
}

export const query = (p: Record<string, string | number>) => '?' + new URLSearchParams(Object.entries(p).map(([k, v]) => [k, String(v)]));
