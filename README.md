# Hayes-admin v0.2

单人后台底座。单 Maven 模块、10 张表、38 个接口、53 个 Java 文件。
血缘：参照 Gitee `Marsfactory/mars-admin` 的**表结构与权限模型**，工程结构反着做（13 模块 → 1 模块）；功能取舍按「自己会反复写的那几段」定，不按 mars-admin 的功能清单抄。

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
| JDK | 编译 release 17；**运行用 `D:\System\JDK21`**（本机无 17，PATH 上的 27 未经 Boot 3.5 验证） |
| Spring Boot | 3.5.16 |
| MyBatis-Plus | 3.5.19（+ `mybatis-plus-jsqlparser`，缺了分页插件不可用） |
| Sa-Token | 1.46.0 |
| springdoc | **2.8.17**（3.x 只适配 Spring Boot 4，别升） |
| FastExcel | 1.3.0（EasyExcel 的维护分支，API 一致） |
| MySQL | 8.4 / 127.0.0.1:3306 / root / hayes_admin |
| Redis | **可选**。本机 `D:\System\Redis` 缺 `redis-server.exe`，当前走 Sa-Token 内存会话 |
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

初始账号：`admin / admin123`。`init.sql` 里密码是 `PLACEHOLDER`，首次启动由 `StartupRunner` 现算 BCrypt。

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

## 验证

```bat
netstat -ano | findstr :8081
curl --noproxy "*" http://127.0.0.1:8081/api/_ping
curl -I --noproxy "*" http://127.0.0.1:8081/api/swagger-ui/index.html
```

`--noproxy "*"` 必须带：本机会话代理指向 127.0.0.1:62222，不带会拿到 502 假失败。

## 二次开发套路

- **加一张业务表**：entity 继承 `BaseEntity` → mapper 继承 `BaseMapper` → service 写 5 个方法 → controller 抄 `DictController` 的骨架。
- **加导出**：抄 `UserController#export`，只改表头和 `row.add(...)`。
- **加文件上传**：直接 POST `/sys/file/upload` 拿 `id`，业务表存这个 id。
- **权限码**：`模块:资源:动作`；`sys_menu.type=2` 的 `perms` 就是按钮权限，前端用 `/auth/me` 返回的 `perms` 控制显隐。

## 与设计文档的偏离

1. **Redis 降级**：`redis-server.exe` 缺失 → 不引 `sa-token-redis-jackson`，会话存内存；`_ping` 的 `redis` 字段只做 200ms socket 探测，`false` 不阻塞。
2. **操作日志同步写**：省掉异步线程池，单条 insert 足够快，少一个丢日志的失败模式。
3. **接口 38 个而非 19 个**：v0.1 实际落地 21 个（漏算了用户详情、角色下拉），v0.2 加 17 个。
4. **密码不硬编码**：`init.sql` 写 `PLACEHOLDER`，启动时现算 BCrypt。
5. **字典用单表**：RuoYi 是 type + item 两表，单人场景一表够用，少一次 join。

## 不做

代码生成器 / 多租户 / 数据权限 / Quartz / WebSocket / IM / 支付 / 短信 / OSS 策略工厂 / uniapp / 部门岗位字典 / Flyway / 在线用户。
