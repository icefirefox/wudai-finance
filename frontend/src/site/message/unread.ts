import { create } from 'zustand';
import { http } from '../../shared/http';
import { can } from '../../shared/session';

/** 未读消息数，显示在导航上。 */
export const useUnread = create<{ count: number; refresh: () => Promise<void> }>(set => ({
  count: 0,
  refresh: async () => set({ count: can('message:read') ? (await http<{ unread: number }>('/messages/unread-count')).unread : 0 }),
}));
