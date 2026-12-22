-- 权限模型：用户 → 角色 → 操作，操作挂在菜单下。原 app_permission 即操作，改名并归入菜单
create table app_menu (
  id         bigint generated always as identity primary key,
  parent_id  bigint references app_menu (id),
  name       varchar(50) not null,
  -- 目录为空；站内页面以 / 开头；外部链接以 https:// 开头
  path       varchar(500) unique,
  sort_order int not null default 0,
  visible    boolean not null default true,
  builtin    boolean not null default false
);

insert into app_menu (name, path, sort_order, builtin) values
  ('市场', '/', 10, true), ('资讯', '/news', 20, true), ('提问', '/ask', 30, true),
  ('提醒', '/tasks', 40, true), ('消息', '/messages', 50, true),
  ('运营后台', null, 60, true), ('系统管理', null, 70, true);
insert into app_menu (parent_id, name, path, sort_order, builtin)
select p.id, m.name, m.path, m.sort_order, true
from (values ('运营后台', '用户提问', '/admin/questions', 10), ('运营后台', '群发消息', '/admin/broadcast', 20),
             ('运营后台', '内容来源', '/admin/content', 30), ('系统管理', '用户管理', '/admin/users', 10),
             ('系统管理', '角色管理', '/admin/roles', 20), ('系统管理', '菜单管理', '/admin/menus', 30)
     ) as m (parent, name, path, sort_order)
join app_menu p on p.name = m.parent;

alter table app_permission rename to app_action;
alter table app_role_permission rename to app_role_action;
alter table app_role_action rename column permission_id to action_id;
alter table app_action add column menu_id bigint references app_menu (id);
alter table app_action add column name varchar(50);
alter table app_action add column builtin boolean not null default false;

-- 资讯从行情中拆出，用户管理拆成三项；原来拥有旧权限的角色自动得到拆分后的操作
insert into app_action (code) values ('news:read'), ('user:role'), ('user:plan'), ('user:status'), ('menu:read'), ('menu:manage');
insert into app_role_action (role_id, action_id)
select ra.role_id, n.id
from (values ('market:read', 'news:read'), ('user:manage', 'user:role'), ('user:manage', 'user:plan'), ('user:manage', 'user:status')) as s (old, new)
join app_action o on o.code = s.old
join app_role_action ra on ra.action_id = o.id
join app_action n on n.code = s.new
on conflict do nothing;
delete from app_action where code = 'user:manage';

update app_action a set name = v.name, menu_id = m.id, builtin = true
from (values ('market:read', '/', '查看行情与分析'), ('news:read', '/news', '查看资讯'), ('question:ask', '/ask', '提问'),
             ('task:use', '/tasks', '使用定时提醒'), ('message:read', '/messages', '查看消息'),
             ('question:answer', '/admin/questions', '查看并回复'), ('broadcast:send', '/admin/broadcast', '起草并群发'),
             ('content:manage', '/admin/content', '管理证券与资讯来源'),
             ('user:read', '/admin/users', '查看用户'), ('user:role', '/admin/users', '分配角色'),
             ('user:plan', '/admin/users', '调整套餐'), ('user:status', '/admin/users', '停用与恢复'),
             ('role:read', '/admin/roles', '查看角色'), ('role:manage', '/admin/roles', '新增、修改、删除角色'),
             ('menu:read', '/admin/menus', '查看菜单与操作'), ('menu:manage', '/admin/menus', '新增、修改、删除菜单与操作')
     ) as v (code, path, name)
join app_menu m on m.path = v.path
where a.code = v.code;

alter table app_action alter column menu_id set not null;
alter table app_action alter column name set not null;
alter table app_action drop column description;
create index ix_action_menu on app_action (menu_id);

-- ADMIN 始终拥有全部操作
insert into app_role_action (role_id, action_id)
select r.id, a.id from app_role r cross join app_action a where r.code = 'ADMIN'
on conflict do nothing;
