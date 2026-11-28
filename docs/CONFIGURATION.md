# 配置说明

数据库连接与备份相关参数统一由 `com.example.lostandfoundsystem.util.AppConfig` 读取，源码中不再保存任何密码。

## 配置优先级

从高到低依次为：

1. **环境变量**
2. **classpath 下的 `src/main/resources/config.properties`**
3. **代码内置默认值**

## 配置文件方式

将 `src/main/resources/config.properties.example` 复制为 `config.properties`，然后按本机环境修改：

```properties
db.url=jdbc:mysql://localhost:3306/lost_and_found_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&allowPublicKeyRetrieval=true
db.name=lost_and_found_db
db.user=root
db.password=你的MySQL密码
mysqldump.path=C:\\Program Files\\MySQL\\MySQL Server 8.0\\bin\\mysqldump.exe
```

| 键 | 说明 |
| --- | --- |
| `db.url` | JDBC 连接串，可修改主机、端口、库名与参数 |
| `db.name` | 数据库名，用于 `mysqldump` 备份 |
| `db.user` | 数据库用户名 |
| `db.password` | 数据库密码 |
| `mysqldump.path` | `mysqldump` 可执行文件路径；已加入 PATH 时可直接写 `mysqldump` |

> Windows 路径中的反斜杠需要写成双反斜杠，例如 `C:\\Program Files\\MySQL\\...`。
> `config.properties` 已加入 `.gitignore`，提交前请确认 Git 状态中不包含该文件。

## 环境变量方式

若不想创建配置文件，可直接设置环境变量（适用于 CI 或多套环境切换）：

| 环境变量 | 对应配置 |
| --- | --- |
| `LOSTFOUND_DB_URL` | `db.url` |
| `LOSTFOUND_DB_NAME` | `db.name` |
| `LOSTFOUND_DB_USER` | `db.user` |
| `LOSTFOUND_DB_PASSWORD` | `db.password` |
| `LOSTFOUND_MYSQLDUMP_PATH` | `mysqldump.path` |

Windows PowerShell 示例：

```powershell
$env:LOSTFOUND_DB_USER = "root"
$env:LOSTFOUND_DB_PASSWORD = "你的MySQL密码"
mvnw.cmd clean javafx:run
```

## 备份机制

管理员执行「数据备份」时，`BackupService` 调用配置中的 `mysqldump` 将数据库导出为 `backup/lost_and_found_db_<时间戳>.sql`。密码通过子进程的 `MYSQL_PWD` 环境变量传递，不会出现在命令行参数中。Excel 导出文件生成在 `exports/` 目录。

`backup/` 与 `exports/` 均已被 `.gitignore` 忽略，运行时生成的业务数据不会被提交到仓库。

## 安全建议

- 为应用创建权限受限的专用数据库账号，避免使用 `root`。
- 演示账号密码为 `123456`，正式部署前请修改。
- 用户密码采用 SHA-256 无盐哈希。该方案仅用于课程设计演示，生产环境请替换为 BCrypt / Argon2。
