import {
  ApiOutlined, AppstoreOutlined, AuditOutlined, BankOutlined, BarChartOutlined, BellOutlined, BookOutlined, CalendarOutlined, CloudOutlined, CreditCardOutlined,
  DashboardOutlined, DatabaseOutlined, DollarOutlined, FileTextOutlined, FolderOutlined, FundOutlined, GiftOutlined, GlobalOutlined, HistoryOutlined, HomeOutlined,
  KeyOutlined, LineChartOutlined, LinkOutlined, LockOutlined, MailOutlined, MenuOutlined, MessageOutlined, NotificationOutlined, PieChartOutlined, ReadOutlined,
  SafetyCertificateOutlined, SearchOutlined, SendOutlined, SettingOutlined, StarOutlined, StockOutlined, TagsOutlined, TeamOutlined, ToolOutlined, UserOutlined,
} from '@ant-design/icons';
import type { ComponentType } from 'react';

/** 菜单可选的图标。菜单里保存的是名称，新增可选项时在这里登记。 */
export const MENU_ICONS: Record<string, ComponentType> = {
  ApiOutlined, AppstoreOutlined, AuditOutlined, BankOutlined, BarChartOutlined, BellOutlined, BookOutlined, CalendarOutlined, CloudOutlined, CreditCardOutlined,
  DashboardOutlined, DatabaseOutlined, DollarOutlined, FileTextOutlined, FolderOutlined, FundOutlined, GiftOutlined, GlobalOutlined, HistoryOutlined, HomeOutlined,
  KeyOutlined, LineChartOutlined, LinkOutlined, LockOutlined, MailOutlined, MenuOutlined, MessageOutlined, NotificationOutlined, PieChartOutlined, ReadOutlined,
  SafetyCertificateOutlined, SearchOutlined, SendOutlined, SettingOutlined, StarOutlined, StockOutlined, TagsOutlined, TeamOutlined, ToolOutlined, UserOutlined,
};

export function MenuIcon({ name }: { name: string | null }) {
  const Icon = MENU_ICONS[name ?? ''] ?? AppstoreOutlined;
  return <Icon />;
}
