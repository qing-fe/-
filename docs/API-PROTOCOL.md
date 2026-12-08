# Red-Black 前后端 API 协议规范

> 版本：v1.3  
> 适用范围：Red-Black 项目所有前后端接口  
> 生效日期：2026-11-26
> 变更记录：
> - v1.3 补充游标分页、评论状态流转、批量操作、错误处理约定；修正第 7 节分页描述；标注未实现的错误子码与验证码泄露问题
> - v1.2 对齐实际接口前缀 `/api/qing`、补充 ID 精度与时间格式规范、错误码补 405
> - v1.1 将响应字段 `message` 修正为 `message`

---

## 1. 通用响应协议

### 1.1 统一响应结构

所有接口（除文件下载等特殊场景外）必须返回统一的 JSON 结构：

```json
{
  "code": 200,
  "message": "success",
  "data": { ... },
  "timestamp": "2026-11-26T14:30:00"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `code` | int | 是 | 业务状态码，见 **第 4 章 错误码规范** |
| `message` | string | 是 | 提示信息 |
| `data` | any | 否 | 响应数据，可为对象/数组/null |
| `timestamp` | string | 是 | 响应时间，ISO 8601 格式（`yyyy-MM-dd'T'HH:mm:ss`） |

### 1.2 成功响应示例

**普通数据：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 10086,
    "username": "zhangsan"
  },
  "timestamp": "2026-11-26T14:30:00"
}
```

**列表数据：**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    { "id": 1, "username": "a" },
    { "id": 2, "username": "b" }
  ],
  "timestamp": "2026-11-26T14:30:00"
}
```

**无数据：**
```json
{
  "code": 200,
  "message": "success",
  "data": null,
  "timestamp": "2026-11-26T14:30:00"
}
```

### 1.3 失败响应示例

```json
{
  "code": 500,
  "message": "用户名或密码错误",
  "data": null,
  "timestamp": "2026-11-26T14:30:00"
}
```

---

## 2. 命名规范

### 2.1 分层命名约定

| 层级 | 语言/场景 | 命名规范 | 示例 |
|------|----------|---------|------|
| **前端变量** | JavaScript/TypeScript | 小驼峰（camelCase） | `userName`, `accessToken`, `createdAt` |
| **前端组件** | Vue/React | 大驼峰（PascalCase） | `UserCard`, `LoginForm` |
| **前端常量** | JavaScript/TypeScript | 全大写 + 下划线（UPPER_SNAKE_CASE） | `MAX_PAGE_SIZE`, `API_BASE_URL` |
| **后端 Java** | Java 类/字段 | 类：大驼峰，字段：小驼峰 | `UserService`, `accessToken` |
| **后端 URL** | RESTful API | 全小写 + 连字符/斜杠 | `/api/users`, `/api/auth/login` |
| **数据库表名** | MySQL | 全小写 + 下划线（snake_case） | `users`, `user_auth_logs` |
| **数据库字段** | MySQL | 全小写 + 下划线（snake_case） | `user_name`, `created_at` |
| **Redis Key** | Redis | 冒号分隔（全小写） | `user:token:10086`, `login:fail:13800138000` |
| **环境变量** | Shell/Docker | 全大写 + 下划线 | `JWT_SECRET`, `DB_PASSWORD` |

### 2.2 前后端传输字段命名

**JSON 传输时统一使用小驼峰（camelCase）：**

| 含义 | JSON 字段名 | ❌ 禁止写法 |
|------|------------|------------|
| 用户名 | `userName` | `user_name`, `UserName` |
| 访问令牌 | `accessToken` | `access_token`, `access-token` |
| 创建时间 | `createdAt` | `created_at`, `createdTime` |
| 头像地址 | `avatarUrl` | `avatar_url`, `avatarURL` |
| 验证码 | `verifyCode` | `verify_code`, `code` |

> ⚠️ **特殊说明**：当前项目中数据库实体类字段仍使用下划线（如 `created_at`），但对外暴露给前端的 VO/DTO 必须转换为驼峰命名。

---

## 3. HTTP 协议规范

### 3.1 请求方法

| 操作 | 方法 | 示例 |
|------|------|------|
| 查询 | `GET` | `GET /api/users` |
| 创建 | `POST` | `POST /api/users` |
| 更新（全量） | `PUT` | `PUT /api/users/10086` |
| 更新（部分） | `PATCH` | `PATCH /api/users/10086` |
| 删除 | `DELETE` | `DELETE /api/users/10086` |

### 3.2 请求头规范

| Header | 必填 | 说明 |
|--------|------|------|
| `Content-Type` | 条件 | 带 Body 的请求（POST/PUT）固定 `application/json`；GET/DELETE 可省略 |
| `Authorization` | 条件 | 受保护接口需携带：`Bearer <accessToken>` |
| `X-Refresh-Token` | 条件 | 刷新 / 登出时携带 Refresh Token |
| `X-Device-Id` | 否 | 预留：设备唯一标识（当前未实现） |
| `X-Request-Id` | 否 | 预留：请求追踪 ID（当前未实现） |

> 实际已生效的请求头只有 `Authorization` 和 `X-Refresh-Token` 两个；
> `X-Device-Id` / `X-Request-Id` 为规划字段，后端暂未读取。

### 3.3 URL 设计规范

```
/api/qing/{模块}/{资源}/{动作?}
```

- 统一前缀 `/api/qing`（**本项目实际前缀，不是 `/api`**）
- 资源名用复数名词
- 动作尽量用 HTTP 方法表达，特殊情况用动词
- 管理员接口统一挂 `/api/qing/admin/**` 下

**本项目实际模块前缀：**

| 模块 | 前缀 |
|------|------|
| 认证（验证码/登录/注册） | `/api/qing/login/**` |
| Token（刷新/登出） | `/api/qing/refresh`、`/api/qing/logout` |
| 用户 | `/api/qing/user/**` |
| 分类 | `/api/qing/categories` |
| 标签 | `/api/qing/tags` |
| 商家 | `/api/qing/merchants/**` |
| 评论（我的） | `/api/qing/reviews/**` |
| 商家下评论 | `/api/qing/merchants/{merchantId}/reviews` |
| 点赞 | `/api/qing/reviews/{reviewId}/like` |
| 回复 | `/api/qing/reviews/{reviewId}/replies` |
| 管理员-商家 | `/api/qing/admin/merchants/**` |
| 管理员-评论 | `/api/qing/admin/reviews/**` |

**示例：**
```
GET    /api/qing/login/sendCode             # 发送验证码
POST   /api/qing/login/email                # 邮箱验证码登录
POST   /api/qing/refresh                    # 刷新 Token
POST   /api/qing/logout                     # 退出登录
GET    /api/qing/merchants                  # 商家列表
GET    /api/qing/merchants/15               # 商家详情
POST   /api/qing/admin/reviews/10/approve   # 管理员通过评论
```

---

## 4. 错误码规范

### 4.1 HTTP 状态码 vs 业务状态码

| HTTP 状态码 | 场景 | 业务 code |
|------------|------|----------|
| `200 OK` | 正常响应 | 200 |
| `400 Bad Request` | 请求参数错误 | 400 |
| `401 Unauthorized` | 未登录或 Token 失效 | 401 |
| `403 Forbidden` | 无权访问 | 403 |
| `404 Not Found` | 资源不存在 | 404 |
| `500 Internal Server Error` | 服务端内部错误 | 500 |

### 4.2 业务状态码定义

| code | 含义 | 说明 |
|------|------|------|
| `200` | 成功 | 请求处理成功 |
| `400` | 请求参数错误 | 参数校验失败、格式错误 |
| `401` | 未授权 | Token 缺失、过期、无效 |
| `403` | 禁止访问 | 权限不足、账号被禁用 |
| `404` | 资源不存在 | 用户不存在、课程不存在 |
| `405` | 方法不支持 | 请求方法不匹配（如用 GET 调了 POST 接口） |
| `409` | 资源冲突 | 用户名已存在、邮箱已注册 |
| `429` | 请求过于频繁 | 验证码发送太频繁、刷接口限制 |
| `500` | 服务端错误 | 数据库异常、未知错误 |

### 4.3 认证相关扩展码

| code | 含义 | 实现状态 |
|------|------|---------|
| `401002` | Refresh Token 过期 | 已实现（刷新接口） |
| `401003` | Token 类型错误 | 已实现（刷新接口） |
| `401005` | 登录状态异常 | 已实现（刷新接口，RT 重放时全部 Token 被吊销） |
| `401001` | Access Token 过期 | 常量已定义，**当前未抛出**，过期统一返回 401 |
| `401004` | 账号被锁定 | 常量已定义，**当前未实现**（防刷限制见第 8.2 节，也未落实） |
| `401006` | 设备指纹不匹配 | 常量已定义，**当前未实现** |

> 前端不要依赖 `401001`、`401004`、`401006`。目前所有未认证场景统一为 HTTP 401，前端收到 401 时尝试刷新 Token，刷新失败再跳转登录。

---

## 5. Token 认证协议

### 5.1 双 Token 机制

| Token 类型 | 有效期 | 载体 | 用途 |
|------------|--------|------|------|
| **Access Token (AT)** | 2 小时 | `Authorization: Bearer xxx` | 访问业务接口 |
| **Refresh Token (RT)** | 7 天 | `X-Refresh-Token: xxx` | 换取新的 AT + RT |

### 5.2 登录成功响应

```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIs...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIs...",
    "tokenType": "Bearer",
    "expiresIn": 7200
  },
  "timestamp": "2026-11-26T14:30:00"
}
```

### 5.3 请求业务接口

```http
GET /api/qing/merchants?pageNum=1&pageSize=10 HTTP/1.1
Host: api.example.com
Authorization: Bearer eyJhbGciOiJIUzI1NiIs...
Content-Type: application/json
```

### 5.4 Token 刷新流程

**触发时机：**
- AT 过期（收到 401）
- AT 即将过期（剩余 < 10 分钟，前端主动刷新）

**刷新请求：**
```http
POST /api/qing/refresh HTTP/1.1
X-Refresh-Token: eyJhbGciOiJIUzI1NiIs...
```

**刷新响应（Rotation 策略）：**
```json
{
  "code": 200,
  "message": "刷新成功",
  "data": {
    "accessToken": "eyJhbGci...（新的）",
    "refreshToken": "eyJhbGci...（新的，旧的作废）",
    "tokenType": "Bearer",
    "expiresIn": 7200
  },
  "timestamp": "2026-11-26T14:30:00"
}
```

### 5.5 退出登录

```http
POST /api/qing/logout HTTP/1.1
Authorization: Bearer eyJhbGciOiJIUzI1NiIs...
X-Refresh-Token: eyJhbGciOiJIUzI1NiIs...
```

---

## 6. 数据类型规范

### 6.1 前后端传输类型映射

| 含义 | Java 类型 | JSON 类型 | 示例 |
|------|----------|----------|------|
| 自增 ID | `BigInteger` / `Long` | number | `10086` |
| 字符串 | `String` | string | `"zhangsan"` |
| 布尔值 | `Boolean` | boolean | `true`, `false` |
| 日期时间 | `LocalDateTime` | string | `"2026-11-26T14:30:00"` |
| 日期 | `LocalDate` | string | `"2026-11-26"` |
| 金额 | `BigDecimal` | string | `"99.99"`（避免浮点精度问题） |
| 枚举值 | `Integer` / `String` | number/string | `1` 或 `"ADMIN"` |

### 6.2 时间格式

**统一使用 ISO 8601 格式：**
- 日期时间：`yyyy-MM-dd'T'HH:mm:ss` → `"2026-11-26T14:30:00"`
- 日期：`yyyy-MM-dd` → `"2026-11-26"`
- 时间：`HH:mm:ss` → `"14:30:00"`

> ⚠️ 禁止使用时间戳（如 `1732617000000`）或自定义格式（如 `"2026/11/26"`）。

### 6.3 ID 精度（重要）

后端主键使用 `BigInteger`（对应 MySQL `bigint`，最大 2^63-1），而 JavaScript 的 `Number` 只能精确表示 2^53-1 以内的整数。当 ID 超过该范围时，前端拿到的数字会**丢失精度**。

**规范：**
- 前端解析大整数 ID 时，应使用字符串或 `BigInt` 处理，不要用普通 `Number`；
- 长期方案：后端在 VO 中将 `BigInteger`/`Long` 主键统一序列化为字符串（String）。

> ⚠️ 当前项目 ID 以 number 形式返回，ID 尚小不会出问题；但规范上应预留字符串化，避免未来踩坑。

### 6.4 时间序列化说明

后端 `LocalDateTime` 字段默认由 Jackson 序列化为 ISO 8601 格式，**可能携带纳秒**，如：

```
"2026-12-04T11:27:55.025772700"
```

前端应使用标准日期解析（`new Date(str)`、dayjs、`DateTimeFormatter`）读取，**不要手写固定格式字符串做字符串截取**，否则遇到不带毫秒的 `"2026-12-04T11:27:55"` 会解析失败。

---

## 7. 分页规范

本项目列表接口统一使用**游标分页**。`PageVO` 中的 `total`、`pages`、`pageNum` 字段仅在旧的页码分页中保留，当前列表接口不返回。

### 7.1 请求参数

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `pageSize` | int | 否 | 接口定义 | 每页条数，超过接口上限时按上限截断 |
| `cursor` | string | 否 | — | 上一页响应的 `nextCursor`，首页不传 |
| `sortField` / `sortOrder` | string | 否 | 接口定义 | 仅商家列表支持，见 7.4 |

### 7.2 响应结构

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [ ... ],
    "pageSize": 10,
    "hasNext": true,
    "nextCursor": "YXZnU2NvcmUsZGVzYyw..."
  },
  "timestamp": "2026-12-08T17:00:00"
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `list` | array | 当前页数据 |
| `pageSize` | int | 本页实际使用的条数 |
| `hasNext` | boolean | 是否还有下一页 |
| `nextCursor` | string / null | 下一页游标，`hasNext=false` 时为 null |

### 7.3 翻页流程

1. 首页不带 `cursor` 请求。
2. 若 `hasNext=true`，用 `nextCursor` 作为 `cursor` 请求下一页。
3. 直到 `hasNext=false` 结束。

游标规则：

- **不透明**：前端只能原样回传，不能解析、拼接或修改。
- **绑定上下文**：游标与排序字段、排序方向、商家 ID、筛选条件绑定。换任一项后必须丢弃旧游标，从第一页开始，否则返回 400。
- **只能向后翻**：不支持向前翻、跳页或按页码定位。
- **基于排序键定位**：游标记录的是末条数据的排序键（时间 + ID），不是偏移量。设计上翻页中插入的新数据不会导致重复，但这一点尚未用真实插入数据测试通过（见第 9 节）。
- 非法或空游标返回 400。

### 7.4 排序

- 商家列表支持 `sortField`（如 `avgScore`、`reviewCount`）和 `sortOrder`（`asc` / `desc`）。
- 同一游标换 `sortField` 或 `sortOrder` 会返回 400（已在测试中验证）。
- 评论列表固定按 `createdAt desc, id desc`，不接受排序参数。

---

## 8. 安全规范

### 8.1 敏感字段传输

| 场景 | 要求 |
|------|------|
| 密码传输 | 前端先用 **RSA 公钥加密**，后端私钥解密后再 **BCrypt 哈希** |
| Token 传输 | 使用 `Authorization` Header，**禁止放 URL 参数或 Body 中** |
| 验证码 | 仅用于校验，**禁止在响应中返回**真实验证码值。**当前 `POST /api/qing/login/sendCode` 违反此规定，验证码出现在响应的 `data` 字段中，正式环境必须移除（见第 9 节）** |

### 8.2 防刷限制

| 场景 | 限制策略 |
|------|---------|
| 登录失败 | 同一账号 5 次失败锁定 30 分钟 |
| 验证码发送 | 同一邮箱 60 秒内只能发送 1 次 |
| 接口访问 | 全局速率限制（如 100 次/分钟/IP） |

---

## 9. 附录：项目已知问题记录

> 以下问题将在后续版本中逐步修正：

| 问题 | 位置 | 说明 |
|------|------|------|
| 数据库字段下划线 | `Users.java`、`UserAuthLogs.java` 等 Entity | 实体字段用 `created_at` 等蛇形命名，若实体直接序列化会违反驼峰规范；应经 VO 转换 |
| 主键数字精度 | 所有 `BigInteger` 主键 | ID 以 number 返回，超过 JS 安全整数（2^53-1）会丢精度；建议 VO 层序列化为字符串 |
| **验证码在响应中返回（安全）** | `LoginController.sendCode`、`LoginServiceImpl.sendCode` | 接口把验证码放在 `data` 中返回，任何知道学校邮箱的人都能直接登录。**正式环境必须移除，验证码只通过邮件发送** |
| 401 子码未实现 | `ExceptionConstant` | `401001`、`401004`、`401006` 已定义但未抛出，见 4.3 节 |
| 429 未实现 | `ExceptionConstant.TOO_MANY_REQUESTS` | 验证码频率限制和全局速率限制（8.2 节）均未实现 |
| 游标插入场景未验证 | 商家评论列表 | 设计上翻页中插入不会重复，但测试时学生账号已有评论，插入请求返回 409，未能完成验证 |
| Redis 与 JWT 密钥曾明文出现在日志/对话中 | `application-dev.yaml` | 建议更换 Redis 密码与 JWT secret |

---

## 10. 评论与审核规范

### 10.1 评论状态

| 状态值 | 含义 | 谁可见 |
|--------|------|--------|
| `0` 待审核 | 学生发表或修改后 | 作者本人（在 `myReviews` 中） |
| `1` 已通过 | 管理员通过 | 所有人（计入商家统计） |
| `2` 已驳回 | 管理员驳回，含 `rejectReason` | 作者本人 |
| `3` 已隐藏 | 管理员隐藏 | 作者本人 |

> 状态值以 `MerchantConstant` 为准，上表数字为当前实现，前端应使用常量而非硬编码。

### 10.2 状态转换

| 操作 | 允许的前置状态 | 结果 | 统计影响 |
|------|--------------|------|---------|
| 学生发表 | 无评论 | 待审核 | 无 |
| 学生修改 | 任意 | 待审核，点赞清零、回复软删除 | 若原为已通过则扣减 |
| 管理员通过 | 待审核 | 已通过 | 增加 |
| 管理员驳回 | 待审核 | 已驳回 | 无 |
| 管理员隐藏 | 已通过 | 已隐藏 | 扣减 |
| 学生删除 | 任意 | 删除 | 若原为已通过则扣减 |

- 前置状态不满足时返回 **409**，`message` 为"状态已变更，请刷新后重试"，前端应刷新列表。
- 同一用户对同一商家只能有一条评论，重复发表返回 409。
- 修改会使点赞与回复失效，前端需要提示用户。

### 10.3 批量操作

批量接口（`/admin/reviews/batch/approve|reject|hide`）请求体为 `{ "ids": [...], "reason": "..." }`，响应为：

```json
{
  "code": 200,
  "data": {
    "successCount": 1,
    "failures": [ { "id": 44, "reason": "状态冲突（当前已隐藏，需要已通过）" } ]
  }
}
```

- 批量操作**可能部分成功**，HTTP 和业务码都是 200。前端必须检查 `failures`，逐条提示，不能只看 `code`。
- 单条失败不会回滚其它成功的条目。

### 10.4 点赞

- 点赞幂等：重复点赞返回"已点赞"，计数不变。
- 取消点赞同样幂等。
- 点赞数通过商家评论列表的 `likeCount` 和 `liked` 字段获取。

## 11. 文档维护

- **变更记录**：每次协议变更需在本文档顶部更新版本号，并在 Git Commit 中说明
- **兼容性**：字段删除/类型变更属于 **破坏性变更（Breaking Change）**，需提前通知前端
- **生效范围**：新增接口必须遵守本协议，存量接口逐步迁移

---

**文档维护人：** 后端团队  
**审核人：** 前端团队 + 后端 Team Leader  
**下次评审日期：** 2027-02-26