/** 两端共用的接口数据类型。 */
export interface Page<T> { items: T[]; page: number; size: number; totalElements: number; totalPages: number }
export interface MenuItem { id: number; name: string; path: string | null; icon: string | null; children: MenuItem[] }
export type Plan = 'FREE' | 'PRO';
export interface Me {
  id: number; email: string; displayName: string; emailVerified: boolean; digestOptIn: boolean; timeZone: string;
  plan: Plan; planExpiresAt: string | null; taskQuota: number; permissions: string[]; menus: MenuItem[]; adminMenus: MenuItem[];
}
export interface Config { demo: boolean; aiEnabled: boolean; mailEnabled: boolean; freeTasks: number; proTasks: number }
