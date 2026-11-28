# 数据库设计说明

## 概述

数据库名：`lost_and_found_db`，字符集 `utf8mb4`，存储引擎 `InnoDB`。系统按第三范式设计，共 9 张表，完整建表语句见 [`../sql/schema.sql`](../sql/schema.sql)，演示数据见 [`../sql/data.sql`](../sql/data.sql)。

## 实体与关系

| 实体 | 说明 |
| --- | --- |
| User | 用户（普通用户 / 管理员） |
| Category | 物品分类 |
| LostItem | 寻物启事 |
| FoundItem | 招领启事 |
| ClaimApplication | 认领申请 |
| Announcement | 系统公告 |
| Feedback | 留言反馈 |
| Log | 操作日志 |
| Message | 站内消息 |

主要关系：

- `User` 1 : N `LostItem`、`FoundItem`、`ClaimApplication`、`Announcement`、`Feedback`、`Log`、`Message`
- `Category` 1 : N `LostItem`、`FoundItem`
- `FoundItem` 1 : N `ClaimApplication`

## 表结构

### users — 用户表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| user_id | INT | PK, AUTO_INCREMENT | 用户 ID |
| username | VARCHAR(50) | NOT NULL | 姓名 |
| student_id | VARCHAR(20) | NOT NULL, UNIQUE | 学号/工号 |
| department | VARCHAR(100) | NULL | 院系 |
| phone | VARCHAR(15) | NOT NULL | 联系电话 |
| email | VARCHAR(100) | NULL | 邮箱 |
| password | VARCHAR(255) | NOT NULL | SHA-256 哈希 |
| role | VARCHAR(10) | DEFAULT 'user' | user / admin |
| status | VARCHAR(10) | DEFAULT 'active' | active / disabled |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 注册时间 |

### categories — 物品分类表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| category_id | INT | PK, AUTO_INCREMENT | 分类 ID |
| category_name | VARCHAR(30) | NOT NULL, UNIQUE | 分类名称 |

### lost_items — 寻物启事表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| lost_id | INT | PK, AUTO_INCREMENT | 寻物 ID |
| user_id | INT | FK → users | 发布者 |
| category_id | INT | FK → categories | 分类 |
| item_name | VARCHAR(100) | NOT NULL | 物品名称 |
| lost_time | DATETIME | NOT NULL | 丢失时间 |
| lost_location | VARCHAR(255) | NOT NULL | 丢失地点 |
| description | TEXT | NULL | 物品描述 |
| image_path | VARCHAR(500) | NULL | 图片路径 |
| contact_visible | TINYINT(1) | DEFAULT 0 | 是否公开联系方式 |
| contact_info | VARCHAR(100) | NOT NULL | 联系方式 |
| status | VARCHAR(20) | DEFAULT 'pending' | pending / approved / rejected / found |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 发布时间 |

### found_items — 招领启事表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| found_id | INT | PK, AUTO_INCREMENT | 招领 ID |
| user_id | INT | FK → users | 发布者 |
| category_id | INT | FK → categories | 分类 |
| item_name | VARCHAR(100) | NOT NULL | 物品名称 |
| found_time | DATETIME | NOT NULL | 捡拾时间 |
| found_location | VARCHAR(255) | NOT NULL | 捡拾地点 |
| storage_location | VARCHAR(255) | NULL | 暂存位置 |
| description | TEXT | NULL | 物品特征 |
| image_path | VARCHAR(500) | NOT NULL | 图片路径（必填） |
| contact_info | VARCHAR(100) | NOT NULL | 联系方式（默认隐藏） |
| status | VARCHAR(20) | DEFAULT 'pending' | pending / approved / claimed / returned / expired / rejected |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 发布时间 |

### claim_applications — 认领申请表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| claim_id | INT | PK, AUTO_INCREMENT | 申请 ID |
| user_id | INT | FK → users | 申请人 |
| found_id | INT | FK → found_items | 目标招领 |
| claim_description | TEXT | NOT NULL | 认领描述（防冒领） |
| status | VARCHAR(20) | DEFAULT 'pending' | pending / approved / rejected |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 申请时间 |

### announcements — 公告表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| announcement_id | INT | PK, AUTO_INCREMENT | 公告 ID |
| user_id | INT | FK → users | 发布管理员 |
| title | VARCHAR(100) | NOT NULL | 标题 |
| content | TEXT | NOT NULL | 正文 |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 发布时间 |

### feedbacks — 留言反馈表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| feedback_id | INT | PK, AUTO_INCREMENT | 反馈 ID |
| user_id | INT | FK → users | 提交用户 |
| content | TEXT | NOT NULL | 反馈内容 |
| status | VARCHAR(20) | DEFAULT 'unread' | unread / replied |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 提交时间 |
| reply_content | TEXT | NULL | 管理员回复 |

### logs — 操作日志表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| log_id | INT | PK, AUTO_INCREMENT | 日志 ID |
| user_id | INT | FK → users, NULL | 操作用户（系统操作可为空） |
| action | VARCHAR(50) | NOT NULL | 操作类型 |
| content | TEXT | NULL | 操作详情 |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 操作时间 |

### messages — 站内消息表

| 字段 | 类型 | 约束 | 说明 |
| --- | --- | --- | --- |
| message_id | INT | PK, AUTO_INCREMENT | 消息 ID |
| receiver_id | INT | FK → users | 接收者 |
| title | VARCHAR(100) | NOT NULL | 标题 |
| content | TEXT | NOT NULL | 内容 |
| is_read | TINYINT(1) | DEFAULT 0 | 是否已读 |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 发送时间 |

## 状态流转

- **寻物**：`pending`（待审核）→ `approved`（已通过）→ `found`（已找到）；审核不通过为 `rejected`。
- **招领**：`pending` → `approved`（待认领）→ `claimed`（已认领）→ `returned`（已归还）；超时为 `expired`，审核不通过为 `rejected`。
- **认领申请**：`pending` → `approved` / `rejected`。通过后系统自动将对应招领置为 `claimed`，并批量驳回其他待审申请。
- **反馈**：`unread` → `replied`。

## 索引与约束

- `users.student_id`、`categories.category_name` 为唯一键。
- 外键列均建立普通索引，便于按用户/分类检索与联表查询。
- `logs.user_id` 使用 `ON DELETE SET NULL`，其余业务外键使用 `ON DELETE CASCADE`，保证参照完整性。
- 删除分类前由 Service 层检查是否已被寻物或招领引用，被引用则拒绝删除。
