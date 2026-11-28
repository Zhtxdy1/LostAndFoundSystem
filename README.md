# 校园失物招领管理系统（LostAndFoundSystem）

一个基于 **JavaFX + MySQL + JDBC** 的桌面端校园失物招领管理系统，来源于《数据库综合设计》课程设计项目。系统覆盖从失物/招领发布、管理员审核、智能匹配推荐、认领申请审核到数据统计与备份导出的完整业务闭环。

## 项目简介

传统校园失物招领依赖公告栏、QQ 群等渠道，信息分散、匹配效率低。本系统通过信息化手段将「发布 — 审核 — 浏览 — 申请 — 审核 — 认领 — 归还」流程串联起来，并提供以下核心能力：

- **角色权限控制**：普通用户与管理员使用不同功能菜单。
- **智能匹配推荐**：发布信息后按类别、地点、时间、关键词四维加权算法自动推荐疑似匹配项。
- **隐私保护**：招领人联系方式默认隐藏，仅在认领申请审核通过后向申请人开放。
- **可追溯管理**：关键操作自动写入操作日志，支持按用户、类型、时间段检索。

## 功能特性

### 普通用户

| 模块    | 说明                                  |
| ----- | ----------------------------------- |
| 注册与登录 | 学号/工号注册，SHA-256 密码哈希存储，按角色跳转不同主界面   |
| 寻物启事  | 发布、修改、删除本人寻物；多条件搜索大厅信息；标记「已找到」      |
| 招领启事  | 发布（图片必填、联系方式强制隐藏）、修改、删除本人招领；标记「已归还」 |
| 认领管理  | 对招领信息填写认领描述发起申请，查看审核状态与开放后的联系方式     |
| 智能匹配  | 发布后弹窗推荐匹配结果；寻物大厅详情面板展示 Top 5 匹配招领   |
| 我的消息  | 站内消息列表、未读红点、标记已读、一键全部已读             |
| 留言反馈  | 提交反馈并查看管理员回复                        |
| 个人信息  | 修改姓名、院系、电话、邮箱及登录密码                  |

### 管理员

| 模块      | 说明                                                        |
| ------- | --------------------------------------------------------- |
| 数据仪表盘   | 今日/本月统计卡片、分类占比饼图、12 月趋势折线图、月度对比柱状图、高频物品 Top 10、热门地点 Top 5 |
| 用户管理    | 查看用户、启用/禁用账号、重置密码                                         |
| 信息审核    | 寻物/招领审核，驳回时填写原因并自动发送站内消息                                  |
| 认领审核    | 通过后自动更新招领状态、开放联系方式、批量驳回同招领的其他申请并通知双方                      |
| 分类与公告   | 分类增改删（被引用时禁止删除）、公告增改删、首页展示最新公告                            |
| 留言与日志   | 筛选/搜索反馈并回复；检索关键操作日志                                       |
| 数据导出与备份 | 导出寻物/招领数据为 Excel；调用 `mysqldump` 一键备份数据库                   |

### 智能匹配算法

综合得分 = 类别 × 30% + 地点 × 30% + 时间 × 15% + 关键词 × 25%，得分 ≥ 60 分视为匹配。类别不一致直接判为不匹配；时间差 ≤ 3 天记 100 分、≤ 7 天记 70 分、≤ 14 天记 40 分，否则记 0 分。

## 技术栈

- **语言 / 运行时**：Java 17
- **桌面 UI**：JavaFX 21（FXML + 自定义 CSS）
- **数据库**：MySQL 8.0（utf8mb4）
- **数据访问**：JDBC + PreparedStatement
- **Excel 导出**：Apache POI 5.2.5
- **构建工具**：Maven 3.8.5（项目内附 Maven Wrapper）
- **开发工具**：IntelliJ IDEA、Navicat、PowerDesigner

## 项目结构

```text
LostAndFoundSystem/
├── src/main/java/com/example/lostandfoundsystem/
│   ├── controller/   # FXML 控制器（页面交互）
│   ├── dao/          # 数据访问层（SQL 执行）
│   ├── model/        # 实体与统计模型
│   ├── service/      # 业务逻辑层
│   ├── util/         # DBUtil、AppConfig、加密、场景切换等工具
│   └── launcher/     # JavaFX 应用入口
├── src/main/resources/
│   ├── fxml/         # 页面布局
│   ├── css/          # 全局样式
│   ├── config.properties.example  # 配置示例（提交到仓库）
│   └── config.properties          # 本地实际配置（含密码，不提交）
├── docs/             # 数据库设计、配置说明
├── sql/              # 建表脚本与示例数据
├── backup/           # 运行时生成的数据库备份（不提交）
├── exports/          # 运行时生成的 Excel 导出（不提交）
└── pom.xml
```

## 快速开始

### 1. 环境要求

- JDK 17 或以上
- MySQL 8.0 或以上
- Maven 3.8+（可直接使用仓库内的 `mvnw` / `mvnw.cmd`）
- IntelliJ IDEA（推荐，需安装 JavaFX 支持）

### 2. 初始化数据库

进入项目根目录，执行：

```bash
mysql -u root -p < sql/schema.sql
mysql -u root -p lost_and_found_db < sql/data.sql
```

也可以在 Navicat 中依次导入 `sql/schema.sql` 和 `sql/data.sql`。`data.sql` 仅包含演示用账号与分类，不含任何真实个人信息。

### 3. 配置数据库连接

复制配置示例并填写本机参数：

```bash
cp src/main/resources/config.properties.example src/main/resources/config.properties
```

编辑 `config.properties`，至少修改 `db.password` 为你本机的 MySQL 密码。Windows 下请填写 `mysqldump.exe` 的完整路径；若已加入 PATH，写 `mysqldump` 即可。

也可以通过环境变量配置（优先级高于配置文件）：`LOSTFOUND_DB_URL`、`LOSTFOUND_DB_NAME`、`LOSTFOUND_DB_USER`、`LOSTFOUND_DB_PASSWORD`、`LOSTFOUND_MYSQLDUMP_PATH`。详见 [docs/CONFIGURATION.md](docs/CONFIGURATION.md)。

### 4. 运行

- **IntelliJ IDEA**：导入为 Maven 项目，运行 `com.example.lostandfoundsystem.launcher.HelloApplication`（或 `Launcher`）的 `main` 方法。
- **命令行**：

```bash
./mvnw clean javafx:run
# Windows:
mvnw.cmd clean javafx:run
```

### 5. 演示账号

导入 `sql/data.sql` 后可使用以下账号登录（密码均为 `123456`）：

| 角色   | 学号       | 密码     |
| ---- | -------- | ------ |
| 普通用户 | 20240001 | 123456 |
| 管理员  | 20240002 | 123456 |

> 正式使用时请立即修改默认密码，并为应用创建专用的数据库账号而非直接使用 `root`。

## 文档

- [数据库设计说明](docs/DATABASE.md)：E-R 实体、9 张表的字段与状态流转
- [配置说明](docs/CONFIGURATION.md)：配置文件、环境变量与备份路径

## 安全与隐私说明

- 数据库密码不写入源码；`config.properties` 已加入 `.gitignore`，请切勿手动提交。
- `backup/`、`exports/` 目录已加入 `.gitignore`，避免把运行时数据与个人信息上传至仓库。
- `.idea/workspace.xml` 含本地绝对路径，也已加入 `.gitignore`。
- 招领信息中的联系方式对普通用户隐藏；认领审核通过后由系统站内消息向申请人开放。
- 用户密码使用 SHA-256 加盐缺失的哈希存储。课程设计场景可接受，生产环境请改用 BCrypt/Argon2 等带盐慢哈希。

## 许可证

本项目采用 MIT License，详见 [LICENSE.txt](LICENSE.txt)。
