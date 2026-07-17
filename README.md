# Spring Boot REST API Starter

一个可运行的轻量级 Spring Boot REST API 脚手架基线。当前仓库保留完整的用户 CRUD 示例，后续会按真实业务需求逐步补齐生产化能力。

> 当前状态：基础 CRUD 已可运行、可测试；分页、数据库迁移、生产环境配置、安全认证、缓存等能力尚未实现。详细边界和实施顺序见[后续脚手架完善路线](docs/后续脚手架完善路线.md)。

## 当前能力

- Java 17、Spring Boot 2.7.18、Spring MVC
- MyBatis-Plus 与 `DO -> Mapper -> DAO -> Service -> Controller` 分层
- Form 请求对象、VO 返回对象、Hibernate Validator 参数校验
- `Response<T>` 统一响应、业务异常与全局异常处理
- traceId 请求链路标识、SLF4J + Logback 请求日志
- Knife4j / Swagger 2 接口文档
- H2 本地文件数据库与测试内存数据库
- JUnit 5 + MockMvc CRUD 接口测试
- Maven Wrapper

## 快速启动

环境要求：JDK 17。首次执行会通过 Maven Wrapper 下载所需 Maven 与依赖。

```bash
./mvnw clean test
./mvnw spring-boot:run
```

启动后可访问：

- 健康示例：<http://localhost:18763/hello>
- Knife4j：<http://localhost:18763/doc.html>
- 用户接口：`/api/v1/users`

本地默认使用 `local` profile 和项目目录下的 H2 文件数据库，无需预先安装 MySQL。运行数据位于 `data/`，该目录不会提交到 Git。

## CRUD 示例

创建用户：

```bash
curl -X POST 'http://localhost:18763/api/v1/users' \
  -H 'Content-Type: application/json' \
  -d '{"username":"starter-user","displayName":"Starter User"}'
```

查询、修改和删除：

```bash
curl 'http://localhost:18763/api/v1/users/1'

curl -X PUT 'http://localhost:18763/api/v1/users/1' \
  -H 'Content-Type: application/json' \
  -d '{"username":"starter-user","displayName":"Updated User"}'

curl -X DELETE 'http://localhost:18763/api/v1/users/1'
```

也可以使用 Postman、Apifox、Knife4j 或 Vue/Axios 调用接口。Chrome Network 只会展示由浏览器页面实际发起的请求。

## 项目结构

```text
src/main/java/com/example/springbootdemo
├── controller       # HTTP 接口
├── service          # 业务逻辑
├── dao              # 数据访问封装
├── mapper           # MyBatis-Plus Mapper
├── model            # DO / Form / VO / 通用响应
├── exception        # 业务异常与全局异常
├── config           # Swagger 与 Web 配置
└── web              # traceId 与请求日志
```

该包名是示例命名。以本仓库创建实际项目时，应先替换 Maven 坐标、Java 包名、应用名和示例领域模型。

## 配置原则

- `local`：当前默认环境，使用 H2 文件数据库。
- `test`：自动测试环境，使用 H2 内存数据库。
- `dev/prod`：尚未加入；进入真实开发或部署前，通过环境变量提供通用 MySQL 配置。
- 不在仓库中提交 RDS 地址、账号、密码、JWT 密钥或其他敏感信息。

阿里云 RDS、JWT、Redis/Redisson 和动态数据源均不是基础模板的强制依赖，具体采用条件见[后续脚手架完善路线](docs/后续脚手架完善路线.md)。

## 开发命令

```bash
./mvnw clean test
./mvnw spring-boot:run
./mvnw clean package
```

## 发布说明

本仓库目前是内部完善阶段的公开代码基线，还不是正式版本。计划作为可复用模板发布前，需要完成路线文档中的 v1.0 验收项，并选择明确的开源许可证。
