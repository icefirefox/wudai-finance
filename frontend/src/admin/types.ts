import type { Plan } from '../shared/types';

export interface Dashboard { users: number; paidUsers: number; openQuestions: number; activeReminders: number; days: { date: string; registrations: number; questions: number }[] }
export interface Question { id: number; userEmail: string; userName: string; plan: Plan; content: string; instrument: string | null; status: 'OPEN' | 'ANSWERED'; aiDraft: string | null; answer: string | null; createdAt: string }
export interface Instrument { id: number; symbol: string; exchange: string; name: string; provider: string; syncedAt: string | null; syncError: string | null }
export interface Source { id: number; name: string; url: string; category: 'NEWS' | 'LISTING' | 'FILING'; enabled: boolean; fetchedAt: string | null; lastError: string | null }
export interface User { id: number; email: string; displayName: string; enabled: boolean; roles: string[]; plan: Plan; planExpiresAt: string | null; extraTaskQuota: number; taskQuota: number; emailVerified: boolean; createdAt: string }
export interface Role { code: string; name: string; description: string | null; builtin: boolean; actions: string[] }
export interface Action { id: number; code: string; name: string; builtin: boolean }
export type Area = 'SITE' | 'ADMIN';
export interface Menu { id: number; parentId: number | null; name: string; area: Area; path: string | null; icon: string | null; sortOrder: number; visible: boolean; builtin: boolean; actions: Action[]; children: Menu[] }
