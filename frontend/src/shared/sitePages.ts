/** 用户端已开发的页面地址，后台菜单管理据此提示“页面未开发”。 */
export const SITE_PAGES = ['/', '/news', '/ask', '/tasks', '/messages', '/settings'] as const;
export type SitePage = (typeof SITE_PAGES)[number];
