-- =============================================================
-- 光年云图 LightyearCloud 数据库初始化脚本
-- 依据《数据库设计.md》v0.5.2 生成
-- 存储引擎：InnoDB ｜ 字符集：utf8mb4 ｜ 适用：MySQL 5.7 / 8.0
--
-- 使用说明：
--   mysql -u 用户名 -p < 本文件   或在 Navicat / phpMyAdmin 中直接导入
--
-- 生成说明：
-- 1. 建表顺序已按外键依赖排好，整体一次性导入即可。
-- 2. 文档中与唯一约束重复的单列索引已省略（唯一索引本身即可充当索引，
--    如 images.file_hash、orders.order_no 等）。
-- 3. users.level_id 采用 TINYINT UNSIGNED，与 user_levels.id 保持类型一致，
--    否则外键无法建立。
-- 4. 文档预置数据中未给出的 NOT NULL 字段（user_levels.badge_color、
--    plans.max_file_size / max_batch_size）已用合理占位值补全，
--    相应 INSERT 处有注释，可按业务需要调整。
-- 5. created_at / updated_at 统一加 CURRENT_TIMESTAMP 默认值，
--    应用层未显式传值时也能正常写入。
-- =============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 数据库
-- -------------------------------------------------------------
CREATE DATABASE IF NOT EXISTS `lightyearcloud`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE `lightyearcloud`;

-- -------------------------------------------------------------
-- 清理旧表（支持重复导入，按依赖逆序）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS `usage_logs`;
DROP TABLE IF EXISTS `orders`;
DROP TABLE IF EXISTS `subscriptions`;
DROP TABLE IF EXISTS `image_albums`;
DROP TABLE IF EXISTS `albums`;
DROP TABLE IF EXISTS `images`;
DROP TABLE IF EXISTS `api_tokens`;
DROP TABLE IF EXISTS `oauth_accounts`;
DROP TABLE IF EXISTS `user_devices`;
DROP TABLE IF EXISTS `plans`;
DROP TABLE IF EXISTS `users`;
DROP TABLE IF EXISTS `user_levels`;
DROP TABLE IF EXISTS `system_settings`;

-- -------------------------------------------------------------
-- 1. user_levels — 段位等级配置表（无外部依赖，先建）
-- -------------------------------------------------------------
CREATE TABLE `user_levels` (
  `id`          TINYINT UNSIGNED NOT NULL COMMENT '等级 ID',
  `name`        VARCHAR(20)      NOT NULL COMMENT '等级名称：新手/入门/熟练/专家/大师/传说',
  `min_xp`      INT UNSIGNED     NOT NULL COMMENT '最低经验值',
  `max_xp`      INT UNSIGNED     NULL     COMMENT '最高经验值（最高级为 NULL）',
  `badge_color` VARCHAR(20)      NOT NULL COMMENT '徽章颜色（如 purple-400）',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '段位等级配置表';

-- -------------------------------------------------------------
-- 2. users — 用户主表
-- -------------------------------------------------------------
CREATE TABLE `users` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户 ID',
  `username`       VARCHAR(50)     NOT NULL COMMENT '登录用户名',
  `password_hash`  VARCHAR(255)    NOT NULL COMMENT 'bcrypt 密码哈希',
  `email`          VARCHAR(100)    NULL COMMENT '绑定邮箱',
  `email_verified` TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '邮箱是否验证',
  `phone`          VARCHAR(20)     NULL COMMENT '绑定手机号',
  `phone_verified` TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '手机是否验证',
  `avatar_url`     VARCHAR(255)    NULL COMMENT '头像 URL',
  `status`         TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1=正常 0=禁用 2=封禁',
  `level_id`       TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '当前段位',
  `xp`             INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '经验值（上传图片数）',
  `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `last_login_at`  DATETIME        NULL COMMENT '最后登录时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `uk_email` (`email`),
  UNIQUE KEY `uk_phone` (`phone`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_users_level` FOREIGN KEY (`level_id`) REFERENCES `user_levels` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '用户主表';

-- -------------------------------------------------------------
-- 3. user_devices — 登录设备表
-- -------------------------------------------------------------
CREATE TABLE `user_devices` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  `user_id`        BIGINT UNSIGNED NOT NULL COMMENT '所属用户',
  `device_type`    VARCHAR(20)     NOT NULL COMMENT 'desktop/mobile/tablet',
  `os`             VARCHAR(50)     NOT NULL COMMENT 'Windows/iOS/Android/macOS',
  `browser`        VARCHAR(50)     NOT NULL COMMENT 'Chrome/Safari/Edge',
  `ip_address`     VARCHAR(45)     NULL COMMENT 'IPv4/IPv6',
  `location`       VARCHAR(100)    NULL COMMENT '登录地点（如 广西贵港）',
  `user_agent`     VARCHAR(255)    NULL COMMENT '原始 UA',
  `is_current`     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否当前设备',
  `last_active_at` DATETIME        NOT NULL COMMENT '最后活跃时间',
  `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '首次登录时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_current` (`user_id`, `is_current`),
  CONSTRAINT `fk_devices_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '登录设备表';

-- -------------------------------------------------------------
-- 4. oauth_accounts — 第三方账号绑定表
-- -------------------------------------------------------------
CREATE TABLE `oauth_accounts` (
  `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '记录 ID',
  `user_id`          BIGINT UNSIGNED NOT NULL COMMENT '所属用户',
  `provider`         VARCHAR(20)     NOT NULL COMMENT 'github/google/weixin/qq',
  `provider_user_id` VARCHAR(100)    NOT NULL COMMENT '第三方平台用户 ID',
  `nickname`         VARCHAR(100)    NULL COMMENT '第三方昵称',
  `avatar_url`       VARCHAR(255)    NULL COMMENT '第三方头像',
  `access_token`     VARCHAR(255)    NULL COMMENT '加密存储的 Token',
  `created_at`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_provider` (`user_id`, `provider`),
  UNIQUE KEY `uk_provider_user` (`provider`, `provider_user_id`),
  CONSTRAINT `fk_oauth_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '第三方账号绑定表';

-- -------------------------------------------------------------
-- 5. images — 图片表
-- -------------------------------------------------------------
CREATE TABLE `images` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '图片 ID',
  `user_id`        BIGINT UNSIGNED NULL COMMENT '上传者（匿名上传为 NULL）',
  `filename`       VARCHAR(255)    NOT NULL COMMENT '存储文件名（UUID）',
  `original_name`  VARCHAR(255)    NOT NULL COMMENT '原始文件名',
  `file_hash`      VARCHAR(64)     NOT NULL COMMENT 'SHA-256，用于去重',
  `file_size`      BIGINT UNSIGNED NOT NULL COMMENT '文件大小（字节）',
  `mime_type`      VARCHAR(50)     NOT NULL COMMENT 'image/jpeg 等',
  `width`          INT UNSIGNED    NULL COMMENT '图片宽度（px）',
  `height`         INT UNSIGNED    NULL COMMENT '图片高度（px）',
  `storage_path`   VARCHAR(500)    NOT NULL COMMENT '存储路径（本地 / OSS）',
  `url`            VARCHAR(500)    NOT NULL COMMENT '访问直链',
  `is_private`     TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否私有',
  `is_compressed`  TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否压缩过',
  `view_count`     INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '浏览次数',
  `upload_ip`      VARCHAR(45)     NULL COMMENT '上传 IP',
  `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  `deleted_at`     DATETIME        NULL COMMENT '软删除时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_file_hash` (`file_hash`),
  KEY `idx_user` (`user_id`),
  KEY `idx_created` (`created_at`),
  KEY `idx_user_deleted` (`user_id`, `deleted_at`),
  CONSTRAINT `fk_images_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '图片表';

-- -------------------------------------------------------------
-- 6. albums — 图库 / 相册表
-- -------------------------------------------------------------
CREATE TABLE `albums` (
  `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '相册 ID',
  `user_id`        BIGINT UNSIGNED NOT NULL COMMENT '所属用户',
  `name`           VARCHAR(100)    NOT NULL COMMENT '相册名称',
  `description`    VARCHAR(500)    NULL COMMENT '描述',
  `cover_image_id` BIGINT UNSIGNED NULL COMMENT '封面图',
  `sort_order`     INT             NOT NULL DEFAULT 0 COMMENT '排序权重',
  `created_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_name` (`user_id`, `name`),
  CONSTRAINT `fk_albums_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_albums_cover` FOREIGN KEY (`cover_image_id`) REFERENCES `images` (`id`) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '图库 / 相册表';

-- -------------------------------------------------------------
-- 7. image_albums — 图片-相册关联表（多对多）
-- -------------------------------------------------------------
CREATE TABLE `image_albums` (
  `image_id` BIGINT UNSIGNED NOT NULL COMMENT '图片 ID',
  `album_id` BIGINT UNSIGNED NOT NULL COMMENT '相册 ID',
  `added_at` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
  PRIMARY KEY (`image_id`, `album_id`),
  KEY `idx_album` (`album_id`),
  CONSTRAINT `fk_ia_image` FOREIGN KEY (`image_id`) REFERENCES `images` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_ia_album` FOREIGN KEY (`album_id`) REFERENCES `albums` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '图片-相册关联表';

-- -------------------------------------------------------------
-- 8. api_tokens — API 密钥表
-- -------------------------------------------------------------
CREATE TABLE `api_tokens` (
  `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '密钥 ID',
  `user_id`      BIGINT UNSIGNED NOT NULL COMMENT '所属用户',
  `name`         VARCHAR(100)    NOT NULL COMMENT '密钥备注名',
  `token_hash`   VARCHAR(255)    NOT NULL COMMENT '密钥哈希（不存明文）',
  `token_prefix` VARCHAR(20)     NOT NULL COMMENT '显示前缀（如 lyc_abc1）',
  `permissions`  VARCHAR(255)    NULL COMMENT '权限（JSON：upload/read/delete）',
  `last_used_at` DATETIME        NULL COMMENT '最后使用时间',
  `expires_at`   DATETIME        NULL COMMENT '过期时间（NULL = 永久）',
  `is_active`    TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否启用',
  `created_at`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_token_hash` (`token_hash`),
  KEY `idx_user` (`user_id`),
  CONSTRAINT `fk_tokens_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = 'API 密钥表';

-- -------------------------------------------------------------
-- 9. plans — 套餐配置表
-- -------------------------------------------------------------
CREATE TABLE `plans` (
  `id`             INT UNSIGNED    NOT NULL AUTO_INCREMENT COMMENT '套餐 ID',
  `name`           VARCHAR(50)     NOT NULL COMMENT '套餐名称',
  `type`           VARCHAR(20)     NOT NULL COMMENT 'free/one_time/subscription',
  `price`          DECIMAL(10, 2)  NOT NULL COMMENT '价格（元）',
  `quota`          INT UNSIGNED    NOT NULL COMMENT '上传额度（次）',
  `quota_period`   VARCHAR(10)     NOT NULL COMMENT 'day/month/quarter/year/forever',
  `max_file_size`  BIGINT UNSIGNED NOT NULL COMMENT '单文件上限（字节）',
  `max_batch_size` INT UNSIGNED    NOT NULL COMMENT '单次批量上限',
  `features`       TEXT            NULL COMMENT '功能列表（JSON）',
  `sort_order`     INT             NOT NULL DEFAULT 0 COMMENT '展示排序',
  `is_active`      TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否上架',
  PRIMARY KEY (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '套餐配置表';

-- -------------------------------------------------------------
-- 10. subscriptions — 用户订阅表
-- -------------------------------------------------------------
CREATE TABLE `subscriptions` (
  `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订阅 ID',
  `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '所属用户',
  `plan_id`     INT UNSIGNED    NOT NULL COMMENT '套餐',
  `status`      VARCHAR(20)     NOT NULL COMMENT 'active/expired/cancelled',
  `start_at`    DATETIME        NOT NULL COMMENT '生效时间',
  `end_at`      DATETIME        NULL COMMENT '到期时间（永久套餐为 NULL）',
  `auto_renew`  TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否自动续费',
  `created_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_active` (`user_id`, `status`),
  KEY `idx_end` (`end_at`),
  CONSTRAINT `fk_subs_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_subs_plan` FOREIGN KEY (`plan_id`) REFERENCES `plans` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '用户订阅表';

-- -------------------------------------------------------------
-- 11. orders — 订单表
-- -------------------------------------------------------------
CREATE TABLE `orders` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '订单 ID',
  `order_no`        VARCHAR(32)     NOT NULL COMMENT '订单号',
  `user_id`         BIGINT UNSIGNED NOT NULL COMMENT '下单用户',
  `plan_id`         INT UNSIGNED    NOT NULL COMMENT '购买套餐',
  `amount`          DECIMAL(10, 2)  NOT NULL COMMENT '金额',
  `currency`        VARCHAR(10)     NOT NULL DEFAULT 'CNY' COMMENT '币种',
  `status`          VARCHAR(20)     NOT NULL COMMENT 'pending/paid/failed/refunded',
  `payment_method`  VARCHAR(20)     NULL COMMENT 'wechat/alipay',
  `paid_at`         DATETIME        NULL COMMENT '支付时间',
  `created_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_orders_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_orders_plan` FOREIGN KEY (`plan_id`) REFERENCES `plans` (`id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '订单表';

-- -------------------------------------------------------------
-- 12. usage_logs — 用量日志表
-- -------------------------------------------------------------
CREATE TABLE `usage_logs` (
  `id`              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志 ID',
  `user_id`         BIGINT UNSIGNED NOT NULL COMMENT '操作用户',
  `image_id`        BIGINT UNSIGNED NULL COMMENT '关联图片',
  `action`          VARCHAR(20)     NOT NULL COMMENT 'upload/view/delete/api_call',
  `quota_consumed`  INT UNSIGNED    NOT NULL DEFAULT 1 COMMENT '消耗额度',
  `ip_address`      VARCHAR(45)     NULL COMMENT '操作 IP',
  `created_at`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_time` (`user_id`, `created_at`),
  KEY `idx_action` (`action`),
  CONSTRAINT `fk_logs_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `fk_logs_image` FOREIGN KEY (`image_id`) REFERENCES `images` (`id`) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '用量日志表';

-- -------------------------------------------------------------
-- 13. system_settings — 系统设置表
-- -------------------------------------------------------------
CREATE TABLE `system_settings` (
  `id`          INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '设置 ID',
  `key`         VARCHAR(50)  NOT NULL COMMENT '配置键',
  `value`       TEXT         NULL COMMENT '配置值',
  `description` VARCHAR(255) NULL COMMENT '说明',
  `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_key` (`key`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT = '系统设置表';

-- =============================================================
-- 预置数据
-- =============================================================

-- 段位等级（badge_color 文档未给出，按 Tailwind 色阶风格补全，可自行调整）
INSERT INTO `user_levels` (`id`, `name`, `min_xp`, `max_xp`, `badge_color`) VALUES
  (1, '新手', 0,    10,    'gray-400'),
  (2, '入门', 10,   50,    'green-400'),
  (3, '熟练', 50,   200,   'blue-400'),
  (4, '专家', 200,  1000,  'purple-400'),
  (5, '大师', 1000, 5000,  'amber-400'),
  (6, '传说', 5000, NULL,  'rose-400');

-- 套餐配置（文档未给出 max_file_size / max_batch_size，
-- 以下为按套餐档位补全的占位值：免费版 10MB、付费版 50~200MB，可按需调整）
INSERT INTO `plans` (`id`, `name`, `type`, `price`, `quota`, `quota_period`, `max_file_size`, `max_batch_size`, `sort_order`, `is_active`) VALUES
  (1, '免费版',  'free',         0.00,   100,    'day',      10485760,  5,  1, 1),
  (2, '基础套餐', 'one_time',     1.00,   1000,   'forever',  52428800,  10, 2, 1),
  (3, '专业套餐', 'one_time',     79.90,  10000,  'forever',  104857600, 20, 3, 1),
  (4, '企业套餐', 'one_time',     299.00, 50000,  'forever',  209715200, 50, 4, 1),
  (5, '月度版',  'subscription', 9.90,   5000,   'month',    104857600, 20, 5, 1),
  (6, '季度版',  'subscription', 26.90,  18000,  'quarter',  104857600, 20, 6, 1),
  (7, '年度版',  'subscription', 99.00,  100000, 'year',     209715200, 50, 7, 1);

SET FOREIGN_KEY_CHECKS = 1;

-- =============================================================
-- 导入完成：共 13 张表 + 2 组预置数据（6 个段位、7 个套餐）
-- =============================================================
