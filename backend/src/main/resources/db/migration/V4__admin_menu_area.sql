-- 菜单分属用户端（SITE）与后台（ADMIN），并增加图标
alter table app_menu add column area varchar(8) not null default 'SITE';
alter table app_menu add column icon varchar(50);

update app_menu set area = 'ADMIN' where path like '/admin/%';
update app_menu p set area = 'ADMIN' where exists (select 1 from app_menu c where c.parent_id = p.id and c.area = 'ADMIN');
update app_menu c set area = 'ADMIN' from app_menu p where c.parent_id = p.id and p.area = 'ADMIN';

-- “内容来源”拆成证券管理与资讯来源两个页面，原来有权限的角色两项都保留
update app_menu set name = '证券管理', path = '/admin/instruments' where path = '/admin/content';
insert into app_menu (parent_id, name, path, sort_order, builtin, area)
select parent_id, '资讯来源', '/admin/sources', sort_order + 5, true, area from app_menu where path = '/admin/instruments';
update app_action set code = 'instrument:manage', name = '管理证券' where code = 'content:manage';

insert into app_menu (name, path, sort_order, builtin, area) values ('工作台', '/admin/dashboard', 0, true, 'ADMIN');

insert into app_action (menu_id, code, name, builtin)
select m.id, v.code, v.name, true
from (values ('/admin/sources', 'source:manage', '管理资讯来源'), ('/admin/dashboard', 'dashboard:view', '查看工作台')) as v (path, code, name)
join app_menu m on m.path = v.path;

insert into app_role_action (role_id, action_id)
select ra.role_id, n.id from app_role_action ra
join app_action o on o.id = ra.action_id and o.code = 'instrument:manage'
join app_action n on n.code = 'source:manage';

-- 能用后台任意功能的角色都能看工作台
insert into app_role_action (role_id, action_id)
select distinct ra.role_id, d.id from app_role_action ra
join app_action a on a.id = ra.action_id
join app_menu m on m.id = a.menu_id and m.area = 'ADMIN'
join app_action d on d.code = 'dashboard:view'
on conflict do nothing;

update app_menu m set icon = v.icon
from (values ('/admin/dashboard', 'DashboardOutlined'), ('/admin/questions', 'MessageOutlined'), ('/admin/broadcast', 'SendOutlined'),
             ('/admin/instruments', 'StockOutlined'), ('/admin/sources', 'ReadOutlined'), ('/admin/users', 'UserOutlined'),
             ('/admin/roles', 'SafetyCertificateOutlined'), ('/admin/menus', 'MenuOutlined')) as v (path, icon)
where m.path = v.path;
update app_menu m set icon = 'AppstoreOutlined' where path is null and exists (select 1 from app_menu c where c.parent_id = m.id and c.path = '/admin/questions');
update app_menu m set icon = 'SettingOutlined' where path is null and exists (select 1 from app_menu c where c.parent_id = m.id and c.path = '/admin/users');
