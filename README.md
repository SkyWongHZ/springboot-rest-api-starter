# Spring Boot REST API Starter

面向业务开发的 Spring Boot REST API 脚手架。它保留通用基础能力和一个可删除的 User CRUD 示例，不包含 `springboot-demo` 的学生、班级、课程等业务。

## 技术栈

- Java 17、Spring Boot 2.7.18、Spring MVC
- MySQL 8.0、MyBatis-Plus 3.5.3、PageHelper 1.4.7
- Redis、Lettuce 连接池、Redis 有状态 opaque Token 鉴权
- BCrypt、Hibernate Validator、统一响应与全局异常
- traceId、SLF4J + Logback 请求日志
- Knife4j / Swagger 2
- JUnit 5、MockMvc、Maven Wrapper

MyBatis-Plus 只负责 CRUD 和 Wrapper，PageHelper 是项目唯一的分页执行方式。项目没有 JWT 依赖。

## 快速开始

启动前需要准备：

1. JDK 17。
2. 可连接的 MySQL 8.0 和 Redis。
3. 按下方“数据库表契约”自行创建三张表。
4. 首次启动时提供初始登录账号，或自行在账号表写入 BCrypt 密码散列。

仓库不提供 SQL 文件，也不会自动建表或升级表结构。Docker 不是必需条件。

### 方式一：使用可选 Compose

本机没有 MySQL、Redis 时可以启动开发容器：

```bash
docker compose up -d
```

默认端口和开发凭据如下：

| 服务 | 地址 | 开发配置 |
| --- | --- | --- |
| MySQL 8.0 | `127.0.0.1:13306` | 数据库 `rest_api_starter`，用户/密码 `starter` |
| Redis 7 | `127.0.0.1:16379` | 密码 `starter-redis` |

Compose 只提供服务和数据库，不执行建表 SQL。建表后启动应用：

```bash
AUTH_BOOTSTRAP_USERNAME=admin \
AUTH_BOOTSTRAP_PASSWORD='Starter@123' \
./mvnw spring-boot:run
```

第一次创建账号后，后续启动不再需要传入 bootstrap 变量。停止容器可执行 `docker compose down`，数据卷默认保留。

### 方式二：使用已有本机或远程服务

不运行 Compose，直接通过环境变量覆盖连接信息：

```bash
export DB_URL='jdbc:mysql://127.0.0.1:3306/rest_api_starter?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true'
export DB_USERNAME='your_username'
export DB_PASSWORD='your_password'
export REDIS_HOST='127.0.0.1'
export REDIS_PORT='6379'
export REDIS_PASSWORD='your_redis_password'

AUTH_BOOTSTRAP_USERNAME=admin \
AUTH_BOOTSTRAP_PASSWORD='Starter@123' \
./mvnw spring-boot:run
```

远程或云服务的真实地址和凭据只放在本机环境变量或部署平台密钥中，不提交到仓库。

Windows 使用相同的环境变量，并通过以下命令启动：

```bat
mvnw.cmd spring-boot:run
```

启动后访问：

- 健康示例：<http://localhost:18763/hello>
- Knife4j：<http://localhost:18763/doc.html>
- 登录接口：`POST /api/v1/auth/login`
- User CRUD：`/api/v1/users`

应用以前台进程运行，在终端按 `Ctrl+C` 停止。

## 数据库表契约

使用者自行用数据库管理工具创建表。Java 映射依赖以下字段；类型可以根据团队规范调整，但字段名和语义需要一致。

### `sys_user_account`

| 字段 | 建议类型 | 要求 |
| --- | --- | --- |
| `id` | BIGINT | 主键、自增 |
| `username` | VARCHAR(50) | 非空、唯一 |
| `display_name` | VARCHAR(100) | 非空 |
| `password_hash` | VARCHAR(100) | 非空，BCrypt 散列 |
| `status` | TINYINT | 非空，`1` 表示启用 |
| `last_login_ip` | VARCHAR(64) | 可空 |
| `last_login_time` | DATETIME | 可空 |
| `gmt_modify` | DATETIME | 非空 |
| `gmt_create` | DATETIME | 非空 |
| `deleted` | TINYINT | 非空，默认 `0`，逻辑删除标记 |

### `sys_auth_token`

| 字段 | 建议类型 | 要求 |
| --- | --- | --- |
| `id` | BIGINT | 主键、自增 |
| `user_id` | BIGINT | 非空、建立索引 |
| `token` | VARCHAR(128) | 非空、唯一 |
| `gmt_modify` | DATETIME | 非空 |
| `gmt_create` | DATETIME | 非空 |
| `deleted` | TINYINT | 非空，默认 `0`，逻辑删除标记 |

### `demo_user`

| 字段 | 建议类型 | 要求 |
| --- | --- | --- |
| `id` | BIGINT | 主键、自增 |
| `username` | VARCHAR(50) | 非空、唯一 |
| `display_name` | VARCHAR(100) | 非空 |
| `gmt_modify` | DATETIME | 非空 |
| `gmt_create` | DATETIME | 非空 |
| `deleted` | TINYINT | 非空，默认 `0`，逻辑删除标记 |

`demo_user` 只服务于可删除示例；新项目可以删除整个 `example.user` 包和该表。

## 登录与 CRUD 调用

登录：

```bash
curl -X POST 'http://localhost:18763/api/v1/auth/login' \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"Starter@123"}'
```

登录成功后，使用响应中的随机 `token`。支持 `token` 请求头或标准 Bearer 形式：

```bash
export STARTER_TOKEN='replace-with-login-token'

curl -X POST 'http://localhost:18763/api/v1/users' \
  -H "Authorization: Bearer ${STARTER_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"username":"starter-user","displayName":"Starter User"}'

curl 'http://localhost:18763/api/v1/users?pageNum=1&pageSize=10' \
  -H "Authorization: Bearer ${STARTER_TOKEN}"

curl 'http://localhost:18763/api/v1/users/1' -H "token: ${STARTER_TOKEN}"

curl -X PUT 'http://localhost:18763/api/v1/users/1' \
  -H "token: ${STARTER_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"username":"starter-user","displayName":"Updated User"}'

curl -X DELETE 'http://localhost:18763/api/v1/users/1' \
  -H "token: ${STARTER_TOKEN}"
```

鉴权默认开启：MySQL 保存 Token 白名单，Redis 保存 `token -> userId` 登录状态并在有效请求时滑动续期。同一账号再次登录会撤销旧 Token；退出登录同时删除 MySQL 和 Redis 状态；连续登录失败会在 Redis 中临时锁定。

## 响应与错误约定

业务接口统一返回：

```json
{
  "code": 1,
  "msg": "成功",
  "errorDetail": null,
  "data": {},
  "tid": "request-trace-id"
}
```

本脚手架与 `springboot-demo` 保持一致：参数错误、未登录、登录过期和业务异常仍返回 HTTP 200，由响应中的 `code` 表达结果；不存在的 HTTP 路由仍返回 404。调用方必须判断业务 `code`，不能只判断 HTTP 状态。

## 环境配置

- `dev`：默认环境，默认值与 `compose.yaml` 对齐，也可通过环境变量连接已有 MySQL/Redis。
- `prod`：生产基线，没有默认数据库或 Redis 凭据，Knife4j 默认关闭，要求显式 CORS，支持优雅停机和可调 Hikari 连接池。

生产启动示例：

```bash
SPRING_PROFILES_ACTIVE=prod \
DB_URL='jdbc:mysql://mysql.example.internal:3306/app' \
DB_USERNAME='app' \
DB_PASSWORD='replace-me' \
REDIS_HOST='redis.example.internal' \
REDIS_PORT='6379' \
REDIS_PASSWORD='replace-me' \
APP_CORS_ALLOWED_ORIGINS='https://app.example.com' \
java -jar target/springboot-rest-api-starter-0.0.1-SNAPSHOT.jar
```

## 项目结构与新增业务

```text
src/main/java/com/example/restapistarter
├── auth                 # 通用账号、Token、登录/退出/当前用户
├── common               # Response、分页、通用错误码
├── config               # Web、Redis、鉴权、Swagger 配置
├── exception            # 业务异常与统一异常处理
├── web                  # traceId、请求日志、鉴权上下文与拦截器
└── example/user         # 可删除的 User CRUD 完整示例
```

新增业务时可复制 `example/user` 的分层：

- Form：接收并校验请求参数。
- DO：映射数据库表，不直接作为接口响应。
- VO：控制对外返回字段。
- Mapper：MyBatis-Plus 基础 CRUD 和必要的定制 SQL。
- DAO：封装数据访问操作。
- Service：事务和业务规则。
- Controller：HTTP 协议、参数校验和统一响应。

通用失败通过 `BaseException` 抛出，由 `GlobalExceptionHandler` 转成 `Response`。示例业务错误码留在示例模块内，不污染公共错误枚举。

## 测试与构建

JUnit 不使用独立 `test` profile，直接读取 `dev`。运行测试前必须准备 MySQL、Redis 和上述三张表；测试使用唯一数据和 `@Transactional` 回滚，不执行删库、删表或清表 SQL。

```bash
./mvnw test
./mvnw clean package
```

Windows：

```bat
mvnw.cmd test
mvnw.cmd clean package
```

更多升级边界和取舍见[脚手架升级评估方案](docs/脚手架升级评估方案.md)。
