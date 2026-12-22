import { create } from 'zustand';
import { isDark, storage } from '../shared/storage';

export const useTheme = create<{ dark: boolean; toggle: () => void }>((set, get) => ({
  dark: isDark(),
  toggle: () => { const dark = !get().dark; storage.set('theme', dark ? 'dark' : 'light'); set({ dark }); },
}));
