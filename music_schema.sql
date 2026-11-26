-- ============================================================
-- Music Player 数据库结构
-- 适用：MySQL 5.7+ / 8.0
-- 数据库：music
-- 账号：music / 123456
--
-- 首次初始化（数据库或账号不存在时，用 root 执行）：
-- CREATE DATABASE IF NOT EXISTS `music`
--   DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- CREATE USER IF NOT EXISTS 'music'@'127.0.0.1' IDENTIFIED BY '123456';
-- CREATE USER IF NOT EXISTS 'music'@'localhost' IDENTIFIED BY '123456';
-- GRANT ALL PRIVILEGES ON `music`.* TO 'music'@'127.0.0.1';
-- GRANT ALL PRIVILEGES ON `music`.* TO 'music'@'localhost';
-- FLUSH PRIVILEGES;
--
-- 导入：
-- mysql -h127.0.0.1 -umusic -p123456 music < music_schema.sql
-- ============================================================

USE `music`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- 前台用户表
-- 原 user 表改名为 app_user，避免与 MySQL 系统表/关键字混淆
CREATE TABLE IF NOT EXISTS `app_user`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `nickname`    VARCHAR(50)     NOT NULL COMMENT '昵称，不允许重复',
    `username`    VARCHAR(50)     NOT NULL COMMENT '登录用户名，创建后不可修改',
    `password`    VARCHAR(255)    NOT NULL COMMENT 'BCrypt 加密后的密码',
    `avatar`      VARCHAR(500)             DEFAULT NULL COMMENT '头像地址',
    `sex`         TINYINT         NOT NULL DEFAULT 0 COMMENT '性别：0保密 1男 2女',
    `signature`   VARCHAR(255)             DEFAULT NULL COMMENT '个性签名',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_app_user_username` (`username`),
    UNIQUE KEY `uk_app_user_nickname` (`nickname`),
    KEY `idx_app_user_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='前台用户表';

-- 后台管理员表
CREATE TABLE IF NOT EXISTS `admin_user`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
    `username`    VARCHAR(50)     NOT NULL COMMENT '登录用户名',
    `password`    VARCHAR(255)    NOT NULL COMMENT 'BCrypt 加密后的密码',
    `avatar`      VARCHAR(500)             DEFAULT NULL COMMENT '头像地址',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_admin_user_username` (`username`),
    KEY `idx_admin_user_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='后台管理员表';

-- 默认管理员：admin / 123456
-- 生产环境请修改默认密码，或删除这段 INSERT
INSERT INTO `admin_user` (`username`, `password`, `status`)
VALUES ('admin', '$2a$10$vNrRq9mIw73zNLKL4Il7Cezyef2B3m12SQnHy4mBIXdV//UcTW.k.', 1)
ON DUPLICATE KEY UPDATE `password` = VALUES(`password`), `status` = 1;

-- 歌曲类型表
CREATE TABLE IF NOT EXISTS `song_type`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '类型ID',
    `name`        VARCHAR(50)     NOT NULL COMMENT '类型名称',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_song_type_name` (`name`),
    KEY `idx_song_type_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='歌曲类型表';

-- 歌词表
CREATE TABLE IF NOT EXISTS `lrc`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '歌词ID',
    `path`        VARCHAR(500)    NOT NULL COMMENT '歌词文件地址或路径',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_lrc_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='歌词表';

-- 歌曲表
CREATE TABLE IF NOT EXISTS `song`
(
    `id`            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '歌曲ID',
    `name`          VARCHAR(200)    NOT NULL COMMENT '歌曲名称',
    `author`        VARCHAR(100)             DEFAULT NULL COMMENT '歌曲作者/歌手',
    `lrc_id`        BIGINT UNSIGNED          DEFAULT NULL COMMENT '歌词ID',
    `play_count`    BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '播放次数',
    `collect_count` INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '收藏总数',
    `type_id`       BIGINT UNSIGNED          DEFAULT NULL COMMENT '类型ID',
    `photo`         VARCHAR(500)             DEFAULT NULL COMMENT '封面地址',
    `link`          VARCHAR(500)             DEFAULT NULL COMMENT '音频/下载地址',
    `is_prefer`     TINYINT         NOT NULL DEFAULT 0 COMMENT '是否推荐：1是 0否',
    `is_hot`        TINYINT         NOT NULL DEFAULT 0 COMMENT '是否热门：1是 0否',
    `can_download`  TINYINT         NOT NULL DEFAULT 0 COMMENT '是否可下载：1是 0否',
    `status`        TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0下架',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_song_name` (`name`),
    KEY `idx_song_author` (`author`),
    KEY `idx_song_type` (`type_id`),
    KEY `idx_song_status` (`status`),
    KEY `idx_song_hot` (`status`, `is_hot`),
    KEY `idx_song_prefer` (`status`, `is_prefer`),
    KEY `idx_song_lrc` (`lrc_id`),
    CONSTRAINT `fk_song_lrc` FOREIGN KEY (`lrc_id`) REFERENCES `lrc` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT `fk_song_type` FOREIGN KEY (`type_id`) REFERENCES `song_type` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='歌曲表';

-- 歌单表
-- user_id = 0 表示官方歌单，因此不添加指向 app_user 的外键
CREATE TABLE IF NOT EXISTS `song_list`
(
    `id`               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '歌单ID',
    `name`             VARCHAR(100)    NOT NULL COMMENT '歌单名称',
    `user_id`          BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '用户ID，0 表示官方歌单',
    `collect_count`    INT UNSIGNED    NOT NULL DEFAULT 0 COMMENT '收藏量',
    `total_play_count` BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '歌曲总播放量',
    `photo`            VARCHAR(500)             DEFAULT NULL COMMENT '封面地址',
    `is_prefer`        TINYINT         NOT NULL DEFAULT 0 COMMENT '是否推荐：1是 0否',
    `is_hot`           TINYINT         NOT NULL DEFAULT 0 COMMENT '是否热门：1是 0否',
    `is_official`      TINYINT         NOT NULL DEFAULT 0 COMMENT '是否官方：1是 0否',
    `is_private`       TINYINT         NOT NULL DEFAULT 0 COMMENT '是否私密：1是 0否',
    `status`           TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0下架',
    `create_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_song_list_user` (`user_id`),
    KEY `idx_song_list_status` (`status`),
    KEY `idx_song_list_prefer` (`status`, `is_prefer`),
    KEY `idx_song_list_hot` (`status`, `is_hot`),
    KEY `idx_song_list_official` (`status`, `is_official`),
    KEY `idx_song_list_private` (`user_id`, `is_private`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='歌单表';

-- 歌单歌曲关联表
CREATE TABLE IF NOT EXISTS `play_list_song`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关联ID',
    `song_list_id` BIGINT UNSIGNED NOT NULL COMMENT '歌单ID',
    `song_id`      BIGINT UNSIGNED NOT NULL COMMENT '歌曲ID',
    `sort`         INT             NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_play_list_song` (`song_list_id`, `song_id`),
    KEY `idx_play_list_song_sort` (`song_list_id`, `sort`),
    KEY `idx_play_list_song_song` (`song_id`),
    CONSTRAINT `fk_play_list_song_list` FOREIGN KEY (`song_list_id`) REFERENCES `song_list` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_play_list_song_song` FOREIGN KEY (`song_id`) REFERENCES `song` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='歌单歌曲关联表';

-- 用户歌曲收藏表
-- 原字段 music_id 统一改为 song_id
CREATE TABLE IF NOT EXISTS `user_music_collect`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '收藏ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `song_id`     BIGINT UNSIGNED NOT NULL COMMENT '歌曲ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_music_collect` (`user_id`, `song_id`),
    KEY `idx_user_music_collect_song` (`song_id`),
    CONSTRAINT `fk_user_music_collect_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_user_music_collect_song` FOREIGN KEY (`song_id`) REFERENCES `song` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='用户歌曲收藏表';

-- 用户最近播放表
-- 同一用户同一歌曲只保留一条记录，update_time 表示最近播放时间
CREATE TABLE IF NOT EXISTS `user_music_play`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '播放记录ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `song_id`     BIGINT UNSIGNED NOT NULL COMMENT '歌曲ID',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最近播放时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_music_play` (`user_id`, `song_id`),
    KEY `idx_user_music_play_time` (`user_id`, `update_time`),
    KEY `idx_user_music_play_song` (`song_id`),
    CONSTRAINT `fk_user_music_play_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_user_music_play_song` FOREIGN KEY (`song_id`) REFERENCES `song` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='用户最近播放表';

-- 用户歌单收藏表
CREATE TABLE IF NOT EXISTS `song_list_collect`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '歌单收藏ID',
    `user_id`      BIGINT UNSIGNED NOT NULL COMMENT '用户ID',
    `song_list_id` BIGINT UNSIGNED NOT NULL COMMENT '歌单ID',
    `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_song_list_collect` (`user_id`, `song_list_id`),
    KEY `idx_song_list_collect_list` (`song_list_id`),
    CONSTRAINT `fk_song_list_collect_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_song_list_collect_list` FOREIGN KEY (`song_list_id`) REFERENCES `song_list` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='用户歌单收藏表';

-- 系统配置表
-- 原字段 key/value 为通用关键字，改为 config_key/config_value
CREATE TABLE IF NOT EXISTS `config`
(
    `id`           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '配置ID',
    `config_key`   VARCHAR(100)    NOT NULL COMMENT '配置键',
    `config_value` TEXT            NULL COMMENT '配置值',
    `create_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='系统配置表';

-- 固定站点配置项
INSERT INTO `config` (`config_key`, `config_value`)
VALUES ('site_name', '音乐播放器'),
       ('site_logo', '')
ON DUPLICATE KEY UPDATE `config_key` = VALUES(`config_key`);

-- 帮助与反馈表
-- 原字段 value 改为 content，语义更明确
CREATE TABLE IF NOT EXISTS `system_help`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '帮助与反馈ID',
    `content`     TEXT            NOT NULL COMMENT '帮助与反馈内容',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_system_help_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='帮助与反馈表';

-- 首页轮播图表
CREATE TABLE IF NOT EXISTS `banner`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '轮播图ID',
    `image`       VARCHAR(500)    NOT NULL COMMENT '图片路径',
    `link`        VARCHAR(500)             DEFAULT NULL COMMENT '跳转路径',
    `status`      TINYINT         NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_banner_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='首页轮播图表';

SET FOREIGN_KEY_CHECKS = 1;

-- 用户关注表
CREATE TABLE IF NOT EXISTS `user_follow`
(
    `id`             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关注ID',
    `user_id`        BIGINT UNSIGNED NOT NULL COMMENT '关注者ID',
    `follow_user_id` BIGINT UNSIGNED NOT NULL COMMENT '被关注用户ID',
    `create_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_follow` (`user_id`, `follow_user_id`),
    KEY `idx_user_follow_target` (`follow_user_id`),
    CONSTRAINT `fk_user_follow_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT `fk_user_follow_target` FOREIGN KEY (`follow_user_id`) REFERENCES `app_user` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='用户关注表';

-- 用户消息表
CREATE TABLE IF NOT EXISTS `user_message`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `user_id`     BIGINT UNSIGNED NOT NULL COMMENT '接收用户ID',
    `type`        TINYINT         NOT NULL DEFAULT 0 COMMENT '消息类型 1关注 2取消关注 3歌单推荐 4歌单热门',
    `title`       VARCHAR(100)    NOT NULL COMMENT '标题',
    `content`     VARCHAR(500)    NOT NULL COMMENT '内容',
    `is_read`     TINYINT         NOT NULL DEFAULT 0 COMMENT '是否已读 0未读 1已读',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_message_user` (`user_id`, `is_read`, `id`),
    CONSTRAINT `fk_user_message_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='用户消息表';

-- 用户反馈表
CREATE TABLE IF NOT EXISTS `user_feedback`
(
    `id`          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '反馈ID',
    `user_id`     BIGINT UNSIGNED NULL COMMENT '用户ID',
    `content`     VARCHAR(1000)   NOT NULL COMMENT '反馈内容',
    `contact`     VARCHAR(100)    NULL COMMENT '联系方式',
    `status`      TINYINT         NOT NULL DEFAULT 0 COMMENT '0待处理 1已处理',
    `create_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_feedback_user` (`user_id`),
    CONSTRAINT `fk_user_feedback_user` FOREIGN KEY (`user_id`) REFERENCES `app_user` (`id`)
        ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci COMMENT ='用户反馈表';
