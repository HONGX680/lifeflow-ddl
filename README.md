# LifeFlow DDL

LifeFlow DDL 是一个面向课程小组的 Java 截止日期与协作任务管理系统。

当前仓库已完成项目基础工程、成员 1 的数据层和成员 2 的 Swing 桌面界面，后续日期解析、提醒、统计与打包模块可直接在现有接口上开发。

## 技术栈

- Java 17
- Maven Wrapper
- SQLite JDBC
- JUnit 5
- JDBC 事务
- PBKDF2-SHA256 密码哈希

## 当前已完成

- Maven 项目结构和依赖。
- 五张核心数据库表：
  - `users`
  - `courses`
  - `tasks`
  - `incoming_messages`
  - `reminders`
- `AbstractEntity` 和用户、课程、任务、消息、提醒模型。
- Repository 接口及五个 JDBC 实现。
- SQLite 数据库初始化和事务回滚。
- 用户名登录与 PBKDF2-SHA256 密码哈希。
- 课程创建、查询和状态维护。
- 任务新增、修改、查询、完成、恢复和删除。
- 相同未完成任务的重复校验。
- 通知内容哈希查询。
- 提醒到期查询和发送状态更新。
- 演示用户、课程、任务和提醒初始化。
- 四组数据层集成测试。
- 成员 2 的 Swing 桌面界面：
  - 登录与退出登录。
  - 任务列表、状态/课程/负责人筛选和关键词搜索。
  - 新建、编辑、完成、恢复和删除任务。
  - 截止时间解析与校验，支持“明天 17:00”快捷填充。
  - 课程新增、启用和停用。
  - 全部任务、待完成、已完成、已逾期统计卡片。
  - 双击编辑、Enter 编辑、Delete 删除、Ctrl+N 新建、F5 刷新等快捷键。
  - 四组界面逻辑单元测试。

## 开发环境

需要 JDK 17 或更高版本。项目不需要预先安装 Maven，可直接使用 Maven Wrapper。

Windows：

```bat
mvnw.cmd test
```

Linux 或 macOS：

```bash
./mvnw test
```

预期结果：

```text
Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

启动 Swing 桌面界面：

```bat
mvnw.cmd compile exec:java
```

Linux 或 macOS：

```bash
./mvnw compile exec:java
```

程序启动后会自动初始化演示数据。使用 `demo-admin / Admin123` 或
`demo-member / Member123` 登录。界面固定使用 100% Swing 缩放，避免 Windows
高 DPI 环境下窗口内容被二次放大。

## 数据库

默认数据库位置：

```text
%USERPROFILE%\.lifeflow\ddl-management.db
```

数据库结构位于：

```text
db/schema.sql
```

程序调用 `Database.initialize()` 时自动创建目录、数据库和表。

## 数据层入口

其他成员应通过 `com.lifeflow.DataLayer` 获取数据库和服务：

```java
DataLayer layer = DataLayer.openDefault();
layer.createDemoDataIfEmpty();

ServiceResult<User> login =
        layer.authService().login("demo-admin", "Admin123");

List<Task> tasks = layer.taskService().listTasks();
```

界面和业务模块不应直接编写 SQL。所有持久化操作通过 Repository 和 Service 完成。

## 演示数据

管理员：

```text
用户名：demo-admin
密码：Admin123
```

普通成员：

```text
用户名：demo-member
密码：Member123
```

演示数据包括两门课程、两项任务和一条提醒。

## 目录结构

```text
db/
  schema.sql
docs/screenshots/  界面预览截图
src/main/java/com/lifeflow/
  common/       业务异常和泛型结果
  model/        实体与枚举
  database/     SQLite 连接、初始化和事务
  dao/          Repository 接口与 JDBC 实现
  service/      登录、课程和任务业务服务
  ui/           Swing 界面、登录、任务表单、课程管理
  DataLayer.java 模块装配入口
src/test/java/com/lifeflow/
  MemberOneIntegrationTest.java
  ui/UiSupportTest.java
```

## 界面预览

| 登录 | 主界面 |
| --- | --- |
| ![登录](docs/screenshots/login.png) | ![主界面](docs/screenshots/main.png) |
| **新建任务** | **课程管理** |
| ![新建任务](docs/screenshots/task-dialog.png) | ![课程管理](docs/screenshots/course-dialog.png) |

## 模块边界

成员 1 负责数据库、模型、DAO、登录和任务持久化。

- 成员 2 已完成基于 Service 接口的 Swing 页面，源码位于 `ui/`。
- 成员 3 在 `parser/` 和 `notification/` 中实现解析与消息导入。
- 成员 4 在 `reminder/`、`statistics/`、`export/` 中实现提醒、统计和导出。

修改数据库字段时，应先更新 `db/schema.sql`、模型、Repository 和测试。

## Git 建议

```text
main                         稳定可运行版本
feature/ui                   Swing 界面
feature/deadline-parser      日期与通知解析
feature/reminder-statistics  提醒、统计和导出
```

每个功能分支合并前至少运行：

```bat
mvnw.cmd test
```
