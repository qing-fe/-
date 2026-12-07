# Red-Black 前后端 API 协议规范

> 版本：v1.3  
> 适用范围：Red-Black 项目所有前后端接口  
> 生效日期：2026-12-07
> 变更记录：
> - v1.3 游标绑定筛选上下文指纹与商家维度（切换筛选/商家携带旧游标一律 400，**Breaking Change**，旧格式游标全部失效）；商家评论列表响应扁平化（`list/pageSize/hasNext/nextCursor` 平铺顶层），`myReviews` 仅首页返回（**Breaking Change**）；补充前端去重/滚动恢复约定；补全商家列表 `keyword`/`categoryId`/`tagIds` 参数说明（`tagIds` 上限 10 个，超出 400）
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

| code | 含义 | 场景 |
|------|------|------|
| `401001` | Access Token 过期 | 前端应自动调用 `/refresh` |
| `401002` | Refresh Token 过期 | 需重新登录 |
| `401003` | Token 类型错误 | AT 被误用为 RT 或反之 |
| `401004` | 账号被锁定 | 登录失败次数过多 |
| `401005` | 登录状态异常 | RT 重放攻击，全部 Token 被吊销 |
| `401006` | 设备指纹不匹配 | 疑似盗用，需重新登录 |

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
GET /api/qing/merchants?pageSize=10 HTTP/1.1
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

### 7.1 分页方式：游标分页（Cursor-based / Keyset Pagination）

本项目所有**滑块加载**场景（商家列表、评论列表）统一使用**游标分页**，不使用传统 `pageNum` 偏移分页。

**为什么不用 pageNum？**

传统 `OFFSET/LIMIT` 在滑块加载时存在致命缺陷：新数据插入后，翻页会**漏数据**或**重复数据**。

```
T1 查第1页 OFFSET 0 LIMIT 3 → [A, B, C]
T2 插入新数据 D
T3 查第2页 OFFSET 3 LIMIT 3 → [E, F, G]  （D 被永久跳过）
```

游标分页通过记录"上一页最后一条的排序值 + id"作为锚点，确保无论中间插入多少新数据，下一页都**从锚点之后继续**，绝不漏、不重复。

### 7.2 游标绑定排序参数与筛选上下文

游标内部编码了 `sortField`、`sortOrder` 和**上下文指纹**：
- 商家列表：`keyword` / `categoryId` / `tagIds` / `status` 的哈希；
- 商家评论列表：`merchantId` 的哈希；
- 管理员评论列表：`status` 的哈希。

客户端**切换排序或筛选条件后必须重新请求第一页**（不带 `cursor`），携带旧游标请求会收到 `400`。

```
场景 1：用户先按评分排序翻到第3页，然后切换为"最新发布"
错误：携带评分排序的 cursor 去请求 createdAt 排序 → 400
正确：清空 cursor，重新请求第1页

场景 2：商家列表翻到第3页后修改关键词 / 分类 / 标签筛选
错误：携带旧 cursor 请求 → 400（旧游标指向旧结果集，静默使用会跳过新结果集前面的数据）
正确：清空 cursor，重新请求第1页

场景 3：拿商家 A 评论页的 cursor 请求商家 B 的评论页
错误：→ 400（评论游标绑定 merchantId）
正确：每个商家从第1页开始翻
```

后端在游标解码时严格校验：排序字段/方向、上下文指纹任一不匹配 → 直接返回 `400`，不会静默降级为第一页。

### 7.3 请求参数

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| `cursor` | string | 否 | — | 游标（第一页不传；后续页传入上一页返回的 `nextCursor`） |
| `pageSize` | int | 否 | 10 | 每页条数，最大 100 |
| `sortField` | string | 否 | `avgScore` | 排序字段（仅商家列表支持：`avgScore` / `reviewCount` / `createdAt`） |
| `sortOrder` | string | 否 | `desc` | 排序方向：`asc` / `desc` |
| `keyword` | string | 否 | — | 关键词（模糊匹配商家名称/地址；`%` `_` 按字面匹配，不会当通配符） |
| `categoryId` | int | 否 | — | 分类过滤 `category.id` |
| `tagIds` | int[] | 否 | — | 标签过滤（OR 语义：命中任一即可），最多 10 个，超出返回 `400` |

> 评论列表固定按 `createdAt DESC, id DESC` 排序，不支持 `sortField`。

### 7.4 响应结构

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [ ... ],
    "pageSize": 10,
    "hasNext": true,
    "nextCursor": "YXZnU2NvcmUsZGVzYywwLDIw"
  },
  "timestamp": "2026-11-26T14:30:00"
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `list` | array | 当前页数据列表 |
| `pageSize` | int | 每页条数 |
| `hasNext` | boolean | 是否还有下一页 |
| `nextCursor` | string / null | 下一页游标；`hasNext=false` 时为 `null` |

> 游标分页**不返回** `total`、`pages`、`pageNum`（字段不存在于 JSON 中），前端不要依赖它们做"共 X 页"展示。

**商家评论列表（`GET /api/qing/merchants/{merchantId}/reviews`）为同一扁平结构，首页额外多一个字段：**

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [ ... ],
    "pageSize": 10,
    "hasNext": true,
    "nextCursor": "...",
    "myReviews": [ ... ]
  },
  "timestamp": "2026-12-07T15:30:00"
}
```

| 字段 | 类型 | 说明 |
|------|------|------|
| `myReviews` | array / 省略 | 当前用户在该商家下的待审核/已驳回/已隐藏评论；**仅首页（不带 cursor 请求）返回**，翻页响应中该字段不存在，前端不要按页追加渲染 |

> v1.3 起评论列表不再嵌套 `page` 字段，与商家列表/管理员列表同构，前端统一按一套结构解析。

### 7.5 排序语义与限制

**商家列表：**

| 排序字段 | 数据库列 | 说明 |
|----------|----------|------|
| `avgScore` | `score_sum_half` | 按评分排序；注意评分会随新评论审核而变化，翻页过程中可能出现少量重复或跳过（"近似实时"语义） |
| `reviewCount` | `review_count` | 按评论数排序；同样会随新评论变化 |
| `createdAt` | `created_at` | 按创建时间排序；该字段不可变，翻页最稳定 |

**评论列表：**

固定按 `createdAt DESC`（评论提交时间）排序，而非审核通过时间。管理员通过一条旧评论时，它会出现在对应提交时间的列表位置，已翻过该位置的用户刷新前不会看到它。如果业务上需要"新通过的排在前面"，需额外增加 `approved_at` 字段并改用该字段排序。

### 7.6 前端滑块加载流程

```
1. 首次请求：不带 cursor，取第 1 页
2. 滚动到底 → 用上一页返回的 nextCursor 请求下一页
3. 重复 2，直到 hasNext=false，显示"没有更多了"
```

**要点：**
- 新数据**拼接**到列表尾部（`list = list.concat(newList)`），不是覆盖；
- 用 `hasNext` 判断是否继续，不要用 `nextCursor != null`（虽然等价，但 `hasNext` 更语义化）；
- 切换排序时**清空列表和 cursor**，重新请求第 1 页；
- 请求中需加 `loading` 标志，防止触底瞬间重复发请求；
- **按 `id` 去重后拼接**：快速滚动/网络重试可能让同一游标的响应到达两次，追加前先过滤列表中已存在的 id；
- 从详情页返回列表时，接口不提供恢复手段，前端自行缓存列表数据、cursor 与滚动位置（如路由 keep-alive / 组件缓存）；
- 滚动过程中数据变更（评论被修改/隐藏）不会自动同步已渲染条目，刷新策略由前端约定（常见做法：提供"回到顶部刷新"入口，重新请求第 1 页）。

---

## 8. 安全规范

### 8.1 敏感字段传输

| 场景 | 要求 |
|------|------|
| 密码传输 | 前端先用 **RSA 公钥加密**，后端私钥解密后再 **BCrypt 哈希** |
| Token 传输 | 使用 `Authorization` Header，**禁止放 URL 参数或 Body 中** |
| 验证码 | 仅用于校验，**禁止在响应中返回**真实验证码值 |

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

---

## 10. 文档维护

- **变更记录**：每次协议变更需在本文档顶部更新版本号，并在 Git Commit 中说明
- **兼容性**：字段删除/类型变更属于 **破坏性变更（Breaking Change）**，需提前通知前端
- **生效范围**：新增接口必须遵守本协议，存量接口逐步迁移

---

**文档维护人：** 后端团队  
**审核人：** 前端团队 + 后端 Team Leader  
**下次评审日期：** 2027-02-26