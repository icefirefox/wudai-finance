# 无待金融 / Wudai Finance

- 后端 Java 21 / Spring Boot，按业务分模块，模块内按 MVC 分层，说明见 README“代码结构”。
- 跨模块只使用对方的 `api` 包；新增依赖时同步修改 `package-info.java`。`ArchitectureTest` 不通过时改代码，不放宽规则。
- controller 只调用 service，repository 只由 service 调用，实体不出现在 controller 和 `api` 中。
- 前端统一用 React 和 TypeScript，在 `frontend/`：`src/site` 是用户端，`src/admin` 是管理后台（Ant Design），共用代码放 `src/shared`。不引入其他前端框架。
- 数据库结构只通过新增 Flyway 迁移修改，不改已发布的迁移文件。
- 不提交密钥、令牌或真实用户数据。
- 新增权限码时同时写迁移：归入菜单并授予 ADMIN，规则见 README“权限模型”。
- 数据归属取自登录身份，不接受客户端传来的用户 ID。
- AI 起草的提问回复必须由运营者确认后才能发送。
- 模拟行情必须在界面和消息里标明；分析内容附“不构成投资建议”。
- 接入新的行情或资讯来源前，先确认其授权允许对外展示。
- README 中已实现、未实现、未验证的内容分开写。
- 提交前运行 `mvn package`（含前端类型检查、构建和后端测试），并说明哪些检查没有运行。
