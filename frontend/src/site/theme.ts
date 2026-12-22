import { isDark, storage } from '../shared/storage';

export function applyTheme() {
  document.documentElement.dataset.theme = isDark() ? 'dark' : 'light';
  document.documentElement.dataset.updown = storage.get('updown') ?? 'red';
}
