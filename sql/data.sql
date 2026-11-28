-- ======================================================
-- 校园失物招领管理系统 - 演示数据
-- 说明：本文件仅含虚构的演示账号与示例物品，不含任何真实个人信息
-- 演示账号密码均为 123456（SHA-256 哈希）
-- ======================================================

USE `lost_and_found_db`;

-- 用户：普通用户 + 管理员
INSERT INTO `users` (`username`, `student_id`, `department`, `phone`, `email`, `password`, `role`, `status`)
VALUES ('演示用户', '20240001', '计算机学院', '13800138000', 'user@example.com',
        '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'user', 'active'),
       ('系统管理员', '20240002', '学校办公室', '13800000000', 'admin@example.com',
        '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'admin', 'active');

-- 物品分类
INSERT INTO `categories` (`category_name`)
VALUES ('证件'), ('电子产品'), ('校园卡'), ('书籍'), ('衣物'), ('钥匙'), ('其他');

-- 寻物启事（演示）
INSERT INTO `lost_items` (`user_id`, `category_id`, `item_name`, `lost_time`, `lost_location`,
                          `description`, `image_path`, `contact_visible`, `contact_info`, `status`)
VALUES (1, 3, '蓝色校园卡', '2026-07-13 18:04:12', '二食堂一楼',
        '卡面有姓名贴纸，丢失于午餐时段', NULL, 1, '13800138000', 'approved'),
       (1, 2, '黑色双肩包', '2026-07-10 18:44:21', '图书馆三楼自习区',
        '包内有教材和水杯', NULL, 1, '13800138000', 'found');

-- 招领启事（演示，联系方式默认隐藏）
INSERT INTO `found_items` (`user_id`, `category_id`, `item_name`, `found_time`, `found_location`,
                           `storage_location`, `description`, `image_path`, `contact_info`, `status`)
VALUES (2, 2, '黑色双肩包', '2026-07-10 19:00:00', '图书馆三楼自习区',
        '图书馆一楼失物招领处', '黑色双肩包，内有教材和水杯', 'demo/found_backpack.jpg',
        '13800000000', 'approved'),
       (2, 3, '蓝色校园卡', '2026-07-13 18:30:00', '二食堂一楼',
        '二食堂值班室', '蓝色校园卡，卡面有姓名贴纸', 'demo/found_card.jpg',
        '13800000000', 'claimed');

-- 认领申请（演示）
INSERT INTO `claim_applications` (`user_id`, `found_id`, `claim_description`, `status`)
VALUES (1, 2, '卡面姓名贴纸与本人一致，丢失时间与地点吻合', 'approved');

-- 公告（演示）
INSERT INTO `announcements` (`user_id`, `title`, `content`)
VALUES (2, '系统上线公告', '校园失物招领管理系统已上线，欢迎同学们使用。');

-- 留言反馈（演示）
INSERT INTO `feedbacks` (`user_id`, `content`, `status`, `reply_content`)
VALUES (1, '希望增加按教学楼筛选的功能。', 'replied', '感谢反馈，已记录需求。');

-- 站内消息（演示）
INSERT INTO `messages` (`receiver_id`, `title`, `content`, `is_read`)
VALUES (1, '认领申请已通过', '您的认领申请已通过审核，请前往二食堂值班室领取物品。', 0);

-- 操作日志（演示）
INSERT INTO `logs` (`user_id`, `action`, `content`)
VALUES (1, 'LOGIN', '用户 演示用户 登录系统'),
       (2, 'AUDIT_FOUND', '管理员 系统管理员 通过了招领信息审核');
