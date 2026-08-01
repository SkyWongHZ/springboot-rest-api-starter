# AGENTS.md

## 适用范围

本文件适用于本仓库全部目录。所有自动化代理和贡献者在修改代码前都应先阅读本文、`README.md` 和与任务相关的现有实现。

本仓库是可复用的 Spring Boot REST API 脚手架，不是具体业务项目。新增能力应保持通用、轻量、可替换；不要把 `springboot-demo`、`bjsm-cloud` 或其他项目的业务模型、协议、枚举、Redis Key 和部署细节复制进来。

用户的明确要求优先于本文；若需求会改变下述技术基线或架构边界，应先指出影响，再实施。

## 项目基线

- Java 17。
- Spring Boot 2.7.18、Spring MVC，继续使用 `javax.*` API，不迁移到 Spring Boot 3 / Jakarta，除非用户明确要求。
- Maven 单模块项目，使用仓库自带的 Maven Wrapper。
- 根包名：`com.example.restapistarter`。
- MySQL 8.0、MySQL Connector/J 8.0.33、HikariCP。
- MyBatis-Plus 3.5.3 负责基础 CRUD 和 Wrapper。
- PageHelper 1.4.7 是唯一的分页执行方案。
- Redis + Lettuce 连接池。
- MySQL Token 白名单 + Redis 登录状态组成有状态 opaque Token 鉴权。
- BCrypt 负责密码散列；项目没有 JWT，也没有完整的 Spring Security FilterChain。
- Hibernate Validator、统一响应、统一异常、traceId、SLF4J + Logback。
- Knife4j 3.0.3、Springfox Swagger 2。
- JUnit 5、MockMvc。

依赖版本以 `pom.xml` 为准。不要仅为追新而升级框架或替换依赖；版本升级应作为独立任务评估兼容性。

## 不可擅自改变的架构约束

### 环境与基础设施

- 只维护 `dev` 和 `prod` 两套 profile。
- 默认 profile 是 `dev`；JUnit 也直接使用 `dev`，不创建内部 `test` profile。
- 不重新引入 `local` profile、H2、SQLite、MongoDB、动态数据源或其他数据库适配，除非用户明确要求。
- MySQL 和 Redis 是当前运行依赖；Docker 不是运行依赖。
- `compose.yaml` 只是本地可选便利工具。应用必须仍可通过环境变量连接本机、团队或云端的 MySQL/Redis。
- `prod` 不得提供数据库、Redis、初始账号或其他敏感配置的默认值。
- 不提交真实域名、IP、数据库账号、密码、Token、AccessKey、证书、SSH 配置或个人环境文件。

### 数据库管理

- 仓库不提供建表 SQL，不自动建表，也不负责表结构迁移。
- 保持 `spring.sql.init.mode=never`。
- 不擅自引入 Flyway、Liquibase、Hibernate DDL 或启动时执行 SQL 的机制。
- 表结构由项目使用者维护；Java 映射发生变化时，同步更新 `README.md` 中的“数据库表契约”。
- 当前持久化实体遵循 `id`、`gmt_create`、`gmt_modify`、`deleted` 等字段约定，并使用 MyBatis-Plus 逻辑删除。
- 不执行删库、删表、清表或可能破坏共享开发库数据的验证命令。

### 数据访问与分页

- MyBatis-Plus 只负责 CRUD、Service/Mapper 能力和条件 Wrapper。
- PageHelper 负责分页，分页查询使用 `PageHelper.startPage(...)`、`PageInfo` 和 `PageWrapper`。
- 不同时启用 MyBatis-Plus 分页插件，不自行拼装第二套分页响应模型。
- Controller 不直接调用 Mapper；遵循 `Controller -> Service -> DAO -> Mapper`。
- 写操作和需要原子性的业务流程在 Service 层声明 `@Transactional`。
- 定制 SQL 优先放在 Mapper；DAO 负责封装数据访问语义，Service 负责业务规则。

### 鉴权与安全

- 保持 Redis 有状态 Token 鉴权，不改成 JWT，除非用户明确要求重新设计。
- MySQL `sys_auth_token` 保存 Token 白名单，Redis 保存 `token -> userId` 在线状态。
- 登录、重新登录、滑动续期、退出和失效逻辑集中在 `auth` 模块。
- 密码只保存 BCrypt 散列，禁止保存或记录明文密码。
- 禁止在日志、异常、响应、测试输出中打印密码、完整 Token、数据库凭据或 Redis 凭据。
- `/api/**` 默认需要登录，目前只有 `/api/v1/auth/login` 公开。新增公开接口必须显式加入排除规则并增加测试。
- 客户端可以使用 `token` 请求头或 `Authorization: Bearer <token>`；改变协议前应考虑兼容性。
- 新增 Redis Key 必须有稳定、项目级前缀，不复制其他业务项目的 Key。

### HTTP 与响应语义

- 业务接口统一返回 `Response<T>`，不要直接返回 DO、Map 或无约束 JSON。
- 当前兼容约定是：参数错误、鉴权失败和业务异常返回 HTTP 200，通过响应体 `code` 表示结果。
- 不存在的 HTTP 路由仍由框架返回 404。
- 不要在局部接口中擅自切换为另一套 HTTP 错误语义；若要调整，应统一修改异常处理、文档和全部测试。
- REST API 使用 `/api/v1/...` 路径。
- Form 接收并校验输入，DO 映射数据库，VO 控制输出，DTO 只用于内部跨层数据；不要混用。
- Controller 保持轻量，只处理协议、参数校验、调用 Service 和包装响应。
- 业务失败通过 `BaseException` 交给 `GlobalExceptionHandler` 处理。
- 跨模块通用错误码放入 `BaseStatusCodeEnum`；模块专属错误码不要污染公共枚举。

## 目录与新增业务规范

现有公共目录职责：

```text
src/main/java/com/example/restapistarter
├── auth                 # 通用登录、账号和 Token 状态
├── common               # 通用响应、查询和分页模型
├── config               # Web、Redis、鉴权和 Swagger 配置
├── exception            # 业务异常与统一异常处理
├── web                  # traceId、日志、鉴权上下文与拦截器
└── example/user         # 可删除的 User CRUD 示例
```

新增业务模块时参考 `example/user` 的分层，在独立领域目录中组织 `controller`、`service`、`dao`、`mapper` 和 `model`。不要把业务类放进 `common`、`config` 或 `web`。

保持以下代码风格：

- 优先使用构造器注入，不使用字段注入。
- 沿用现有 Java 命名和格式，不做与任务无关的全仓库格式化。
- 输入参数使用 Bean Validation；字符串入库前按现有风格做必要的 trim 和业务校验。
- DO 不直接暴露给接口；VO 通过明确转换方法构造。
- 日期时间继续使用 `LocalDateTime` 和项目统一时区设置。
- 新接口补充 Swagger 注解，并确保生产环境文档仍默认关闭。
- 保持请求日志只记录 traceId、方法、URI、状态和耗时，不记录请求体及鉴权头。

## 配置规范

- 通用配置放在 `application.properties`。
- 开发默认值放在 `application-dev.properties`，并与可选 Compose 配置保持一致。
- 生产配置放在 `application-prod.properties`，敏感项必须通过环境变量注入且不得提供回退密码。
- 多个相关配置项优先使用带校验的 `@ConfigurationProperties`，避免在业务代码中散落 `@Value`。
- 新增配置时同步更新 README 的启动说明和环境变量示例。
- 不提交本机专用配置文件；临时凭据只存在于当前 shell、IDE 私有运行配置或部署平台密钥中。

## 测试规范

- 使用 JUnit 5 和 MockMvc，测试包名与生产包名保持一致。
- 测试直接读取 `dev`，需要预先准备 MySQL 8.0、Redis 和 README 约定的表。
- 不要为了让测试脱离基础设施而偷偷增加 H2、test profile 或另一套 schema。
- 数据库测试使用唯一数据，写操作优先通过 `@Transactional` 回滚。
- Redis 不参与数据库事务；测试创建的 Token、登录失败计数和锁定 Key 必须显式清理。
- 测试不得清空共享表，不得假设数据库只有当前测试数据。
- 新增或修改接口至少覆盖主要成功路径、参数校验和鉴权失败路径；修改登录状态时覆盖重新登录、过期和退出。

常用命令：

```bash
# 有可用 MySQL、Redis 和表结构时
./mvnw test
./mvnw clean package

# 只验证编译和打包，不执行测试
./mvnw -DskipTests clean package

# 可选的本地基础设施
docker compose up -d
docker compose down
```

如果本机缺少 MySQL、Redis 或 Docker，应明确说明哪些测试未运行；不要伪造测试成功，也不要因此改变项目架构。

## 文档同步

以下变化必须同步文档：

- 启动命令、端口、环境变量或 profile 变化：更新 `README.md`。
- 数据库字段或表映射变化：更新 README 的数据库表契约。
- 技术选型或脚手架边界变化：更新 `docs/脚手架升级评估方案.md`。
- 后续可选能力变化：更新 `docs/后续脚手架完善路线.md`。

文档中的命令必须与当前仓库可执行方式一致，不把尚未实现的能力描述成现有能力。

## 默认不引入的能力

除非任务明确要求，否则不要新增：

- H2、SQLite、MongoDB、多数据源或数据库抽象层。
- JWT、OAuth2、完整 Spring Security 安全链或第三方登录。
- Flyway、Liquibase、自动建表或仓库 SQL 基线。
- Docker 强制启动脚本、Kubernetes、服务注册发现、消息队列。
- CI/CD、部署流水线、云厂商 SDK 和个人远程环境绑定。
- 与当前任务无关的大版本升级、全量重构或业务示例扩张。

## 完成标准

完成修改前至少执行并报告：

1. `git diff --check`。
2. 与改动直接相关的测试；条件允许时执行 `./mvnw test`。
3. 至少执行 `./mvnw -DskipTests clean package` 验证编译和打包。
4. 检查没有提交 `target/`、运行数据、IDE 文件、日志或真实凭据。
5. 检查 README、配置和实现没有相互矛盾。

保留用户已有改动，不覆盖与当前任务无关的文件；发现工作区混有其他修改时，只处理本次任务范围。
