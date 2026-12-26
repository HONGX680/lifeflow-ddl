# LifeFlow DDL

LifeFlow DDL 是一个面向课程小组的 Java 截止日期与协作任务管理系统。

当前仓库已完成项目基础工程、成员 1 的数据层，以及成员 3 的解析与消息导入模块；界面、提醒、统计与打包模块可直接在现有接口上继续开发。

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
- 中文日期/时刻解析：支持 ISO 日期、中文年月日、今天/明天/后天、周/星期/礼拜、HH:mm、X 点半、上午/下午/晚上等表达。
- 通知拆分与任务草稿：支持多条任务、共享截止时间、列表和分段，并给歧义内容附上核对提示。
- 通知内容 SHA-256 去重与消息导入：在一个事务中写入来源消息和任务，跳过重复任务，支持课程、负责人和优先级默认值。
- 数据层集成测试、解析器测试和消息导入测试，共 91 个测试用例。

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
Tests run: 91, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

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

## 成员 3 模块：解析与消息导入

`DataLayer` 已经装配了成员 3 的模块：

```java
MessageParser parser = layer.messageParser();
List<TaskDraft> drafts = parser.parseMessage(noticeText);
```

`MessageParser` 也提供 `parseDeadline(expression)`，可以只解析一个截止时间表达（例如“明天下午5点”“2026-12-30 17:00”），返回草稿的日期和时刻字段。

`TaskDraft` 保存解析出的标题、截止日期和可选时刻。只输入日期时，`getDueAt()` 默认使用当天 23:59。若一条通知存在多个可能的截止时间等歧义，草稿会带有 `getWarning()`，并设置 `needsReview() == true`。

消息导入服务：

```java
NotificationImportService importService = layer.notificationImportService();
ImportOptions options = ImportOptions.defaults()
        .withCourseId(courseId)
        .withAssigneeId(userId)
        .withPriority(TaskPriority.HIGH);

ServiceResult<ImportResult> imported =
        importService.importMessage(noticeText, options);
```

需要先预览并人工修正时：

```java
List<TaskDraft> drafts = importService.preview(noticeText);
// 修改需要核对的草稿：设置标题、截止日期/时刻，并清除 warning
ServiceResult<ImportResult> imported =
        importService.importDrafts(noticeText, drafts, options);
```

导入规则：

- 通知内容先统一换行、去掉首尾空白，再计算 SHA-256；已经导入过的内容会被拒绝。
- 带核对提示的草稿不会被自动导入，需要先预览修改；`importDrafts` 也会拒绝仍带提示的草稿。
- 批次内已存在的未完成任务会被跳过，并在 `ImportResult.getWarnings()` 中说明；至少成功写入一条新任务时才会保存来源消息。
- 导入任务的 `source_type` 取自 `ImportOptions` 的 `MessageSource`，默认是 `text_import`。
- 课程、负责人可以留空；留空时不关联，指定时会在事务中校验存在性。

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
src/main/java/com/lifeflow/
  common/       业务异常和泛型结果
  model/        实体与枚举
  database/     SQLite 连接、初始化和事务
  dao/          Repository 接口与 JDBC 实现
  parser/       任务草稿模型与中文日期/通知解析
  notification/ 消息哈希与通知导入服务
  service/      登录、课程和任务业务服务
  DataLayer.java 模块装配入口
src/test/java/com/lifeflow/
  MemberOneIntegrationTest.java
  MemberThreeIntegrationTest.java
  notification/MessageHashTest.java
  parser/MessageParserTest.java
  parser/TaskDraftTest.java
```

## 成员 1 模块边界

成员 1 负责数据库、模型、DAO、登录和任务持久化。

其他成员：

- 成员 2 在 Service 接口上实现 Swing 页面。
- 成员 3 已完成 `parser/` 和 `notification/` 的解析与消息导入。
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
