# Hayes-admin v0.2

![Java](https://img.shields.io/badge/Java-17-orange?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.19-blue?style=flat-square)
![Sa-Token](https://img.shields.io/badge/Sa--Token-1.46.0-coral?style=flat-square)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1?style=flat-square&logo=mysql&logoColor=white)
[![License: MITNC-1.0](https://img.shields.io/badge/License-MITNC--1.0-red.svg)](https://github.com/the-shop/mitnc/blob/main/LICENSE)
![Tables](https://img.shields.io/badge/tables-10-informational?style=flat-square)
![APIs](https://img.shields.io/badge/APIs-38-informational?style=flat-square)

单人后台底座。单 Maven 模块、10 张表、38 个接口、53 个 Java 文件。

血缘：参照 Gitee `Marsfactory/mars-admin` 的**表结构与权限模型**，工程结构反着做（13 模块 → 1 模块）；功能取舍按「自己会反复写的那几段」定，不按 mars-admin 的功能清单抄。

## 一张图看懂

```mermaid
flowchart LR
  C["浏览器 / 小程序"] -->|"hayes-token"| W

  subgraph APP["hayes-admin.jar · 单模块"]
    direction LR
    W["web 包<br/>Controller + 权限码"]
    S["service 包<br/>业务 / 事务边界"]
    M["mapper 包<br/>MyBatis-Plus"]
    W --> S --> M
  end

  W -.-> SEC["Sa-Token<br/>登录态 + perms"]
  S -.-> FS[("uploads/yyyyMM/")]
  M --> DB[("MySQL 8.4<br/>hayes_admin")]
  APP -.-> DOC["springdoc<br/>/api/swagger-ui"]
```

上游 Mars-Admin 同样的链路要穿过 `mars-ui → mars-admin-api → mars-core → mars-infra` 四层、13 个 maven 模块；这里压成 1 个 jar，改一个字段不用跨模块。

## 鉴权与请求链路

```mermaid
sequenceDiagram
  autonumber
  participant C as 前端
  participant I as SaInterceptor
  participant H as Controller
  participant S as Service
  participant D as MySQL

  C->>I: POST /auth/login
  Note over I: /auth/login 在免登录白名单
  I->>H: 放行
  H->>S: login(username, password, ip, ua)
  S->>D: sys_user 查用户 + BCrypt 校验
  S->>D: 写 sys_login_log
  S-->>C: { token, expire: 604800 }

  C->>I: GET /sys/user/page  hayes-token
  I->>I: checkLogin + @SaCheckPermission("sys:user:list")
  alt 无权限
    I-->>C: code 403 + 缺失的权限码
  else 有权限
    I->>H: 放行
    H->>S: page(page, size, keyword)
    S->>D: SELECT ... LIMIT 200
    H-->>C: { total, records }
  end
```

权限码规则 `模块:资源:动作`，`admin` 角色直接拿通配 `*:*:*`，不逐条查菜单。

## 数据模型

```mermaid
erDiagram
  sys_user   ||--o{ sys_user_role : "持有"
  sys_role   ||--o{ sys_user_role : "被授予"
  sys_role   ||--o{ sys_role_menu : "分配"
  sys_menu   ||--o{ sys_role_menu : "被分配"
  sys_user   ||--o{ oper_log     : "产生"
  sys_user   ||--o{ sys_file     : "上传"

  sys_user {
    bigint id PK
    string username UK
    string password "BCrypt"
    int    status "1启用 0停用"
    datetime last_login_time
  }
  sys_role {
    bigint id PK
    string code UK "admin / viewer"
    int    status
  }
  sys_menu {
    bigint id PK
    bigint parent_id "0为根"
    int    type "0目录 1菜单 2按钮"
    string perms "sys:user:add"
  }
  sys_dict {
    string type "channel / order_status"
    string code UK
    string label
  }
  sys_config {
    string cfg_key UK
    string cfg_value
  }
  sys_login_log {
    string   username
    int      success "1成功 0失败"
    string   msg
  }
  oper_log {
    string module
    string action
    string params "已脱敏"
    int    cost_ms
  }
  sys_file {
    string origin_name
    string path "yyyyMM/uuid.ext"
    bigint size
  }
```

字典是单表（`type + code` 唯一），RuoYi 那种 type/item 两表结构在单人场景多一次 join 没有收益。

## 组件清单（v0.2）

| 组件 | 状态 | 为什么留 |
|---|---|---|
| 认证 / 用户 / 角色 / 菜单（RBAC + 按钮级权限码） | v0.1 | 每个后台都要 |
| 操作日志（AOP，入参自动脱敏） | v0.1 | 出问题要能回溯 |
| 字典管理 `sys_dict` | v0.2 | 渠道、状态这类枚举，改数据不改代码 |
| 参数配置 `sys_config` | v0.2 | 改参数不重启，读走本地缓存 |
| 登录日志 `sys_login_log` | v0.2 | 与操作日志分开，排查撞库 |
| 文件上传下载 `sys_file` | v0.2 | 截图 / 票据 / 附件，本地磁盘 + 扩展名白名单 |
| Excel 导出 | v0.2 | `ExcelUtil.write(response, 文件名, sheet, 表头, 行)`，不建 VO |
| 接口文档 springdoc | v0.2 | `/api/swagger-ui/index.html` |
| CORS | v0.2 | 前端 5173 / 3000 直连，不配 proxy |

## 环境

| 项 | 值 |
|---|---|
| JDK | 编译 release 17；运行建议 21（Boot 3.5 已验证 17/21，27 未验证） |
| Spring Boot | 3.5.16 |
| MyBatis-Plus | 3.5.19（+ `mybatis-plus-jsqlparser`，缺了分页插件不可用） |
| Sa-Token | 1.46.0 |
| springdoc | **2.8.17**（3.x 只适配 Spring Boot 4，别升） |
| FastExcel | 1.3.0（EasyExcel 的维护分支，API 一致） |
| MySQL | 8.4 / 127.0.0.1:3306 / `hayes_admin`，账号走 `${DB_USER:root}` / `${DB_PASSWORD:root}` |
| Redis | **可选**。未接入时走 Sa-Token 内存会话，`_ping` 的 `redis` 字段只做 200ms 探测，`false` 不阻塞启动 |
| 端口 | 8081，context-path `/api` |
| 上传目录 | `./uploads/yyyyMM/uuid.ext`（改 `hayes-admin.upload-dir`） |

## 启动

```bat
mysql -uroot -proot < db\init.sql
mvn -q clean package -DskipTests
start.bat
```

`init.sql` 全程幂等（`CREATE TABLE IF NOT EXISTS` + `INSERT IGNORE`），**对已有库直接重跑即可升级**，会补出新表和种子菜单。

`start.bat` 先查 8081 占用，再用 `--server.port=8081` 压制宿主注入的 `SERVER__PORT`。

初始账号：`admin / admin123`。`init.sql` 里密码是 `PLACEHOLDER`，首次启动由 `StartupRunner` 现算 BCrypt —— 避免把不可验证的哈希写死进脚本。

## 接口（38）

请求头：`hayes-token: <登录返回的 token>`。

| 模块 | 接口 | 权限 |
|---|---|---|
| 认证 | POST `/auth/login` · POST `/auth/logout` · GET `/auth/me` | 登录 3 个 |
| 用户 | GET `/sys/user/page` · `/{id}` · `/{id}` PUT/DELETE · `/status` PUT · POST `/sys/user` · GET `/sys/user/export` | `sys:user:*` |
| 角色 | GET `/sys/role/page` · `/list` · POST · PUT `/{id}` · DELETE `/{id}` | `sys:role:*` |
| 菜单 | GET `/sys/menu/tree` · POST · PUT `/{id}` · DELETE `/{id}` | `sys:menu:*` |
| 字典 | GET `/sys/dict/page` · `/types` · `/{type}` · POST · PUT `/{id}` · DELETE `/{id}` | `sys:dict:*` |
| 参数 | GET `/sys/config/page` · `/{key}` · POST · PUT `/{id}` · DELETE `/{id}` | `sys:config:*` |
| 操作日志 | GET `/sys/log/page` · `/{id}` | `sys:log:list` |
| 登录日志 | GET `/sys/login-log/page` | `sys:loginlog:list` |
| 文件 | POST `/sys/file/upload` · GET `/sys/file/page` · `/{id}/download` · DELETE `/{id}` | `sys:file:*` |
| 自检 | GET `/_ping` | 免鉴权 |

读接口里 `/sys/dict/{type}`、`/sys/config/{key}`、`/sys/role/list`、`/sys/file/{id}/download` 只要登录即可，避免每加一个下拉或附件都去配权限。

接口文档：`http://127.0.0.1:8081/api/swagger-ui/index.html`

![Swagger UI](docs/images/swagger.png)

## 验证

```bat
netstat -ano | findstr :8081
curl --noproxy "*" http://127.0.0.1:8081/api/_ping
curl -I --noproxy "*" http://127.0.0.1:8081/api/swagger-ui/index.html
```

`_ping` 返回 `{code:0, mysql:true, port, users}` 即三层通。`--noproxy "*"` 建议带上：本机会话代理指向 127.0.0.1:62222，不带可能拿到 502 假失败。

## 二次开发套路

- **加一张业务表**：entity 继承 `BaseEntity` → mapper 继承 `BaseMapper` → service 写 5 个方法 → controller 抄 `DictController` 的骨架。
- **加导出**：抄 `UserController#export`，只改表头和 `row.add(...)`。
- **加文件上传**：直接 POST `/sys/file/upload` 拿 `id`，业务表存这个 id。
- **权限码**：`模块:资源:动作`；`sys_menu.type=2` 的 `perms` 就是按钮权限，前端用 `/auth/me` 返回的 `perms` 控制显隐。

## 与设计文档的偏离

1. **Redis 可选而非必需**：不引 `sa-token-redis-jackson` 时会话存内存，重启掉登录态；`_ping` 只做 socket 探测做健康提示。
2. **操作日志同步写**：省掉异步线程池，单条 insert 足够快，少一个丢日志的失败模式。
3. **接口 38 个而非 19 个**：v0.1 实际落地 21 个（漏算了用户详情、角色下拉），v0.2 加 17 个。
4. **密码不硬编码**：`init.sql` 写 `PLACEHOLDER`，启动时现算 BCrypt。
5. **字典用单表**：见上文数据模型。

## 不做

代码生成器 / 多租户 / 数据权限 / Quartz / WebSocket / IM / 支付 / 短信 / OSS 策略工厂 / uniapp / 部门岗位字典 / Flyway / 在线用户。

## License

[MITNC-1.0](LICENSE)
