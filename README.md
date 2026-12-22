# 无待金融 / Wudai Finance

金融信息系统：收集资讯和上市动态，对股票做技术分析与形态识别，接收用户提问，按用户设定的时间提醒其关心的问题，并通过站内消息和邮件分发。

后端为 Java 21、Spring Boot 4.2、PostgreSQL 16，网页由后端直接提供，不需要单独构建。

## 本地运行

需要 JDK 21、Maven 3.9 和 Docker（也可以用自己的 PostgreSQL 16）。

```bash
cp .env.example .env        # 填写数据库密码和 WUDAI_JWT_SECRET
docker compose up -d        # 数据库和测试邮箱
set -a; . ./.env; set +a
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

打开 http://localhost:8080 注册账号。`demo` 配置会写入虚构的证券、行情和资讯，页面顶部有提示；正式使用时去掉它，并换一个空数据库。

设置管理员：先注册，再把邮箱填到 `WUDAI_BOOTSTRAP_ADMIN` 并重启，重新登录后左侧出现“运营后台”。

接口文档在 `/swagger-ui.html`，上线时用 `WUDAI_API_DOCS_ENABLED=false` 关闭。测试邮箱在 http://localhost:8025 。

## 已实现

- 账号：邮箱注册、登录、邮箱验证；USER、EDITOR、ADMIN 三种角色，权限存数据库
- 行情：K 线、均线、布林带、MACD、RSI、KDJ、ATR；吞没、锤子线、早晨之星与黄昏之星、双顶双底、头肩、突破、均线交叉等形态识别；自选股
- 资讯：定时抓取 RSS / Atom，按新闻、上市动态、公司公告分类；启用 AI 后自动写摘要、标注重要程度和影响方向
- 提问：用户提问进入后台，运营者可让系统汇总数据起草，修改后再发送，不会自动回复
- 提醒：可设一次、每天、工作日或每周执行，到点自动生成内容并发送。免费 10 个，付费 50 个，可再单独加数量
- 分发：站内消息、邮件（失败重试）、群发简报；简报邮件只发给订阅者并附退订链接
- 界面：电脑和手机布局、深浅色、红涨绿跌或绿涨红跌

没有启用 AI 或调用失败时，草稿和提醒改用固定模板汇总行情与资讯。

## 未实现

- 在线支付：付费套餐由管理员在“用户”页手动开通
- 找回密码
- 盘中实时行情：目前按日线计算

## 尚未用真实服务验证

开发环境没有相应密钥或网络，以下只用本机模拟服务测试过，首次接入请先小范围试用：Claude、OpenAI 兼容接口、Twelve Data、真实邮件服务商、美联储和 SEC 的资讯源。

## 接入说明

| 项目 | 配置 | 注意 |
|---|---|---|
| 行情 | `WUDAI_MARKET_PROVIDER=twelvedata`、`TWELVEDATA_API_KEY` | 把行情展示给外部用户需要商业授权，见[价格页](https://twelvedata.com/pricing-business.md)。换其他数据商时实现 `MarketDataProvider` 接口 |
| AI | `WUDAI_AI_CLAUDE_ENABLED=true`、`ANTHROPIC_API_KEY` | 默认 `claude-opus-5-6`，该模型要求 30 天数据保留 |
| 邮件 | `WUDAI_MAIL_*`、`WUDAI_PUBLIC_URL` | 用户验证邮箱后才会收到邮件 |
| 资讯 | 后台“内容来源” | [SEC 要求](https://www.sec.gov/os/accessing-edgar-data)填写 `WUDAI_FEED_USER_AGENT`；商业媒体的内容需先确认授权 |

全部配置见 `backend/src/main/resources/application.yml`。

部署多个实例时，只让一个实例保留 `WUDAI_JOBS_ENABLED=true`。

## 测试

测试使用真实 PostgreSQL，需先建一个空库：

```bash
docker compose exec postgres createdb -U wudai wudai_finance_test
cd backend && TEST_DATASOURCE_PASSWORD=你设置的数据库密码 mvn test
```

## 代码结构

`backend/src/main/java/com/wudaifinance/` 按层划分：`controller`、`service`（指标和形态在 `service/analysis`）、`repository`、`entity`、`dto`、`client`（AI、行情、资讯、邮件的外部接口）、`config`、`security`。表结构在 `resources/db/migration`，提示词在 `resources/prompts`，网页在 `resources/static`。
