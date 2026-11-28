-- ======================================================
-- 校园失物招领管理系统 - 数据库初始化脚本
-- 数据库: lost_and_found_db    字符集: utf8mb4
-- 执行方式: mysql -u root -p < sql/schema.sql
-- ======================================================

CREATE DATABASE IF NOT EXISTS `lost_and_found_db`
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE `lost_and_found_db`;

-- 1. 用户表
CREATE TABLE IF NOT EXISTS `users`
(
    `user_id`    INT          NOT NULL AUTO_INCREMENT COMMENT '用户ID(主键)',
    `username`   VARCHAR(50)  NOT NULL COMMENT '姓名',
    `student_id` VARCHAR(20)  NOT NULL COMMENT '学号/工号(唯一)',
    `department` VARCHAR(100) DEFAULT NULL COMMENT '院系',
    `phone`      VARCHAR(15)  NOT NULL COMMENT '联系电话',
    `email`      VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    `password`   VARCHAR(255) NOT NULL COMMENT '密码(SHA-256哈希)',
    `role`       VARCHAR(10)  NOT NULL DEFAULT 'user' COMMENT '角色(user/admin)',
    `status`     VARCHAR(10)  NOT NULL DEFAULT 'active' COMMENT '状态(active/disabled)',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    PRIMARY KEY (`user_id`),
    UNIQUE KEY `uk_student_id` (`student_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

-- 2. 物品分类表
CREATE TABLE IF NOT EXISTS `categories`
(
    `category_id`   INT         NOT NULL AUTO_INCREMENT COMMENT '分类ID(主键)',
    `category_name` VARCHAR(30) NOT NULL COMMENT '分类名称',
    PRIMARY KEY (`category_id`),
    UNIQUE KEY `uk_category_name` (`category_name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='物品分类表';

-- 3. 寻物启事表
CREATE TABLE IF NOT EXISTS `lost_items`
(
    `lost_id`         INT          NOT NULL AUTO_INCREMENT COMMENT '寻物ID(主键)',
    `user_id`         INT          NOT NULL COMMENT '发布者ID(外键)',
    `category_id`     INT          NOT NULL COMMENT '分类ID(外键)',
    `item_name`       VARCHAR(100) NOT NULL COMMENT '物品名称',
    `lost_time`       DATETIME     NOT NULL COMMENT '丢失时间',
    `lost_location`   VARCHAR(255) NOT NULL COMMENT '丢失地点',
    `description`     TEXT         NULL COMMENT '物品描述',
    `image_path`      VARCHAR(500) DEFAULT NULL COMMENT '图片路径',
    `contact_visible` TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否公开联系方式(0否/1是)',
    `contact_info`    VARCHAR(100) NOT NULL COMMENT '联系方式',
    `status`          VARCHAR(20)  NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/rejected/found',
    `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (`lost_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_category_id` (`category_id`),
    CONSTRAINT `fk_lost_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
    CONSTRAINT `fk_lost_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`category_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='寻物启事表';

-- 4. 招领启事表
CREATE TABLE IF NOT EXISTS `found_items`
(
    `found_id`         INT          NOT NULL AUTO_INCREMENT COMMENT '招领ID(主键)',
    `user_id`          INT          NOT NULL COMMENT '发布者ID(外键)',
    `category_id`      INT          NOT NULL COMMENT '分类ID(外键)',
    `item_name`        VARCHAR(100) NOT NULL COMMENT '物品名称',
    `found_time`       DATETIME     NOT NULL COMMENT '捡拾时间',
    `found_location`   VARCHAR(255) NOT NULL COMMENT '捡拾地点',
    `storage_location` VARCHAR(255) DEFAULT NULL COMMENT '暂存位置',
    `description`      TEXT         NULL COMMENT '物品描述/特征',
    `image_path`       VARCHAR(500) NOT NULL COMMENT '图片路径(必须上传)',
    `contact_info`     VARCHAR(100) NOT NULL COMMENT '联系方式(默认隐藏)',
    `status`           VARCHAR(20)  NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/claimed/returned/expired/rejected',
    `created_at`       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (`found_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_category_id` (`category_id`),
    CONSTRAINT `fk_found_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
    CONSTRAINT `fk_found_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`category_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='招领启事表';

-- 5. 认领申请表
CREATE TABLE IF NOT EXISTS `claim_applications`
(
    `claim_id`          INT      NOT NULL AUTO_INCREMENT COMMENT '认领申请ID(主键)',
    `user_id`           INT      NOT NULL COMMENT '申请人ID(外键)',
    `found_id`          INT      NOT NULL COMMENT '招领ID(外键)',
    `claim_description` TEXT     NOT NULL COMMENT '认领描述(防冒领)',
    `status`            VARCHAR(20) NOT NULL DEFAULT 'pending' COMMENT 'pending/approved/rejected',
    `created_at`        DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    PRIMARY KEY (`claim_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_found_id` (`found_id`),
    CONSTRAINT `fk_claim_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE,
    CONSTRAINT `fk_claim_found` FOREIGN KEY (`found_id`) REFERENCES `found_items` (`found_id`) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='认领申请表';

-- 6. 公告表
CREATE TABLE IF NOT EXISTS `announcements`
(
    `announcement_id` INT         NOT NULL AUTO_INCREMENT COMMENT '公告ID(主键)',
    `user_id`         INT         NOT NULL COMMENT '发布管理员ID(外键)',
    `title`           VARCHAR(100) NOT NULL COMMENT '公告标题',
    `content`         TEXT        NOT NULL COMMENT '公告内容',
    `created_at`      DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (`announcement_id`),
    KEY `idx_user_id` (`user_id`),
    CONSTRAINT `fk_announce_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='公告表';

-- 7. 留言反馈表
CREATE TABLE IF NOT EXISTS `feedbacks`
(
    `feedback_id`   INT      NOT NULL AUTO_INCREMENT COMMENT '反馈ID(主键)',
    `user_id`       INT      NOT NULL COMMENT '提交用户ID(外键)',
    `content`       TEXT     NOT NULL COMMENT '反馈内容',
    `status`        VARCHAR(20) NOT NULL DEFAULT 'unread' COMMENT 'unread/replied',
    `created_at`    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    `reply_content` TEXT     NULL COMMENT '管理员回复内容',
    PRIMARY KEY (`feedback_id`),
    KEY `idx_user_id` (`user_id`),
    CONSTRAINT `fk_feedback_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='留言反馈表';

-- 8. 操作日志表
CREATE TABLE IF NOT EXISTS `logs`
(
    `log_id`     INT         NOT NULL AUTO_INCREMENT COMMENT '日志ID(主键)',
    `user_id`    INT         DEFAULT NULL COMMENT '操作用户ID(外键,可为空)',
    `action`     VARCHAR(50) NOT NULL COMMENT '操作类型',
    `content`    TEXT        NULL COMMENT '操作内容',
    `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`log_id`),
    KEY `idx_user_id` (`user_id`),
    CONSTRAINT `fk_log_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`user_id`) ON DELETE SET NULL
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='操作日志表';

-- 9. 站内消息表
CREATE TABLE IF NOT EXISTS `messages`
(
    `message_id`  INT          NOT NULL AUTO_INCREMENT COMMENT '消息ID(主键)',
    `receiver_id` INT          NOT NULL COMMENT '接收者ID(外键)',
    `title`       VARCHAR(100) NOT NULL COMMENT '消息标题',
    `content`     TEXT         NOT NULL COMMENT '消息内容',
    `is_read`     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否已读(0否/1是)',
    `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (`message_id`),
    KEY `idx_receiver_id` (`receiver_id`),
    CONSTRAINT `fk_message_user` FOREIGN KEY (`receiver_id`) REFERENCES `users` (`user_id`) ON DELETE CASCADE
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='站内消息表';
