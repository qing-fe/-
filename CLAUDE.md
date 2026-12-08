# Red-Black 项目说明

## 项目概述

Red-Black 是一个面向学生的商户点评后端服务，包含用户登录（学号邮箱校验 + JWT）、商户与分类/标签、点评与回复、点赞、商户入驻审核、管理员审核等功能。

- 语言与框架：Java 17，Spring Boot 4.2.0，Spring MVC
- 数据访问：MyBatis-Plus 3.5.18（XML 映射文件位于 `src/main/resources/com/huang/redblack/mapper/`）
- 数据库：MySQL（库名 `red-black`），表结构见 `docs/sql/` 与 `sql/`
- 缓存：Redis（`spring-boot-starter-data-redis`，键名统一在 `commen/key/RedisKey.java` 中定义）
- 鉴权：JWT（jjwt 0.12.3），拦截器 `AuthInterceptor`，角色注解 `@StudentOnly`、`@AdminOnly`
- 接口文档：springdoc-openapi（Swagger UI）
- 工具库：Hutool 5.8.46、spring-security-crypto（密码加密）

## 目录结构

```
red-black/
├── pom.xml                      Maven 构建配置
├── CLAUDE.md                    本文件
├── .claude/agents/              项目级子代理定义（reviewer、backend-dev、frontend-dev、test-verifier）
├── docs/
│   ├── API-PROTOCOL.md          前后端 API 协议规范（统一响应结构、错误码）
│   └── sql/                     建表与迁移脚本（merchant-schema.sql、migration-v2.sql）
├── src/main/java/com/huang/redblack/
│   ├── RedBlackApplication.java 启动类
│   ├── controller/              HTTP 接口层，只做参数接收与返回，不写业务逻辑
│   ├── service/                 业务接口
│   │   └── impl/                业务实现
│   ├── mapper/                  MyBatis-Plus Mapper 接口
│   ├── pojo/
│   │   ├── entity/              数据库实体（与表一一对应）
│   │   ├── dto/                 请求参数对象
│   │   └── vo/                  返回给前端的视图对象
│   ├── config/                  Spring 配置（MyBatis-Plus、Redis、WebMvc）
│   └── commen/                  公共组件（注意目录名拼写为 commen）
│       ├── annotation/          @AdminOnly、@StudentOnly
│       ├── constant/            常量
│       ├── context/             LoginUser 与 LoginUserHolder（当前登录用户）
│       ├── exception/           BusinessException 与全局异常处理
│       ├── filter/              RequestFilter
│       ├── interceptor/         AuthInterceptor（鉴权）
│       ├── key/                 Redis 键名
│       ├── log/                 鉴权日志
│       ├── properties/          配置属性类（JWT、学校邮箱规则）
│       ├── result/              统一返回体 Result、分页 PageVO
│       └── utils/               工具类（IpUtils、CursorUtils）
├── src/main/resources/
│   ├── application.yaml         公共配置（激活 dev profile）
│   ├── application-dev.yaml     本地开发配置（已被 .gitignore 忽略，不入库）
│   └── com/huang/redblack/mapper/   XML 映射文件
└── src/test/java/com/huang/redblack/  测试（JwtTest、RedisTest 等）
```

## 分层约定

- 请求链路：`controller` → `service` → `mapper`。Controller 不直接调用 Mapper。
- 接口入参用 `pojo/dto`，出参用 `pojo/vo`，数据库实体只在 `service`/`mapper` 之间流转，不直接返回给前端。
- 统一返回使用 `commen/result/Result`；分页使用 `PageVO`。响应结构与错误码以 `docs/API-PROTOCOL.md` 为准。
- 业务错误抛出 `BusinessException`，由 `GlobalExceptionHandler` 统一转换，不在 Controller 里手写 try-catch。
- 需要登录的接口由 `AuthInterceptor` 校验 token；需要角色限制的方法加 `@StudentOnly` 或 `@AdminOnly`。当前登录用户从 `LoginUserHolder` 获取。
- Redis 键名必须在 `RedisKey` 中统一定义，不在业务代码中拼接字符串。

## 开发与运行

- JDK 17，使用本机 Maven 执行：`mvn compile`（或 `mvn test`）。项目当前未包含 Maven Wrapper。
- 启动前需要本地 MySQL 与 Redis 可用；数据库密码、JWT 密钥通过占位符 `${redblack.datasource.password}`、`${redblack.jwt.secret}` 注入，取值放在本地环境变量或 `application-dev.yaml` 中，二者都不得提交到仓库。
- 数据库结构变更：新增 SQL 脚本放入 `docs/sql/`，文件名体现版本或用途（如 `migration-v3.sql`），不要直接修改已执行过的脚本。
- 学号邮箱规则在 `application.yaml` 的 `redblack.school.email-pattern` 中配置。

## 代码规范

- 包名统一为 `com.huang.redblack`，新增类放入对应分层的包中。
- 实体、DTO、VO 使用 Lombok 注解，不手写 getter/setter。
- 不在仓库中新增 `.md` 文档，除非用户明确要求。
- 注释只写"为什么"，不解释代码在做什么。

## 禁止事项

- 不把密钥、密码、连接串写入任何受版本控制的文件。
- 不提交 `target/`、`.idea/`、`*.log`、`application-dev.yaml`（均已在 `.gitignore` 中）。
- 不修改已存在的 `docs/sql/` 脚本内容，需要变更时新增迁移脚本。
- 未经用户要求，不执行 `git commit`、`git push`、`git reset` 等改变版本历史的操作。

## 注意事项

- `docs/API-PROTOCOL.md` 中接口前缀为 `/api/qing`，以实际 Controller 的 `@RequestMapping` 为准，如有不一致应先确认再修改。
- 当前工作区存在较多未提交改动（商户审核、批量操作、游标分页相关），修改前先用 `git status` 确认，避免覆盖他人改动。
