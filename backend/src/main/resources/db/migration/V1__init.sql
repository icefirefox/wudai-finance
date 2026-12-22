-- 用户与套餐
create table app_user (
  id                bigint generated always as identity primary key,
  email             varchar(254) not null, -- 统一保存为小写
  password_hash     varchar(200) not null,
  display_name      varchar(60)  not null,
  enabled           boolean      not null default true,
  plan              varchar(16)  not null default 'FREE',
  plan_expires_at   timestamptz,
  extra_task_quota  int          not null default 0 check (extra_task_quota >= 0),
  time_zone         varchar(64)  not null default 'Asia/Shanghai',
  email_verified    boolean      not null default false,
  digest_opt_in     boolean      not null default false,
  unsubscribe_token varchar(64)  not null unique,
  created_at        timestamptz  not null default now()
);
alter table app_user add constraint uk_app_user_email unique (email);

-- RBAC：用户 → 角色 → 权限。权限码由代码检查，只能通过迁移新增
create table app_permission (
  id          bigint generated always as identity primary key,
  code        varchar(100) not null unique,
  description varchar(500)
);

create table app_role (
  id          bigint generated always as identity primary key,
  code        varchar(50)  not null unique,
  name        varchar(100) not null,
  description varchar(500),
  builtin     boolean      not null default false,
  created_at  timestamptz  not null default now()
);

create table app_role_permission (
  role_id       bigint not null references app_role (id) on delete cascade,
  permission_id bigint not null references app_permission (id) on delete cascade,
  primary key (role_id, permission_id)
);

create table app_user_role (
  user_id bigint not null references app_user (id) on delete cascade,
  role_id bigint not null references app_role (id) on delete cascade,
  primary key (user_id, role_id)
);
create index ix_user_role_role on app_user_role (role_id);

insert into app_permission (code, description) values
  ('market:read',     '查看行情、技术分析与资讯'),
  ('question:ask',    '提交问题并查看自己的回复'),
  ('task:use',        '管理自己的定时任务'),
  ('message:read',    '查看自己的站内消息'),
  ('question:answer', '处理用户提问'),
  ('broadcast:send',  '群发消息'),
  ('content:manage',  '管理证券与资讯来源'),
  ('user:read',       '查看用户列表'),
  ('user:manage',     '分配角色、调整套餐、停用账号'),
  ('role:read',       '查看角色与权限'),
  ('role:manage',     '管理角色');

insert into app_role (code, name, description, builtin) values
  ('USER',   '普通用户', '注册后的默认角色', true),
  ('EDITOR', '运营编辑', '处理提问、群发消息、管理内容，不能管理用户', true),
  ('ADMIN',  '管理员',   '拥有全部权限', true);

insert into app_role_permission (role_id, permission_id)
select r.id, p.id from app_role r, app_permission p
where r.code = 'ADMIN'
   or (r.code = 'USER' and p.code in ('market:read', 'question:ask', 'task:use', 'message:read'))
   or (r.code = 'EDITOR' and p.code in ('question:answer', 'broadcast:send', 'content:manage'));

create table email_token (
  token_hash varchar(64) primary key,
  user_id    bigint not null references app_user (id) on delete cascade,
  expires_at timestamptz not null
);

-- 证券与日线
create table instrument (
  id         bigint generated always as identity primary key,
  symbol     varchar(24)  not null,
  exchange   varchar(24)  not null default '',
  name       varchar(120) not null,
  currency   varchar(8)   not null default '',
  provider   varchar(24)  not null,
  active     boolean      not null default true,
  synced_at  timestamptz,
  sync_error varchar(300),
  unique (symbol, exchange)
);

create table daily_bar (
  instrument_id bigint not null references instrument (id) on delete cascade,
  trade_date    date   not null,
  open          numeric(18, 6) not null,
  high          numeric(18, 6) not null,
  low           numeric(18, 6) not null,
  close         numeric(18, 6) not null,
  volume        bigint not null default 0,
  primary key (instrument_id, trade_date)
);

create table watch_item (
  user_id       bigint not null references app_user (id) on delete cascade,
  instrument_id bigint not null references instrument (id) on delete cascade,
  created_at    timestamptz not null default now(),
  primary key (user_id, instrument_id)
);

-- 资讯：category = NEWS 新闻 / LISTING 新股上市 / FILING 上市公司公告
create table feed_source (
  id         bigint generated always as identity primary key,
  name       varchar(100) not null,
  url        varchar(1000) not null unique,
  category   varchar(16) not null,
  enabled    boolean not null default true,
  fetched_at timestamptz,
  last_error varchar(300)
);

create table article (
  id            bigint generated always as identity primary key,
  source_id     bigint references feed_source (id) on delete set null,
  source_name   varchar(100) not null,
  category      varchar(16) not null,
  title         varchar(500) not null,
  url           varchar(1000) not null,
  url_hash      varchar(64) not null unique,
  excerpt       text not null default '',
  published_at  timestamptz not null,
  collected_at  timestamptz not null default now(),
  ai_status     varchar(16) not null default 'PENDING',
  ai_attempts   int not null default 0,
  ai_summary    text,
  ai_sentiment  varchar(16),
  ai_importance int,
  symbols       varchar(300) not null default ''
);
create index ix_article_category_time on article (category, published_at desc);
create index ix_article_ai on article (ai_status, published_at desc);

-- 用户提问：先进入后台，由运营整理后回复
create table question (
  id            bigint generated always as identity primary key,
  user_id       bigint not null references app_user (id) on delete cascade,
  instrument_id bigint references instrument (id) on delete set null,
  content       varchar(2000) not null,
  status        varchar(16) not null default 'OPEN',
  ai_draft      text,
  answer        text,
  created_at    timestamptz not null default now(),
  answered_at   timestamptz
);
create index ix_question_status on question (status, created_at);
create index ix_question_user on question (user_id, created_at desc);

-- 定时任务
create table reminder_task (
  id            bigint generated always as identity primary key,
  user_id       bigint not null references app_user (id) on delete cascade,
  instrument_id bigint references instrument (id) on delete set null,
  title         varchar(100) not null,
  question      varchar(1000) not null,
  frequency     varchar(16) not null,
  run_time      time not null,
  day_of_week   int check (day_of_week between 1 and 7),
  run_date      date,
  time_zone     varchar(64) not null,
  via_email     boolean not null default false,
  via_inbox     boolean not null default true,
  enabled       boolean not null default true,
  next_run_at   timestamptz,
  last_run_at   timestamptz,
  created_at    timestamptz not null default now(),
  check (via_email or via_inbox)
);
create index ix_task_due on reminder_task (next_run_at) where enabled;
create index ix_task_user on reminder_task (user_id);

-- 每次触发一条；唯一键保证同一时刻不会重复执行
create table task_run (
  id           bigint generated always as identity primary key,
  task_id      bigint not null references reminder_task (id) on delete cascade,
  scheduled_at timestamptz not null,
  status       varchar(16) not null default 'PENDING',
  attempts     int not null default 0,
  locked_until timestamptz,
  error        varchar(300),
  unique (task_id, scheduled_at)
);
create index ix_run_pending on task_run (status, scheduled_at);

-- 消息：in_inbox 控制站内是否显示，email_status 同时是邮件发件箱
create table message (
  id                 bigint generated always as identity primary key,
  user_id            bigint not null references app_user (id) on delete cascade,
  kind               varchar(16) not null,
  title              varchar(200) not null,
  body               text not null,
  in_inbox           boolean not null default true,
  read_at            timestamptz,
  email_status       varchar(16) not null default 'NONE',
  email_attempts     int not null default 0,
  email_next_attempt timestamptz,
  email_error        varchar(300),
  created_at         timestamptz not null default now()
);
create index ix_message_inbox on message (user_id, created_at desc) where in_inbox;
create index ix_message_email on message (email_next_attempt) where email_status = 'PENDING';
