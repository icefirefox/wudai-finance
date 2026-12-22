# 无待金融 / Wudai Finance

金融信息系统：收集资讯和上市动态，对股票做技术分析与形态识别，接收用户提问，按用户设定的时间提醒其关心的问题，并通过站内消息和邮件分发。

后端为 Java 21、Spring Boot 4.2、PostgreSQL 16；前端为 React 19、TypeScript、Vite，管理后台使用 Ant Design。Maven 打包时会自动构建前端，由后端一起提供，部署时只有一个 jar。

## 本地运行

需要 JDK 21、Maven 3.9 和 Docker（也可以用自己的 PostgreSQL 16）。

```bash
cp .env.example .env        # 填写数据库密码和 WUDAI_JWT_SECRET
docker compose up -d        # 数据库和测试邮箱
set -a; . ./.env; set +a
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

第一次启动会自动下载 Node 并安装前端依赖。打开 http://localhost:8080 注册账号，管理后台在 http://localhost:8080/admin/ ，两边共用登录。`demo` 配置会写入虚构的证券、行情和资讯，页面顶部有提示；正式使用时去掉它，并换一个空数据库。

设置管理员：先注册，再把邮箱填到 `WUDAI_BOOTSTRAP_ADMIN` 并重启，刷新后左侧出现“管理后台”入口。

修改前端时，保持后端运行，另开一个终端（需要 Node 22.12 或更高版本），改动会立即显示在 http://localhost:5173 和 http://localhost:5173/admin/ ：

```bash
cd frontend
npm ci
npm run dev
```

只改后端时，给 Maven 命令加 `-Dskip.frontend` 可以跳过前端构建。

接口文档在 `/swagger-ui.html`，上线时用 `WUDAI_API_DOCS_ENABLED=false` 关闭。测试邮箱在 http://localhost:8025 。

## 已实现

- 账号：邮箱注册、登录、邮箱验证；JWT 登录
- 权限：用户关联角色，角色关联菜单下的操作；后台可新建菜单、操作和角色，导航和按钮按权限显示
- 行情：K 线、均线、布林带、MACD、RSI、KDJ、ATR；吞没、锤子线、早晨之星与黄昏之星、双顶双底、头肩、突破、均线交叉等形态识别；自选股
- 资讯：定时抓取 RSS / Atom，按新闻、上市动态、公司公告分类；启用 AI 后自动写摘要、标注重要程度和影响方向
- 提问：用户提问进入后台，运营者可让系统汇总数据起草，修改后再发送，不会自动回复
- 提醒：可设一次、每天、工作日或每周执行，到点自动生成内容并发送。免费 10 个，付费 50 个，可再单独加数量
- 分发：站内消息、邮件（失败重试）、群发简报；简报邮件只发给订阅者并附退订链接
- 管理后台：工作台统计与趋势、提问处理、群发、证券、资讯来源、用户、角色、菜单；侧边菜单、面包屑、多标签页
- 界面：电脑和手机布局、深浅色、红涨绿跌或绿涨红跌

没有启用 AI 或调用失败时，草稿和提醒改用固定模板汇总行情与资讯。

## 未实现

- 在线支付：付费套餐由管理员在后台“用户管理”中手动开通
- 找回密码
- 盘中实时行情：目前按日线计算

## 尚未用真实服务验证

开发环境没有相应密钥或网络，以下只用本机模拟服务测试过，首次接入请先小范围试用：Claude、OpenAI 兼容接口、Twelve Data、真实邮件服务商、美联储和 SEC 的资讯源。

## 接入说明

| 项目 | 配置 | 注意 |
|---|---|---|
| 行情 | `WUDAI_MARKET_PROVIDER=twelvedata`、`TWELVEDATA_API_KEY` | 把行情展示给外部用户需要商业授权，见[价格页](https://twelvedata.com/pricing-business.md)。换其他数据商时实现 `market/client/MarketDataProvider` 接口 |
| AI | `WUDAI_AI_CLAUDE_ENABLED=true`、`ANTHROPIC_API_KEY` | 默认 `claude-opus-5-6`，该模型要求 30 天数据保留 |
| 邮件 | `WUDAI_MAIL_*`、`WUDAI_PUBLIC_URL` | 用户验证邮箱后才会收到邮件 |
| 资讯 | 后台“资讯来源” | [SEC 要求](https://www.sec.gov/os/accessing-edgar-data)填写 `WUDAI_FEED_USER_AGENT`；商业媒体的内容需先确认授权 |

全部配置见 `backend/src/main/resources/application.yml`。

部署多个实例时，只让一个实例保留 `WUDAI_JOBS_ENABLED=true`。

## 权限模型

用户、角色、操作是多对多关系，操作属于某个菜单（表 `app_user`、`app_role`、`app_action`、`app_menu`）。内置角色为 USER、EDITOR、ADMIN。

- 用户拥有菜单下任意一项操作，就能在导航中看到该菜单。修改角色后下一次请求立即生效。
- 接口用 `@PreAuthorize` 检查操作的权限码。在后台新建的操作会存库、可授权，但要在对应接口上检查这个权限码才会真正限制访问。
- 菜单分“用户端”和“管理后台”两组，后台页面的地址以 `/admin/` 开头，创建后不能换组。
- 新建的站内菜单需要有对应网页，否则显示“页面未开发”；外部链接（`https://`）可直接使用。
- ADMIN 始终拥有全部操作，新操作自动授予。其他人只能分配自己也拥有的操作，不能给自己提权。
- 内置菜单可以改名、排序、隐藏，内置操作可以改名，都不能删除。

开发新功能时：在 `Permissions` 增加权限码，用迁移写入 `app_action` 并归入菜单，同时授予 ADMIN。

## 测试

测试使用真实 PostgreSQL，需先建一个空库：

```bash
docker compose exec postgres createdb -U wudai wudai_finance_test
cd backend && TEST_DATASOURCE_PASSWORD=你设置的数据库密码 mvn test -Dskip.frontend
```

前端没有自动化测试，`npm run build` 会做类型检查。

## 代码结构

一个 Spring Boot 应用，按业务分模块，每个模块内部按 MVC 分层。代码在 `backend/src/main/java/com/wudaifinance/`：

| 模块 | 职责 | 使用的其他模块 |
|---|---|---|
| `account` | 注册登录、角色权限、套餐额度 | `mail` |
| `market` | 证券、行情、技术指标与形态识别 | `account` |
| `news` | 资讯来源、抓取、AI 摘要 | `account`、`market`、`ai` |
| `research` | 汇总行情与资讯，起草回答和简报 | `market`、`news`、`ai` |
| `question` | 用户提问与人工回复 | `account`、`market`、`research`、`message` |
| `reminder` | 定时提醒 | `account`、`market`、`research`、`message` |
| `dashboard` | 后台工作台的统计 | `account`、`question`、`reminder` |
| `broadcast` | 群发简报 | `account`、`research`、`message` |
| `message` | 站内消息与邮件分发 | `account`、`mail` |
| `mail`、`ai` | 邮件服务、大模型的接入 | 无 |
| `system` | 公开配置、健康检查 | `account`、`ai`、`mail` |
| `common` | 共用的异常、工具和基础配置 | 无 |

模块内的包（按需要设置，不是每个模块都有全部）：

| 包 | 内容 |
|---|---|
| `controller` | 接收请求、检查权限，只调用 service |
| `service` | 业务逻辑与事务 |
| `repository` | 数据库读写，只由 service 调用 |
| `entity`、`dto`、`model` | 数据表对象、接口的请求与返回、其他数据类型 |
| `api` | 提供给其他模块的接口，其他模块只能使用这个包 |
| `client`、`config`、`security` | 外部服务接入、模块配置、登录鉴权 |

`ArchitectureTest` 会检查这些规则：绕过 `api` 引用其他模块、出现循环依赖、跨层调用时测试失败。模块依赖写在各模块的 `package-info.java`。

前端在 `frontend/src`：

| 目录 | 内容 |
|---|---|
| `site` | 用户端，按业务分目录，页面在 `App.tsx` 登记 |
| `admin` | 管理后台，页面在 `pages.tsx` 登记，可选的菜单图标在 `icons.tsx` |
| `shared` | 两端共用的接口请求、登录状态、格式化和图表 |

新增后台页面：写好页面组件，在 `pages.tsx` 登记地址和权限码，再在后台“菜单管理”中新建同一地址的菜单。

构建结果写入 `backend/target/classes/static`，不提交到仓库。表结构在 `resources/db/migration`，提示词在 `resources/prompts`。
