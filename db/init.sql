-- hayes-admin v0.1 初始化脚本（幂等，可重复执行）
-- 执行：mysql -uroot -proot < db/init.sql
-- 初始账号：admin / admin123（密码列先写 PLACEHOLDER，首次启动由 DataInitializer 生成 BCrypt 哈希）

CREATE DATABASE IF NOT EXISTS `hayes_admin`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

USE `hayes_admin`;

CREATE TABLE IF NOT EXISTS `sys_user` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username`        VARCHAR(32)     NOT NULL                COMMENT '登录名',
  `password`        VARCHAR(100)    NOT NULL                COMMENT 'BCrypt 哈希',
  `nickname`        VARCHAR(32)     DEFAULT NULL            COMMENT '显示名',
  `avatar`          VARCHAR(255)    DEFAULT NULL,
  `email`           VARCHAR(64)     DEFAULT NULL,
  `phone`           VARCHAR(20)     DEFAULT NULL,
  `status`          TINYINT         NOT NULL DEFAULT 1      COMMENT '1 启用 0 停用',
  `last_login_time` DATETIME(3)     DEFAULT NULL,
  `last_login_ip`   VARCHAR(64)     DEFAULT NULL,
  `remark`          VARCHAR(255)    DEFAULT NULL,
  `create_by`       BIGINT          NOT NULL DEFAULT 0,
  `create_time`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `update_time`     DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `is_deleted`      TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户';

CREATE TABLE IF NOT EXISTS `sys_role` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(32)     NOT NULL              COMMENT '角色标识，如 admin',
  `name`        VARCHAR(32)     NOT NULL              COMMENT '角色名',
  `sort`        INT             NOT NULL DEFAULT 0,
  `status`      TINYINT         NOT NULL DEFAULT 1,
  `remark`      VARCHAR(255)    DEFAULT NULL,
  `create_by`   BIGINT          NOT NULL DEFAULT 0,
  `create_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `update_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `is_deleted`  TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色';

CREATE TABLE IF NOT EXISTS `sys_menu` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `parent_id`   BIGINT          NOT NULL DEFAULT 0   COMMENT '0 为根',
  `name`        VARCHAR(32)     NOT NULL,
  `type`        TINYINT         NOT NULL DEFAULT 1   COMMENT '0 目录 1 菜单 2 按钮',
  `path`        VARCHAR(128)    DEFAULT NULL         COMMENT '前端路由',
  `component`   VARCHAR(128)    DEFAULT NULL         COMMENT '前端组件路径',
  `perms`       VARCHAR(64)     DEFAULT NULL         COMMENT '权限码 模块:资源:动作',
  `icon`        VARCHAR(32)     DEFAULT NULL,
  `sort`        INT             NOT NULL DEFAULT 0,
  `visible`     TINYINT         NOT NULL DEFAULT 1   COMMENT '1 显示 0 隐藏',
  `create_by`   BIGINT          NOT NULL DEFAULT 0,
  `create_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `update_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `is_deleted`  TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='菜单与权限';

CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `user_id` BIGINT UNSIGNED NOT NULL,
  `role_id` BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (`user_id`, `role_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户-角色';

CREATE TABLE IF NOT EXISTS `sys_role_menu` (
  `role_id` BIGINT UNSIGNED NOT NULL,
  `menu_id` BIGINT UNSIGNED NOT NULL,
  PRIMARY KEY (`role_id`, `menu_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='角色-菜单';

CREATE TABLE IF NOT EXISTS `oper_log` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT          DEFAULT 0,
  `username`    VARCHAR(32)     DEFAULT NULL,
  `module`      VARCHAR(32)     DEFAULT NULL           COMMENT '模块名',
  `action`      VARCHAR(32)     DEFAULT NULL           COMMENT '动作名',
  `method`      VARCHAR(8)      DEFAULT NULL           COMMENT 'HTTP 方法',
  `uri`         VARCHAR(255)    DEFAULT NULL,
  `params`      TEXT                                   COMMENT '脱敏后的入参 JSON',
  `ip`          VARCHAR(64)     DEFAULT NULL,
  `ua`          VARCHAR(255)    DEFAULT NULL,
  `cost_ms`     INT             DEFAULT NULL,
  `success`     TINYINT         NOT NULL DEFAULT 1,
  `error_msg`   VARCHAR(500)    DEFAULT NULL,
  `create_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志';

-- ---------- 种子数据 ----------
INSERT IGNORE INTO `sys_user` (`id`, `username`, `password`, `nickname`, `status`, `remark`)
VALUES (1, 'admin', 'PLACEHOLDER', '超级管理员', 1, '内置账号');

INSERT IGNORE INTO `sys_role` (`id`, `code`, `name`, `sort`, `remark`)
VALUES (1, 'admin', '超级管理员', 1, '拥有全部权限');

INSERT IGNORE INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1, 1);

INSERT IGNORE INTO `sys_menu`
(`id`, `parent_id`, `name`, `type`, `path`, `component`, `perms`, `icon`, `sort`, `visible`)
VALUES
(1,  0,  '系统管理', 0, '/system',        NULL,                  NULL,             'setting',      1, 1),
(10, 1,  '用户管理', 1, '/system/user',   'system/user/index',   'sys:user:list',  'user',         1, 1),
(11, 10, '新增用户', 2, NULL,             NULL,                  'sys:user:add',   NULL,           1, 1),
(12, 10, '编辑用户', 2, NULL,             NULL,                  'sys:user:edit',  NULL,           2, 1),
(13, 10, '删除用户', 2, NULL,             NULL,                  'sys:user:remove',NULL,           3, 1),
(20, 1,  '角色管理', 1, '/system/role',   'system/role/index',   'sys:role:list',  'peoples',      2, 1),
(21, 20, '新增角色', 2, NULL,             NULL,                  'sys:role:add',   NULL,           1, 1),
(22, 20, '编辑角色', 2, NULL,             NULL,                  'sys:role:edit',  NULL,           2, 1),
(23, 20, '删除角色', 2, NULL,             NULL,                  'sys:role:remove',NULL,           3, 1),
(30, 1,  '菜单管理', 1, '/system/menu',   'system/menu/index',   'sys:menu:list',  'tree-table',   3, 1),
(31, 30, '新增菜单', 2, NULL,             NULL,                  'sys:menu:add',   NULL,           1, 1),
(32, 30, '编辑菜单', 2, NULL,             NULL,                  'sys:menu:edit',  NULL,           2, 1),
(33, 30, '删除菜单', 2, NULL,             NULL,                  'sys:menu:remove',NULL,           3, 1),
(40, 1,  '操作日志', 1, '/system/log',    'system/log/index',    'sys:log:list',   'documentation',4, 1);

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(1,1),(1,10),(1,11),(1,12),(1,13),(1,20),(1,21),(1,22),(1,23),
(1,30),(1,31),(1,32),(1,33),(1,40);

-- ============================================================
-- v0.2 脚手架组件（幂等，可对已存在的库重复执行）
-- ============================================================

CREATE TABLE IF NOT EXISTS `sys_dict` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `type`        VARCHAR(64)     NOT NULL                COMMENT '字典类型，如 channel',
  `code`        VARCHAR(64)     NOT NULL                COMMENT '存储值',
  `label`       VARCHAR(64)     NOT NULL                COMMENT '显示名',
  `sort`        INT             NOT NULL DEFAULT 0,
  `status`      TINYINT         NOT NULL DEFAULT 1,
  `remark`      VARCHAR(255)    DEFAULT NULL,
  `create_by`   BIGINT          NOT NULL DEFAULT 0,
  `create_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `update_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `is_deleted`  TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_type_code` (`type`, `code`),
  KEY `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='数据字典';

CREATE TABLE IF NOT EXISTS `sys_config` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `cfg_key`     VARCHAR(64)     NOT NULL                COMMENT '参数键',
  `cfg_value`   VARCHAR(2000)   DEFAULT NULL            COMMENT '参数值',
  `name`        VARCHAR(64)     NOT NULL                COMMENT '参数名',
  `remark`      VARCHAR(255)    DEFAULT NULL,
  `create_by`   BIGINT          NOT NULL DEFAULT 0,
  `create_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `update_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `is_deleted`  TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cfg_key` (`cfg_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='参数配置';

CREATE TABLE IF NOT EXISTS `sys_login_log` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username`    VARCHAR(32)     DEFAULT NULL,
  `ip`          VARCHAR(64)     DEFAULT NULL,
  `ua`          VARCHAR(255)    DEFAULT NULL,
  `success`     TINYINT         NOT NULL DEFAULT 1,
  `msg`         VARCHAR(200)    DEFAULT NULL,
  `create_time` DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_ll_time` (`create_time`),
  KEY `idx_ll_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='登录日志';

CREATE TABLE IF NOT EXISTS `sys_file` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `origin_name`  VARCHAR(255)    NOT NULL               COMMENT '原始文件名',
  `store_name`   VARCHAR(128)    NOT NULL               COMMENT '磁盘文件名',
  `ext`          VARCHAR(16)     DEFAULT NULL,
  `size`         BIGINT          NOT NULL DEFAULT 0,
  `content_type` VARCHAR(128)    DEFAULT NULL,
  `path`         VARCHAR(500)    NOT NULL               COMMENT '相对路径 yyyyMM/xxx.ext',
  `create_by`    BIGINT          NOT NULL DEFAULT 0,
  `create_time`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `update_time`  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `is_deleted`   TINYINT         NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  KEY `idx_file_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='文件';

INSERT IGNORE INTO `sys_dict` (`type`, `code`, `label`, `sort`) VALUES
('project_status','plan','规划中',1),
('project_status','doing','进行中',2),
('project_status','done','已完结',3),
('project_status','pause','已暂停',4),
('channel','xhs','小红书',1),
('channel','xianyu','闲鱼',2),
('channel','weibo','微博超话',3),
('channel','taobao','淘宝',4),
('channel','pdd','拼多多',5),
('order_status','pending','待接单',1),
('order_status','doing','进行中',2),
('order_status','done','已交付',3),
('order_status','cancel','已取消',4);

INSERT IGNORE INTO `sys_config` (`cfg_key`, `cfg_value`, `name`, `remark`) VALUES
('app.name','hayes-admin','系统名称','页面标题用'),
('upload.max-size-mb','20','单文件上限(MB)','与 spring.servlet.multipart 保持一致'),
('login.fail-limit','5','登录失败次数上限','预留，未启用锁定');

INSERT IGNORE INTO `sys_menu`
(`id`, `parent_id`, `name`, `type`, `path`, `component`, `perms`, `icon`, `sort`, `visible`)
VALUES
(50, 1,  '字典管理', 1, '/system/dict',       'system/dict/index',       'sys:dict:list',      'dict',        5, 1),
(51, 50, '新增字典', 2, NULL,                 NULL,                      'sys:dict:add',       NULL,          1, 1),
(52, 50, '编辑字典', 2, NULL,                 NULL,                      'sys:dict:edit',      NULL,          2, 1),
(53, 50, '删除字典', 2, NULL,                 NULL,                      'sys:dict:remove',    NULL,          3, 1),
(60, 1,  '参数配置', 1, '/system/config',     'system/config/index',     'sys:config:list',    'edit',        6, 1),
(61, 60, '新增参数', 2, NULL,                 NULL,                      'sys:config:add',     NULL,          1, 1),
(62, 60, '编辑参数', 2, NULL,                 NULL,                      'sys:config:edit',    NULL,          2, 1),
(63, 60, '删除参数', 2, NULL,                 NULL,                      'sys:config:remove',  NULL,          3, 1),
(70, 1,  '登录日志', 1, '/system/login-log',  'system/login-log/index',  'sys:loginlog:list',  'logininfor',  7, 1),
(80, 1,  '文件管理', 1, '/system/file',       'system/file/index',       'sys:file:list',      'upload',      8, 1),
(81, 80, '上传文件', 2, NULL,                 NULL,                      'sys:file:upload',    NULL,          1, 1),
(82, 80, '删除文件', 2, NULL,                 NULL,                      'sys:file:remove',    NULL,          2, 1);

INSERT IGNORE INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES
(1,50),(1,51),(1,52),(1,53),
(1,60),(1,61),(1,62),(1,63),
(1,70),
(1,80),(1,81),(1,82);
