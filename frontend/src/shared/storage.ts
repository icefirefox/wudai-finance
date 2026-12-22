/** 浏览器本地设置；隐私模式下读写失败时忽略。 */
export const storage = {
  get: (k: string) => { try { return localStorage.getItem(k); } catch { return null; } },
  set: (k: string, v: string | null) => { try { if (v === null) localStorage.removeItem(k); else localStorage.setItem(k, v); } catch { /* 忽略 */ } },
};
/** 用户端与后台共用同一个登录令牌。 */
export const token = { get: () => storage.get('token'), set: (v: string | null) => storage.set('token', v) };

/** 外观设置：auto、light 或 dark，两端共用。 */
export const isDark = () => {
  const t = storage.get('theme') ?? 'auto';
  return t === 'dark' || (t === 'auto' && matchMedia('(prefers-color-scheme: dark)').matches);
};
