import { create } from 'zustand';
import { http, setExpiredHandler } from './http';
import { token } from './storage';
import type { Config, Me } from './types';

interface Session {
  me: Me | null;
  config: Config | null;
  /** 首次加载是否完成。 */
  ready: boolean;
  start: () => Promise<void>;
  refresh: () => Promise<void>;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
}

/** 当前登录用户与公开配置。 */
export const useSession = create<Session>((set, get) => ({
  me: null, config: null, ready: false,
  start: async () => {
    try {
      set({ config: await http<Config>('/config') });
      if (token.get()) await get().refresh();
    } catch { /* 令牌失效按未登录处理；config 为空时页面提示无法连接 */ }
    set({ ready: true });
  },
  refresh: async () => set({ me: await http<Me>('/auth/me') }),
  login: async (email, password) => {
    token.set((await http<{ accessToken: string }>('/auth/login', 'POST', { email, password })).accessToken);
    await get().refresh();
  },
  logout: () => { token.set(null); set({ me: null }); },
}));
setExpiredHandler(() => useSession.getState().logout());

export const can = (code: string) => !!useSession.getState().me?.permissions.includes(code);
